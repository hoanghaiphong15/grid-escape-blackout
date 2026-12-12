"""Reopen, safely extract, rebuild and exercise both delivered ZIPs offline."""
from pathlib import Path
import argparse
import hashlib
import json
import os
import re
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('archives', nargs='*', type=Path)
args = parser.parse_args()
archives = args.archives or [ROOT.parent / 'DSA_A09_Pathfinding_Package.zip', ROOT.parent / 'BLACKOUT_Playable_v0.4.zip']
def run(command, cwd):
    result = subprocess.run([str(v) for v in command], cwd=cwd, capture_output=True, text=True, encoding='utf-8', errors='replace')
    if result.returncode:
        raise RuntimeError('Command failed: ' + str(command[0]) + '\n' + result.stdout + result.stderr)
    return result.stdout + result.stderr

settings = run(['java', '-XshowSettings:properties', '-version'], ROOT)
match = re.search(r'java.home\s*=\s*([^\r\n]+)', settings)
if not match:
    raise RuntimeError('Cannot locate the installed JDK jar tool')
jar = Path(match.group(1).strip()) / 'bin' / ('jar.exe' if os.name == 'nt' else 'jar')
for archive_path in archives:
    archive_path = archive_path.resolve()
    with tempfile.TemporaryDirectory(prefix='BLACKOUT release check ') as directory:
        temporary = Path(directory)
        with zipfile.ZipFile(archive_path) as archive:
            if archive.testzip() is not None:
                raise ValueError('Archive CRC failure')
            for name in archive.namelist():
                if not (temporary / name).resolve().is_relative_to(temporary):
                    raise ValueError('Unsafe archive member')
                if any(part in ('.git', '.publish', 'reference', 'baseline', 'build', 'releases') for part in Path(name).parts):
                    raise ValueError('Local-only file packaged: ' + name)
            manifest_name = next(n for n in archive.namelist() if n.endswith('/MANIFEST.sha256.json'))
            prefix = manifest_name.rsplit('/', 1)[0]
            manifest = json.loads(archive.read(manifest_name))
            if set(archive.namelist()) != {prefix + '/' + n for n in manifest} | {manifest_name}:
                raise ValueError('Manifest member set mismatch')
            for name, digest in manifest.items():
                if hashlib.sha256(archive.read(prefix + '/' + name)).hexdigest() != digest:
                    raise ValueError('Manifest digest mismatch: ' + name)
            archive.extractall(temporary)
        root = temporary / prefix
        classes = root / 'build/release-check/classes'
        classes.mkdir(parents=True)
        run(['javac', '-encoding', 'UTF-8', '--release', '17', '-d', classes, *sorted((root / 'src').glob('*.java'))], root)
        rebuilt = classes.parent / 'Verified.jar'
        run([jar, '--create', '--file', rebuilt, '--main-class', 'GameLauncher', '-C', classes, '.', '-C', root / 'resources', '.'], root)
        with zipfile.ZipFile(root / 'GridEscape.jar') as shipped, zipfile.ZipFile(rebuilt) as fresh:
            names = [n for n in fresh.namelist() if n.endswith('.class') or n.startswith(('audio/', 'levels/')) and not n.endswith('/')]
            if any(n not in shipped.namelist() for n in names):
                raise ValueError('Shipped runtime is missing source-build entries')
            if any(shipped.read(n) != fresh.read(n) for n in names if not n.endswith('.class')):
                raise ValueError('Shipped resources differ from the source package')
            identical = sum(shipped.read(n) == fresh.read(n) for n in names)
            def creator(archive):
                text = archive.read('META-INF/MANIFEST.MF').decode('utf-8')
                match = re.search(r'Created-By: ([^\r\n]+)', text)
                return match.group(1) if match else None
            if creator(shipped) == creator(fresh) and identical != len(names):
                raise ValueError('Same-JDK runtime differs from fresh source build')
        targets = [rebuilt] if identical == len(names) else [root / 'GridEscape.jar', rebuilt]
        for target in targets:
            suites = [('ProjectTests', []), ('SandboxApp', ['--gui-test']), ('GameV2Tests', [])]
            if 'CampaignTests.class' in names:
                suites.append(('CampaignTests', []))
            for suite, extra in suites:
                output = run(['java', '-Djava.awt.headless=true', '-cp', target, suite, *extra], root)
                if 'PASS' not in output:
                    raise ValueError('Missing test success marker: ' + suite)
        print(f'PASS {archive_path.name}: {len(manifest)} manifest hashes; extracted path with spaces; source build; {identical}/{len(names)} byte-identical class/resource entries; core/Lab/game suites')
print('PASS delivery verification (headless; native controls/audio still require device acceptance)')
