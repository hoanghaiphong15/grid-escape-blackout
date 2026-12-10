"""Build BLACKOUT v0.2's playable ZIP and verify every entry after writing."""
from pathlib import Path
import hashlib,json,zipfile

root=Path(__file__).resolve().parents[1]
files={}
for name in ('GridEscape.jar','run-game.cmd','run-game.ps1','build-game.ps1','verify-game.ps1','PLAY_GAME.md','ASSET_CREDITS.md','CHANGELOG_V0_2.md'):
    files[name]=root/name
for folder in ('src','resources'):
    for p in sorted((root/folder).rglob('*')):
        if p.is_file():files[p.relative_to(root).as_posix()]=p
for p in sorted((root/'evidence/v2').glob('*')):
    if p.is_file():files['evidence/v2/'+p.name]=p
files['tools/package_game.py']=Path(__file__).resolve()
files['tools/build_game_audio.py']=root/'tools/build_game_audio.py'
manifest={name:hashlib.sha256(p.read_bytes()).hexdigest()for name,p in files.items()}
dest=root.parent/'BLACKOUT_Playable_v0.2.zip'
with zipfile.ZipFile(dest,'w',zipfile.ZIP_DEFLATED)as z:
    for name,p in files.items():z.write(p,'BLACKOUT/'+name)
    z.writestr('BLACKOUT/MANIFEST.sha256.json',json.dumps(manifest,indent=2))
with zipfile.ZipFile(dest)as z:
    assert z.testzip()is None
    for name,digest in manifest.items():assert hashlib.sha256(z.read('BLACKOUT/'+name)).hexdigest()==digest,name
print('Playable ZIP verified:',dest)
print('Files:',len(files)+1,'Bytes:',dest.stat().st_size)
print('SHA256:',hashlib.sha256(dest.read_bytes()).hexdigest())
