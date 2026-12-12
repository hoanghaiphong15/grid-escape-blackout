import java.awt.*;
import java.awt.image.BufferedImage;

/** Original pixel artwork authored for this project. Cached bitmaps, no downloads. */
public final class SpriteAtlas {
    private static final BufferedImage[][][] actors=new BufferedImage[2][4][2];
    private static final BufferedImage[] floors=new BufferedImage[4];
    private static final BufferedImage wall;
    static {
        for(int who=0;who<2;who++)for(int dir=0;dir<4;dir++)for(int frame=0;frame<2;frame++)actors[who][dir][frame]=createActor(who==0,dir,frame);
        for(int variant=0;variant<4;variant++){
            BufferedImage b=new BufferedImage(32,32,BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();
            g.setColor(new Color(29+variant,43+variant,54+variant));g.fillRect(0,0,32,32);
            g.setColor(new Color(37,54,65));g.drawLine(1,0,30,0);g.drawLine(0,1,0,30);
            g.setColor(new Color(17,29,40));g.drawLine(31,0,31,31);g.drawLine(0,31,31,31);
            g.setColor(new Color(49,64,71));g.fillRect(3,3,2,1);g.fillRect(27,27,2,1);
            if(variant==1){g.setColor(new Color(33,48,58));g.drawLine(5,24,23,6);}
            g.dispose();floors[variant]=b;
        }
        wall=new BufferedImage(32,32,BufferedImage.TYPE_INT_RGB);Graphics2D g=wall.createGraphics();
        g.setColor(new Color(14,25,36));g.fillRect(0,0,32,32);
        g.setColor(new Color(69,87,101));g.fillRect(1,1,30,5);g.setColor(new Color(87,109,118));g.fillRect(2,1,28,1);
        g.setColor(new Color(46,64,80));g.fillRect(2,6,28,20);g.setColor(new Color(54,73,88));g.fillRect(4,8,24,13);
        g.setColor(new Color(28,43,58));g.fillRect(3,24,27,6);g.setColor(new Color(16,30,42));g.fillRect(5,28,22,3);
        g.setColor(new Color(22,38,51));g.fillRect(7,12,18,1);g.fillRect(7,15,18,1);g.fillRect(7,18,18,1);
        g.setColor(new Color(123,143,150));g.fillRect(4,8,1,1);g.fillRect(27,22,1,1);g.dispose();
    }
    private static BufferedImage createActor(boolean player,int dir,int frame){
        BufferedImage b=new BufferedImage(20,24,BufferedImage.TYPE_INT_ARGB);Graphics2D g=b.createGraphics();
        Color ink=new Color(11,22,35),primary=player?new Color(61,197,208):new Color(209,84,106),
            light=player?new Color(141,246,231):new Color(255,164,154),shade=player?new Color(26,104,128):new Color(124,43,68);
        // Grounded boots, torso armor, shoulder pads, helmet and directional visor.
        g.setColor(ink);g.fillRect(5,18,4,5-frame);g.fillRect(11,18,4,4+frame);
        g.setColor(shade);g.fillRect(6,17,3,4-frame);g.fillRect(11,17,3,3+frame);
        g.setColor(ink);g.fillRect(4,9,12,11);g.fillRect(2,10,3,7);g.fillRect(15,10,3,7);
        g.setColor(primary);g.fillRect(5,10,10,8);g.fillRect(2,10,3,4);g.fillRect(15,10,3,4);
        g.setColor(shade);g.fillRect(6,15,8,3);g.fillRect(2,14,2,3);g.fillRect(16,14,2,3);
        g.setColor(light);g.fillRect(6,11,8,1);g.fillRect(3,10,2,1);g.fillRect(15,10,2,1);
        g.setColor(ink);g.fillRect(4,2,12,9);g.fillRect(6,1,8,1);g.setColor(primary);g.fillRect(5,3,10,7);
        g.setColor(light);g.fillRect(6,2,8,2);g.fillRect(5,4,1,2);
        g.setColor(new Color(12,39,52));
        if(dir==3){g.fillRect(7,4,6,2);g.setColor(shade);g.fillRect(6,7,8,2);}
        else{int vx=dir==0?9:dir==2?5:6;g.fillRect(vx,6,dir==1?8:6,3);g.setColor(new Color(207,255,245));g.fillRect(vx+1,6,dir==1?6:4,1);}
        g.setColor(ink);g.fillRect(8,18,4,2);g.setColor(light);g.fillRect(9,12,2,2);
        if(player){
            g.setColor(new Color(255,97,79));g.fillRect(5,10,10,2);
            int edge=dir==2?14:3;
            g.fillRect(edge,11,3,3);
            g.setColor(new Color(182,45,65));g.fillRect(edge+(dir==2?1:-1),13,2,3+frame);
        }else{
            g.setColor(new Color(255,218,132));g.fillRect(dir==0?13:dir==2?5:8,dir==3?3:6,dir==1||dir==3?4:2,2);
        }
        g.dispose();return b;
    }
    public static BufferedImage actor(boolean player,int direction,int frame){return actors[player?0:1][Math.floorMod(direction,4)][Math.floorMod(frame,2)];}
    public static BufferedImage floor(int variant){return floors[Math.floorMod(variant,4)];}
    public static BufferedImage wall(){return wall;}
}
