"""Validate and package the planning deliverables without claiming a game build."""
from pathlib import Path
import csv, hashlib, json, zipfile
from pypdf import PdfReader

root=Path(__file__).resolve().parents[1]
design=root/'docs/game-design'
pdf=root/'output/pdf/GRID_ESCAPE_Game_Design_Plan.pdf'
rows=list(csv.DictReader((design/'BACKLOG.csv').open(encoding='utf-8')))
by_id={r['id']:r for r in rows}
assert len(rows)==len(by_id),'Duplicate backlog ID'
visited=set();active=set()
def visit(key):
    assert key in by_id,'Unknown dependency: '+key
    if key in visited:return
    assert key not in active,'Dependency cycle: '+key
    active.add(key)
    for dep in filter(None,by_id[key]['depends_on'].split(';')):visit(dep)
    active.remove(key);visited.add(key)
for key in by_id:visit(key)
assert all(r['status'] in ('planned','optional')for r in rows),'Unverified completion status'
reader=PdfReader(pdf)
assert len(reader.pages)==18,'Unexpected design pagination'
assert 'GRID ESCAPE' in reader.pages[0].extract_text()
assert 'Phụ lục A. Wireframe gameplay' in reader.pages[16].extract_text()
assert 'Phụ lục B. Sơ đồ kiến trúc' in reader.pages[17].extract_text()
layout=json.loads((design/'layout-check.json').read_text(encoding='utf-8'))
layout['status']='18-page PDF rendered and visually reviewed; structure passed; game implementation still planned'
(design/'layout-check.json').write_text(json.dumps(layout,indent=2,ensure_ascii=False),encoding='utf-8')
files={}
for p in sorted(design.rglob('*')):
    if p.is_file():files['docs/game-design/'+p.relative_to(design).as_posix()]=p
files['output/pdf/'+pdf.name]=pdf
for name in ('build_game_design.py','package_game_design.py'):
    files['tools/'+name]=root/'tools'/name
manifest={name:hashlib.sha256(p.read_bytes()).hexdigest()for name,p in files.items()}
dest=root.parent/'GRID_ESCAPE_Design_v0.1.zip'
with zipfile.ZipFile(dest,'w',zipfile.ZIP_DEFLATED)as archive:
    for name,p in files.items():archive.write(p,'GRID_ESCAPE_Design_v0.1/'+name)
    archive.writestr('GRID_ESCAPE_Design_v0.1/MANIFEST.sha256.json',json.dumps(manifest,indent=2))
with zipfile.ZipFile(dest)as archive:
    assert archive.testzip()is None
    for name,digest in manifest.items():
        assert hashlib.sha256(archive.read('GRID_ESCAPE_Design_v0.1/'+name)).hexdigest()==digest
print('Design package:',dest)
print('PDF pages:',len(reader.pages),'Backlog:',len(rows),'Dependency graph: acyclic')
print('Files:',len(files)+1,'ZIP bytes:',dest.stat().st_size)
print('SHA256:',hashlib.sha256(dest.read_bytes()).hexdigest())
