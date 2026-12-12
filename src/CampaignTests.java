import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;
import static java.nio.charset.StandardCharsets.UTF_8;

/** Exercises production controllers with movement and action inputs. No teleporting in campaign runs. */
public final class CampaignTests {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    // 0..3 cores, 4..6 relays, 7 exit.
    static final int[][] objectives={{4,0,1,7},{4,2,1,5,0,7},{4,0,1,5,2,7},{4,0,1,5,2,7},{4,0,5,1,3,6,2,7}};
    static void move(GameController c){
        GameModel m=c.model;
        if(m.player.moving())return;
        for(int k=0;k<4;k++)c.release(k);
        int target=m.level.exit;
        for(int j:objectives[m.level.stage.ordinal()]){
            if(j==7)break;
            if(j<4){
                if(m.collected.get(j))continue;
                target=m.level.cores[j];break;
            }
            int r=j-4;
            if(m.terminalsUsed.get(r))continue;
            if(m.nearbyTerminal()==r){c.interact();return;}
            target=m.level.terminals[r].cell();break;
        }
        Grid safe=m.grid.copy();
        for(int v=0;v<safe.size();v++)if(safe.walkable(v)&&v!=m.player.cell){
            int nearest=99;boolean visible=false;
            for(var e:m.enemies){
                int at=e.moving()?e.to:e.cell;
                nearest=Math.min(nearest,Math.abs(safe.x(v)-safe.x(at))+Math.abs(safe.y(v)-safe.y(at)));
                visible|=m.systems.sees(e.cell,e.facing,v);
            }
            if(nearest<=1)safe.block(v);
            else if(visible||nearest<=3||m.systems.live(v)||m.systems.watched(v))safe.set(v,9);
        }
        var route=Pathfinder.route(safe,m.player.cell,target,Pathfinder.Algorithm.ASTAR,false);
        if(!route.found())route=Pathfinder.route(m.grid,m.player.cell,target,Pathfinder.Algorithm.ASTAR,false);
        if(route.found()&&route.path().length>1){
            int next=route.path()[1];
            for(int d=0;d<4;d++)if(m.grid.neighbor(m.player.cell,d)==next)c.press(d,d);
        }
    }
    static boolean run(GameController c,int delay,Path evidence)throws Exception{
        var m=c.model;
        boolean finalShot=false;
        c.pulse(0);
        for(int tick=1;tick<=1600&&m.phase==GameModel.Phase.RUNNING;tick++){
            if(tick==delay+2&&m.level.stage==Mission.WAREHOUSE)m.systems.throwLure();
            if(tick>delay)move(c);
            c.pulse(tick*20_000_000L);
            if(evidence!=null&&tick==25)GameV2Tests.capture(c,"stage-"+m.level.stage.number()+".png");
            if(m.level.stage==Mission.FINAL&&m.exitOpen()&&!finalShot){
                check(m.remainingMs<=25000,"Lockdown cap");
                if(evidence!=null)GameV2Tests.capture(c,"lockdown.png");
                finalShot=true;
            }
        }
        if(m.phase!=GameModel.Phase.WON)return false;
        check(m.exitOpen()&&m.player.cell==m.level.exit&&m.hacks>=m.level.terminals.length,"Normal finish");
        if(m.level.stage==Mission.WAREHOUSE)check(m.systems.lures==1,"Used decoy");
        if(m.level.stage==Mission.FINAL)check(finalShot,"Reached lockdown");
        return true;
    }
    static void suite(Path evidence)throws Exception{
        var dir=Files.createTempDirectory("Blackout campaign ");
        var file=dir.resolve("save.properties");
        try{
            for(var a:Pathfinder.Algorithm.values()){
                Files.deleteIfExists(file);
                var campaign=new Campaign(file);var c=new GameController(campaign);
                c.changeAlgorithm(a);c.primary();
                check(c.model.phase==GameModel.Phase.SELECT,"Mission select");
                c.choose(4);c.primary();check(c.model.phase==GameModel.Phase.SELECT,"Cannot start locked stage");
                c.choose(0);c.primary();
                for(int i=0;i<5;i++){
                    check(c.model.phase==GameModel.Phase.RUNNING&&c.model.level.stage.ordinal()==i,"Next stage");
                    int attempt=0;
                    while(!run(c,attempt*10,a==Pathfinder.Algorithm.ASTAR?evidence:null)){
                        if(++attempt>=25)throw new AssertionError("No successful route "+a+" stage "+(i+1));
                        c.startOrRestart();
                    }
                    var m=c.model;
                    System.out.printf("PASS %s %s delay=%dms WON %dms lives=%d stars=%d alarms=%d%n",a,m.level.stage,attempt*200,m.elapsedMs,m.health,m.stars(),m.systems.alarms);
                    var restored=new Campaign(file);
                    check(restored.cleared()==i+1&&restored.stars[i]==m.stars()&&restored.times[i]==m.elapsedMs
                        &&restored.scores[i]==m.score&&!restored.saveError,"Reload saved record");
                    c.primary();
                }
                check(c.model.phase==GameModel.Phase.SELECT&&campaign.cleared()==5,"Campaign complete");
                if(evidence!=null&&a==Pathfinder.Algorithm.ASTAR){
                    SwingUtilities.invokeAndWait(()->{try{
                        var shell=new GameShell(campaign);shell.controller.primary();
                        GameLauncher.writeScreenshot(shell,evidence.resolve("cleared.png"));shell.disposeSession();
                    }catch(Exception ex){throw new RuntimeException(ex);}});
                }
            }
            Files.writeString(file,"training=broken",UTF_8);
            var damaged=new Campaign(file);check(damaged.saveError&&damaged.cleared()==0,"Corrupt save recovery");
        }finally{Files.deleteIfExists(file);Files.deleteIfExists(dir);}
    }
    private static void mechanics()throws Exception{
        for(Mission stage:Mission.values()){
            LevelDefinition level=LevelLoader.load(stage);
            for(int mask=0;mask<1<<level.terminals.length;mask++){
                GameModel test=new GameModel(level,mask);
                for(int i=0;i<level.terminals.length;i++)if((mask&(1<<i))!=0)
                    check(test.toggleCircuit(level.terminals[i].gates()),"Blocked circuit "+stage);
                boolean[] reachable=LevelDefinition.reachable(test.grid,level.spawn);
                for(int v=0;v<reachable.length;v++)if(test.grid.walkable(v))check(reachable[v],"Isolated cell "+stage);
            }
        }
        GameModel w=new GameModel(LevelLoader.load(Mission.WAREHOUSE),1);w.start();
        int shadow=w.grid.id(2,6);
        check(w.systems.hidden(w.grid.id(2,4),shadow)&&!w.systems.hidden(w.grid.id(2,5),shadow),"Cover and adjacency");
        w.player.cell=w.grid.id(2,11);w.player.clearMove();w.player.facing=3;
        w.systems.throwLure();w.systems.throwLure();
        check(w.systems.lures==1&&w.systems.lure==w.grid.id(2,9),"Cooldown and wall stop");
        check(w.enemies.stream().anyMatch(e->e.brain==GameModel.Brain.INVESTIGATE&&e.noise==w.systems.lure),"Lure heard");
        GameModel s=new GameModel(LevelLoader.load(Mission.SECURITY),2);s.start();s.simulationMs=2100;
        s.player.cell=s.level.beams[0][0];
        long time=s.remainingMs;s.systems.sensors(20);s.systems.sensors(20);
        check(s.remainingMs==time-5000&&s.systems.alarms==1,"Laser only once per contact");
        check(s.enemies.stream().filter(e->e.radio).count()==2,"Two radio responders");
        s.player.cell=s.level.cameras[0];s.systems.exposure=0;
        for(int i=0;i<19;i++)s.systems.sensors(20);
        check(s.systems.alarms==1,"Camera warning");
        s.systems.sensors(20);check(s.systems.alarms==2,"Camera reports sustained contact");
        s.player.cell=s.level.terminals[0].cell();
        check(s.hack()&&s.systems.offline()&&!s.systems.live(s.level.beams[0][0]),"First relay cuts sensors");
        s.simulationMs+=3000;
        check(s.hack()&&!s.systems.offline(),"No infinite safe time on repeat");
        System.out.println("PASS all gate combinations, shade, lure, laser penalty, camera delay, radio and timed shutdown");
    }
    public static void main(String[] args)throws Exception{
        Path out=args.length==0?null:Path.of(args[0]);if(out!=null)Files.createDirectories(out);
        GameV2Tests.captureDirectory=out;
        mechanics();
        suite(out);
        System.out.println("PASS 5 missions x 2 planners, progression, stars, records, save reload and damaged file");
    }
}
