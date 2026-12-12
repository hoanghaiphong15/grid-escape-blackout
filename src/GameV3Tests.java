import java.util.*;
import javax.swing.SwingUtilities;

/** Focused v0.3 checks, invoked by the existing GameV2Tests CLI and CI workflow. */
final class GameV3Tests {
    private static void check(boolean ok,String why){GameV2Tests.check(ok,why);}
    private static void drain(GameController c,long now){
        for(int i=0;i<80&&(c.scheduler.pending()>0||c.comparison!=null&&!c.comparison.done());i++)c.pulse(now);
        check(c.scheduler.pending()==0,"No guard starvation");
    }
    private static GameController atRelay(LevelDefinition level,int i,Pathfinder.Algorithm algorithm){
        var c=new GameController(level);c.startOrRestart();c.changeAlgorithm(algorithm);
        var m=c.model;
        m.player.cell=i==0?m.grid.id(5,2):m.grid.id(17,14);m.player.clearMove();
        c.pulse(0);c.pulse(20_000_000);drain(c,20_000_000);
        return c;
    }
    private static void trace(LevelDefinition level,int relay,Pathfinder.Algorithm algorithm){
        var c=atRelay(level,relay,algorithm);var m=c.model;
        var guard=m.enemies.get(1-relay);int[] prior=guard.path.clone();
        c.interact();c.pulse(40_000_000);drain(c,40_000_000);
        var p=c.lastSwitch();check(p!=null&&p.agent()==guard.id&&p.changed(),"Switch selects changed guard");
        check(Arrays.equals(prior,p.before().path())&&Arrays.equals(guard.path,p.after().path()),"Same source and goal, real plans");
        check(p.before().cost()==(relay==0?26:7)&&p.after().cost()==(relay==0?7:19),"Known map regression");
        check(Pathfinder.pathCost(m.grid,guard.path,p.from(),p.goal())==p.after().cost(),"Replacement is valid");
        check(c.selected()==guard.id,"Auto inspection selects correct guard");
        if(relay==1){
            var scout=m.enemies.get(2);
            check(scout.brain==GameModel.Brain.INVESTIGATE&&scout.heardDoor
                &&scout.desiredGoal==m.grid.id(15,8)&&scout.lastSeen==-1,"Sentry investigates motor, no hidden tracking");
            if(algorithm==Pathfinder.Algorithm.ASTAR&&GameV2Tests.captureDirectory!=null){
                c.inspector=true;GameV2Tests.capture(c,"relay-b-fixture.png");
            }
        }else check(m.enemies.get(2).brain==GameModel.Brain.PATROL,"Out of hearing range");
        c.togglePause();c.pulse(500_000_000);check(c.lastSwitch()==p,"Paused comparison preserved");c.togglePause();
        c.changeAlgorithm(algorithm==Pathfinder.Algorithm.ASTAR?Pathfinder.Algorithm.DIJKSTRA:Pathfinder.Algorithm.ASTAR);
        check(c.lastSwitch()==null&&c.comparison==null,"Algorithm invalidates comparison");
        c.startOrRestart();check(c.lastSwitch()==null&&c.model.hacks==0,"Restart clears comparison");
        System.out.println("SWITCH "+algorithm+" "+(char)('A'+relay)+" guard="+(guard.id+1)+" cost="+p.before().cost()+" -> "+p.after().cost());
    }
    private static void topology(LevelDefinition level){
        for(int mask=0;mask<4;mask++)for(int k=0;k<2;k++){
            GameModel m=new GameModel(level,mask);m.start();
            for(int i=0;i<2;i++)if((mask&(1<<i))!=0)check(m.toggleCircuit(level.terminals[i].gates()),"Reach configuration");
            int[] gates=level.terminals[k].gates();
            var initial=m.grid.copy();
            check(m.toggleCircuit(gates),"Switch allowed");var seen=LevelDefinition.reachable(m.grid,m.player.cell);
            for(int v=0;v<m.grid.size();v++)if(m.grid.walkable(v))check(seen[v],"No unreachable floor");
            for(int v:gates)check(initial.walkable(v)!=m.grid.walkable(v),"Both gates change");
        }
    }
    private static void busy(LevelDefinition level)throws Exception{
        var c=atRelay(level,0,Pathfinder.Algorithm.ASTAR);var m=c.model;var guard=m.enemies.get(1);
        guard.cell=m.grid.id(8,8);guard.from=guard.cell;guard.to=m.grid.id(7,8);guard.moveDuration=220;
        long rev=m.grid.version();c.interact();c.pulse(40_000_000);
        check(m.hackStatus==GameModel.HackStatus.BUSY&&m.blockedGate==guard.to,"Reserved cell identified");
        check(m.score==0&&m.hackReadyAt==0&&m.grid.version()==rev&&c.lastSwitch()==null,"No progress on failure");
        SwingUtilities.invokeAndWait(()->check(new GamePanel(c).feedback(m).contains("busy"),"Failure outranks E hint"));
        if(GameV2Tests.captureDirectory!=null)GameV2Tests.capture(c,"busy-fixture.png");
        guard.reset();c.interact();c.pulse(60_000_000);
        check(m.hackStatus==GameModel.HackStatus.SUCCESS&&m.blockedGate<0,"Busy clears on successful retry");
        c.interact();c.pulse(80_000_000);check(m.hackStatus==GameModel.HackStatus.CHARGING&&m.hacks==1,"Cooldown no duplicate");
    }
    private static void glimpse(){
        var m=new GameModel(GameV2Tests.fixture(true,false),100);m.start();m.invulnerableUntil=0;
        var guard=m.enemies.get(0);guard.cell=m.grid.id(5,2);guard.facing=0;m.player.cell=m.grid.id(7,2);
        for(int i=0;i<12;i++)m.tick(20,-1);
        int sight=m.player.cell;m.grid.block(m.grid.id(6,2));m.player.cell=m.grid.id(1,1);
        for(int i=0;i<8;i++)m.tick(20,-1);
        check(guard.brain==GameModel.Brain.INVESTIGATE&&!guard.heardDoor&&guard.desiredGoal==sight,"Check glimpse, not hidden position");
        for(int i=0;i<140;i++)m.tick(20,-1);
        check(guard.brain!=GameModel.Brain.INVESTIGATE,"Investigation expires");
        m.elapseActiveTime(m.remainingMs);check(m.phase==GameModel.Phase.LOST&&!m.ghost(),"Timeout never grants Ghost");
        m.phase=GameModel.Phase.WON;check(m.ghost(),"Clean extraction awards Ghost");
        m.captures=1;check(!m.ghost(),"Capture prevents Ghost");m.captures=0;m.detections=1;check(!m.ghost(),"Detection prevents Ghost");
    }
    static void run(LevelDefinition level)throws Exception{
        for(var a:Pathfinder.Algorithm.values())for(int relay=0;relay<2;relay++)trace(level,relay,a);
        topology(level);busy(level);glimpse();
        System.out.println("PASS eight circuit transitions, occupancy feedback, trace ownership, sound, glimpses and Ghost rules");
    }
}
