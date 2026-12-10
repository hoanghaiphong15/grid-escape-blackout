"""Render the Vietnamese game design, architecture and UI wireframe. Planning artifacts only."""
from pathlib import Path
import re, html, csv, json, hashlib, zipfile
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle, PageBreak, KeepTogether
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib import colors
from reportlab.lib.pagesizes import A4
from reportlab.graphics.shapes import Drawing, Rect, String, Line, Polygon, Circle
from reportlab.graphics import renderSVG
from pypdf import PdfReader

ROOT=Path(__file__).resolve().parents[1]
DESIGN=ROOT/'docs/game-design'
FIG=DESIGN/'figures'; FIG.mkdir(exist_ok=True)
OUT=ROOT/'output/pdf'; OUT.mkdir(parents=True,exist_ok=True)
SRC=DESIGN/'GAME_DESIGN_AND_DELIVERY_PLAN.md'
PDF=OUT/'GRID_ESCAPE_Game_Design_Plan.pdf'
pdfmetrics.registerFont(TTFont('Plan',r'C:\Windows\Fonts\arial.ttf'))
pdfmetrics.registerFont(TTFont('Plan-Bold',r'C:\Windows\Fonts\arialbd.ttf'))
pdfmetrics.registerFont(TTFont('Plan-Code',r'C:\Windows\Fonts\consola.ttf'))
pdfmetrics.registerFontFamily('Plan',normal='Plan',bold='Plan-Bold',italic='Plan',boldItalic='Plan-Bold')
INK=colors.HexColor('#17283c'); TEAL=colors.HexColor('#117c83'); MUTED=colors.HexColor('#596b7d')
WIDTH=A4[0]-92
styles=getSampleStyleSheet()
styles.add(ParagraphStyle('PlanBody',fontName='Plan',fontSize=10.3,leading=15.0,spaceAfter=9,textColor=INK))
styles.add(ParagraphStyle('PlanH1',fontName='Plan-Bold',fontSize=19,leading=25,spaceAfter=15,textColor=INK,keepWithNext=True))
styles.add(ParagraphStyle('PlanH2',fontName='Plan-Bold',fontSize=13,leading=18,spaceBefore=12,spaceAfter=7,textColor=INK,keepWithNext=True))
styles.add(ParagraphStyle('PlanCell',fontName='Plan',fontSize=8.4,leading=11.6,textColor=INK))
styles.add(ParagraphStyle('PlanCellHead',fontName='Plan-Bold',fontSize=8.4,leading=11.6,textColor=INK))
styles.add(ParagraphStyle('PlanSmall',fontName='Plan',fontSize=9,leading=13,spaceAfter=8,textColor=MUTED))
styles.add(ParagraphStyle('PlanTitle',fontName='Plan-Bold',fontSize=40,leading=45,spaceAfter=15,textColor=INK))
def rich(s):
    s=html.escape(s)
    s=re.sub(r'\*\*(.+?)\*\*',r'<b>\1</b>',s)
    s=re.sub(r'`([^`]+)`',r'<font name="Plan-Code">\1</font>',s)
    return s
def p(s,style='PlanBody'):return Paragraph(rich(s),styles[style])
def tab(rows):
    n=len(rows[0])
    widths={2:[.34,.66],3:[.14,.43,.43],4:[.12,.33,.14,.41]}.get(n,[1/n]*n)
    if n==3 and rows[0][0] in ('Thành phần','Vai trò','Dữ liệu','Màn hình','Rủi ro'):widths=[.24,.38,.38]
    if n==3 and rows[0][0]=='Mục báo cáo':widths=[.75,.125,.125]
    if n==4 and rows[0][0]=='Mã':widths=[.12,.31,.31,.26]
    contents=[[p(c,'PlanCellHead'if i==0 else'PlanCell')for c in r]for i,r in enumerate(rows)]
    t=Table(contents,colWidths=[WIDTH*x for x in widths],repeatRows=1,hAlign='LEFT')
    t.setStyle(TableStyle([('BACKGROUND',(0,0),(-1,0),colors.HexColor('#e8f2f3')),('ROWBACKGROUNDS',(0,1),(-1,-1),[colors.white,colors.HexColor('#f6f8fa')]),('LINEBELOW',(0,0),(-1,0),.7,TEAL),('LINEBELOW',(0,1),(-1,-1),.3,colors.HexColor('#d6dee5')),('VALIGN',(0,0),(-1,-1),'TOP'),('LEFTPADDING',(0,0),(-1,-1),7),('RIGHTPADDING',(0,0),(-1,-1),7),('TOPPADDING',(0,0),(-1,-1),6),('BOTTOMPADDING',(0,0),(-1,-1),6)]))
    return t

def label(d,x,y,text,size=10,color=INK,bold=False,anchor='start'):
    d.add(String(x,y,text,fontName='Plan-Bold'if bold else'Plan',fontSize=size,fillColor=color,textAnchor=anchor))
def block(d,x,y,w,h,title,lines=(),fill='#eff5f7'):
    d.add(Rect(x,y,w,h,rx=7,fillColor=colors.HexColor(fill),strokeColor=colors.HexColor('#cad8e0'),strokeWidth=.6))
    label(d,x+11,y+h-20,title,10,bold=True)
    for i,text in enumerate(lines):label(d,x+11,y+h-37-14*i,text,8.7)
def arrow(d,x1,y1,x2,y2,text=None):
    d.add(Line(x1,y1,x2,y2,strokeColor=TEAL,strokeWidth=1.25))
    import math
    a=math.atan2(y2-y1,x2-x1);k=6
    d.add(Polygon([x2,y2,x2-k*math.cos(a-.45),y2-k*math.sin(a-.45),x2-k*math.cos(a+.45),y2-k*math.sin(a+.45)],fillColor=TEAL,strokeColor=None))
    if text:label(d,(x1+x2)/2+5,(y1+y2)/2+5,text,8)

def wireframe():
    d=Drawing(503,370)
    bg=colors.HexColor('#0b1220');fg=colors.HexColor('#e5eff7');sub=colors.HexColor('#a8bacb')
    d.add(Rect(0,0,503,370,rx=10,fillColor=bg,strokeColor=None))
    label(d,18,345,'GRID ESCAPE',18,fg,True)
    label(d,18,328,'WIREFRAME ĐỀ XUẤT - CHƯA TRIỂN KHAI',8.5,colors.HexColor('#f3ca68'))
    label(d,18,302,'MÁU  3',10,fg,True);label(d,126,302,'LÕI  0 / 3',10,fg,True);label(d,245,302,'GIỜ  120s',10,fg,True)
    cw=12.5;bx=18;by=77;h=17;w=25
    walls=set()
    for y in range(h):
        for x in range(w):
            if x in (0,w-1)or y in(0,h-1)or(x in (7,15)and y not in(3,8,13))or(y in(5,11)and 3<x<21 and x not in(6,11,16,20)):walls.add((x,y))
    swamp={(x,y)for x in range(9,14)for y in range(6,9)}
    path={(x,3)for x in range(3,14)}|{(13,y)for y in range(3,7)}
    for y in range(h):
        for x in range(w):
            c='#334761'if(x,y)in walls else'#665633'if(x,y)in swamp else'#244b5f'if(x,y)in path else'#172538'
            d.add(Rect(bx+x*cw,by+(h-1-y)*cw,cw-1,cw-1,fillColor=colors.HexColor(c),strokeColor=None))
    for x,y,char,color in [(3,3,'P','#52d9e9'),(12,3,'N','#f27786'),(4,13,'N','#f27786'),(21,13,'N','#f27786')]:
        cx=bx+(x+.5)*cw;cy=by+(h-y-.5)*cw;d.add(Circle(cx,cy,5,fillColor=colors.HexColor(color),strokeColor=None));label(d,cx,cy-2.5,char,7,bg,True,'middle')
    for x,y in[(20,3),(11,9),(3,14)]:
        cx=bx+(x+.5)*cw;cy=by+(h-y-.5)*cw;d.add(Polygon([cx,cy+5,cx+5,cy,cx,cy-5,cx-5,cy],fillColor=colors.HexColor('#f3ca68'),strokeColor=None))
    d.add(Rect(bx+22*cw,by+cw,2*cw-1,cw-1,fillColor=colors.HexColor('#28634f'),strokeColor=None));label(d,bx+22*cw+2,by+cw+3,'EXIT',6.5,fg,True)
    for x,y in[(7,8),(15,13)]:d.add(Rect(bx+x*cw,by+(h-1-y)*cw,cw-1,cw-1,fillColor=colors.HexColor('#a5b1c6'),strokeColor=None))
    d.add(Rect(344,77,141,239,rx=6,fillColor=colors.HexColor('#172538'),strokeColor=None))
    for i,(s,bold)in enumerate([('INSPECTOR DSA',True),('Thuật toán: A*',False),('NPC đang chọn: N1',False),('Goal snapshot: (3,3)',False),('Chi phí: chưa đo',False),('Expanded: chưa đo',False),('Budget: mục tiêu 4 ms',False),('Pending: chưa đo',False),('Trace: bật / tắt',False)]):label(d,355,297-i*20,s,8.2,fg,bold)
    label(d,18,53,'WASD / mũi tên: di chuyển     P: pause     Tab: inspector',9,sub)
    label(d,18,29,'Mục tiêu: lấy đủ 3 lõi và tới cửa thoát. Tránh NPC tuần tra.',9,fg)
    return d

def architecture():
    d=Drawing(503,440)
    block(d,158,356,188,66,'GameController',['Input, clock, screens, commands'])
    block(d,15,238,210,78,'GameModel',['Luật chơi, entities, phase','Không phụ thuộc Swing'])
    block(d,278,238,210,78,'PathPlanningService',['Goal snapshot, revision, budget','Kết quả phải được kiểm chứng'])
    block(d,15,124,210,65,'RenderSnapshot / GamePanel',['Chỉ đọc để vẽ, HUD, overlay'])
    block(d,278,124,210,65,'Pathfinder.Search + Grid',['A* / Dijkstra dùng cùng core'])
    block(d,15,16,210,64,'LevelLoader / Validator',['Resource ASCII + Properties'])
    block(d,278,16,210,64,'Lab + Metrics / CSV',['20-100 agents, benchmark'])
    arrow(d,205,356,120,316);arrow(d,300,356,383,316)
    arrow(d,225,280,278,280);label(d,251,294,'query',8,anchor='middle')
    arrow(d,278,251,225,251);label(d,252,238,'path',8,anchor='middle')
    arrow(d,120,238,120,189,'snapshot')
    arrow(d,383,238,383,189,'search')
    arrow(d,383,124,383,80,'metrics')
    arrow(d,15,80,15,215);arrow(d,15,215,75,238)
    label(d,251,427,'RANH GIỚI LOGIC - MỘT ỨNG DỤNG JAVA OFFLINE',10,TEAL,True,'middle')
    return d

wire=wireframe();arch=architecture()
renderSVG.drawToFile(wire,str(FIG/'gameplay-wireframe.svg'))
renderSVG.drawToFile(arch,str(FIG/'architecture.svg'))
raw=SRC.read_text(encoding='utf-8')
sections=re.findall(r'^## (.+)$',raw,re.M)

class DesignDoc(SimpleDocTemplate):
    def __init__(self,*a,**kw):super().__init__(*a,**kw);self.toc={}
    def afterFlowable(self,flow):
        if hasattr(flow,'section_key'):
            self.toc[flow.section_key]=self.page
            self.canv.bookmarkPage(flow.section_key)
            self.canv.addOutlineEntry(flow.getPlainText(),flow.section_key,level=0)
def heading(text,key):
    h=p(text,'PlanH1');h.section_key=key;return h
def page_footer(c,doc):
    c.saveState();c.setFont('Plan',8);c.setFillColor(MUTED)
    c.drawString(46,26,'GRID ESCAPE - Thiết kế v0.1, chưa phải báo cáo hoàn thành game')
    c.drawRightString(A4[0]-46,26,str(doc.page));c.restoreState()
def build(toc):
    story=[Spacer(1,75),p('GRID ESCAPE','PlanTitle'),p('Thiết kế sản phẩm và kiến trúc','PlanH1'),p('Game Java 2D cho đồ án DSA A09','PlanH2'),Spacer(1,22),p('Đồ án cá nhân - phạm vi một tuần'),p('Phiên bản thiết kế 0.1 - 09/12/2026'),Spacer(1,24),p('Vòng chơi rõ ràng. Lõi thuật toán dùng chung. Kiểm chứng trước khi nộp.','PlanH2'),p('Bộ thiết kế gồm mục tiêu, gameplay, luồng màn hình, wireframe, kiến trúc, quản lý NPC, dữ liệu, kiểm thử, lịch triển khai và tiêu chí phát hành.'),Spacer(1,18),p('Trạng thái: thiết kế đề xuất. Chương trình đã có là sandbox tìm đường; bản game chưa được triển khai. Hướng mặc định: mê cung trốn thoát.','PlanSmall'),PageBreak(),p('Mục lục','PlanH1')]
    for i,title in enumerate(sections,1):
        story.append(Paragraph(f'<a href="#section-{i}">{html.escape(title)}</a> <font color="#596b7d">... {toc.get("section-"+str(i),"")}</font>',styles['PlanBody']))
    story.extend([p('Phụ lục A. Wireframe gameplay','PlanSmall'),p('Phụ lục B. Sơ đồ kiến trúc','PlanSmall'),p('Backlog chi tiết: docs/game-design/BACKLOG.csv. Sơ đồ có bản Mermaid để sửa cùng thiết kế.','PlanSmall')])
    lines=raw.splitlines();i=0;section_id=0
    while i<len(lines):
        line=lines[i].strip()
        if not line:i+=1;continue
        if line.startswith('# '):i+=1;continue
        if line.startswith('## '):
            section_id+=1;story.append(PageBreak());story.append(heading(line[3:],f'section-{section_id}'));i+=1;continue
        if section_id==0:i+=1;continue
        if line.startswith('### '):story.append(p(line[4:],'PlanH2'));i+=1;continue
        if line.startswith('|'):
            rows=[]
            while i<len(lines)and lines[i].strip().startswith('|'):
                cells=[c.strip()for c in lines[i].strip().strip('|').split('|')]
                if not all(re.fullmatch(r':?-{2,}:?',c.replace(' ',''))for c in cells):rows.append(cells)
                i+=1
            story.extend([tab(rows),Spacer(1,11)]);continue
        paragraph=[line];i+=1
        while i<len(lines)and lines[i].strip()and not lines[i].lstrip().startswith(('#','|')):
            paragraph.append(lines[i].strip());i+=1
        story.append(p(' '.join(paragraph)))
    story.extend([PageBreak(),heading('Phụ lục A. Wireframe gameplay','appendix-a'),p('Minh họa thiết kế giao diện; không phải ảnh game đang chạy. Thông tin inspector dùng nhãn chưa đo, tránh nhầm với bằng chứng hiệu năng.'),Spacer(1,12),wire,p('Panel inspector có thể ẩn khi chơi. Trong bản chính thức, số liệu phải lấy từ đúng NPC và query được chọn.','PlanSmall'),PageBreak(),heading('Phụ lục B. Sơ đồ kiến trúc','appendix-b'),p('Sơ đồ thể hiện ownership và luồng chính. Domain không gọi giao diện; presentation không tự triển khai thuật toán. Chi tiết sự kiện và dữ liệu nằm ở mục 6-9.'),arch,p('Nguồn sửa sơ đồ: docs/game-design/architecture.mmd. Lõi hiện tại được tái sử dụng; các lớp game/controller/planning service là phần cần triển khai.','PlanSmall')])
    doc=DesignDoc(str(PDF),pagesize=A4,leftMargin=46,rightMargin=46,topMargin=43,bottomMargin=43,title='GRID ESCAPE - Thiết kế sản phẩm và kiến trúc',author='DSA individual project')
    doc.build(story,onFirstPage=page_footer,onLaterPages=page_footer)
    return doc.toc
toc=build({});toc=build(toc)
reader=PdfReader(PDF)
text='\n'.join(page.extract_text()for page in reader.pages)
for section in sections:
    if section not in text:raise RuntimeError('Missing section '+section)
if '\ufffd'in text:raise RuntimeError('Replacement glyph in output')
print('PDF:',PDF)
print('Pages:',len(reader.pages));print('Sections:',len(sections));print('Section pages:',json.dumps(toc,ensure_ascii=False))
(DESIGN/'layout-check.json').write_text(json.dumps({'pages':len(reader.pages),'sectionPages':toc,'status':'structural checks passed; inspect rendered PNGs'},indent=2,ensure_ascii=False),encoding='utf-8')
