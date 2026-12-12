import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;

/** Hand-drawn pixel scenes. Stored once, scaled with nearest neighbour. */
final class SectorArt {
    private SectorArt(){}
    static Color rgb(int hex){return new Color(hex);}
    static void fill(Graphics2D g,int c,int x,int y,int w,int h){g.setColor(rgb(c));g.fillRect(x,y,w,h);}
    static void poly(Graphics2D g,int c,int... p){
        Polygon shape=new Polygon();
        for(int i=0;i<p.length;i+=2)shape.addPoint(p[i],p[i+1]);
        g.setColor(rgb(c));g.fillPolygon(shape);
    }
    static void light(Graphics2D g,double x,double y,double radius,Color color,int intensity){
        Color a=new Color(color.getRed(),color.getGreen(),color.getBlue(),intensity);
        Color b=new Color(color.getRed(),color.getGreen(),color.getBlue(),0);
        Paint old=g.getPaint();
        g.setPaint(new RadialGradientPaint((float)x,(float)y,(float)radius,new float[]{0,1},new Color[]{a,b}));
        g.fillRect((int)(x-radius),(int)(y-radius),(int)(2*radius)+2,(int)(2*radius)+2);
        g.setPaint(old);
    }
    private static void city(Graphics2D g,Random random,int y,int shade,int span,int h){
        for(int x=0;x<640;){
            int w=span+random.nextInt(span),top=y-random.nextInt(h);
            fill(g,shade,x,top,w,400-top);
            fill(g,shade,x+3,top-4,w/2,6);
            if(random.nextBoolean()){
                int antenna=top-10-random.nextInt(24);
                fill(g,shade,x+7,antenna,2,top-antenna);
                fill(g,0xff657c,x+7,antenna,2,2);
            }
            for(int k=top+5;k<394;k+=5)for(int j=x+2;j<x+w-4;j+=5){
                if(random.nextInt(6)==1)fill(g,random.nextInt(5)==0?0xf2816c:0x398899,j,k,3,1);
            }
            if(w>26){
                int lit=random.nextBoolean()?0x4ae8db:0xf56379;
                fill(g,lit,x+1,top+4,1,12+random.nextInt(17));
                fill(g,lit,x+w-14,top+6,10,1);
            }
            x+=w+random.nextInt(6);
        }
    }
    static BufferedImage skyline(){
        BufferedImage b=new BufferedImage(640,400,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=b.createGraphics();
        g.setPaint(new GradientPaint(0,0,rgb(0x081327),0,300,rgb(0x206175)));
        g.fillRect(0,0,640,400);
        Random r=new Random(709);
        for(int i=0;i<350;i++)fill(g,0x558897,r.nextInt(640),r.nextInt(240),1,1);
        light(g,463,141,235,rgb(0x2fe3cf),109);
        g.setPaint(new GradientPaint(0,44,rgb(0xd0fff2),0,242,rgb(0x19adba)));
        g.fillOval(351,39,222,222);
        g.setColor(rgb(0x70d8d4));g.drawOval(342,30,240,240);
        for(int i=0;i<12;i++)fill(g,0x237585,345,163+9*i,235,1+i/3);
        for(int i=0;i<18;i++){
            int y=53+r.nextInt(150), x=305+r.nextInt(330);
            fill(g,0x226376,x,y,15+r.nextInt(74),1+r.nextInt(3));
        }
        city(g,r,244,0x205064,11,79);city(g,r,278,0x133549,18,103);
        city(g,r,337,0x0e2235,27,109);
        for(int x:new int[]{320,599}){
            fill(g,0x091527,x,152,8,245);fill(g,0x091527,x+3,115,2,80);
            fill(g,0x091527,x-8,165,23,3);fill(g,0xff6f65,x+2,115,4,2);
            light(g,x+3,116,16,rgb(0xff4859),120);
        }
        g.setColor(rgb(0x071526));g.setStroke(new BasicStroke(2));
        for(int i=0;i<3;i++)g.drawArc(318,68-12*i,290,166+29*i,185,167);
        for(int i=0;i<230;i++){
            int x=r.nextInt(640),y=r.nextInt(380);
            g.setColor(new Color(147,243,239,45));g.drawLine(x,y,x-3,y+6);
        }
        // Rooftop silhouette, courier's coat, utility harness and scarf.
        poly(g,0x060e1c,0,370,522,350,640,324,640,400,0,400);
        poly(g,0x07111e,352,391,377,308,391,276,420,256,426,223,499,205,517,243,561,254,607,331,610,400);
        poly(g,0x17445a,354,382,378,306,394,278,423,260,407,299,393,318,382,361);
        poly(g,0x338693,379,304,393,275,429,253,423,267,399,282);
        poly(g,0x112439,423,295,483,252,544,272,580,346,539,332,518,354,450,355);
        poly(g,0x0b1a2d,502,310,542,275,565,291,581,353,564,370,512,361);
        poly(g,0x24465a,444,318,520,263,552,265,482,355,445,347);
        poly(g,0x0a1825,449,320,526,263,545,265,481,347,451,344);
        for(int i=0;i<4;i++)fill(g,0x417286,470+11*i,320-10*i,9,3);
        poly(g,0x0a1a2d,393,203,396,164,415,133,447,116,485,118,512,137,528,176,523,208,509,241,445,262,413,248);
        poly(g,0x50e2d1,389,208,393,163,413,131,444,114,486,116,513,135,480,127,447,127,418,145,401,172,397,206);
        poly(g,0x28647a,397,176,416,137,446,119,484,121,509,138,512,153,466,143,442,153,430,183);
        poly(g,0x133449,412,160,435,135,461,127,489,131,509,146,480,141,445,155,428,176);
        poly(g,0x122a40,401,183,471,159,500,167,512,199,486,227,421,247,392,221);
        poly(g,0x040e1c,388,185,473,170,485,181,459,216,407,229,389,218);
        poly(g,0x2baebe,388,188,478,174,458,200,404,214,390,211);
        poly(g,0xbafff1,388,188,470,176,451,184,389,198);
        poly(g,0x52eee3,400,200,451,187,437,198,402,207);
        light(g,408,196,50,rgb(0x25e8ed),76);
        poly(g,0x27576a,405,229,457,213,442,229,418,240);
        poly(g,0x070f20,487,165,509,164,520,177,517,205,496,214,482,197);
        fill(g,0x245169,490,174,20,24);fill(g,0x091527,494,178,14,18);
        fill(g,0x5cebd8,497,182,3,10);fill(g,0x5cebd8,502,182,2,10);
        poly(g,0x922940,488,238,557,219,589,226,640,201,640,232,589,243,562,237,504,262);
        poly(g,0xff6452,496,235,555,216,594,220,640,197,640,204,593,228,559,224);
        poly(g,0xa42a43,405,242,474,227,514,213,529,237,477,255,444,289,409,268);
        poly(g,0xf95146,405,241,477,225,515,208,488,236,444,248,412,260);
        poly(g,0xff9966,405,241,450,231,417,246,408,251);
        poly(g,0x641d37,426,260,472,245,433,275);
        poly(g,0xfc5b51,507,231,574,240,624,270,640,268,640,279,612,279,565,252,519,251);
        g.setPaint(new GradientPaint(0,0,rgb(0x06101e),385,0,new Color(5,14,28,0)));g.fillRect(0,0,420,400);
        g.setPaint(new GradientPaint(0,289,new Color(6,14,27,0),0,390,rgb(0x060e1b)));g.fillRect(0,289,640,111);
        for(int i=0;i<400;i+=3){g.setColor(new Color(0,0,0,16));g.fillRect(0,i,640,1);}
        g.dispose();return b;
    }
    private static void stencil(Graphics2D g,int cx,int cy,String id,Color light){
        Graphics2D art=(Graphics2D)g.create();
        art.translate(cx,cy);art.setColor(light);
        art.setComposite(AlphaComposite.SrcOver.derive(.19f));
        art.setFont(new Font("SansSerif",Font.BOLD,42));
        art.drawString(id,-art.getFontMetrics().stringWidth(id)/2,12);
        for(int d:new int[]{-1,1}){
            art.drawLine(d*40,-16,d*40,12);
            art.drawLine(d*40,-16,d*31,-16);
            art.drawLine(d*40,12,d*31,12);
        }
        for(int x=-27;x<28;x+=6)art.fillRect(x,18,4,2);
        art.dispose();
    }
    static BufferedImage room(LevelDefinition level,boolean dark){
        Grid grid=level.terrain;
        BufferedImage b=new BufferedImage(grid.width*32,grid.height*32,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=b.createGraphics();
        Random rng=new Random(170);
        for(int v=0;v<grid.size();v++){
            int col=grid.x(v),row=grid.y(v),x=col*32,y=row*32;
            int zone=col<7?0:col>15?2:1;
            if(!grid.walkable(v))continue;
            g.drawImage(SpriteAtlas.floor(rng.nextInt(4)),x,y,null);
            int shade=switch(level.stage){
                case TRAINING->0x5a175d52;
                case WAREHOUSE->0x9b21183a;
                case SECURITY->0x5a394050;
                case FINAL->0x7b511935;
                default->new int[]{0x5b003f51,0x401b1033,0x4c491d3d}[zone];
            };
            g.setColor(new Color(shade,true));
            g.fillRect(x,y,32,32);
            if(level.stage==Mission.TRAINING&&row==8&&col<=5){
                fill(g,0x497b60,x,y+27,32,1);fill(g,0x497b60,x,y+4,32,1);
                poly(g,0x81d89f,x+10,y+10,x+16,y+10,x+22,y+16,x+16,y+22,x+10,y+22,x+16,y+16);
            }
            if((row==3||row==13)&&col%3==1){
                for(int j:new int[]{0,6})poly(g,0x334658,x+7+j,y+10,x+10+j,y+10,x+16+j,y+16,x+10+j,y+22,x+7+j,y+22,x+13+j,y+16);
            }
            if(row>0&&!grid.walkable(v-grid.width)){
                g.setPaint(new GradientPaint(0,y,new Color(0,3,16,168),0,y+14,new Color(0,3,16,0)));g.fillRect(x,y,32,14);
            }
            if(grid.weight(v)>1){
                fill(g,0x343857,x+1,y+1,30,30);
                for(int j=4;j<30;j+=6)fill(g,0x232842,x+3,y+j,26,2);
                for(int j:new int[]{9,16})poly(g,0x9684c0,x+8,y+j,x+16,y+j+4,x+24,y+j,x+24,y+j+4,x+16,y+j+8,x+8,y+j+4);
            }
        }
        for(int v=0;v<grid.size();v++)if(!grid.walkable(v)){
            int col=grid.x(v),row=grid.y(v),x=col*32,y=row*32;
            g.drawImage(SpriteAtlas.wall(),x,y,null);
            if(level.stage==Mission.WAREHOUSE&&col>0&&col<grid.width-1&&row>0&&row<grid.height-1){
                fill(g,0x231933,x,y,32,32);fill(g,0x91644c,x+1,y+2,30,25);
                fill(g,0x543844,x+4,y+5,24,19);
                for(int j=0;j<3;j++){
                    g.setColor(rgb(0xad7960));g.drawLine(x+4,y+5+j,x+27,y+21+j);
                    g.drawLine(x+27,y+5+j,x+4,y+21+j);
                }
                fill(g,0xe0af7a,x+2,y+2,28,1);fill(g,0x433040,x+2,y+27,28,4);
                continue;
            }
            if(level.stage==Mission.SECURITY&&(row==5||row==11)){
                fill(g,0x302933,x+1,y+5,30,18);
                for(int j=1;j<26;j+=8)poly(g,0xe4a652,x+j,y+18,x+j+4,y+10,x+j+8,y+10,x+j+4,y+18);
                continue;
            }
            if((col+row)%3!=1){
                fill(g,0x24374c,x+3,y+6,26,17);fill(g,0x162433,x+4,y+8,24,13);
                for(int j:new int[]{9,15}){fill(g,0x345066,x+3,y+j,26,4);fill(g,0x527086,x+3,y+j,26,1);}
                if(row%2==0)fill(g,0x213246,x+12,y+6,7,16);
            }
            if((row==0||row==grid.height-1)&&col%6==3){
                fill(g,0x080f20,x+2,y+6,28,17);
                for(int j=6;j<24;j+=6)poly(g,0xe5a25d,x+j,y+10,x+j+3,y+10,x+j+7,y+18,x+j+4,y+18);
            }
        }
        for(int v=0;v<grid.size();v++)if(!grid.walkable(v)){
            int col=grid.x(v),row=grid.y(v),x=col*32,y=row*32;
            if((row==0||row==grid.height-1)?col%4!=1:(row+col*2)%5!=0)continue;
            int accent=level.stage==Mission.BLACKOUT?(col<8?0x40eddf:col<16?0x8b9fff:0xff657f):level.stage.tint;
            int yy=row==0?y+26:y+3;
            fill(g,0x0a1320,x+2,yy-2,28,7);
            fill(g,dark?0x374251:accent,x+5,yy,22,3);
            if(!dark){light(g,x+16,yy,64,rgb(accent),71);fill(g,0xe4ffff,x+7,yy,18,1);}
        }
        if(level.stage==Mission.BLACKOUT&&grid.width==25&&grid.height==17){
            stencil(g,120,266,"A",GamePanel.CYAN);
            stencil(g,365,316,"07",GamePanel.VIOLET);
            stencil(g,642,306,"B",GamePanel.RED);
        }
        if(level.stage==Mission.TRAINING)stencil(g,176,214,"01",GamePanel.GREEN);
        if(level.stage==Mission.SECURITY)stencil(g,184,96,"04",GamePanel.GOLD);
        if(level.stage==Mission.FINAL)stencil(g,116,360,"05",GamePanel.RED);
        for(int v=level.shadows.nextSetBit(0);v>=0;v=level.shadows.nextSetBit(v+1)){
            int x=grid.x(v)*32,y=grid.y(v)*32;
            fill(g,0x0a1536,x,y,32,32);
            for(int j=0;j<26;j+=8){
                g.setColor(rgb(0x243d82));g.drawLine(x+j,y,x,y+j);g.drawLine(x+31,y+j,x+j,y+31);
            }
            for(int d=0;d<4;d++){
                int next=grid.neighbor(v,d);if(next>=0&&level.shadows.get(next))continue;
                fill(g,0x668afa,x+(d==0?31:0),y+(d==1?31:0),d%2==0?1:32,d%2==0?32:1);
            }
        }
        for(int i=0;i<level.terminals.length;i++){
            var t=level.terminals[i];int tx=grid.x(t.cell())*32+16,ty=grid.y(t.cell())*32+16;
            for(int gate:t.gates()){
                int gx=grid.x(gate)*32+16,gy=grid.y(gate)*32+16;
                for(int w:new int[]{6,2}){
                    g.setStroke(new BasicStroke(w));g.setColor(w==6?rgb(0x0c1c2a):rgb(0x377581));
                    g.drawLine(tx,ty,gx,ty);g.drawLine(gx,ty,gx,gy);
                }
            }
        }
        if(dark){g.setColor(new Color(1,6,26,93));g.fillRect(0,0,b.getWidth(),b.getHeight());}
        g.dispose();return b;
    }
}
