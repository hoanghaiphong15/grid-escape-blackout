"""Render the BLACKOUT report from editable chapters and validated measured CSVs."""
from pathlib import Path
import csv, hashlib, html, json, math
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle, Image, PageBreak, Preformatted
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER
from reportlab.lib.pagesizes import letter
from reportlab.graphics.shapes import Drawing, String, Line
from reportlab.graphics.charts.lineplots import LinePlot
from reportlab.graphics import renderSVG
from pypdf import PdfReader
from PIL import Image as PILImage

ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'report'; FIG=OUT/'figures'; FIG.mkdir(parents=True,exist_ok=True)
EVIDENCE=ROOT/'evidence/coursework'
validation=json.loads((EVIDENCE/'validation.json').read_text(encoding='utf-8'))
if validation['mode']!='full':raise ValueError('The final report requires the full benchmark, not smoke data')
for name,digest in validation['sha256'].items():
    if hashlib.sha256((EVIDENCE/name).read_bytes()).hexdigest()!=digest:raise ValueError('Evidence changed: '+name)
for name,digest in validation['source_sha256'].items():
    if hashlib.sha256((ROOT/name).read_bytes()).hexdigest()!=digest:raise ValueError('Source changed: revalidate/rerun as needed: '+name)
if hashlib.sha256((ROOT/'GridEscape.jar').read_bytes()).hexdigest()!=validation['game_jar_sha256']:raise ValueError('Runtime JAR changed: revalidate benchmark core identity')
def read(name):
    with (EVIDENCE/name).open(encoding='utf-8-sig') as f:return list(csv.DictReader(f))
bench=read('benchmark.csv');frames=read('frames.csv');dynamic=read('dynamic.csv')
def row(n,a):return next(r for r in bench if int(r['size'])==n and r['algorithm']==a and r['workload']=='weighted_obstacles')
def percentile(values):
    s=sorted(values);return s[math.ceil(.95*len(s))-1]
def chart_panel(d,x,y,w,h,key,title,scale=1):
    p=LinePlot();p.x=x+43;p.y=y+28;p.width=w-57;p.height=h-59
    p.data=[[(n,float(row(n,a)[key])/scale)for n in (50,100,250,500)]for a in ('DIJKSTRA','ASTAR')]
    p.xValueAxis.valueMin=0;p.xValueAxis.valueMax=500;p.xValueAxis.valueSteps=[0,100,250,500]
    vmax=max(v for series in p.data for _,v in series)*1.05;step=10**math.floor(math.log10(max(vmax,1)));vmax=math.ceil(vmax/step)*step
    p.yValueAxis.valueMin=0;p.yValueAxis.valueMax=vmax;p.yValueAxis.valueSteps=[vmax*i/4 for i in range(5)]
    p.xValueAxis.labels.fontName=p.yValueAxis.labels.fontName='Times-Roman';p.xValueAxis.labels.fontSize=p.yValueAxis.labels.fontSize=8
    p.yValueAxis.visibleGrid=1;p.yValueAxis.gridStrokeColor=colors.HexColor('#e2e6eb')
    for i,c in enumerate(('#426b9c','#219776')):p.lines[i].strokeColor=colors.HexColor(c);p.lines[i].strokeWidth=1.7
    d.add(p);d.add(String(x+w/2,y+h-12,title,textAnchor='middle',fontName='Times-Bold',fontSize=10))
    d.add(String(x+w/2,y+3,'Grid side length N',textAnchor='middle',fontName='Times-Roman',fontSize=9))
charts={}
d=Drawing(504,170);chart_panel(d,0,20,250,145,'p95_ms','p95 latency (ms)');chart_panel(d,254,20,250,145,'mean_expanded','Mean expanded cells');charts['scaling']=d
d=Drawing(504,190);chart_panel(d,10,20,484,165,'peak_heap_bytes','Sum of heap-pool peaks (MiB)',1024**2);charts['memory']=d
for key,drawing in charts.items():
    drawing.add(Line(175,12,194,12,strokeColor=colors.HexColor('#426b9c'),strokeWidth=1.7));drawing.add(String(199,9,'Dijkstra',fontName='Times-Roman',fontSize=9))
    drawing.add(Line(260,12,279,12,strokeColor=colors.HexColor('#219776'),strokeWidth=1.7));drawing.add(String(284,9,'A*',fontName='Times-Roman',fontSize=9))
    renderSVG.drawToFile(drawing,str(FIG/(key+'.svg')))

P=json.loads((OUT/'chapters.json').read_text(encoding='utf-8'))
substitutions={**validation,'source_count':len(list((ROOT/'src').glob('*.java')))}
for p in P:
    p['paragraphs']=[s for s in p['paragraphs']]
    for key,value in substitutions.items():p['paragraphs']=[s.replace('{{'+key+'}}',str(value))for s in p['paragraphs']]
    if any('{{' in s for s in p['paragraphs']):raise ValueError('Unresolved report field')
def static_table():
    data=[['Grid','Method','Mean ms','p95 ms','Mean expanded']]
    for n in (50,100,250,500):
        for a in ('DIJKSTRA','ASTAR'):
            r=row(n,a);data.append([f'{n} x {n}','Dijkstra' if a=='DIJKSTRA'else'A*',f"{float(r['mean_ms']):.3f}",f"{float(r['p95_ms']):.3f}",f"{float(r['mean_expanded']):,.0f}"])
    return data
def memory_table():
    data=[['Grid','Method','Peak entries','Heap proxy MiB']]
    for n in (50,100,250,500):
        for a in ('DIJKSTRA','ASTAR'):
            r=row(n,a);data.append([n,'Dijkstra' if a=='DIJKSTRA'else'A*',r['peak_open'],f"{int(r['peak_heap_bytes'])/1024**2:.2f}"])
    return data
def frame_table():
    data=[['Grid','Method','Frames/run','Over %','p95 ms','q/frame']]
    for n in (50,100,250,500):
        for a in ('DIJKSTRA','ASTAR'):
            rs=[r for r in frames if int(r['grid'])==n and r['algorithm']==a and int(r['agents'])==100 and float(r['budget_ms'])==4]
            data.append([n,'Dijkstra' if a=='DIJKSTRA'else'A*',f'{len(rs)/3:.1f}',f"{sum(r['over_budget']=='true' for r in rs)/len(rs)*100:.1f}",f"{percentile([float(r['elapsed_ms'])for r in rs]):.3f}",f'{300/len(rs):.3f}'])
    return data
styles=getSampleStyleSheet()
styles.add(ParagraphStyle(name='BodyProject',fontName='Times-Roman',fontSize=11.3,leading=14.3,spaceAfter=9))
styles.add(ParagraphStyle(name='HeadingProject',fontName='Times-Bold',fontSize=16,leading=19,spaceAfter=14,keepWithNext=True))
styles.add(ParagraphStyle(name='CaptionProject',fontName='Times-Italic',fontSize=9.5,leading=12,spaceBefore=5,spaceAfter=10))
styles.add(ParagraphStyle(name='TableProject',fontName='Times-Roman',fontSize=9.1,leading=11.1))
styles.add(ParagraphStyle(name='CoverProject',fontName='Times-Bold',fontSize=27,leading=33,spaceAfter=20,alignment=TA_CENTER))
styles.add(ParagraphStyle(name='CodeProject',fontName='Courier',fontSize=9,leading=11.5,spaceAfter=10))
WIDTH=504
def para(text,style='BodyProject'):return Paragraph(html.escape(str(text)),styles[style])
def table(data):
    n=len(data[0]);widths=[WIDTH/n]*n
    if n==2:widths=[WIDTH*.40,WIDTH*.60]
    if n==3:widths=[WIDTH*.31,WIDTH*.35,WIDTH*.34]
    t=Table([[para(c,'TableProject')for c in r]for r in data],colWidths=widths,hAlign='LEFT',repeatRows=1)
    t.setStyle(TableStyle([('BACKGROUND',(0,0),(-1,0),colors.HexColor('#e5e9ee')),('GRID',(0,0),(-1,-1),.4,colors.HexColor('#c8cdd4')),('VALIGN',(0,0),(-1,-1),'TOP'),('LEFTPADDING',(0,0),(-1,-1),6),('RIGHTPADDING',(0,0),(-1,-1),6),('TOPPADDING',(0,0),(-1,-1),5),('BOTTOMPADDING',(0,0),(-1,-1),5)]));return t
cover=['Algorithms & Data Structures - S1 2026-27, G02 Lab01','Individual project','Student account: HOANG TRUONG HUY','Prepared: 10 December 2026','Java 17: A*, Dijkstra, dynamic gate circuits and 20-100-agent Algorithm Lab.', 'Twenty pages of main content. Student identification, topic approval and the official cutoff must be finalized before submission.']
story=[Spacer(1,70),para('GRID ESCAPE: BLACKOUT','CoverProject'),para('v0.2 / DSA A09 Technical Report','CoverProject'),Spacer(1,25)]
for s in cover:story.extend([para(s),Spacer(1,10)])
story.append(PageBreak());story.append(para('Contents','HeadingProject'))
for i,p in enumerate(P,1):story.append(para(f"{p['title']} - content page {i}"))
story.extend([Spacer(1,10),para('References and reproduction appendix follow the 20 content pages.'),PageBreak()])
html_sections=[]
for p in P:
    story.append(para(p['title'],'HeadingProject'))
    for s in p['paragraphs']:story.append(para(s))
    if p['code']:story.append(Preformatted(p['code'],styles['CodeProject']))
    data={'static':static_table,'memory':memory_table,'frames':frame_table}.get(p['table'],lambda:p['table'])() if isinstance(p['table'],str) else p['table']
    if data:story.extend([table(data),Spacer(1,9)])
    image_src=None
    if p['figure']:
        if p['figure'] in ('game','lab','gui'):
            img=ROOT/('evidence/v2/playing.png'if p['figure']=='game'else'evidence/v2/lab-weighted.png');w,h=PILImage.open(img).size
            story.append(Image(str(img),width=WIDTH,height=WIDTH*h/w));image_src='../'+img.relative_to(ROOT).as_posix()
        else:story.append(charts[p['figure']]);image_src='figures/'+p['figure']+'.svg'
    if p['caption']:story.append(para(p['caption'],'CaptionProject'))
    story.append(PageBreak())
    html_sections.append('<section><h1>'+html.escape(p['title'])+'</h1>'+''.join('<p>'+html.escape(s)+'</p>'for s in p['paragraphs'])+('<pre>'+html.escape(p['code'])+'</pre>'if p['code']else'')+('<table>'+''.join('<tr>'+''.join('<td>'+html.escape(str(c))+'</td>'for c in r)+'</tr>'for r in data)+'</table>'if data else'')+('<img src="'+image_src+'">'if image_src else'')+('<p><em>'+html.escape(p['caption'])+'</em></p>'if p['caption']else'')+'</section>')
references=[
    '[1] Course project catalog. A09: Reactive NPC Pathfinding Sandbox, pages 17-18. Blackboard Algorithms & Data Structures_S1_2026-27_G02_Lab01, content _459575_1, accessed 9 December 2026. The requirement mapping is in REQUIREMENTS.md; downloaded course PDFs are kept separately from the release.',
    '[2] Robert Sedgewick and Kevin Wayne. Algorithms, 4th Edition companion: Shortest Paths, section 4.4. https://algs4.cs.princeton.edu/44sp/ . Background reference consulted during the original design on 9 December 2026. No source implementation was copied.',
    '[3] Amit Patel. Introduction to the A* Algorithm. Red Blob Games. https://www.redblobgames.com/pathfinding/a-star/introduction.html . Accessed 10 December 2026. Background on movement costs, graph search and Manhattan guidance.',
    '[4] Project source: src/Grid.java, Pathfinder.java, BatchScheduler.java, GameModel.java, GamePathScheduler.java, PerceptionSystem.java, SandboxApp.java, ProjectTests.java, GameV2Tests.java and Benchmark.java. These define the delivered behavior.',
    '[5] Local measured evidence, 10 December 2026: evidence/coursework/{benchmark,queries,frames,frame-summary,dynamic}.csv; environment.txt and validation.json. The manifest binds measured CSVs and source files by SHA-256.',
    '[6] Executable verification and provenance: evidence/v2/{core-regression,game-tests,lab-tests}.txt; tools/test_packaging.py; ASSET_CREDITS.md. Component renders are explicitly identified as offscreen evidence.'
]
story.append(para('References and authorship','HeadingProject'))
for s in references:story.append(para(s))
story.extend([Spacer(1,8),para('AI assistance was used for implementation, testing and documentation. The presenter must review the work, comply with course disclosure rules and defend the algorithms independently. No instructor acceptance or submission is claimed.'),PageBreak()])
appendix=[
    'Play: java -jar GridEscape.jar. Open the Lab: java -jar GridEscape.jar --lab. Windows users may use run-game.cmd. Java 17+ is required at runtime; JDK 17+ is required to rebuild. No game-engine or external Java library is needed.',
    'Build both launchers with build.ps1. verify-game.ps1 rebuilds and runs core, game and headless Lab tests, recording evidence/v2 logs. Full verification uses verify.ps1 -Python <python-path>; it additionally runs the complete benchmark and packaging tests. Python 3.9+ is needed for the standard-library helper tools.',
    'Benchmark: java -Xmx1g -cp GridEscape.jar Benchmark evidence/coursework. Validate: python tools/verify_benchmark.py evidence/coursework. The --quick benchmark mode is for CI smoke coverage and cannot be used to generate the final report.',
    'Report: python tools/build_report.py. Dependencies: reportlab, Pillow and pypdf. Editable chapter text is in report/chapters.json. The renderer verifies CSV/source/JAR hashes before generating the PDF, resolved JSON, SVG charts and HTML. Native window evidence is not synthesized from a component render.',
    'Package: python tools/package_project.py and python tools/package_game.py. Only explicitly allowed deliverables are selected. Archives are written to a temporary file, reopened for CRC and every SHA-256 check, then atomically replace the output ZIP. .git, .publish, reference, build, baseline and duplicate releases are excluded.',
    'Measured core identity is recorded in validation.json. The renderer uses current JAR SHA-256 '+validation['game_jar_sha256']+'. A later JAR rebuild may change ZIP metadata; revalidation compares the measured algorithm class bytes before accepting a new runtime fingerprint.',
    'Before submitting, verify native window controls, file dialogs, sound/mute and launch from an extracted folder on the presentation computer. The native probe and scripted simulations do not replace this check. Confirm student ID, topic approval and the official deadline; those facts are not inferred from filenames or a relative time estimate.'
]
story.append(para('Appendix A. Build, evidence and packaging','HeadingProject'))
for s in appendix:story.append(para(s))
def footer(c,doc):
    c.saveState();c.setFont('Times-Roman',9);c.setFillColor(colors.HexColor('#555555'));n=doc.page
    label=f'Content {n-2} / 20'if 3<=n<=22 else'Cover'if n==1 else'Contents'if n==2 else'References'if n==23 else'Appendix A'
    c.drawString(54,31,'BLACKOUT v0.2 - DSA A09');c.drawRightString(558,31,label);c.restoreState()
doc=SimpleDocTemplate(str(OUT/'Technical_Report.pdf'),pagesize=letter,rightMargin=54,leftMargin=54,topMargin=46,bottomMargin=48,title='BLACKOUT v0.2 - DSA A09',author='HOANG TRUONG HUY (account name)',pageCompression=1)
doc.build(story,onFirstPage=footer,onLaterPages=footer)
reader=PdfReader(OUT/'Technical_Report.pdf')
if len(reader.pages)!=24:raise RuntimeError(f'Expected 24 pages, got {len(reader.pages)}; inspect overflow')
for i,p in enumerate(P):
    if p['title'] not in reader.pages[i+2].extract_text():raise RuntimeError('Misplaced content heading: '+p['title'])
(OUT/'report_content.json').write_text(json.dumps(P,indent=2,ensure_ascii=False),encoding='utf-8')
css='body{max-width:850px;margin:40px auto;font:18px/1.55 Georgia;color:#1c2734}section{break-after:page;margin-bottom:60px}h1{font-size:26px}table{border-collapse:collapse;width:100%;font-size:15px}td{border:1px solid #ccd2d9;padding:8px}tr:first-child{background:#e5e9ee}img{width:100%;margin-top:16px}pre{font-size:14px;background:#f3f5f7;padding:15px}@media print{body{margin:0;font-size:11pt}section{margin:0}}'
(OUT/'Technical_Report.html').write_text('<!doctype html><html lang="en"><meta charset="utf-8"><title>BLACKOUT v0.2 - A09</title><style>'+css+'</style><section><h1>GRID ESCAPE: BLACKOUT v0.2</h1>'+''.join('<p>'+html.escape(s)+'</p>'for s in cover)+'</section><section><h1>Contents</h1>'+''.join('<p>'+html.escape(p['title'])+'</p>'for p in P)+'</section>'+''.join(html_sections)+'<section><h1>References</h1>'+''.join('<p>'+html.escape(s)+'</p>'for s in references)+'</section><section><h1>Appendix A. Build, evidence and packaging</h1>'+''.join('<p>'+html.escape(s)+'</p>'for s in appendix)+'</section></html>',encoding='utf-8')
print('PASS report: 24 pages = 20 content + cover, contents, references and appendix; hashes and heading positions checked')
