import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;

/** BLACKOUT's Java2D view. All artwork is original; rendering never changes simulation. */
public final class GamePanel extends JPanel {
    static final Color BG=new Color(9,16,25),PANEL=new Color(19,33,45),TEXT=new Color(226,240,239),
        MUTED=new Color(134,158,167),CYAN=new Color(98,234,216),RED=new Color(255,115,128),
        GOLD=new Color(251,196,104),GREEN=new Color(143,236,173);
    final GameController controller;
    Rectangle primary=new Rectangle();
    private boolean hovering;
    private GameModel lastModel;
    private final long[] visionKeys={-1,-1,-1};
    private final BitSet[] visionCache={new BitSet(),new BitSet(),new BitSet()};
    public GamePanel(GameController controller){
        this.controller=controller;setBackground(BG);setPreferredSize(new Dimension(1280,800));setFocusable(false);
        addMouseListener(new MouseAdapter(){public void mousePressed(MouseEvent e){if(primary.contains(e.getPoint()))activatePrimary();}});
        addMouseMotionListener(new MouseMotionAdapter(){public void mouseMoved(MouseEvent e){
            boolean h=primary.contains(e.getPoint());if(h!=hovering){hovering=h;setCursor(Cursor.getPredefinedCursor(h?Cursor.HAND_CURSOR:Cursor.DEFAULT_CURSOR));repaint();}
        }});
        getAccessibleContext().setAccessibleName("Blackout tactical infiltration. WASD move, E hack a nearby relay, P pause, R retry, Tab inspect AI.");
    }
    void activatePrimary(){
        if(controller.model.phase==GameModel.Phase.PAUSED)controller.togglePause();
        else if(controller.model.phase!=GameModel.Phase.RUNNING)controller.startOrRestart();repaint();
    }
    private void text(Graphics2D g,String s,int x,int y,int size,Color color,boolean bold){
        g.setFont(new Font("SansSerif",bold?Font.BOLD:Font.PLAIN,size));g.setColor(color);g.drawString(s,x,y);
    }
    private void mono(Graphics2D g,String s,int x,int y,int size,Color color){
        g.setFont(new Font("Monospaced",Font.BOLD,size));g.setColor(color);g.drawString(s,x,y);
    }
    private void centered(Graphics2D g,String s,int x,int y,int size,Color color,boolean bold){
        g.setFont(new Font("SansSerif",bold?Font.BOLD:Font.PLAIN,size));g.setColor(color);g.drawString(s,x-g.getFontMetrics().stringWidth(s)/2,y);
    }
    private void panel(Graphics2D g,int x,int y,int w,int h,Color c){g.setColor(c);g.fillRoundRect(x,y,w,h,12,12);}
    @Override protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        GameModel m=controller.model;int w=getWidth(),h=getHeight();
        if(lastModel!=m){Arrays.fill(visionKeys,-1);lastModel=m;}
        g.setPaint(new GradientPaint(0,0,new Color(18,33,43),w,h,BG));g.fillRect(0,0,w,h);
        text(g,"BLACKOUT",25,35,27,TEXT,true);mono(g,"GRID ESCAPE / SECTOR 07",27,54,9,CYAN);
        drawHUD(g,m,w);
        int inspector=controller.inspector?238:0,aw=w-44-(inspector>0?inspector+14:0),ah=h-165;
        double s=Math.min(aw/(double)m.grid.width,ah/(double)m.grid.height);
        int bx=22+(int)((aw-m.grid.width*s)/2),by=84+(int)((ah-m.grid.height*s)/2);
        g.setColor(new Color(0,0,0,80));g.fillRoundRect(bx-9,by-5,(int)(m.grid.width*s)+18,(int)(m.grid.height*s)+22,14,14);
        drawMap(g,m,bx,by,s);
        if(inspector>0)drawInspector(g,m,w-260,80,238,h-158);
        drawFooter(g,m,w,h,inspector);
        primary.setBounds(0,0,0,0);
        if(m.phase!=GameModel.Phase.RUNNING)drawOverlay(g,m,w,h);
        g.dispose();
    }
    private void drawHUD(Graphics2D g,GameModel m,int w){
        int x=w-530;
        text(g,"SIGNAL",x,19,9,MUTED,true);
        for(int i=0;i<3;i++){g.setColor(i<m.health?CYAN:new Color(53,69,78));g.fillRoundRect(x+i*21,29,15,17,4,4);}
        mono(g,"DATA "+m.coreCount()+"/"+m.level.cores.length,x+94,39,13,GOLD);
        mono(g,"RELAYS "+m.terminalsUsed.cardinality()+"/"+m.level.terminals.length,x+208,39,13,CYAN);
        long seconds=(m.remainingMs+999)/1000;mono(g,String.format(Locale.ROOT,"%02d:%02d",seconds/60,seconds%60),x+354,39,25,seconds<30?RED:TEXT);
        Color state=CYAN;String alert="UNSEEN";
        for(var e:m.enemies){if(e.brain==GameModel.Brain.CHASE){alert="PURSUIT";state=RED;break;}
            if(e.brain==GameModel.Brain.SUSPICIOUS||e.brain==GameModel.Brain.SEARCH){alert="SEARCHING";state=GOLD;}}
        mono(g,alert,w-127,63,10,state);
        g.setColor(new Color(52,78,88));g.drawLine(24,66,w-25,66);
    }
    private BitSet vision(GameModel m,GameModel.Actor e){
        long key=m.grid.version()*100000L+e.cell*4L+e.facing;
        if(e.id>=3)return calculateVision(m,e);
        if(visionKeys[e.id]!=key){visionKeys[e.id]=key;visionCache[e.id]=calculateVision(m,e);}
        return visionCache[e.id];
    }
    private BitSet calculateVision(GameModel m,GameModel.Actor e){
        BitSet visible=new BitSet();int ex=m.grid.x(e.cell),ey=m.grid.y(e.cell);
        for(int y=Math.max(0,ey-6);y<=Math.min(m.grid.height-1,ey+6);y++)for(int x=Math.max(0,ex-6);x<=Math.min(m.grid.width-1,ex+6);x++){
            int v=m.grid.id(x,y);if(PerceptionSystem.sees(m.grid,e.cell,e.facing,v))visible.set(v);
        }return visible;
    }
    private void drawMap(Graphics2D g,GameModel m,int bx,int by,double s){
        Grid map=m.grid;int t=(int)Math.ceil(s);
        BitSet expanded=new BitSet(),path=new BitSet();
        if(controller.inspector&&!m.enemies.isEmpty()){
            var selected=m.enemies.get(0);
            if(selected.trace!=null&&selected.plannedRevision==map.version()){
                for(int v:selected.trace.expansionOrder())expanded.set(v);for(int v:selected.path)path.set(v);
            }
        }
        for(int v=0;v<map.size();v++){
            int x=bx+(int)(map.x(v)*s),y=by+(int)(map.y(v)*s);
            g.drawImage(map.walkable(v)?SpriteAtlas.floor(v*13+v/map.width):SpriteAtlas.wall(),x,y,t,t,null);
            if(map.walkable(v)&&map.weight(v)>1){
                g.setColor(new Color(127,90,37,150));g.fillRect(x+1,y+1,t-2,t-2);
                g.setColor(new Color(185,140,67,160));for(int i=4;i<t-2;i+=7)g.drawLine(x+4,y+i,x+t-5,y+i);
            }
            if(!map.walkable(v)&&((map.x(v)+3*map.y(v))%9==0)){
                g.setColor(new Color(105,233,216,150));g.fillRect(x+4,y+2,Math.max(3,t-8),2);
            }
            if(expanded.get(v)){g.setColor(new Color(138,131,229,65));g.fillRect(x+1,y+1,t-2,t-2);}
            if(path.get(v)){g.setColor(new Color(104,236,218,90));g.fillRoundRect(x+3,y+3,t-6,t-6,4,4);}
        }
        for(var e:m.enemies){
            BitSet visible=vision(m,e);Color shade=e.brain==GameModel.Brain.CHASE?new Color(255,91,103,37):new Color(255,203,105,31);
            for(int v=visible.nextSetBit(0);v>=0;v=visible.nextSetBit(v+1)){
                int x=bx+(int)(map.x(v)*s),y=by+(int)(map.y(v)*s);g.setColor(shade);g.fillRect(x+1,y+1,t-2,t-2);
            }
        }
        for(int v:m.level.gates){
            int x=bx+(int)(map.x(v)*s),y=by+(int)(map.y(v)*s);boolean open=map.walkable(v);
            Color c=open?CYAN:GOLD;
            g.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),open?25:65));g.fillRect(x,y,t,t);
            g.setColor(c);g.fillRect(x+1,y+2,3,t-4);g.fillRect(x+t-4,y+2,3,t-4);
            if(!open){for(int yy=4;yy<t-2;yy+=6){g.setColor(new Color(255,200,98,160));g.fillRect(x+3,y+yy,t-6,2);}}
            else{g.setColor(new Color(125,240,218,140));g.drawLine(x+5,y+t/2,x+9,y+t/2);g.drawLine(x+t-10,y+t/2,x+t-6,y+t/2);}
        }
        for(int i=0;i<m.level.terminals.length;i++)drawTerminal(g,m,i,bx,by,s);
        int exit=m.level.exit;int ex=bx+(int)(map.x(exit)*s),ey=by+(int)(map.y(exit)*s);
        g.setColor(m.exitOpen()?GREEN:new Color(91,128,119));g.setStroke(new BasicStroke(2));
        g.drawRect(ex+3,ey+2,t-6,t-4);g.drawLine(ex+8,ey+6,ex+t-9,ey+6);g.setStroke(new BasicStroke(1));
        centered(g,m.exitOpen()?"GO":"EXIT",ex+t/2,ey+t/2+4,Math.max(8,t/3),m.exitOpen()?GREEN:MUTED,true);
        for(int i=0;i<m.level.cores.length;i++)if(!m.collected.get(i)){
            int v=m.level.cores[i];double cx=bx+(map.x(v)+.5)*s,cy=by+(map.y(v)+.5)*s;
            double bob=controller.reducedMotion?0:Math.sin(m.simulationMs/250.0+i)*s*.045;cy+=bob;
            glow(g,cx,cy,s*.58,GOLD);double r=s*.22;Path2D gem=new Path2D.Double();
            gem.moveTo(cx,cy-r);gem.lineTo(cx+r,cy);gem.lineTo(cx,cy+r);gem.lineTo(cx-r,cy);gem.closePath();
            g.setColor(GOLD);g.fill(gem);g.setColor(new Color(255,241,198));g.drawLine((int)cx,(int)(cy-r),(int)cx,(int)(cy+r));
            g.setColor(new Color(100,66,24));g.drawLine((int)cx,(int)cy,(int)(cx+r),(int)cy);
        }
        for(var e:m.enemies)drawActor(g,m,e,bx,by,s,false);drawActor(g,m,m.player,bx,by,s,true);
        if(!controller.reducedMotion&&m.eventSequence>0&&m.simulationMs-m.eventAt<650){
            double k=(m.simulationMs-m.eventAt)/650.0,cx=bx+(map.x(m.eventCell)+.5)*s,cy=by+(map.y(m.eventCell)+.5)*s;
            Color c=m.event==GameModel.Event.HIT||m.event==GameModel.Event.DETECTED?RED:m.event==GameModel.Event.CORE?GOLD:CYAN;
            g.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),(int)(160*(1-k))));g.setStroke(new BasicStroke(2));
            double r=s*(.3+k*1.5);g.draw(new Ellipse2D.Double(cx-r,cy-r,2*r,2*r));g.setStroke(new BasicStroke(1));
            for(int i=0;i<8;i++){double angle=i*Math.PI/4,pr=s*(.2+k);g.fillRect((int)(cx+Math.cos(angle)*pr),(int)(cy+Math.sin(angle)*pr),3,3);}
        }
    }
    private void glow(Graphics2D g,double cx,double cy,double r,Color c){
        for(int i=3;i>=1;i--){g.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),8));double q=r*i/3;g.fill(new Ellipse2D.Double(cx-q,cy-q,q*2,q*2));}
    }
    private void drawTerminal(Graphics2D g,GameModel m,int index,int bx,int by,double s){
        var terminal=m.level.terminals[index];int t=(int)s,x=bx+(int)(m.grid.x(terminal.cell())*s),y=by+(int)(m.grid.y(terminal.cell())*s);
        boolean near=m.nearbyTerminal()==index;Color c=m.terminalsUsed.get(index)?GREEN:CYAN;
        glow(g,x+s/2,y+s/2,s*.8,c);
        g.setColor(new Color(9,22,33));g.fillRoundRect(x+3,y+3,t-6,t-5,5,5);g.setColor(new Color(67,104,117));g.fillRect(x+5,y+4,t-10,t/2);
        g.setColor(new Color(14,72,76));g.fillRect(x+7,y+6,t-14,t/2-4);g.setColor(c);
        for(int i=0;i<3;i++)g.fillRect(x+9,y+8+i*4,Math.max(3,t-20-i*3),1);
        g.fillRect(x+8,y+t-10,Math.max(3,t-16),2);centered(g,""+(char)('A'+index),x+t/2,y-4,10,c,true);
        if(near){
            g.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),100));g.drawRoundRect(x-2,y-2,t+4,t+4,7,7);
            Stroke old=g.getStroke();g.setStroke(new BasicStroke(1,0,0,1,new float[]{3,5},0));
            for(int gate:terminal.gates()){
                int gx=bx+(int)((m.grid.x(gate)+.5)*s),gy=by+(int)((m.grid.y(gate)+.5)*s),cx=x+t/2,cy=y+t/2;
                g.drawLine(cx,cy,gx,cy);g.drawLine(gx,cy,gx,gy);
            }g.setStroke(old);
        }
    }
    private void drawActor(Graphics2D g,GameModel m,GameModel.Actor a,int bx,int by,double s,boolean player){
        double p=a.moving()?Math.min(1,(a.moveElapsed+controller.renderAdvanceMs())/a.moveDuration):1;
        double x=a.moving()?m.grid.x(a.from)+(m.grid.x(a.to)-m.grid.x(a.from))*p:m.grid.x(a.cell),
            y=a.moving()?m.grid.y(a.from)+(m.grid.y(a.to)-m.grid.y(a.from))*p:m.grid.y(a.cell),cx=bx+(x+.5)*s,cy=by+(y+.5)*s;
        g.setColor(new Color(0,0,0,100));g.fill(new Ellipse2D.Double(cx-s*.28,cy+s*.27,s*.56,s*.22));
        if(player&&m.protectedNow()){g.setColor(new Color(111,239,225,90));g.setStroke(new BasicStroke(2));g.draw(new Ellipse2D.Double(cx-s*.47,cy-s*.46,s*.94,s*.94));g.setStroke(new BasicStroke(1));}
        int frame=a.moving()&&!controller.reducedMotion?(int)(m.simulationMs/100)%2:0;
        g.drawImage(SpriteAtlas.actor(player,a.facing,frame),(int)(cx-s*.43),(int)(cy-s*.59),(int)(s*.86),(int)(s*1.032),null);
        if(!player){
            Color color=a.brain==GameModel.Brain.CHASE?RED:a.brain==GameModel.Brain.PATROL?MUTED:GOLD;
            String state=switch(a.brain){case PATROL->"PATROL";case SUSPICIOUS->"?";case CHASE->"! CHASE";case SEARCH->"SEARCH";case RETURN->"RETURN";};
            centered(g,state,(int)cx,(int)(cy-s*.65),Math.max(8,(int)(s*.22)),color,true);
            if(a.brain==GameModel.Brain.SUSPICIOUS){g.setColor(new Color(8,18,27));g.fillRect((int)(cx-s*.35),(int)(cy-s*.56),(int)(s*.7),3);g.setColor(GOLD);g.fillRect((int)(cx-s*.35),(int)(cy-s*.56),(int)(s*.7*a.suspicion/600),3);}
        }
    }
    private void drawFooter(Graphics2D g,GameModel m,int w,int h,int inspector){
        int near=m.nearbyTerminal();
        if(near>=0&&m.phase==GameModel.Phase.RUNNING){
            String hint=m.simulationMs<m.hackReadyAt?"RELAY RECHARGING":"E   HACK "+m.level.terminals[near].name()+" / SWAP LINKED GATES";
            panel(g,24,h-71,w-48-inspector-(inspector>0?14:0),34,new Color(25,65,67));
            centered(g,hint,(w-inspector)/2,h-49,12,CYAN,true);
        }else if(m.simulationMs<m.messageUntil){
            centered(g,m.message,(w-inspector)/2,h-49,Math.max(10,w<1100?10:12),TEXT,false);
        }else centered(g,"E  hack relay     WASD  move     Amber zones: guard vision     P  pause",(w-inspector)/2,h-49,11,MUTED,false);
        text(g,"COLLECT 3 CORES + ACTIVATE BOTH RELAYS / REACH THE EXIT",25,h-20,9,MUTED,true);
        mono(g,"A09  /  v0.2",w-118,h-20,9,MUTED);
    }
    private void drawInspector(Graphics2D g,GameModel m,int x,int y,int w,int h){
        panel(g,x,y,w,h,PANEL);mono(g,"GUARD 01 / LIVE",x+16,y+26,12,CYAN);
        GameModel.Actor e=m.enemies.isEmpty()?null:m.enemies.get(0);
        String[] lines={"Algorithm: "+m.algorithm,"Map revision: "+m.grid.version(),"Queries: "+controller.scheduler.completed,
            "Pending: "+controller.scheduler.pending(),"Overruns: "+controller.scheduler.overruns,
            String.format(Locale.ROOT,"Planning: %.3f ms",controller.scheduler.lastFrameMs),String.format(Locale.ROOT,"Update p95: %.3f ms",controller.frameP95Ms)};
        for(int i=0;i<lines.length;i++)text(g,lines[i],x+16,y+56+i*23,11,TEXT,false);
        int yy=y+238;
        if(e!=null){
            text(g,e.brain.toString(),x+16,yy,17,e.brain==GameModel.Brain.CHASE?RED:GOLD,true);
            text(g,"Player visible: "+e.visiblePlayer,x+16,yy+25,11,TEXT,false);
            text(g,"Last seen: "+(e.lastSeen<0?"unknown":m.grid.x(e.lastSeen)+","+m.grid.y(e.lastSeen)),x+16,yy+47,11,TEXT,false);
            text(g,"Goal: "+(e.desiredGoal<0?"none":m.grid.x(e.desiredGoal)+","+m.grid.y(e.desiredGoal)),x+16,yy+69,11,TEXT,false);
            if(e.trace!=null){
                text(g,(e.trace.found()?"COST "+e.trace.cost():"NO PATH"),x+16,yy+108,16,CYAN,true);
                text(g,"Expanded: "+e.trace.expanded(),x+16,yy+133,11,TEXT,false);
                text(g,"Heap peak: "+e.trace.peakOpen(),x+16,yy+155,11,TEXT,false);
            }
        }
        text(g,"Perception chooses the goal.",x+16,y+h-62,10,MUTED,false);
        text(g,"A* / Dijkstra chooses the route.",x+16,y+h-42,10,MUTED,false);
        text(g,"Soft budget 4ms; p95 excludes paint.",x+16,y+h-22,9,MUTED,false);
    }
    private void drawOverlay(Graphics2D g,GameModel m,int w,int h){
        g.setPaint(new GradientPaint(0,0,new Color(5,12,22,250),w,0,new Color(5,12,22,110)));g.fillRect(0,0,w,h);
        int bw=600,bh=505,x=Math.max(32,(w-bw)/2-90),y=(h-bh)/2;
        panel(g,x,y,bw,bh,new Color(13,27,38,245));g.setColor(new Color(50,97,105));g.drawRoundRect(x,y,bw,bh,12,12);
        String kicker,title,sub,button;
        if(m.phase==GameModel.Phase.MENU){kicker="GRID ESCAPE / A TACTICAL INFILTRATION GAME";title="BLACKOUT";sub="Your route. Their blind spot.";button="BEGIN INFILTRATION   /   ENTER";}
        else if(m.phase==GameModel.Phase.PAUSED){kicker="CONNECTION SECURE / SIMULATION PAUSED";title="HOLD POSITION";sub="Take your time. Plan your next move.";button="RESUME MISSION   /   P";}
        else if(m.phase==GameModel.Phase.WON){kicker="EXTRACTION SUCCESSFUL / DATA RECOVERED";title="GHOST IN THE GRID";sub="Score "+m.score+"   /   Detections "+m.detections+"   /   Hacks "+m.hacks;button="RUN IT AGAIN   /   ENTER";}
        else{kicker="SIGNAL LOST / MISSION FAILED";title="RECONNECT?";sub=m.message;button="RETRY MISSION   /   ENTER";}
        mono(g,kicker,x+34,y+39,10,CYAN);text(g,title,x+32,y+105,m.phase==GameModel.Phase.MENU?64:36,TEXT,true);
        text(g,sub,x+36,y+143,15,MUTED,false);g.setColor(new Color(44,68,78));g.drawLine(x+36,y+166,x+bw-36,y+166);
        String[] verbs={"01   HACK THE ROUTE","02   READ THE GUARDS","03   RECOVER & EXTRACT"};
        String[] help={"Stand beside a relay. Press E to swap its linked gates.","Amber vision zones reveal danger. Break line of sight.","Secure 3 data cores and activate both relays to unlock EXIT."};
        for(int i=0;i<3;i++){mono(g,verbs[i],x+36,y+201+i*52,11,i==0?CYAN:i==1?GOLD:GREEN);text(g,help[i],x+36,y+222+i*52,12,TEXT,false);}
        primary.setBounds(x+36,y+369,bw-72,48);panel(g,primary.x,primary.y,primary.width,primary.height,hovering?new Color(162,255,232):CYAN);
        centered(g,button,x+bw/2,y+399,13,BG,true);
        text(g,"WASD / ARROWS  move     E  hack     P  pause     R  retry",x+36,y+449,11,MUTED,false);
        text(g,"TAB: inspect AI   /   M: sound   /   Less motion in toolbar",x+36,y+474,10,MUTED,false);
    }
}
