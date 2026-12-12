"""Explicit allowlists, symlink rejection and verified atomic ZIP publication."""
from pathlib import Path
import hashlib
import json
import os
import zipfile

ROOT = Path(__file__).resolve().parents[1]
ROOT_FILES = (
    'README.md', 'PLAY_GAME.md', 'ASSET_CREDITS.md', 'CHANGELOG_V0_2.md', 'CHANGELOG_V0_3.md', 'CHANGELOG_V0_4.md',
    'HUONG_DAN_DEMO_VA_BAO_VE.md', 'REQUIREMENTS.md', 'GridEscape.jar',
    'PathfindingSandbox.jar', 'build-game.ps1', 'build.ps1', 'run-game.cmd',
    'run-game.ps1', 'run.cmd', 'run.ps1', 'verify-game.ps1', 'verify.ps1',
    '.gitignore', '.gitattributes',
)
DIRECTORIES = {
    'src': {'.java'}, 'resources': {'.txt', '.properties', '.wav'},
    'data': {'.txt', '.csv'}, 'docs': {'.md', '.csv', '.mmd', '.svg', '.json', '.txt'},
    'report': {'.pdf', '.html', '.json', '.svg'},
    'evidence': {'.txt', '.csv', '.png', '.json'}, 'tools': {'.py'}, '.github': {'.yml'},
}

def collect(playable=False, root=ROOT):
    root = Path(root).resolve()
    names = ROOT_FILES if not playable else ('GridEscape.jar', 'run-game.cmd', 'run-game.ps1', 'build-game.ps1', 'verify-game.ps1', 'PLAY_GAME.md', 'ASSET_CREDITS.md', 'CHANGELOG_V0_4.md')
    selected = {}
    for name in names:
        p = root / name
        if not p.is_file():
            raise FileNotFoundError(f'Required deliverable missing: {name}')
        selected[name] = p
    for folder, suffixes in DIRECTORIES.items():
        if playable and folder not in ('src', 'resources', 'data', 'tools'):
            continue
        for p in (root / folder).rglob('*'):
            relative = p.relative_to(root)
            if playable and folder == 'tools' and p.name not in ('package_common.py', 'package_game.py', 'build_game_audio.py'):
                continue
            if any(part.startswith('.') for part in relative.parts[1:]):
                continue
            if '__pycache__' in relative.parts or relative.as_posix().startswith('evidence/coursework/runs/'):
                continue
            if p.name == 'artifact-integrity.json':  # Historical probe, not a current-build manifest.
                continue
            if p.is_file() and p.suffix.lower() in suffixes:
                selected[relative.as_posix()] = p
    for name, p in selected.items():
        if p.is_symlink() or not p.resolve().is_relative_to(root):
            raise ValueError(f'Deliverable escapes project root: {name}')
        if any((root.joinpath(*Path(name).parts[:i])).is_symlink() for i in range(1, len(Path(name).parts))):
            raise ValueError(f'Symlink parent rejected: {name}')
    return dict(sorted(selected.items()))

def package(playable=False, root=ROOT, destination=None):
    root = Path(root).resolve()
    files = collect(playable, root)
    manifest = {name: hashlib.sha256(p.read_bytes()).hexdigest() for name, p in files.items()}
    dest = Path(destination) if destination else root.parent / ('BLACKOUT_Playable_v0.4.zip' if playable else 'DSA_A09_Pathfinding_Package.zip')
    prefix = 'BLACKOUT' if playable else root.name
    temporary = dest.with_suffix(dest.suffix + '.tmp')
    with zipfile.ZipFile(temporary, 'w', zipfile.ZIP_DEFLATED) as archive:
        for name, p in files.items():
            archive.write(p, prefix + '/' + name)
        archive.writestr(prefix + '/MANIFEST.sha256.json', json.dumps(manifest, indent=2))
    with zipfile.ZipFile(temporary) as archive:
        if archive.testzip() is not None:
            raise ValueError('ZIP CRC failure')
        if len(archive.namelist()) != len(files) + 1 or len(set(archive.namelist())) != len(archive.namelist()):
            raise ValueError('Unexpected or duplicate archive entries')
        for name, digest in manifest.items():
            if hashlib.sha256(archive.read(prefix + '/' + name)).hexdigest() != digest:
                raise ValueError(f'ZIP digest mismatch: {name}')
    os.replace(temporary, dest)
    print('Verified ZIP:', dest)
    print('Files:', len(files) + 1, 'Bytes:', dest.stat().st_size)
    print('SHA256:', hashlib.sha256(dest.read_bytes()).hexdigest())
    return dest
