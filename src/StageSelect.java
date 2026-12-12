import java.awt.*;
import java.awt.geom.*;
import java.util.Locale;

/** The miniature is drawn from the real starting layout of each mission. */
final class StageSelect {
    private final Rectangle[] bounds=new Rectangle[Campaign.COUNT];
    int row(Point p){
        for(int i=0;i<bounds.length;i++)if(bounds[i]!=null&&bounds[i].contains(p))return i;
        return -1;
    }
    boolean pick(Campaign c,Point p){
        int i=row(p);if(i<0)return false;c.selected=i;return true;
    }
    static void stars(Graphics2D g,int x,int y,int count,int r){
        for(int j=0;j<3;j++){
            var star=new Path2D.Double();
            for(int k=0;k<10;k++){
                double a=k*Math.PI/5-Math.PI/2,d=k%2==0?r:r*.46;
                double px=x+j*r*2.5+Math.cos(a)*d,py=y+Math.sin(a)*d;
                if(k==0)star.moveTo(px,py);else star.lineTo(px,py);
            }
            star.closePath();g.setColor(j<count?GamePanel.GOLD:new Color(0x3e5369));g.fill(star);
        }
    }
    void paint(Graphics2D g,Campaign c,int w,int h,Rectangle action){
        int i=c.selected;var level=c.level(i);Mission stage=level.stage;Color color=new Color(stage.tint);
        g.setPaint(new GradientPaint(0,0,new Color(0x0b1e2e),w,h,GamePanel.BG));g.fillRect(0,0,w,h);
        SectorArt.light(g,w*.82,h*.32,h*.72,color,32);
        int pad=w/20,top=Math.max(82,h/7),bottom=h-55,span=bottom-top;
        int wide=(int)(w*.44),step=span/5;
        GamePanel.mono(g,"BLACKOUT   /   CAMPAIGN",pad,top-58,12,color);
        GamePanel.text(g,"Mission select",pad,top-17,31,GamePanel.TEXT);
        GamePanel.mono(g,c.cleared()+" / 5   COMPLETE       "+c.total()+" / 15   STARS",w-pad-301,top-26,14,GamePanel.GOLD);
        for(int k=0;k<bounds.length;k++){
            var levelK=c.level(k);var s=levelK.stage;boolean chosen=k==i,open=c.open(k);
            int y=top+k*step,rh=step-7,mid=y+rh/2;
            bounds[k]=new Rectangle(pad,y,wide,rh);
            Color tint=new Color(s.tint);
            GamePanel.box(g,pad,y,wide,rh,chosen?new Color(0x24384b):new Color(0x101f2f));
            if(chosen){g.setColor(tint);g.fillRect(pad,y,4,rh);}
            GamePanel.mono(g,"0"+(k+1),pad+17,mid+7,21,tint);
            GamePanel.text(g,s.title,pad+62,mid-2,step>91?20:17,open?GamePanel.TEXT:GamePanel.MUTED);
            String best=c.stars[k]==0?(open?"READY":"LOCKED   /   Clear mission 0"+k):
                String.format(Locale.ROOT,"BEST  %.2fs     SCORE  %d",c.times[k]/1000.,c.scores[k]);
            GamePanel.mono(g,best,pad+62,mid+19,12,GamePanel.MUTED);
            stars(g,pad+wide-82,mid,c.stars[k],11);
        }
        int x=pad+wide+30,rw=w-pad-x;
        GamePanel.mono(g,"0"+stage.number()+"   /   "+stage.title.toUpperCase(Locale.ROOT),x,top+15,15,color);
        int size=Math.min((rw-12)/25,(span-194)/17);
        int mx=x+(rw-25*size)/2,my=top+34;
        mini(g,level,mx,my,size,color);
        int y=bottom-143;
        GamePanel.mono(g,GamePanel.clock(level.timeLimitMs)+"   /   "+level.npcSpawns.length+(level.npcSpawns.length==1?" GUARD":" GUARDS")+"   /   "+level.cores.length+" CORES   /   "+level.terminals.length+(level.terminals.length==1?" RELAY":" RELAYS"),x,y,12,color);
        String[] lines=switch(stage){
            case TRAINING -> new String[]{"Learn the controls with one slow guard.","Hack relay A and collect two gold cores."};
            case BLACKOUT -> new String[]{"Swap gates to reroute patrols.","Tab compares both routes at the switch."};
            case WAREHOUSE -> new String[]{"Blue shade hides you at a distance.","Face an aisle and press SPACE to throw a lure."};
            case SECURITY -> new String[]{"Cameras share your last location.","Red lasers trigger alarms and cost 5 seconds."};
            case FINAL -> new String[]{"Hack all three relays. Recover four cores.","Once unlocked, reach the exit within 25s."};
        };
        GamePanel.text(g,lines[0],x,y+27,14,GamePanel.TEXT);
        GamePanel.text(g,lines[1],x,y+48,14,GamePanel.TEXT);
        if(c.open(i))action.setBounds(x,bottom-65,rw,52);
        else{
            GamePanel.box(g,x,bottom-65,rw,52,new Color(0x1a2c40));
            GamePanel.center(g,"LOCKED   /   Finish "+c.level(i-1).stage.title,x+rw/2,bottom-34,14,GamePanel.MUTED);
        }
        GamePanel.mono(g,"ARROWS   Select     ENTER   Start     ESC   Title",pad,h-25,12,GamePanel.MUTED);
        GamePanel.mono(g,c.saveError?"SAVE UNAVAILABLE   /   Session only":"1 Clear     2 No captures     3 Ghost",x,h-25,12,c.saveError?GamePanel.RED:GamePanel.GOLD);
    }
    private void mini(Graphics2D g,LevelDefinition level,int x,int y,int s,Color tint){
        Grid map=level.terrain;
        for(int v=0;v<map.size();v++){
            int px=x+map.x(v)*s,py=y+map.y(v)*s;
            g.setColor(!map.walkable(v)?new Color(tint.getRed(),tint.getGreen(),tint.getBlue(),112):
                level.shadows.get(v)?new Color(0x364c8c):map.weight(v)>1?new Color(0x4e436e):GamePanel.BG);
            g.fillRect(px,py,s-1,s-1);
        }
        for(int[] laser:level.beams)for(int v:laser){
            boolean vertical=map.x(laser[0])==map.x(laser[laser.length-1]);
            g.setColor(GamePanel.RED);
            g.fillRect(x+map.x(v)*s+(vertical?s/3:0),y+map.y(v)*s+(vertical?0:s/3),vertical?s/3:s,vertical?s:s/3);
        }
        for(int v:level.cameras)dot(g,map,x,y,s,v,new Color(0x76cbff));
        for(int v:level.initiallyClosed){
            g.setColor(new Color(0xff855d));g.drawRect(x+map.x(v)*s,y+map.y(v)*s,s-1,s-1);
        }
        for(int cell:level.npcSpawns)dot(g,map,x,y,s,cell,GamePanel.RED);
        for(int cell:level.cores)dot(g,map,x,y,s,cell,GamePanel.GOLD);
        for(var t:level.terminals)dot(g,map,x,y,s,t.cell(),GamePanel.CYAN);
        dot(g,map,x,y,s,level.spawn,GamePanel.TEXT);dot(g,map,x,y,s,level.exit,GamePanel.GREEN);
    }
    private void dot(Graphics2D g,Grid map,int x,int y,int s,int cell,Color color){
        g.setColor(color);g.fillOval(x+map.x(cell)*s,y+map.y(cell)*s,s,s);
    }
}
