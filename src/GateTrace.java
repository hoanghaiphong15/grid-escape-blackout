import java.util.*;

/** A bounded, read-only comparison of routes at the instant E was pressed. */
final class GateTrace {
    record Pair(int agent,int from,int goal,Pathfinder.Result before,Pathfinder.Result after) {
        long delta(){return after.cost()-before.cost();}
        boolean changed(){return !Arrays.equals(before.path(),after.path());}
    }
    private record Query(int agent,int from,int goal){}
    private final ArrayDeque<Query> jobs=new ArrayDeque<>();
    private final Grid before;
    private Grid after;
    private final long run;
    private final int hack;
    private final Pathfinder.Algorithm algorithm;
    private Pathfinder.Search work;
    private Pathfinder.Result old;
    Pair best;
    int relay;
    GateTrace(GameModel m){
        before=m.grid.copy();run=m.runId;hack=m.hacks+1;algorithm=m.algorithm;
        for(var e:m.enemies){
            int from=e.moving()?e.to:e.cell;
            if(e.desiredGoal>=0&&e.desiredGoal!=from)
                jobs.add(new Query(e.id,from,e.desiredGoal));
        }
    }
    void committed(GameModel m){after=m.grid.copy();relay=m.lastRelay;}
    boolean valid(GameModel m){
        return after!=null&&run==m.runId&&hack==m.hacks&&after.version()==m.grid.version()&&algorithm==m.algorithm;
    }
    boolean done(){return jobs.isEmpty();}
    long oldRevision(){return before.version();}
    void advance(GameModel m){
        if(!valid(m))return;
        long end=System.nanoTime()+700_000;
        while(!jobs.isEmpty()&&System.nanoTime()<end){
            var q=jobs.peek();
            if(work==null)work=new Pathfinder.Search(old==null?before:after,q.from,q.goal,algorithm,false);
            if(!work.done())work.step(32,end);
            if(!work.done())return;
            var result=work.result();work=null;
            if(old==null){old=result;continue;}
            if(old.found()&&result.found()){
                Pair candidate=new Pair(q.agent,q.from,q.goal,old,result);
                if(candidate.changed()&&(best==null||Math.abs(candidate.delta())>Math.abs(best.delta())))best=candidate;
            }
            old=null;jobs.remove();
        }
    }
}
