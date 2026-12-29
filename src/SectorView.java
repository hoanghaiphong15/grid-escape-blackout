import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.BitSet;

/** One view of the current mission. All visibility comes from the simulation's LOS predicate. */
final class SectorView {
    private static final Color WAVES=GamePanel.CYAN,AMBER=GamePanel.GOLD,RED=GamePanel.RED,INK=GamePanel.BG,
        GREEN=GamePanel.GREEN,WHITE=GamePanel.TEXT;
    private final BufferedImage room,blackout;
    private final GameController controller;
    private final BitSet[] visible;
    private final long[] keys;
    private GameModel m;
    private int left,top;
    private double s;
    private int t;
    SectorView(GameController c){
        controller=c;m=c.model;
        room=SectorArt.room(m.level,false);blackout=SectorArt.room(m.level,true);
        keys=new long[m.enemies.size()];visible=new BitSet[keys.length];
    }
    private int x(int cell){return left+(int)((m.grid.x(cell)+.5)*s);}
    private int y(int cell){return top+(int)((m.grid.y(cell)+.5)*s);}
    private int p(double units){return (int)Math.round(s*units);}
    private static Color alpha(Color c,int a){return new Color(c.getRed(),c.getGreen(),c.getBlue(),a);}
    private boolean motion(){return !controller.reducedMotion;}
    private void line(Graphics2D g,int x,int y,int u,int v,Color color,float stroke){
        g.setStroke(new BasicStroke(stroke));g.setColor(color);g.drawLine(x,y,u,v);g.setStroke(new BasicStroke(1));
    }
    void paint(Graphics2D g,int bx,int by,double tile){
        left=bx;top=by;s=tile;t=(int)Math.ceil(tile);
        if(m!=controller.model){m=controller.model;java.util.Arrays.fill(visible,null);}
        g.drawImage(m.exitOpen()?blackout:room,left,top,p(m.grid.width),p(m.grid.height),null);
        if(m.grid.width>11&&m.grid.height>7&&m.grid.weight(m.grid.id(11,7))==4){
            int v=m.grid.id(11,7);
            GamePanel.box(g,x(v)-12,y(v)-9,24,18,INK);
            GamePanel.center(g,"×4",x(v),y(v)+5,13,GamePanel.VIOLET);
        }
        atmosphere(g);
        for(var e:m.enemies)vision(g,e);
        hazards(g);
        for(int i=0;i<m.level.terminals.length;i++)circuit(g,i);
        for(int i=0;i<m.level.cores.length;i++)if(!m.collected.get(i))core(g,m.level.cores[i],i);
        exit(g);
        if(controller.inspector)trace(g);
        for(var e:m.enemies)actor(g,e,false);
        actor(g,m.player,true);
        if(motion()&&m.eventSequence>0&&m.simulationMs-m.eventAt<480&&m.event!=GameModel.Event.WARNING){
            double k=(m.simulationMs-m.eventAt)/480.;
            int cx=x(m.eventCell),cy=y(m.eventCell);
            Color c=switch(m.event){
                case DETECTED,HIT,LOSE,BLOCKED->RED;
                case CORE->AMBER;
                default->WAVES;
            };
            int radius=p(.45+1.12*k);g.setColor(alpha(c,(int)(207*(1-k))));
            g.setStroke(new BasicStroke(2));g.drawOval(cx-radius,cy-radius,2*radius,2*radius);g.setStroke(new BasicStroke(1));
            for(int j=0;j<10;j++){
                double angle=j*Math.PI/5;
                g.fillRect(cx+(int)(Math.cos(angle)*radius*1.17),cy+(int)(Math.sin(angle)*radius*1.17),3,3);
            }
        }
    }
    private void atmosphere(Graphics2D g){
        Color tint=new Color(m.level.stage.tint);
        int w=p(m.grid.width),h=p(m.grid.height);
        Graphics2D fx=(Graphics2D)g.create();
        fx.clipRect(left,top,w,h);
        fx.setPaint(new RadialGradientPaint(left+w/2f,top+h/2f,(float)Math.hypot(w,h)*.51f,
             new float[]{0,.58f,1},new Color[]{alpha(INK,0),alpha(INK,8),alpha(INK,155)}));
        fx.fillRect(left,top,w,h);
        for(int i=0;i<4;i++){
            int dx=left+w*(1+2*i)/8;
            int dy=i%2==0?top:top+h;
            SectorArt.light(fx,dx,dy,s*4,tint,48);
            fx.setColor(alpha(tint,210));fx.fillRect(dx-t/2,dy==top?dy:dy-3,t,3);
        }
        long time=motion()?m.simulationMs:0;
        for(int j=0;j<54;j++){
            int px=left+(int)((j*157L+time/90)%w);
            int py=top+h-1-(int)((j*79L+time/(28+j%35))%h);
            fx.setColor(alpha(tint,45+j%5*16));fx.fillRect(px,py,2,2);
        }
        fx.dispose();
    }
    private void vision(Graphics2D g,GameModel.Actor e){
        Grid grid=m.grid;
        long key=(grid.version()*grid.size()+e.cell)*4+e.facing;
        int ex=grid.x(e.cell),ey=grid.y(e.cell);
        if(visible[e.id]==null||keys[e.id]!=key){
            keys[e.id]=key;
            var area=visible[e.id]=new BitSet(grid.size());
            for(int a=Math.max(0,ex-6);a<=Math.min(ex+6,grid.width-1);a++){
                for(int b=Math.max(0,ey-6);b<=Math.min(ey+6,grid.height-1);b++){
                    int v=grid.id(a,b);
                    if(m.systems.sees(e.cell,e.facing,v))area.set(v);
                }
            }
        }
        BitSet area=visible[e.id];
        var color=e.brain==GameModel.Brain.CHASE?RED:AMBER;
        for(int v=area.nextSetBit(0);v>=0;v=area.nextSetBit(v+1)){
            int lx=left+p(grid.x(v)),ty=top+p(grid.y(v)),rx=left+p(grid.x(v)+1),by=top+p(grid.y(v)+1);
            double dist=Math.hypot(grid.x(v)-ex,grid.y(v)-ey);
            g.setColor(alpha(color,(int)(95-10*dist)));g.fillRect(lx,ty,rx-lx,by-ty);
            g.setColor(alpha(color,152));
            for(int d=0;d<4;d++){
                int next=grid.neighbor(v,d);
                if(next>=0&&area.get(next))continue;
                switch(d){
                    case 0->g.drawLine(rx,ty,rx,by);
                    case 1->g.drawLine(lx,by,rx,by);
                    case 2->g.drawLine(lx,ty,lx,by);
                    case 3->g.drawLine(lx,ty,rx,ty);
                }
            }
        }
    }
    private void hazards(Graphics2D g){
        var sys=m.systems;
        if(sys.lure>=0&&sys.lureReady-m.simulationMs>1400){
            int lx=x(sys.lure),ly=y(sys.lure);
            g.setColor(WAVES);g.fillOval(lx-4,ly-4,8,8);
            for(int i=0;i<2;i++){
                int r=p(.35+i*.4+(motion()?m.simulationMs%750/1200.:0));
                g.drawOval(lx-r,ly-r,2*r,2*r);
            }
        }
        if(!m.level.stage.security())return;
        for(int i=0;i<m.level.cameras.length;i++){
            int at=m.level.cameras[i],face=sys.facing(i);
            int cx=x(at),cy=y(at);
            boolean off=sys.offline()||m.simulationMs<sys.cameraReady;
            Color tint=off?GamePanel.MUTED:new Color(0x76cbff);
            boolean lock=sys.exposure>0&&sys.sees(at,face,m.player.cell);
            for(int v=0;!off&&v<m.grid.size();v++)if(sys.sees(at,face,v)){
                int px=x(v)-t/2,py=y(v)-t/2;
                g.setColor(alpha(lock?RED:tint,lock?81:48));g.fillRect(px,py,t,t);
                g.setColor(alpha(lock?RED:tint,135));g.drawLine(px+3,py+3,px+t-3,py+3);
            }
            Graphics2D camera=(Graphics2D)g.create();
            camera.translate(cx,cy);camera.rotate(face*Math.PI/2);
            camera.setColor(INK);camera.fillOval(-p(.36),-p(.36),p(.72),p(.72));
            camera.setColor(lock?RED:tint);camera.drawOval(-p(.36),-p(.36),p(.72),p(.72));
            camera.fillRect(-p(.18),-p(.12),p(.3),p(.24));
            camera.fillPolygon(new int[]{p(.10),p(.28),p(.28)},new int[]{0,p(-.16),p(.16)},3);
            camera.dispose();
        }
        for(int i=0;i<m.level.beams.length;i++){
            int[] cells=m.level.beams[i];int a=cells[0],b=cells[cells.length-1];
            int state=sys.beam(i);Color color=state==2?RED:state==1?AMBER:GREEN;
            int dx=Integer.signum(x(b)-x(a))*p(.42),dy=Integer.signum(y(b)-y(a))*p(.42);
            int ax=x(a)-dx,ay=y(a)-dy,bx=x(b)+dx,by=y(b)+dy;
            line(g,ax,ay,bx,by,alpha(color,state==2?100:32),10);
            g.setColor(color);
            if(state==2)g.setStroke(new BasicStroke(3));
            else g.setStroke(new BasicStroke(2,0,0,10,new float[]{state==1?7:2,5},0));
            g.drawLine(ax,ay,bx,by);g.setStroke(new BasicStroke(1));
            g.fillRect(ax-4,ay-4,8,8);g.fillRect(bx-4,by-4,8,8);
        }
        if(sys.radioUntil>m.simulationMs&&sys.radioCell!=m.level.exit){
            int px=x(sys.radioCell),py=y(sys.radioCell);
            g.setColor(RED);g.drawOval(px-t/2,py-t/2,t,t);
            tag(g,"PING",px,py,RED);
        }
        if(sys.stage==Mission.FINAL&&m.exitOpen()){
            g.setColor(alpha(RED,motion()?135+(int)(90*Math.sin(m.simulationMs/150.)):180));
            g.setStroke(new BasicStroke(5));g.drawRect(left,top,p(m.grid.width),p(m.grid.height));g.setStroke(new BasicStroke(1));
        }
    }
    private void circuit(Graphics2D g,int i){
        var relay=m.level.terminals[i];
        int tx=x(relay.cell()),ty=y(relay.cell());
        boolean near=m.nearbyTerminal()==i,used=m.terminalsUsed.get(i);
        long since=m.simulationMs-m.hackReadyAt+GameModel.HACK_COOLDOWN_MS;
        if(controller.demo==GameController.Demo.SWITCHING||controller.demo==GameController.Demo.REVIEW)
            since=controller.effectMs;
        boolean pulse=m.lastRelay==i&&since<1100;
        for(int cell:relay.gates()){
            boolean open=m.grid.walkable(cell),busy=cell==m.blockedGate&&m.simulationMs-m.hackAttemptAt<1500;
            int gx=x(cell),gy=y(cell);
            Color c=busy?RED:open?WAVES:new Color(0xff815d);
            if(near||pulse){
                g.setColor(alpha(WAVES,pulse?230:170));
                g.setStroke(new BasicStroke(2,BasicStroke.CAP_SQUARE,BasicStroke.JOIN_MITER,10,
                    new float[]{5,5},motion()?(m.simulationMs/38)%10:0));
                g.drawPolyline(new int[]{tx,gx,gx},new int[]{ty,ty,gy},3);g.setStroke(new BasicStroke(1));
                if(pulse&&motion()){
                    SectorArt.light(g,gx,gy,s*1.85,c,(int)(125*(1-since/1100.)));
                    if(since<240){
                        double travel=(Math.abs(gx-tx)+Math.abs(gy-ty))*since/240.;
                        int px=tx+(int)Math.copySign(Math.min(Math.abs(gx-tx),travel),gx-tx);
                        int py=ty+(int)Math.copySign(Math.max(0,travel-Math.abs(gx-tx)),gy-ty);
                        SectorArt.light(g,px,py,s*.58,WAVES,186);g.setColor(WHITE);g.fillRect(px-3,py-3,6,6);
                    }
                }
            }
            if(pulse&&motion()){
                double phase=since/1100.;
                int r=p(.54+1.35*phase);
                g.setColor(alpha(c,(int)(220*(1-phase))));
                g.setStroke(new BasicStroke(2));
                for(int j=0;j<4;j++)g.drawArc(gx-r,gy-r,r*2,r*2,(int)(phase*120)+90*j,58);
                g.setStroke(new BasicStroke(1));
                for(int j=0;j<12;j++){
                    double angle=j*Math.PI/6;
                    int radius=p(.5+phase*(1+j%4*.4));
                    g.fillRect(gx+(int)(Math.cos(angle)*radius),gy+(int)(Math.sin(angle)*radius),3,3);
                }
            }
            SectorArt.light(g,gx,gy,s*.95,c,60);
            if(!open){
                g.setColor(new Color(0x141826));g.fillRect(gx-t/2,gy-t/2,t,t);
                for(int j=-1;j<=1;j++)line(g,gx-p(.28),gy+p(j*.23+.10),gx+p(.28),gy+p(j*.23-.10),c,3);
            }else{
                g.setColor(alpha(c,27));g.fillRect(gx-t/2,gy-t/2,t,t);
            }
            for(int k:new int[]{-1,1}){
                int yy=gy+k*p(.41);
                if(m.level.stage==Mission.SECURITY){
                    int xx=gx+k*p(.41);
                    line(g,xx,gy-p(.42),xx,gy+p(.42),INK,7);
                    line(g,xx,gy-p(.38),xx,gy+p(.38),c,3);
                }else{
                    line(g,gx-p(.42),yy,gx+p(.42),yy,INK,7);
                    line(g,gx-p(.38),yy,gx+p(.38),yy,c,3);
                }
            }
            if(busy||near||pulse){
                boolean current=pulse||controller.demo==GameController.Demo.REVIEW;
                String state=busy?"BUSY":current?(open?"OPEN":"SHUT"):(open?"WILL SHUT":"WILL OPEN");
                int width=state.length()*7+10;
                GamePanel.box(g,gx-width/2,gy-p(.95),width,16,INK);
                GamePanel.center(g,state,gx,gy-p(.95)+12,10,busy?RED:current?c:open?RED:WAVES);
            }
        }
        Color c=used?GREEN:WAVES;
        SectorArt.light(g,tx,ty,s*1.4,c,near?120:67);
        int d=p(.4);
        GamePanel.box(g,tx-d-1,ty-d-1,2*d+2,2*d+2,INK);
        g.setColor(c);g.setStroke(new BasicStroke(near?3:1.5f));g.drawRoundRect(tx-d,ty-d,2*d,2*d,5,5);g.setStroke(new BasicStroke(1));
        GamePanel.center(g,""+(char)('A'+i),tx,ty+p(.13),Math.max(13,p(.49)),c);
        line(g,tx-p(.23),ty+p(.29),tx+p(.23),ty+p(.29),c,2);
        if(!used&&!near&&i==m.terminalsUsed.nextClearBit(0)&&!controller.inspector){
            int bob=motion()?(int)(Math.sin(m.simulationMs*.006)*2):0;
            GamePanel.center(g,"▼",tx,ty-d-5+bob,14,c);
        }
    }
    private void exit(Graphics2D g){
        int x=x(m.level.exit),y=y(m.level.exit);
        boolean open=m.exitOpen();
        Color c=open?GREEN:new Color(0xa0b4bd);
        if(open)SectorArt.light(g,x,y,s*2.5,GREEN,motion()?100+(int)(35*Math.cos(m.simulationMs/160.)):100);
        int size=p(.45);
        GamePanel.box(g,x-size,y-size,size*2,size*2,INK);
        g.setColor(c);g.setStroke(new BasicStroke(2));g.drawRect(x-size,y-size,size*2,size*2);g.setStroke(new BasicStroke(1));
        GamePanel.center(g,open?"GO":"EXIT",x,y+4,Math.max(9,p(.30)),c);
        if(open)GamePanel.center(g,"▼",x,y-size-4,13,c);
    }
    private void core(Graphics2D g,int cell,int index){
        int cx=x(cell),cy=y(cell)+(motion()?(int)(Math.sin(m.simulationMs*.006+index)*2):0);
        int a=p(.25),b=p(.32);
        SectorArt.light(g,cx,cy,s*1.24,AMBER,118);
        g.setColor(INK);g.fillOval(cx-b,cy-b,b*2,b*2);
        SectorArt.poly(g,0xffbc48,cx,cy-b,cx+a,cy,cx,cy+b,cx-a,cy);
        SectorArt.poly(g,0xfff6be,cx,cy-b,cx+a,cy,cx,cy,cx-a,cy);
        SectorArt.poly(g,0xff8231,cx+a,cy,cx,cy+b,cx,cy);
        g.setColor(WHITE);g.fillRect(cx-1,cy-b+3,3,3);
    }
    private void trace(Graphics2D g){
        int id=controller.selected();if(id<0)return;
        var p=controller.lastSwitch();
        if(p!=null&&controller.pinned<0){
            route(g,p.before().path(),0,AMBER,true);
            route(g,p.after().path(),0,WAVES,false);
            if(controller.demo==GameController.Demo.SWITCHING&&motion()){
                int[] path=p.after().path();
                double d=Math.min(1,controller.effectMs/950.)*(path.length-1);
                int a=path[(int)d],b=path[(int)Math.ceil(d)];
                double f=d-(int)d;
                int u=(int)(x(a)*(1-f)+x(b)*f),v=(int)(y(a)*(1-f)+y(b)*f);
                SectorArt.light(g,u,v,s*.85,WAVES,215);
                g.setColor(WHITE);g.fillOval(u-4,v-4,8,8);
            }
        }else{
            var guard=m.enemies.get(id);
            if(guard.plannedRevision==m.grid.version()){
                if(guard.trace!=null){
                    g.setColor(alpha(GamePanel.VIOLET,49));
                    for(int v:guard.trace.expansionOrder())g.fillRect(x(v)-t/2,y(v)-t/2,t,t);
                }
                route(g,guard.path,guard.pathIndex,WAVES,false);
            }
        }
    }
    private void route(Graphics2D g,int[] path,int start,Color c,boolean dash){
        if(path.length<=start)return;
        Path2D.Double line=new Path2D.Double();
        line.moveTo(x(path[start]),y(path[start]));
        for(int i=start+1;i<path.length;i++)line.lineTo(x(path[i]),y(path[i]));
        g.setColor(alpha(INK,196));g.setStroke(new BasicStroke(5));g.draw(line);
        g.setColor(c);g.setStroke(dash?new BasicStroke(3,0,0,10,new float[]{7,5},0):new BasicStroke(3));g.draw(line);
        int v=path[path.length-1];g.drawOval(x(v)-6,y(v)-6,12,12);g.setStroke(new BasicStroke(1));
    }
    private void actor(Graphics2D g,GameModel.Actor a,boolean player){
        double k=a.moving()?Math.min(1,(a.moveElapsed+controller.renderAdvanceMs())/a.moveDuration):1;
        int cx=(int)Math.round(x(a.from)+(x(a.to)-x(a.from))*k),cy=(int)Math.round(y(a.from)+(y(a.to)-y(a.from))*k);
        boolean pursuit=a.brain==GameModel.Brain.CHASE;
        if(player){
            SectorArt.light(g,cx,cy,s*2.15,WAVES,42);
            if(motion()&&a.moving()){
                int dx=x(a.from)-x(a.to),dy=y(a.from)-y(a.to);
                for(int i=1;i<=5;i++){
                    g.setColor(alpha(WAVES,138-24*i));
                    g.fillOval(cx+dx*i/8-3,cy+dy*i/8-3,6,6);
                }
            }
        }
        Color color=player?WAVES:pursuit?RED:a.brain==GameModel.Brain.INVESTIGATE?GamePanel.VIOLET:AMBER;
        SectorArt.light(g,cx,cy,s*.94,player?WAVES:RED,player?100:70);
        g.setColor(alpha(INK,182));g.fillOval(cx-p(.38),cy+p(.23),p(.76),p(.25));
        if(player&&m.protectedNow()||!player&&controller.inspector&&controller.selected()==a.id){
            g.setColor(alpha(color,205));g.setStroke(new BasicStroke(2));g.drawOval(cx-t/2,cy-t/2,t,t);g.setStroke(new BasicStroke(1));
        }
        int frame=a.moving()&&motion()?(int)(m.simulationMs/90)%2:0;
        g.drawImage(SpriteAtlas.actor(player,a.facing,frame),cx-p(.46),cy-p(.61),p(.92),p(1.10),null);
        if(player){
            if(m.systems.exposure>0){
                GamePanel.box(g,cx-t/2,cy-p(.75),t,7,INK);
                GamePanel.box(g,cx-t/2,cy-p(.75),(int)(t*m.systems.exposure/400),6,RED);
            }
            if(m.simulationMs<3400&&m.hacks==0)tag(g,"YOU",cx,cy,WAVES);
            return;
        }
        Graphics2D arrow=(Graphics2D)g.create();
        arrow.translate(cx,cy);arrow.rotate(a.facing*Math.PI/2);
        arrow.setColor(color);arrow.fillPolygon(new int[]{p(.45),p(.63),p(.45)},new int[]{-4,0,4},3);arrow.dispose();
        String status=switch(a.brain){
            case SUSPICIOUS->"?";
            case CHASE->"CHASE";
            case INVESTIGATE->a.radio?"RADIO":a.heardDoor?"SOUND":"CHECK";
            case SEARCH->"SEARCH";
            case RETURN->"BACK";
            default->controller.inspector?"G"+GamePanel.id(a.id):"";
        };
        if(!status.isEmpty())tag(g,status,cx,cy,color);
        if(a.brain==GameModel.Brain.SUSPICIOUS){
            GamePanel.box(g,cx-t/2,cy-p(.58),t,6,INK);
            GamePanel.box(g,cx-t/2,cy-p(.58),(int)(t*a.suspicion/m.level.stage.warning),5,AMBER);
        }
    }
    private void tag(Graphics2D g,String label,int cx,int cy,Color c){
        int w=12+7*label.length(),ty=cy-p(.56)-16;
        GamePanel.box(g,cx-w/2,ty,w,16,INK);GamePanel.center(g,label,cx,ty+12,10,c);
    }
}
