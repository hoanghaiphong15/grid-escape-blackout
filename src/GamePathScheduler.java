import java.util.*;

/** One active resumable search; bounded by the number of NPCs, not repaint count. */
public final class GamePathScheduler {
    private final ArrayDeque<GameModel.Request> queue=new ArrayDeque<>();
    private final Set<Integer> queued=new HashSet<>();
    private GameModel.Request active;
    private Pathfinder.Search search;
    private long activeStarted;
    public long completed,overruns;
    public double lastFrameMs,lastRouteWallMs;
    public int pending(){return queue.size()+(active==null?0:1);}
    public void clear(){queue.clear();queued.clear();active=null;search=null;}
    public void enqueue(GameModel.Request q){
        if(active!=null&&active.agentId()==q.agentId()){
            if(active.equals(q))return;
            active=null;search=null;
        }
        queue.removeIf(old->old.agentId()==q.agentId());queued.add(q.agentId());
        queue.add(q);
    }
    public void advance(GameModel model,double budgetMs){
        if(!Double.isFinite(budgetMs)||budgetMs<=0||budgetMs>100)throw new IllegalArgumentException("Invalid planning budget");
        if(model.phase!=GameModel.Phase.RUNNING)return;
        long begin=System.nanoTime(),budget=(long)(budgetMs*1e6),deadline=begin+budget;
        if(active!=null&&!valid(model,active)){active=null;search=null;}
        while(System.nanoTime()<deadline){
            if(active==null){
                if(queue.isEmpty())break;
                var q=queue.remove();queued.remove(q.agentId());
                if(!valid(model,q))continue;
                active=q;activeStarted=System.nanoTime();
                search=new Pathfinder.Search(model.grid,q.source(),q.goal(),q.algorithm(),q.agentId()==0);
            }
            if(!search.done())search.step(64,deadline);
            if(search.done()){
                model.apply(active,search.result());completed++;lastRouteWallMs=(System.nanoTime()-activeStarted)/1e6;
                active=null;search=null;
            }
        }
        lastFrameMs=(System.nanoTime()-begin)/1e6;if(lastFrameMs>budgetMs)overruns++;
    }
    private boolean valid(GameModel m,GameModel.Request q){
        if(q.runId()!=m.runId||q.revision()!=m.grid.version()||q.algorithm()!=m.algorithm||q.agentId()<0||q.agentId()>=m.enemies.size())return false;
        GameModel.Actor e=m.enemies.get(q.agentId());return e.pending&&e.requestId==q.requestId()&&e.cell==q.source()&&!e.moving();
    }
}
