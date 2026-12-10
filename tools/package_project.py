"""Package only project deliverables, then verify CRCs and SHA-256 file identity."""
from pathlib import Path
import hashlib,json,zipfile

root=Path(__file__).resolve().parents[1]
files=sorted(p for p in root.rglob('*') if p.is_file() and 'build' not in p.relative_to(root).parts and p.name!='MANIFEST.sha256.json' and '__pycache__' not in p.parts)
manifest={str(p.relative_to(root)).replace('\\','/'):hashlib.sha256(p.read_bytes()).hexdigest()for p in files}
(root/'MANIFEST.sha256.json').write_text(json.dumps(manifest,indent=2),encoding='utf-8')
files.append(root/'MANIFEST.sha256.json')
dest=root.parent/'DSA_A09_Pathfinding_Package.zip'
with zipfile.ZipFile(dest,'w',zipfile.ZIP_DEFLATED)as z:
    for p in files:z.write(p,root.name+'/'+str(p.relative_to(root)).replace('\\','/'))
with zipfile.ZipFile(dest)as z:
    assert z.testzip()is None,'ZIP CRC failure'
    for name,digest in manifest.items():assert hashlib.sha256(z.read(root.name+'/'+name)).hexdigest()==digest,name
print('ZIP verified:',dest)
print('Files:',len(files),'Bytes:',dest.stat().st_size)
print('SHA256:',hashlib.sha256(dest.read_bytes()).hexdigest())
