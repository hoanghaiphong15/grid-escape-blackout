"""Regression checks for leaked local files, missing inputs and archive integrity."""
from pathlib import Path
import json
import tempfile
import zipfile
from package_common import ROOT_FILES, collect, package

with tempfile.TemporaryDirectory(prefix='blackout-package-') as directory:
    root = Path(directory) / 'fixture'
    root.mkdir()
    for name in ROOT_FILES:
        (root / name).write_bytes(b'deliverable')
    for name in ('src/Main.java', 'resources/levels/test.txt', 'tools/package_common.py', 'evidence/coursework/benchmark.csv', '.github/workflows/java.yml'):
        p = root / name
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text('fixture', encoding='utf-8')
    rejected = ('.git/config', '.publish/token.txt', 'reference/course.pdf', 'baseline/old.jar', 'build/Game.class', 'src/.env', 'src/Foo.class', 'tools/__pycache__/cache.py', 'evidence/coursework/runs/raw.csv', 'resources/.cache/secret.txt')
    for name in rejected:
        p = root / name
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text('DO NOT PACKAGE', encoding='utf-8')
    selected = collect(root=root)
    assert not set(rejected).intersection(selected)
    assert 'src/Main.java' in selected and '.github/workflows/java.yml' in selected
    for playable in (False, True):
        dest = package(playable, root, Path(directory) / f'{playable}.zip')
        with zipfile.ZipFile(dest) as archive:
            manifest_name = next(n for n in archive.namelist() if n.endswith('/MANIFEST.sha256.json'))
            assert len(json.loads(archive.read(manifest_name))) + 1 == len(archive.namelist())
            assert not any(b'DO NOT PACKAGE' in archive.read(n) for n in archive.namelist())
    (root / 'GridEscape.jar').unlink()
    try:
        collect(root=root)
        raise AssertionError('Missing required JAR accepted')
    except FileNotFoundError:
        pass
print('PASS packaging allowlist, excluded local/hidden files, required files, both ZIPs, CRC and SHA-256 manifests')
