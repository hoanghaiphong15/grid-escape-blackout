import java.nio.file.*;
import javax.swing.SwingUtilities;

public final class DemoTests {
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    static void key(GameShell ui,String key){
        ui.getActionMap().get(key).actionPerformed(null);
        ui.getActionMap().get("up-"+key).actionPerformed(null);
    }
    static void run(Path out)throws Exception{
        var campaign=new Campaign(null);
        var ui=new GameShell(campaign);
        var c=ui.controller;
        if(out!=null){
            Files.createDirectories(out);
            GameLauncher.writeScreenshot(ui,out.resolve("menu.png"));
        }
        for(var a:Pathfinder.Algorithm.values()){
            c.changeAlgorithm(a);
            for(int relay=0;relay<2;relay++){
                key(ui,"F5");
                if(relay==1)key(ui,"F6");
                c.pulse(0);
                c.pulse(1_000_000_000L);
                check(c.model.elapsedMs==0&&c.demo==GameController.Demo.READY,"Freeze");
                key(ui,"E");
                for(int j=1;j<=80;j++){
                    c.pulse(1_000_000_000L+j*20_000_000L);
                    if(out!=null&&j==16&&a==Pathfinder.Algorithm.ASTAR)
                        GameLauncher.writeScreenshot(ui,out.resolve("pulse"+relay+".png"));
                }
                var p=c.lastSwitch();
                check(c.demo==GameController.Demo.REVIEW&&p!=null&&p.before().cost()==(relay==0?26:7)
                    &&p.after().cost()==(relay==0?7:19),"Gate trace");
                check(c.model.elapsedMs==0&&c.model.simulationMs==20,"Clock leaked");
                check(c.model.enemies.get(2).heardDoor==(relay==1),"Door hearing");
                check(java.util.Arrays.equals(p.after().path(),c.model.enemies.get(p.agent()).path),"Accepted route differs");
                for(int[] dims:new int[][]{{940,540},{1366,768},{1920,1080}}){
                    ui.setSize(dims[0],dims[1]);GameLauncher.layoutTree(ui);
                    var img=new java.awt.image.BufferedImage(dims[0],dims[1],1);
                    var graphics=img.createGraphics();ui.printAll(graphics);graphics.dispose();
                    if(out!=null&&relay==1&&a==Pathfinder.Algorithm.ASTAR)
                        javax.imageio.ImageIO.write(img,"png",out.resolve("size-"+dims[0]+".png").toFile());
                }
                if(out!=null&&a==Pathfinder.Algorithm.ASTAR)
                    GameLauncher.writeScreenshot(ui,out.resolve("relay"+relay+".png"));
                key(ui,"ENTER");
                c.pulse(0);c.pulse(100_000_000);
                check(c.demo==GameController.Demo.LIVE&&c.model.elapsedMs==100,"Live");
                key(ui,"R");
                check(c.model.hacks==0&&c.lastSwitch()==null,"Reset");
                key(ui,"L");
                check(c.model.phase==GameModel.Phase.MENU&&campaign.cleared()==0,"Campaign isolation");
                System.out.println("PASS "+a+" relay "+relay+" cost "+p.before().cost()+" -> "+p.after().cost());
            }
        }
        var m=c.model;
        var e=m.enemies.get(0);
        e.cell=m.grid.id(5,5);
        for(int v=0;v<m.grid.size();v++)m.grid.block(v);
        for(int x=5;x<=10;x++)m.grid.unblock(m.grid.id(x,5));
        m.grid.unblock(m.grid.id(5,6));
        m.scanCorridors(e);check(e.facing==0,"Prefer long sightline");
        m.scanCorridors(e);check(e.facing==1,"Cover next corridor");
        ui.disposeSession();
        System.out.println("PASS corridor order, demo controls and clock isolation");
    }
    public static void main(String[] args)throws Exception{
        SwingUtilities.invokeAndWait(()->{
            try{run(args.length==0?null:Path.of(args[0]));}
            catch(Exception ex){throw new RuntimeException(ex);}
        });
    }
}
