import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Locale;

/** Layout, HUD and overlays. SectorView renders the board without changing simulation state. */
public final class GamePanel extends JPanel {
    static final Color BG=new Color(0x07101c),PANEL=new Color(0x101f30),TEXT=new Color(0xedf8fa),
        MUTED=new Color(0xa1b8c7),CYAN=new Color(0x61ffdf),RED=new Color(0xff6073),
        GOLD=new Color(0xffc568),GREEN=new Color(0x8aff9c),VIOLET=new Color(0xc0abff);
    final GameController controller;
    final Rectangle primary=new Rectangle(),pauseArea=new Rectangle(),labArea=new Rectangle();
    private SectorView scene;
    private LevelDefinition sceneLevel;
    private final StageSelect picker=new StageSelect();
    private final Rectangle listArea=new Rectangle(),demoArea=new Rectangle();
    private final BufferedImage skyline=SectorArt.skyline();
    private Point pointer=new Point(-1,-1);
    Runnable lab=()->{};
    public GamePanel(GameController controller){
        this.controller=controller;scene=new SectorView(controller);sceneLevel=controller.model.level;
        setBackground(BG);setPreferredSize(new Dimension(1280,800));setFocusable(true);
        addMouseListener(new MouseAdapter(){public void mousePressed(MouseEvent e){
            if(controller.model.phase==GameModel.Phase.SELECT&&picker.pick(controller.campaign,e.getPoint())){repaint();return;}
            if(demoArea.contains(e.getPoint())){controller.switchDemo(0);repaint();}
            else if(listArea.contains(e.getPoint())){controller.list();repaint();}
            else if(primary.contains(e.getPoint()))activatePrimary();
            else if(labArea.contains(e.getPoint()))lab.run();
            else if(pauseArea.contains(e.getPoint()))controller.togglePause();
        }});
        addMouseMotionListener(new MouseMotionAdapter(){public void mouseMoved(MouseEvent e){
            pointer=e.getPoint();
            boolean hover=demoArea.contains(pointer)||primary.contains(pointer)||labArea.contains(pointer)||pauseArea.contains(pointer)||listArea.contains(pointer)
                ||controller.model.phase==GameModel.Phase.SELECT&&picker.row(pointer)>=0;
            setCursor(Cursor.getPredefinedCursor(hover?Cursor.HAND_CURSOR:Cursor.DEFAULT_CURSOR));repaint();
        }});
        getAccessibleContext().setAccessibleName("BLACKOUT. Enter to start, WASD to move, E for relays, Tab for routes, P for settings.");
    }
    void activatePrimary(){
        controller.primary();
        repaint();
    }
    static Font font(String family,int size,int style){return new Font(family,style,size);}
    static void text(Graphics2D g,String s,int x,int y,int size,Color c){
        g.setColor(c);g.setFont(font("SansSerif",size,Font.BOLD));g.drawString(s,x,y);
    }
    static void mono(Graphics2D g,String s,int x,int y,int size,Color c){
        g.setColor(c);g.setFont(font("Monospaced",size,Font.BOLD));g.drawString(s,x,y);
    }
    static void center(Graphics2D g,String s,int x,int y,int size,Color c){
        g.setFont(font("SansSerif",size,Font.BOLD));g.setColor(c);
        g.drawString(s,x-g.getFontMetrics().stringWidth(s)/2,y);
    }
    static void box(Graphics2D g,int x,int y,int w,int h,Color c){
        g.setColor(c);g.fillRoundRect(x,y,w,h,8,8);
    }
    static String id(int n){return "0"+(n+1);}
    static String clock(long ms){long s=(ms+999)/1000;return String.format(Locale.ROOT,"%02d:%02d",s/60,s%60);}
    @Override protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);Graphics2D g=(Graphics2D)graphics.create();
        try{
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            int w=getWidth(),h=getHeight();
            primary.setBounds(0,0,0,0);pauseArea.setBounds(0,0,0,0);labArea.setBounds(0,0,0,0);
            listArea.setBounds(0,0,0,0);demoArea.setBounds(0,0,0,0);
            GameModel m=controller.model;
            if(m.phase==GameModel.Phase.MENU){menu(g,w,h);return;}
            if(m.phase==GameModel.Phase.SELECT){
                picker.paint(g,controller.campaign,w,h,primary);
                if(primary.width>0)button(g,"START MISSION","ENTER");
                return;
            }
            if(sceneLevel!=m.level){sceneLevel=m.level;scene=new SectorView(controller);}
            int inspect=controller.inspector?228:0;
            int aw=w-inspect;
            double tile=Math.max(1,Math.min((aw-36.0)/m.grid.width,(h-151.0)/m.grid.height));
            int bx=(int)(aw-m.grid.width*tile)/2,by=72+(int)(h-151-m.grid.height*tile)/2;
            g.setPaint(new GradientPaint(0,0,new Color(0x102539),w,h,BG));g.fillRect(0,0,w,h);
            g.setColor(new Color(141,201,221,28));
            for(int x=8;x<w;x+=17)for(int y=80;y<h-68;y+=17)g.fillRect(x,y,2,2);
            box(g,bx-7,by-7,(int)(tile*m.grid.width)+14,(int)(tile*m.grid.height)+14,new Color(0x030912));
            scene.paint(g,bx,by,tile);
            if(inspect>0)inspector(g,m,aw,66,inspect-12,h-143);
            hud(g,m,w);footer(g,m,w,h);
            if(m.phase!=GameModel.Phase.RUNNING)overlay(g,m,w,h);
        }finally{g.dispose();}
    }
    private void menu(Graphics2D g,int w,int h){
        int sw=Math.max(w,(int)(1.6*h)),sh=(int)(sw/1.6);
        g.drawImage(skyline,(w-sw)/2,(h-sh)/2,sw,sh,null);
        double scale=Math.min(w/1280.0,h/800.0);
        int x=(int)(w*.075),y=Math.min((int)(h*.43),h-280);
        g.setPaint(new GradientPaint(0,0,new Color(4,12,26,223),(int)(w*.58),0,new Color(3,10,24,0)));
        g.fillRect(0,0,w,h);
        int size=(int)(101*scale);
        for(int j=0;j<3;j++){
            int px=x+11*j,py=y-size-31;
            SectorArt.poly(g,0x63ffe0,px,py+16,px+6,py,px+13,py,px+7,py+16);
        }
        mono(g,"G R I D   E S C A P E",x+53,y-size-17,Math.max(13,size/6),CYAN);
        Font f=font("SansSerif",size,Font.BOLD).deriveFont(AffineTransform.getShearInstance(-.12,0));
        g.setFont(f);g.setColor(new Color(0x164958));g.drawString("BLACKOUT",x-4,y+5);
        g.setColor(TEXT);g.drawString("BLACKOUT",x-4,y);
        int sub=Math.max(14,(int)(scale*19));
        text(g,"Five missions. One last way out.",x,y+42,sub,TEXT);
        var campaign=controller.campaign;
        mono(g,campaign==null?"SECTOR 07    /    BLACKOUT":
            "CAMPAIGN    /    "+campaign.cleared()+" OF 5 CLEAR    /    "+campaign.total()+" STARS",x,y+70,Math.max(12,sub-5),MUTED);
        primary.setBounds(x,y+96,(int)(scale*340),Math.max(42,(int)(scale*57)));
        button(g,campaign==null?"START MISSION":"MISSIONS","ENTER");
        if(campaign!=null){
            demoArea.setBounds(x,y+primary.height+105,primary.width,36);
            box(g,x,demoArea.y,primary.width,36,demoArea.contains(pointer)?GOLD:new Color(0x233343));
            g.setColor(GOLD);g.fillRect(x,demoArea.y,4,36);
            mono(g,"F5   RELAY DEMO   >",x+13,demoArea.y+23,13,demoArea.contains(pointer)?BG:GOLD);
        }
        labArea.setBounds(x,y+primary.height+144,primary.width,29);
        mono(g,"F3    ALGORITHM LAB    >",x+2,labArea.y+22,13,labArea.contains(pointer)?TEXT:CYAN);
        mono(g,"WASD   move      E   hack      TAB   routes      P   pause",x,h-42,12,TEXT);
        mono(g,"BLACKOUT   /   0.5",w-196,h-42,12,MUTED);
    }
    private void button(Graphics2D g,String title,String shortcut){
        int x=primary.x,y=primary.y,w=primary.width,h=primary.height;
        Color c=primary.contains(pointer)?TEXT:CYAN;
        g.setColor(c);g.fillPolygon(new int[]{x,x+w,x+w,x+w-14,x},new int[]{y,y,y+h-14,y+h,y+h},5);
        text(g,title,x+18,y+h/2+5,w<276?13:16,BG);
        box(g,x+w-77,y+h/2-12,58,24,new Color(0x123a40));center(g,shortcut,x+w-48,y+h/2+4,11,c);
    }
    private void hud(Graphics2D g,GameModel m,int w){
        g.setColor(BG);g.fillRect(0,0,w,57);
        int left=24;
        text(g,"BLACKOUT",left,27,21,TEXT);
        mono(g,"0"+m.level.stage.number()+"  "+m.level.stage.title.toUpperCase(Locale.ROOT),left,44,11,new Color(m.level.stage.tint));
        int cx=w/2;
        mono(g,"SIGNAL",cx-248,21,11,MUTED);
        for(int i=0;i<3;i++)box(g,cx-248+i*23,29,18,10,i<m.health?CYAN:new Color(0x334157));
        mono(g,"CORES",cx-131,21,11,MUTED);
        for(int i=0;i<m.level.cores.length;i++){
            int x=cx-123+i*22;
            g.setColor(m.collected.get(i)?GOLD:new Color(0x48505c));
            g.fillPolygon(new int[]{x,x+7,x,x-7},new int[]{27,34,41,34},4);
        }
        mono(g,"RELAYS",cx-18,21,11,MUTED);
        for(int i=0;i<m.level.terminals.length;i++){
            int x=cx-18+i*30;boolean on=m.terminalsUsed.get(i);
            box(g,x,25,25,19,on?CYAN:new Color(0x293c4d));center(g,""+(char)('A'+i),x+12,39,12,on?BG:TEXT);
        }
        mono(g,clock(m.remainingMs),cx+81,38,26,m.remainingMs<30000?RED:TEXT);
        String alert=m.protectedNow()?"SHIELD":"HIDDEN";Color c=CYAN;
        for(var e:m.enemies)switch(e.brain){
            case CHASE -> {alert="PURSUIT";c=RED;}
            case SEARCH,INVESTIGATE -> {if(c==CYAN){alert="SEARCH";c=GOLD;}}
            case SUSPICIOUS -> {if(c!=RED){alert="EXPOSED";c=GOLD;}}
            default -> {}
        }
        if(m.level.stage==Mission.FINAL&&m.exitOpen()){alert="LOCKDOWN";c=RED;}
        else if(m.systems.exposure>0){alert="CAMERA";c=RED;}
        else if(m.level.shadows.get(m.player.cell)&&c==CYAN){alert="SHADE";c=VIOLET;}
        mono(g,alert,w-192,33,13,c);
        pauseArea.setBounds(w-91,12,72,32);box(g,w-91,12,72,32,pauseArea.contains(pointer)?new Color(0x315263):PANEL);
        center(g,"II   P",w-55,33,13,TEXT);
    }
    String feedback(GameModel m){
        int near=m.nearbyTerminal();long age=m.simulationMs-m.hackAttemptAt;
        if(m.event==GameModel.Event.HIT&&m.simulationMs-m.eventAt<1700)return "Caught! Back at entry. Progress saved.";
        if(age<1600&&m.hackStatus==GameModel.HackStatus.BUSY)return "Gate busy. Let the guard clear the door and press E again.";
        if(age<1600&&m.hackStatus==GameModel.HackStatus.DISCONNECTED)return "Route blocked. Switching would cut off a target.";
        if(age<1400&&m.hackStatus==GameModel.HackStatus.OUT_OF_RANGE)return "Stand next to a relay and press E.";
        if(near>=0&&m.simulationMs>=m.hackReadyAt)return "E    Hack "+m.level.terminals[near].name()+"    /    Swap the two marked gates";
        if(m.simulationMs<m.hackReadyAt&&m.hackStatus==GameModel.HackStatus.CHARGING)return "Relay charging. Wait for the timer.";
        if(m.simulationMs<m.messageUntil)return m.message;
        if(m.exitOpen())return "Blackout! Follow the green exit light.";
        return switch(m.level.stage){
            case TRAINING->m.hacks==0?"Stand on or next to A. Press E to switch the doors.":"Grab both gold cores. Avoid the amber cone.";
            case WAREHOUSE->"Blue shade hides you at range. Purple grates make noise.";
            case SECURITY,FINAL->"Cross lasers on green. Move out of camera light.";
            default->"Use cover to break sight. Purple tiles slow you down.";
        };
    }
    private void footer(Graphics2D g,GameModel m,int w,int h){
        g.setColor(BG);g.fillRect(0,h-66,w,66);
        if(controller.demo!=GameController.Demo.OFF&&m.phase==GameModel.Phase.RUNNING){
            mono(g,"DEMO   /   "+(controller.demoRelay==0?"A":"B"),20,h-40,13,GOLD);
            mono(g,"NO SAVE",20,h-18,11,MUTED);
            String cue=switch(controller.demo){
                case READY -> "E    Switch relay and compare patrol routes";
                case SWITCHING -> "Rerouting patrols ...";
                case REVIEW -> "ENTER    Play from here     /     R    Replay";
                default -> feedback(m);
            };
            center(g,cue,w/2,h-39,w<1050?12:15,CYAN);
            center(g,"F5   Relay A     F6   Relay B     F2   Planner     L   Menu",w/2,h-16,12,MUTED);
            mono(g,"TAB   Trace",w-122,h-37,12,TEXT);
            return;
        }
        mono(g,"OBJECTIVE",24,h-42,11,MUTED);
        text(g,m.objective(),24,h-19,15,m.exitOpen()?GREEN:TEXT);
        String s=feedback(m);
        int size=14;
        while(size>10&&g.getFontMetrics(font("SansSerif",size,Font.BOLD)).stringWidth(s)>w-424)size--;
        center(g,s,w/2,h-37,size,m.event==GameModel.Event.BLOCKED?GOLD:CYAN);
        String charge=m.simulationMs<m.hackReadyAt?String.format(Locale.ROOT,"RECHARGE %.1fs     ",(m.hackReadyAt-m.simulationMs)/1000.0):"";
        var p=controller.lastSwitch();
        String trace=p!=null&&m.simulationMs-(m.hackReadyAt-GameModel.HACK_COOLDOWN_MS)<3500
            ?"Guard "+id(p.agent())+"   /   Route cost  "+p.before().cost()+"  >  "+p.after().cost():"WASD  Move      E  Hack      TAB  Routes";
        if(m.level.stage==Mission.WAREHOUSE){
            long cd=m.systems.lureReady-m.simulationMs;
            trace="SPACE   Lure "+(cd>0?clock(cd):"ready")+"       E   Hack       TAB   Routes";
        }
        if(m.level.stage==Mission.FINAL&&m.exitOpen())trace="LOCKDOWN    /    RUN TO THE EXIT";
        if(m.systems.offline())trace=String.format(Locale.ROOT,"Sensors offline   %.1f s",(m.systems.disabledUntil-m.simulationMs)/1000.);
        center(g,charge+trace,w/2,h-15,12,MUTED);
        mono(g,"P   SETTINGS",w-159,h-39,12,MUTED);
        mono(g,"M   SOUND "+(controller.muted?"OFF":"ON"),w-159,h-18,12,MUTED);
    }
    private void inspector(Graphics2D g,GameModel m,int x,int y,int w,int h){
        box(g,x,y,w,h,PANEL);
        int agent=controller.selected();if(agent<0)return;
        var e=m.enemies.get(agent);var p=controller.lastSwitch();
        int xx=x+14,dy=Math.min(25,(h-88)/16),r=y+26;
        mono(g,"GUARD "+id(agent)+"   /   "+(controller.pinned<0?"AUTO":"LIVE"),xx,r,14,CYAN);
        text(g,e.brain.toString(),xx,r+=dy,16,TEXT);
        mono(g,m.algorithm==Pathfinder.Algorithm.ASTAR?"A*":"Dijkstra",xx,r+=dy,13,MUTED);
        mono(g,"Target   "+pos(m,e.desiredGoal),xx,r+=dy,12,MUTED);
        mono(g,"Seen at  "+pos(m,e.lastSeen),xx,r+=dy,12,MUTED);
        String intent=switch(e.brain){
            case SEARCH -> "Scan open corridors";
            case INVESTIGATE -> e.radio?"Follow radio call":e.heardDoor?"Inspect sound":"Check glimpse";
            case PATROL -> "Follow waypoint";
            case RETURN -> "Rejoin patrol";
            case CHASE -> "Track last sighting";
            case SUSPICIOUS -> "Confirm sighting";
        };
        mono(g,intent,xx,r+=dy,12,GOLD);
        r+=dy;
        if(p!=null&&controller.pinned<0){
            mono(g,"RELAY "+(char)('A'+controller.comparison.relay)+"   /   SNAPSHOT",xx,r+=dy,13,GOLD);
            mono(g,pos(m,p.from())+"  >  "+pos(m,p.goal()),xx,r+=dy,12,TEXT);
            mono(g,"- -  Before   "+p.before().cost(),xx,r+=dy,14,GOLD);
            mono(g,"━━   After    "+p.after().cost(),xx,r+=dy,14,CYAN);
            mono(g,"Expanded "+p.before().expanded()+" > "+p.after().expanded(),xx,r+=dy,12,MUTED);
            int bar=Math.max(20,dy*2-6);
            box(g,xx,r+10,w-28,bar,new Color(0x18384a));
            center(g,"CHANGE   "+(p.delta()>0?"+":"")+p.delta(),x+w/2,r+bar/2+16,17,p.delta()>0?GOLD:CYAN);
            if(r+bar+124<y+h-78){
                int top=r+bar+42;
                mono(g,"ROUTE COST",xx,top,11,MUTED);
                long max=Math.max(1,Math.max(p.before().cost(),p.after().cost()));
                for(int i=0;i<2;i++){
                    long cost=i==0?p.before().cost():p.after().cost();
                    int ay=top+13+i*25;
                    box(g,xx,ay,w-72,10,new Color(0x25394d));
                    box(g,xx,ay,(int)((w-72)*cost/max),10,i==0?GOLD:CYAN);
                    mono(g,""+cost,x+w-45,ay+10,12,TEXT);
                }
                mono(g,p.delta()<0?"SHORTCUT OPEN":p.delta()==0?"EQUAL COST":"DETOUR REQUIRED",xx,top+76,12,p.delta()<0?CYAN:GOLD);
            }
        }else{
            mono(g,"LIVE PLAN",xx,r+=dy,13,GOLD);
            if(e.trace!=null){
                mono(g,"Cost     "+e.trace.cost(),xx,r+=dy,13,TEXT);
                mono(g,"Expanded "+e.trace.expanded(),xx,r+=dy,13,MUTED);
                mono(g,"Peak     "+e.trace.peakOpen(),xx,r+=dy,13,MUTED);
            }
            if(controller.comparison!=null&&controller.pinned<0)
                mono(g,controller.comparison.done()?"No changed route":"Comparing...",xx,r+=dy,12,GOLD);
        }
        if(controller.demo!=GameController.Demo.OFF){
            if(h>650&&m.enemies.size()>2&&m.enemies.get(2).heardDoor)
                mono(g,"03   Motor heard",xx,y+h-96,12,VIOLET);
            mono(g,"R    Replay demo",xx,y+h-66,12,TEXT);
            mono(g,"L    Exit to menu",xx,y+h-45,12,TEXT);
            mono(g,"F3   Algorithm Lab",xx,y+h-24,12,MUTED);
            return;
        }
        mono(g,"1 to "+m.enemies.size()+"    Live guard",xx,y+h-66,12,TEXT);
        mono(g,"0    Last switch",xx,y+h-45,12,TEXT);
        mono(g,"TAB  Close    P  Pause",xx,y+h-24,12,MUTED);
    }
    private String pos(GameModel m,int v){return v<0?"--":"("+m.grid.x(v)+","+m.grid.y(v)+")";}
    private void overlay(Graphics2D g,GameModel m,int w,int h){
        pauseArea.setBounds(0,0,0,0);
        g.setColor(new Color(2,9,19,185));g.fillRect(0,0,w,h);
        boolean pause=m.phase==GameModel.Phase.PAUSED,win=m.phase==GameModel.Phase.WON;
        int x=(w-508)/2,y=(h-352)/2;
        Color accent=pause?CYAN:win?GREEN:RED;
        box(g,x,y,508,352,PANEL);g.setColor(accent);g.fillRect(x+30,y,90,4);
        boolean last=m.level.stage==Mission.FINAL;
        mono(g,pause?m.level.stage.title+"    /    PAUSED":win?(last?"CAMPAIGN COMPLETE":"EXTRACTION COMPLETE"):"CONNECTION LOST",x+32,y+42,14,accent);
        text(g,pause?"Hold position":win?(m.ghost()?"Ghost":"Escape"):"Mission failed",x+30,y+99,42,TEXT);
        if(pause){
            text(g,m.level.stage==Mission.WAREHOUSE?"SPACE   Lure      E   Switch gates      TAB   Routes":"WASD   Move      E   Switch gates      TAB   Routes",x+32,y+140,15,TEXT);
            text(g,"F2   Change planner      F3   Lab      F4   Less motion",x+32,y+177,14,MUTED);
            mono(g,"R   Restart     M   Sound      ESC   Resume",x+32,y+212,14,MUTED);
        }else{
            text(g,win?"Score "+m.score+"     /     "+String.format(Locale.ROOT,"%.2f s",m.elapsedMs/1000.0)
                :m.remainingMs==0?"Time ran out before extraction.":"The guards caught you three times.",x+32,y+139,16,TEXT);
            mono(g,"HACKS "+m.hacks+"     DETECTIONS "+m.detections+"     CAPTURES "+m.captures,x+32,y+178,14,accent);
            text(g,m.ghost()?"Undetected. Can you beat your time?":win?"Earn Ghost with no detections or captures.":"Close a gate behind you to break pursuit.",x+32,y+214,15,MUTED);
        }
        if(win)StageSelect.stars(g,x+353,y+77,m.stars(),17);
        if(controller.campaign!=null){
            listArea.setBounds(x+28,y+222,452,30);
            mono(g,controller.demo!=GameController.Demo.OFF?"L   Exit demo      R   Replay":controller.campaign.saveError?"SAVE FAILED   /   L  Missions":"L   Mission list      R   Restart",x+32,y+243,12,controller.campaign.saveError?RED:CYAN);
        }
        primary.setBounds(x+32,y+258,444,60);button(g,pause?"RESUME":win?(controller.campaign==null||controller.demo!=GameController.Demo.OFF?"PLAY AGAIN":last?"MISSION LIST":"NEXT MISSION"):"RETRY MISSION",pause?"P":"ENTER");
    }
}
