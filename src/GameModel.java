import java.util.*;

/** Deterministic game rules and perception. Caller owns state and supplies simulation time. */
public final class GameModel {
    public enum Phase { MENU, RUNNING, PAUSED, WON, LOST }
    public enum Brain { PATROL, SUSPICIOUS, CHASE, SEARCH, RETURN }
    public enum Event { NONE, CORE, HACK, BLOCKED, DETECTED, HIT, WIN, LOSE }
    public static final int PLAYER_STEP_MS=120,NPC_STEP_MS=220;
    public static final long INVULNERABLE_MS=1500,HACK_COOLDOWN_MS=1200;
    public static final class Actor {
        final int id,spawn;
        int cell,from,to,facing,patrolIndex,lastSeen=-1,desiredGoal=-1;
        long moveElapsed,moveDuration,requestId,plannedRevision=-1,resultTime;
        long suspicion,lastSeenAt,searchUntil,lastTurn;
        boolean pending,visiblePlayer;
        Brain brain=Brain.PATROL;
        int plannedGoal=-1,pathIndex;
        int[] path=new int[0];
        Pathfinder.Result trace;
        Actor(int id,int spawn){this.id=id;this.spawn=spawn;cell=from=to=spawn;facing=id==0?3:id==1?2:0;}
        boolean moving(){return moveDuration>0;}
        double progress(){return moving()?Math.min(1,(double)moveElapsed/moveDuration):1;}
        void clearMove(){from=to=cell;moveElapsed=moveDuration=0;}
        void clearPath(){path=new int[0];pathIndex=0;pending=false;trace=null;plannedGoal=-1;plannedRevision=-1;requestId++;}
        void reset(){cell=spawn;clearMove();clearPath();brain=Brain.PATROL;patrolIndex=0;lastSeen=-1;desiredGoal=-1;suspicion=lastSeenAt=searchUntil=lastTurn=0;visiblePlayer=false;facing=id==0?3:id==1?2:0;}
    }
    public record Request(long runId,long requestId,long revision,int agentId,int source,int goal,Pathfinder.Algorithm algorithm) {}
    final LevelDefinition level;
    final Grid grid;
    final Actor player;
    final List<Actor> enemies=new ArrayList<>();
    final BitSet collected=new BitSet(),terminalsUsed=new BitSet();
    final long runId;
    Phase phase=Phase.MENU;
    Pathfinder.Algorithm algorithm=Pathfinder.Algorithm.ASTAR;
    long remainingMs,simulationMs,invulnerableUntil=2000,requestSequence,hackReadyAt,eventSequence,eventAt;
    int health=3,score,captures,gateChanges,staleDiscarded,hacks,detections,eventCell;
    Event event=Event.NONE;
    String message="Find RELAY A. Stand beside it and press E to reroute the gates.";
    long messageUntil=7000;
    public GameModel(LevelDefinition level,long runId){
        this.level=Objects.requireNonNull(level);this.runId=runId;grid=level.terrain.copy();
        for(int v:level.initiallyClosed)grid.block(v);
        player=new Actor(-1,level.spawn);for(int i=0;i<level.npcSpawns.length;i++)enemies.add(new Actor(i,level.npcSpawns[i]));
        remainingMs=level.timeLimitMs;
    }
    public void start(){if(phase==Phase.MENU)phase=Phase.RUNNING;}
    public void pause(){if(phase==Phase.RUNNING)phase=Phase.PAUSED;}
    public void resume(){if(phase==Phase.PAUSED)phase=Phase.RUNNING;}
    public void elapseActiveTime(long millis){
        if(millis<0)throw new IllegalArgumentException("Negative time");if(phase!=Phase.RUNNING)return;
        remainingMs=Math.max(0,remainingMs-millis);
        if(remainingMs==0){phase=Phase.LOST;message="Lockdown complete. The extraction window closed.";emit(Event.LOSE,player.cell);}
    }
    public int coreCount(){return collected.cardinality();}
    public boolean exitOpen(){return coreCount()==level.cores.length&&terminalsUsed.cardinality()==level.terminals.length;}
    public boolean protectedNow(){return simulationMs<invulnerableUntil;}
    public void changeAlgorithm(Pathfinder.Algorithm a){if(a!=algorithm){algorithm=Objects.requireNonNull(a);invalidatePaths();}}
    public void invalidatePaths(){for(Actor e:enemies)e.clearPath();}
    public void tick(long millis,int direction){
        if(millis<=0||millis>100)throw new IllegalArgumentException("Simulation tick must be 1..100 ms");if(phase!=Phase.RUNNING)return;
        simulationMs+=millis;
        for(Actor e:enemies)updateBrain(e,millis);
        if(!player.moving()&&direction>=0&&direction<4)beginMove(player,grid.neighbor(player.cell,direction),PLAYER_STEP_MS);
        if(simulationMs>=700)for(Actor e:enemies){
            if(e.brain!=Brain.SUSPICIOUS&&!e.moving()&&!e.pending&&e.pathIndex+1<e.path.length&&e.plannedRevision==grid.version()){
                int n=e.path[e.pathIndex+1];if(beginMove(e,n,NPC_STEP_MS))e.pathIndex++;else e.clearPath();
            }
        }
        if(!protectedNow()&&touching()){capture();return;}
        advance(player,millis);for(Actor e:enemies)advance(e,millis);
        if(!protectedNow()&&touching()){capture();return;}
        if(!player.moving()){
            for(int i=0;i<level.cores.length;i++)if(player.cell==level.cores[i]&&!collected.get(i)){
                collected.set(i);score+=100;emit(Event.CORE,player.cell);
                notice(coreCount()==level.cores.length?"All data secured. Activate both relays, then reach EXTRACTION.":"Data core recovered. Stay out of the amber vision zones.");
            }
            if(player.cell==level.exit&&exitOpen()){
                phase=Phase.WON;score+=500+(int)(remainingMs/1000);message="Data recovered. Blackout protocol defeated.";emit(Event.WIN,player.cell);
            }
        }
    }
    void updateBrain(Actor e,long millis){
        e.visiblePlayer=!protectedNow()&&PerceptionSystem.sees(grid,e.cell,e.facing,player.cell);
        if(e.visiblePlayer){
            e.lastSeen=player.cell;e.lastSeenAt=simulationMs;
            if(e.brain!=Brain.CHASE&&e.brain!=Brain.SUSPICIOUS){setBrain(e,Brain.SUSPICIOUS);e.suspicion=0;}
            if(e.brain==Brain.SUSPICIOUS){
                e.suspicion=Math.min(600,e.suspicion+millis);
                if(e.suspicion>=600){setBrain(e,Brain.CHASE);detections++;emit(Event.DETECTED,e.cell);notice("Detected! Break line of sight. Guards search your last seen position.");}
            }
        }else if(e.brain==Brain.SUSPICIOUS){
            e.suspicion=Math.max(0,e.suspicion-2*millis);
            if(e.suspicion==0)setBrain(e,Brain.PATROL);
        }else if(e.brain==Brain.CHASE&&simulationMs-e.lastSeenAt>=800){setBrain(e,Brain.SEARCH);e.searchUntil=0;}
        if(e.brain==Brain.PATROL){
            int[] route=level.patrols[e.id];
            if(e.cell==route[e.patrolIndex]&&!e.moving()){
                if(route.length>1)e.patrolIndex=(e.patrolIndex+1)%route.length;
                else if(simulationMs-e.lastTurn>1100){e.facing=(e.facing+1)%4;e.lastTurn=simulationMs;}
            }
            e.desiredGoal=route[e.patrolIndex];
        }else if(e.brain==Brain.SUSPICIOUS){e.desiredGoal=e.cell;}
        else if(e.brain==Brain.CHASE){e.desiredGoal=e.lastSeen;}
        else if(e.brain==Brain.SEARCH){
            e.desiredGoal=e.lastSeen;
            if(e.cell==e.lastSeen&&!e.moving()){
                if(e.searchUntil==0)e.searchUntil=simulationMs+2400;
                if(simulationMs-e.lastTurn>=450){e.facing=(e.facing+1)%4;e.lastTurn=simulationMs;}
                if(simulationMs>=e.searchUntil)setBrain(e,Brain.RETURN);
            }else if(e.trace!=null&&!e.trace.found()&&e.plannedGoal==e.lastSeen){setBrain(e,Brain.RETURN);}
        }
        if(e.brain==Brain.RETURN){
            e.desiredGoal=level.patrols[e.id][e.patrolIndex];
            if(e.cell==e.desiredGoal&&!e.moving())setBrain(e,Brain.PATROL);
        }
    }
    private void setBrain(Actor e,Brain next){if(e.brain!=next){e.brain=next;e.clearPath();}}
    private boolean beginMove(Actor a,int next,int base){
        if(next<0||!grid.walkable(next))return false;
        if(Math.abs(grid.x(a.cell)-grid.x(next))+Math.abs(grid.y(a.cell)-grid.y(next))!=1)return false;
        int dx=grid.x(next)-grid.x(a.cell),dy=grid.y(next)-grid.y(a.cell);a.facing=dx>0?0:dy>0?1:dx<0?2:3;
        a.from=a.cell;a.to=next;a.moveElapsed=0;a.moveDuration=(long)base*grid.weight(next);return true;
    }
    private void advance(Actor a,long millis){if(a.moving()){a.moveElapsed+=millis;if(a.moveElapsed>=a.moveDuration){a.cell=a.to;a.clearMove();}}}
    private boolean touching(){for(Actor e:enemies){if(player.cell==e.cell)return true;
        if(player.moving()&&e.moving()&&player.from==e.to&&player.to==e.from)return true;}return false;}
    private void capture(){
        health--;captures++;emit(Event.HIT,player.cell);
        if(health<=0){phase=Phase.LOST;message="Signal lost. The facility reclaimed the data.";emit(Event.LOSE,player.cell);return;}
        player.reset();for(Actor e:enemies)e.reset();invulnerableUntil=simulationMs+INVULNERABLE_MS;
        notice("Reconnected at entry. Cores and activated relays are preserved.");
    }
    void notice(String text){message=text;messageUntil=simulationMs+4000;}
    void emit(Event next,int cell){event=next;eventCell=cell;eventAt=simulationMs;eventSequence++;}
    public int nearbyTerminal(){
        for(int i=0;i<level.terminals.length;i++)if(Math.abs(grid.x(player.cell)-grid.x(level.terminals[i].cell()))+
            Math.abs(grid.y(player.cell)-grid.y(level.terminals[i].cell()))<=1)return i;
        return -1;
    }
    public boolean hack(){
        if(phase!=Phase.RUNNING)return false;int index=nearbyTerminal();
        if(player.moving()||index<0){notice("Stand beside a relay terminal, then press E.");return false;}
        if(simulationMs<hackReadyAt){notice("Relay is recharging. Try again in a moment.");return false;}
        if(!toggleCircuit(level.terminals[index].gates())){emit(Event.BLOCKED,level.terminals[index].cell());notice("Circuit busy: a gate is occupied or would trap the objectives.");return false;}
        if(!terminalsUsed.get(index)){terminalsUsed.set(index);score+=75;}
        hacks++;hackReadyAt=simulationMs+HACK_COOLDOWN_MS;emit(Event.HACK,level.terminals[index].cell());
        notice(level.terminals[index].name()+" rerouted. Cyan gates open; amber gates sealed. Guards must replan.");return true;
    }
    /** All gates in one circuit are validated on a proposal and committed atomically. */
    boolean toggleCircuit(int[] gates){
        Grid proposal=grid.copy();
        for(int v:gates){
            if(Arrays.stream(level.gates).noneMatch(g->g==v))throw new IllegalArgumentException("Not a gate");
            if(grid.walkable(v)){
                if(reserved(player,v))return false;for(Actor e:enemies)if(reserved(e,v))return false;
                proposal.block(v);
            }else proposal.unblock(v);
        }
        boolean[] reachable=LevelDefinition.reachable(proposal,player.cell);
        if(!reachable[level.spawn]||!reachable[level.exit])return false;
        for(int i=0;i<level.cores.length;i++)if(!collected.get(i)&&!reachable[level.cores[i]])return false;
        for(var terminal:level.terminals)if(!reachable[terminal.cell()])return false;
        for(int[] route:level.patrols)for(int v:route)if(!reachable[v])return false;
        for(int v:gates)grid.set(v,proposal.weight(v));
        invalidatePaths();gateChanges+=gates.length;return true;
    }
    public boolean tryToggleGate(int cell){return toggleCircuit(new int[]{cell});}
    private boolean reserved(Actor a,int v){return a.cell==v||(a.moving()&&a.to==v);}
    public List<Request> requests(){
        if(phase!=Phase.RUNNING||simulationMs<700)return List.of();List<Request> requests=new ArrayList<>();
        for(Actor e:enemies){
            if(e.moving()||e.pending||e.brain==Brain.SUSPICIOUS||e.desiredGoal<0||e.desiredGoal==e.cell)continue;
            boolean needs=e.plannedRevision!=grid.version()||e.plannedGoal<0||
                (e.plannedGoal!=e.desiredGoal&&(e.pathIndex>=1||e.path.length<=1));
            if(!needs)continue;
            e.pending=true;e.requestId=++requestSequence;
            requests.add(new Request(runId,e.requestId,grid.version(),e.id,e.cell,e.desiredGoal,algorithm));
        }return requests;
    }
    public boolean apply(Request q,Pathfinder.Result result){
        if(q.agentId()<0||q.agentId()>=enemies.size()){staleDiscarded++;return false;}Actor e=enemies.get(q.agentId());
        if(phase!=Phase.RUNNING||q.runId()!=runId||q.requestId()!=e.requestId||!e.pending||
            q.revision()!=grid.version()||q.algorithm()!=algorithm||q.source()!=e.cell||e.moving()){
            staleDiscarded++;return false;
        }
        if(result.found()&&Pathfinder.pathCost(grid,result.path(),q.source(),q.goal())!=result.cost())throw new IllegalArgumentException("Invalid planner result");
        e.pending=false;e.path=result.path().clone();e.pathIndex=0;e.plannedGoal=q.goal();e.plannedRevision=q.revision();
        e.trace=result;e.resultTime=simulationMs;return true;
    }
}
