import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.nio.file.*;
import java.io.*;
import javax.imageio.ImageIO;

/** V2 behavior tests: no renderer-only assertions as a substitute for game rules. */
public final class GameV2Tests {
    static int checks;
    static Path captureDirectory;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static LevelDefinition fixture(boolean npc,boolean terminals){
        Grid g=new Grid(9,5);
        for(int x=0;x<9;x++){g.block(g.id(x,0));g.block(g.id(x,4));}
        for(int y=0;y<5;y++){g.block(g.id(0,y));g.block(g.id(8,y));}
        int spawn=g.id(1,2),exit=g.id(7,2),core=g.id(6,2),enemy=g.id(7,3);
        int[] gates={g.id(4,1),g.id(4,3)};
        return new LevelDefinition("Test sector",g,spawn,exit,new int[]{core},npc?new int[]{enemy}:new int[0],gates,120000,
            terminals?new LevelDefinition.Terminal[]{new LevelDefinition.Terminal("TEST RELAY",g.id(2,1),gates)}:new LevelDefinition.Terminal[0],
            npc?new int[][]{{enemy,g.id(5,3)}}:new int[0][],terminals?new int[]{gates[0]}:new int[0]);
    }
    static void tick(GameModel m,int direction){m.elapseActiveTime(20);m.tick(20,direction);}
    static void walk(GameModel m,int goal){
        int guard=0;
        while(m.player.cell!=goal&&m.phase==GameModel.Phase.RUNNING){
            int direction=-1;
            if(!m.player.moving()){
                var r=Pathfinder.route(m.grid,m.player.cell,goal,Pathfinder.Algorithm.ASTAR,false);check(r.found(),"Fixture route exists");
                for(int d=0;d<4;d++)if(m.grid.neighbor(m.player.cell,d)==r.path()[1])direction=d;
            }
            tick(m,direction);if(++guard>10000)throw new AssertionError("Walk stalled");
        }
    }
    static void timingAndRules(){
        for(int weight:new int[]{1,4,9}){
            Grid g=new Grid(6,2);g.set(1,weight);
            var c=new GameController(new LevelDefinition("Timing",g,0,5,new int[]{4},new int[0],new int[0],10000));c.startOrRestart();c.pulse(0);c.press(68,0);
            long elapsed=0;while(c.model.player.cell==0&&elapsed<2000){elapsed+=20;c.pulse(elapsed*1_000_000);}
            check(elapsed==120L*weight,"Production controller timing for cost "+weight+": "+elapsed);
            System.out.println("TIMING cost="+weight+" intended="+(120*weight)+"ms observed="+elapsed+"ms");
        }
        for(int weight:new int[]{1,4}){
            Grid g=new Grid(16,1);for(int v=0;v<g.size();v++)g.set(v,weight);
            var c=new GameController(new LevelDefinition("Continuous timing",g,0,15,new int[]{14},new int[0],new int[0],10000));
            c.startOrRestart();c.pulse(0);c.press(68,0);long elapsed=0;
            while(c.model.player.cell<10){elapsed+=50;c.pulse(elapsed*1_000_000);}
            check(elapsed==1200L*weight,"Continuous travel preserves elapsed time under 50ms callbacks");
            System.out.println("CONTINUOUS 10 tiles cost="+weight+" observed="+elapsed+"ms");
        }
        var m=new GameModel(fixture(false,false),1);m.start();int start=m.player.cell;tick(m,2);
        check(m.player.cell==start&&!m.player.moving(),"Wall blocks movement");
        // Walk around the core to visit the locked exit first.
        walk(m,m.grid.id(1,1));walk(m,m.grid.id(7,1));walk(m,m.level.exit);
        check(m.phase==GameModel.Phase.RUNNING&&m.coreCount()==0,"Exit locked without core");
        walk(m,m.level.cores[0]);check(m.score==100&&m.coreCount()==1,"Core gives score once");
        walk(m,m.grid.id(5,2));walk(m,m.level.cores[0]);check(m.score==100,"No duplicate collection");
        walk(m,m.level.exit);check(m.phase==GameModel.Phase.WON,"Win with objectives");int score=m.score;tick(m,2);check(m.score==score,"Terminal state frozen");
        var c=new GameController(fixture(false,false));c.startOrRestart();c.pulse(0);c.press(68,0);c.release(68);c.pulse(20_000_000);
        check(c.model.player.moving(),"Quick tap retained between ticks");c.focusLost();long remaining=c.model.remainingMs;
        c.pulse(20_000_000_000L);check(c.model.remainingMs==remaining&&c.direction()==-1,"Focus pause freezes clock and clears input");
        c.togglePause();c.pulse(30_000_000_000L);c.pulse(30_100_000_000L);check(c.model.remainingMs==remaining-100,"Resume excludes paused time");
        c.model.elapseActiveTime(200000);check(c.model.phase==GameModel.Phase.LOST,"Timeout loses");
        long run=c.model.runId;c.startOrRestart();check(c.model.runId>run&&c.model.health==3&&c.model.hacks==0&&c.model.coreCount()==0,"Restart clears objectives and identity");
        System.out.println("PASS timing, movement, score, win/loss, input buffer, pause and restart");
    }
    static void circuits(){
        var m=new GameModel(fixture(true,true),2);m.start();
        check(!m.hack()&&m.hacks==0,"Cannot hack remotely");walk(m,m.grid.id(2,2));
        int a=m.level.gates[0],b=m.level.gates[1];long rev=m.grid.version();
        var enemy=m.enemies.get(0);enemy.cell=m.grid.id(5,3);enemy.from=enemy.cell;enemy.to=b;enemy.moveDuration=220;
        check(!m.hack(),"Reserved closing gate rejects entire circuit");
        check(!m.grid.walkable(a)&&m.grid.walkable(b)&&m.grid.version()==rev&&m.score==0,"Rejected transaction has no partial side effects");
        enemy.reset();check(m.hack(),"Valid adjacent hack accepted");
        check(m.grid.walkable(a)&&!m.grid.walkable(b)&&m.grid.version()>rev,"Both gates swap and map revision advances");
        check(m.hacks==1&&m.terminalsUsed.cardinality()==1&&m.score==75,"Relay progress and first-use score");
        check(!m.hack()&&m.hacks==1,"Cooldown rejects repeated input");
        while(m.simulationMs<m.hackReadyAt)tick(m,-1);
        check(m.hack()&&m.score==75&&m.terminalsUsed.cardinality()==1,"Repeated relay activation does not farm score");
        var locked=new GameModel(fixture(false,true),3);locked.start();walk(locked,locked.level.cores[0]);walk(locked,locked.level.exit);
        check(locked.phase==GameModel.Phase.RUNNING&&!locked.exitOpen(),"Relay requirement also locks exit");
        walk(locked,locked.grid.id(2,2));check(locked.hack(),"Unlock relay through gameplay");walk(locked,locked.level.exit);check(locked.phase==GameModel.Phase.WON,"Core plus relay wins");
        Grid line=new Grid(6,1);var bridge=new GameModel(new LevelDefinition("Bridge",line,0,5,new int[]{4},new int[0],new int[]{2},10000),4);bridge.start();
        check(!bridge.tryToggleGate(2)&&bridge.grid.walkable(2),"No objective soft-lock from gate change");
        System.out.println("PASS remote rejection, atomic circuit rollback, reserved gate, cooldown, score, relay exit lock and connectivity");
    }
    static void perception(){
        Grid g=new Grid(9,9);int s=g.id(4,4);
        check(PerceptionSystem.sees(g,s,0,g.id(7,4)),"Forward cell visible");
        check(!PerceptionSystem.sees(g,s,0,g.id(1,4)),"Behind cone invisible");
        check(!PerceptionSystem.sees(g,s,0,g.id(5,8)),"Outside cone invisible");
        g.block(g.id(5,4));check(!PerceptionSystem.sees(g,s,0,g.id(7,4)),"Wall occludes vision");
        check(!PerceptionSystem.lineOfSight(g,s,g.id(5,5)),"No peeking through diagonal corner");
        Random random=new Random(45);
        for(int i=0;i<300;i++){
            Grid map=Grid.random(9,9,i,.2,false);int a=random.nextInt(81),b=random.nextInt(81);
            if(map.walkable(a)&&map.walkable(b))check(PerceptionSystem.lineOfSight(map,a,b)==PerceptionSystem.lineOfSight(map,b,a),"LOS symmetry");
        }
        var m=new GameModel(fixture(true,false),5);m.start();m.simulationMs=2100;m.invulnerableUntil=0;
        var e=m.enemies.get(0);e.cell=m.grid.id(5,2);e.clearMove();e.facing=0;m.player.cell=m.grid.id(7,2);
        for(int i=0;i<10;i++)m.tick(20,-1);
        check(e.brain==GameModel.Brain.SUSPICIOUS&&e.suspicion==200,"Detection has a warning interval");
        for(int i=0;i<20;i++)m.tick(20,-1);
        check(e.brain==GameModel.Brain.CHASE&&m.detections==1&&e.lastSeen==m.player.cell,"Sustained visibility enters chase");
        int last=e.lastSeen;m.grid.block(m.grid.id(6,2));m.player.cell=m.grid.id(1,1);
        for(int i=0;i<41;i++)m.tick(20,-1);
        check(e.brain==GameModel.Brain.SEARCH&&e.lastSeen==last&&e.desiredGoal==last,"Lost target searches last seen, not hidden player");
        e.cell=last;e.clearMove();
        for(int i=0;i<125;i++)m.tick(20,-1);
        check(e.brain==GameModel.Brain.RETURN,"Search expires and returns to patrol");
        e.cell=m.level.patrols[0][e.patrolIndex];e.clearMove();m.tick(20,-1);check(e.brain==GameModel.Brain.PATROL,"Arrival resumes patrol");
        var hidden=new GameModel(fixture(true,false),6);hidden.start();hidden.simulationMs=2100;hidden.invulnerableUntil=0;
        var guard=hidden.enemies.get(0);guard.facing=0;hidden.player.cell=hidden.grid.id(1,1);hidden.tick(20,-1);
        var req=hidden.requests().get(0);check(req.goal()==hidden.level.patrols[0][1]&&req.goal()!=hidden.player.cell,"Patrol request cannot read hidden player goal");
        System.out.println("PASS cone, wall/corner occlusion, LOS symmetry, suspicion, chase, last-seen search and return");
    }
    static void ownership(){
        var m=new GameModel(fixture(true,true),7);m.start();m.simulationMs=2100;m.tick(20,-1);
        var q=m.requests().get(0);var r=Pathfinder.route(m.grid,q.source(),q.goal(),q.algorithm(),true);
        walk(m,m.grid.id(2,2));check(m.hack(),"Ownership fixture hack");
        check(!m.apply(q,r),"Stale topology result rejected");
        var fresh=m.requests().get(0);m.changeAlgorithm(Pathfinder.Algorithm.DIJKSTRA);check(!m.apply(fresh,r),"Stale algorithm rejected");
        var next=m.requests().get(0);var scheduler=new GamePathScheduler();scheduler.enqueue(q);scheduler.enqueue(next);
        check(scheduler.pending()==1,"Pending work coalesces per agent");
        for(int i=0;i<100&&scheduler.pending()>0;i++)scheduler.advance(m,.1);
        check(scheduler.pending()==0&&!m.enemies.get(0).pending,"Replacement job completes");
        var other=new GameModel(fixture(true,true),8);other.start();check(!other.apply(next,r),"Old run result rejected");
        m.player.cell=m.enemies.get(0).cell;m.invulnerableUntil=0;m.tick(20,-1);
        check(m.health==2&&m.captures==1&&m.player.cell==m.level.spawn,"Capture resets actors");
        check(m.terminalsUsed.cardinality()==1,"Respawn preserves hacked relay");
        m.enemies.get(0).cell=m.player.cell;m.tick(20,-1);check(m.health==2,"Spawn shield prevents repeated damage");
        var swap=new GameModel(fixture(true,false),9);swap.start();swap.simulationMs=2100;swap.invulnerableUntil=0;
        var actor=swap.enemies.get(0);actor.cell=swap.player.cell+1;actor.from=actor.cell;actor.to=swap.player.cell;actor.moveDuration=220;actor.moveElapsed=40;
        swap.tick(20,0);check(swap.health==2,"Opposite-edge overlap catches unequal-duration actors");
        var blocked=new GameModel(fixture(true,false),10);blocked.start();blocked.simulationMs=2100;
        for(int y=1;y<4;y++)blocked.grid.block(blocked.grid.id(6,y));blocked.tick(20,-1);
        var impossible=blocked.requests().get(0);blocked.apply(impossible,Pathfinder.route(blocked.grid,impossible.source(),impossible.goal(),impossible.algorithm(),true));
        check(blocked.enemies.get(0).trace.cost()==-1&&blocked.requests().isEmpty(),"No-path query backs off until relevant change");
        blocked.grid.unblock(blocked.grid.id(6,2));blocked.invalidatePaths();check(!blocked.requests().isEmpty(),"Graph change wakes unreachable guard");
        System.out.println("PASS result ownership, revision/algorithm/run changes, queue replacement, capture and relay persistence");
    }
    record Objective(int cell,int terminal,int core){}
    static void fullMission(LevelDefinition level){
        for(var algorithm:Pathfinder.Algorithm.values()){
            var c=new GameController(level);c.startOrRestart();c.changeAlgorithm(algorithm);long now=0;int index=0;
            Objective[] objectives={new Objective(level.terminals[0].cell(),0,-1),new Objective(level.cores[2],-1,2),
                new Objective(level.cores[1],-1,1),new Objective(level.terminals[1].cell(),1,-1),new Objective(level.cores[0],-1,0),new Objective(level.exit,-1,-1)};
            StringBuilder replay=new StringBuilder("tick,player_cell,cores,relays,hacks,health,revision,guard0,guard1,guard2\n");
            boolean capturedHack=false,capturedAlert=false,capturedB=false,capturedExit=false;
            boolean rerouted=false;
            for(int tick=0;tick<9000&&c.model.phase==GameModel.Phase.RUNNING;tick++){
                var m=c.model;var objective=objectives[index];
                if((objective.terminal>=0&&m.terminalsUsed.get(objective.terminal))||(objective.core>=0&&m.collected.get(objective.core))){index++;objective=objectives[index];}
                if(!m.player.moving()){
                    for(int key=0;key<4;key++)c.release(key);
                    if(objective.terminal>=0&&m.nearbyTerminal()==objective.terminal){c.interact();}
                    else{
                        Grid safe=m.grid.copy();
                        for(int v=0;v<safe.size();v++)if(safe.walkable(v)&&v!=m.player.cell){
                            int nearest=99;boolean visible=false;
                            for(var e:m.enemies){int at=e.moving()?e.to:e.cell;
                                nearest=Math.min(nearest,Math.abs(safe.x(v)-safe.x(at))+Math.abs(safe.y(v)-safe.y(at)));
                                visible|=PerceptionSystem.sees(m.grid,e.cell,e.facing,v);}
                            if(nearest<=1)safe.block(v);else if(visible||nearest<=3)safe.set(v,9);
                        }
                        var route=Pathfinder.route(safe,m.player.cell,objective.cell,Pathfinder.Algorithm.ASTAR,false);
                        if(!route.found())route=Pathfinder.route(m.grid,m.player.cell,objective.cell,Pathfinder.Algorithm.ASTAR,false);
                        if(route.found()&&route.path().length>1){int next=route.path()[1];for(int d=0;d<4;d++)if(m.grid.neighbor(m.player.cell,d)==next)c.press(d,d);}
                    }
                }
                now+=20_000_000;c.pulse(now);
                replay.append(tick).append(',').append(m.player.cell).append(',').append(m.coreCount()).append(',').append(m.terminalsUsed.cardinality()).append(',')
                    .append(m.hacks).append(',').append(m.health).append(',').append(m.grid.version());
                for(var enemy:m.enemies)replay.append(',').append(enemy.brain);replay.append('\n');
                var change=c.lastSwitch();
                if(!rerouted&&change!=null&&change.agent()==1&&change.before().cost()==26&&change.after().cost()==7){
                    var actual=m.enemies.get(change.agent());
                    if(actual.plannedRevision==m.grid.version()&&Arrays.equals(actual.path,change.after().path())){
                        rerouted=true;
                        System.out.println("LIVE "+algorithm+" A guard 02 route 26 -> 7 verified against accepted patrol plan");
                    }
                }
                if(captureDirectory!=null){
                    if(algorithm==Pathfinder.Algorithm.ASTAR){
                        if(rerouted&&!capturedHack){
                            capture(c,"first-hack.png");c.inspector=true;capture(c,"relay-a.png");c.inspector=false;capturedHack=true;
                        }
                        if(!capturedB&&m.terminalsUsed.get(1)){capture(c,"relay-b.png");capturedB=true;}
                        if(!capturedExit&&m.exitOpen()){capture(c,"exit-open.png");capturedExit=true;}
                    }
                    if(m.detections>0&&!capturedAlert){capture(c,"detection-"+algorithm+".png");capturedAlert=true;}
                }
            }
            var m=c.model;
            System.out.println("MISSION "+algorithm+" "+m.phase+" cores="+m.coreCount()+" relays="+m.terminalsUsed.cardinality()+" hacks="+m.hacks+" detections="+m.detections+" lives="+m.health+" elapsed="+(level.timeLimitMs-m.remainingMs)+"ms");
            check(m.phase==GameModel.Phase.WON,"Full playable mission must be winnable: "+algorithm);
            check(rerouted,"Actual patrol changes after A from normal spawn and inputs");
            check(m.hacks>=2&&m.gateChanges>=4&&m.coreCount()==3,"Mission exercises real hacking and objectives");
            if(captureDirectory!=null){try{Files.writeString(captureDirectory.resolve("mission-"+algorithm+".csv"),replay);}catch(IOException e){throw new UncheckedIOException(e);}
                if(algorithm==Pathfinder.Algorithm.ASTAR)capture(c,"mission-complete.png");}
        }
    }
    static void capture(GameController c,String name){
        try{SwingUtilities.invokeAndWait(()->{try{
            GamePanel panel=new GamePanel(c);panel.setSize(1280,810);
            BufferedImage b=new BufferedImage(1280,810,BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();panel.printAll(g);g.dispose();
            ImageIO.write(b,"png",captureDirectory.resolve(name).toFile());
        }catch(IOException e){throw new UncheckedIOException(e);}});}catch(Exception e){throw new RuntimeException(e);}
    }
    static void soak(LevelDefinition level){
        Random random=new Random(507);var c=new GameController(level);c.startOrRestart();long now=0;int restarts=0;
        for(int i=0;i<30000;i++){
            if(c.model.phase!=GameModel.Phase.RUNNING){c.startOrRestart();restarts++;}
            if(i%11==0){for(int key=0;key<4;key++)c.release(key);int d=random.nextInt(5)-1;if(d>=0)c.press(d,d);}
            if(i%37==0)c.interact();if(i%311==0)c.changeAlgorithm(c.model.algorithm==Pathfinder.Algorithm.ASTAR?Pathfinder.Algorithm.DIJKSTRA:Pathfinder.Algorithm.ASTAR);
            now+=20_000_000;c.pulse(now);var m=c.model;
            check(m.grid.walkable(m.player.cell),"Player occupies wall");
            for(var e:m.enemies){check(m.grid.walkable(e.cell),"Guard occupies wall");if(e.moving())check(m.grid.walkable(e.to),"Guard targets blocked gate");}
            check(c.scheduler.pending()<=m.enemies.size()&&m.health>=0&&m.health<=3,"Bounded scheduler and health");
            check(m.coreCount()<=3&&m.terminalsUsed.cardinality()<=2,"Objective counts bounded");
        }
        System.out.println("PASS 10-minute accelerated simulation, random controls/hacks, AI and restarts="+restarts);
    }
    static void swing()throws Exception{
        SwingUtilities.invokeAndWait(()->{try{
            var shell=new GameShell(LevelLoader.loadDefault());shell.setSize(1280,850);GameLauncher.layoutTree(shell);
            BufferedImage b=new BufferedImage(1280,850,BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();shell.printAll(g);g.dispose();
            Rectangle r=shell.board.primary;shell.board.dispatchEvent(new MouseEvent(shell.board,MouseEvent.MOUSE_PRESSED,0,0,r.x+5,r.y+5,1,false));
            check(shell.controller.model.phase==GameModel.Phase.RUNNING,"Menu mouse action starts game");
            shell.getActionMap().get("press-D").actionPerformed(new ActionEvent(shell,0,"test"));check(shell.controller.direction()==0,"D binding");
            shell.getActionMap().get("release-D").actionPerformed(new ActionEvent(shell,0,"test"));
            shell.pauseButton.doClick();shell.getActionMap().get("P").actionPerformed(new ActionEvent(shell,0,"test"));
            check(shell.controller.model.phase==GameModel.Phase.RUNNING,"P resumes");
            shell.getActionMap().get("P").actionPerformed(new ActionEvent(shell,0,"test"));check(shell.controller.model.phase==GameModel.Phase.RUNNING,"Held P must not auto-toggle repeatedly");
            shell.getActionMap().get("up-P").actionPerformed(new ActionEvent(shell,0,"test"));
            var m=shell.controller.model;m.player.cell=m.grid.id(5,2);shell.controller.pulse(0);
            shell.getActionMap().get("E").actionPerformed(new ActionEvent(shell,0,"test"));shell.controller.pulse(20_000_000);
            check(m.hacks==1,"E binding commits a real relay hack");
            shell.algorithm.setSelectedIndex(1);check(m.algorithm==Pathfinder.Algorithm.DIJKSTRA,"Algorithm control");shell.traceButton.doClick();
            shell.soundButton.doClick();check(shell.controller.muted,"Mute control");shell.motion.doClick();check(shell.controller.reducedMotion,"Reduced motion");
            shell.setSize(1024,700);GameLauncher.layoutTree(shell);g=b.createGraphics();shell.printAll(g);g.dispose();
            shell.startButton.doClick();check(shell.controller.model.hacks==0,"Restart resets circuits");
            shell.disposeSession();check(!shell.timer.isRunning(),"Timer disposed");
        }catch(Exception e){throw new RuntimeException(e);}});
        System.out.println("PASS Swing start click, keyboard actions including E, repeat latch, algorithm, sound/motion toggles, resize, restart and cleanup");
    }
    public static void main(String[] args)throws Exception{
        if(args.length==1){captureDirectory=Path.of(args[0]);Files.createDirectories(captureDirectory);}
        var level=LevelLoader.loadDefault();check(level.terminals.length==2&&level.npcSpawns.length==3,"Bundled mission loads");
        timingAndRules();circuits();perception();ownership();fullMission(level);soak(level);swing();
        GameV3Tests.run(level);
        System.out.println("ALL SECTOR 07 REGRESSION CHECKS PASSED: "+checks);
        System.out.println("Simulation/input-action tests are not native physical keyboard or audio-device verification.");
    }
}
