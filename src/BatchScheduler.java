import java.util.*;

/** FIFO, one active resumable search. Frame deadlines are soft, measured and reported. */
public final class BatchScheduler {
    public record Query(int start,int goal) {}
    public record Frame(int number,int completed,int pending,long elapsedNanos,boolean overBudget) {}
    public final List<Query> queries;
    public final List<Pathfinder.Result> results=new ArrayList<>();
    private final Grid grid;
    private final long version;
    private final Pathfinder.Algorithm algorithm;
    private Pathfinder.Search active;
    private int frames,overruns;
    public BatchScheduler(Grid g,List<Query> queries,Pathfinder.Algorithm a) {
        if(queries.isEmpty())throw new IllegalArgumentException("Need at least one query");
        this.grid=g;version=g.version();this.queries=List.copyOf(queries);algorithm=Objects.requireNonNull(a);
        for(Query q:queries){g.weight(q.start);g.weight(q.goal);}
    }
    public boolean done(){return results.size()==queries.size();}
    public int overruns(){return overruns;}
    public Frame advanceFrame(double budgetMs) {
        if(!Double.isFinite(budgetMs)||budgetMs<=0||budgetMs>1000) throw new IllegalArgumentException("Budget must be (0,1000] ms");
        if(grid.version()!=version)throw new IllegalStateException("Map changed: cancel batch and replan");
        long before=System.nanoTime(),budget=(long)(budgetMs*1_000_000),deadline=before+budget;
        int previous=results.size();
        while(!done()&&System.nanoTime()<deadline) {
            if(active==null) {
                Query q=queries.get(results.size());active=new Pathfinder.Search(grid,q.start,q.goal,algorithm,false);
            }
            if(!active.done())active.step(64,deadline);
            if(active.done()){results.add(active.result());active=null;}
        }
        long elapsed=System.nanoTime()-before;boolean over=elapsed>budget;if(over)overruns++;
        return new Frame(++frames,results.size()-previous,queries.size()-results.size(),elapsed,over);
    }
}
