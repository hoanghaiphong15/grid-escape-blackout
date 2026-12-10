import java.nio.file.*;
import java.util.*;

/** Dependency-free test harness. Throws on failure; does not depend on -ea. */
public final class ProjectTests {
    private static int checks;
    private static void check(boolean condition,String message){checks++;if(!condition)throw new AssertionError(message);}
    private static void rejects(Runnable r,String label){try{r.run();}catch(IllegalArgumentException|IllegalStateException e){checks++;return;}throw new AssertionError(label);}
    /** Independent Bellman-Ford oracle, no priority queue and no Pathfinder calls. */
    static long oracle(Grid g,int s,int t){
        if(!g.walkable(s)||!g.walkable(t))return -1;
        long[] d=new long[g.size()];Arrays.fill(d,Long.MAX_VALUE);d[s]=0;
        for(int k=1;k<g.size();k++){
            boolean change=false;
            for(int v=0;v<g.size();v++)if(g.walkable(v)&&d[v]!=Long.MAX_VALUE){
                int x=v%g.width,y=v/g.width;
                int[] ns={x+1<g.width?v+1:-1,y+1<g.height?v+g.width:-1,x>0?v-1:-1,y>0?v-g.width:-1};
                for(int u:ns)if(u>=0&&g.walkable(u)&&d[u]>d[v]+g.weight(u)){d[u]=d[v]+g.weight(u);change=true;}
            }
            if(!change)break;
        }return d[t]==Long.MAX_VALUE?-1:d[t];
    }
    private static void verify(Grid g,int s,int t,long expected){
        for(var a:Pathfinder.Algorithm.values()){
            var r=Pathfinder.route(g,s,t,a,true);
            check(r.cost()==expected,a+" cost expected "+expected+" got "+r.cost());
            check(r.found()==(expected>=0),"found state");
            check(r.expansionOrder().length==r.expanded(),"trace count");
            if(r.found())check(Pathfinder.pathCost(g,r.path(),s,t)==expected,"valid path");
            else check(r.path().length==0,"no path must have no cells");
            var again=Pathfinder.route(g,s,t,a,true);check(Arrays.equals(r.path(),again.path()),"deterministic ties");
        }
    }
    public static void main(String[] args)throws Exception{
        System.out.println("A09 correctness suite | Java "+System.getProperty("java.version"));
        Grid detour=new Grid(5,2);verify(detour,0,4,4);detour.block(2);verify(detour,0,4,6);
        detour.unblock(2);verify(detour,0,4,4);System.out.println("PASS catalog detour, block/unblock");
        Grid weighted=new Grid(5,3);for(int x=1;x<4;x++)weighted.set(weighted.id(x,1),9);
        verify(weighted,5,9,6);verify(weighted,5,5,0);
        Grid blocked=new Grid(3,3);for(int y=0;y<3;y++)blocked.block(blocked.id(1,y));verify(blocked,0,8,-1);
        blocked.block(0);verify(blocked,0,0,-1);verify(new Grid(1,1),0,0,0);
        System.out.println("PASS weighted detour, no path, source=goal, blocked source, singleton");
        Random random=new Random(9009);
        for(int test=0;test<300;test++){
            int w=2+random.nextInt(11),h=2+random.nextInt(11);Grid g=Grid.random(w,h,test,0.25,true);
            int s=random.nextInt(g.size()),t=random.nextInt(g.size());verify(g,s,t,oracle(g,s,t));
        }
        System.out.println("PASS 300 seeded random grids against independent Bellman-Ford");
        Grid changing=Grid.random(12,12,7,0.15,true);
        for(int i=0;i<100;i++){int cell=1+random.nextInt(changing.size()-2);changing.set(cell,random.nextInt(10));verify(changing,0,changing.size()-1,oracle(changing,0,changing.size()-1));}
        System.out.println("PASS 100 consecutive obstacle/terrain changes");
        Grid stale=new Grid(8,8);var old=new Pathfinder.Search(stale,0,63,Pathfinder.Algorithm.ASTAR,false);stale.block(1);rejects(()->old.step(64,Long.MAX_VALUE),"stale search accepted");
        rejects(()->new Grid(0,10),"zero dimension");rejects(()->stale.set(0,-1),"negative cost");rejects(()->stale.set(0,10),"large cost");
        rejects(()->Pathfinder.route(stale,-1,63,Pathfinder.Algorithm.ASTAR,false),"bad endpoint");
        var resumed=new Pathfinder.Search(stale,0,63,Pathfinder.Algorithm.ASTAR,true);int iterations=0;
        while(!resumed.done()){resumed.step(1,Long.MAX_VALUE);iterations++;check(iterations<1000,"resumption stalled");}
        check(resumed.result().cost()==oracle(stale,0,63),"resumed result mismatch");
        List<BatchScheduler.Query> queries=new ArrayList<>();Grid batchMap=Grid.random(50,50,81,0.15,true);
        for(int i=0;i<100;i++)queries.add(new BatchScheduler.Query(random.nextInt(batchMap.size()),random.nextInt(batchMap.size())));
        var scheduler=new BatchScheduler(batchMap,queries,Pathfinder.Algorithm.ASTAR);int frames=0;
        while(!scheduler.done()){var f=scheduler.advanceFrame(0.05);check(f.pending()>=0,"negative pending");check(++frames<100000,"batch stalled");}
        check(scheduler.results.size()==100,"batch lost query");
        for(int i=0;i<100;i++){var q=queries.get(i);var d=Pathfinder.route(batchMap,q.start(),q.goal(),Pathfinder.Algorithm.DIJKSTRA,false);check(d.cost()==scheduler.results.get(i).cost(),"batch cost differs");}
        rejects(()->scheduler.advanceFrame(Double.NaN),"NaN budget");
        var cancelled=new BatchScheduler(batchMap,queries,Pathfinder.Algorithm.ASTAR);batchMap.set(0,batchMap.weight(0)==0?1:0);rejects(()->cancelled.advanceFrame(4),"stale batch accepted");
        System.out.println("PASS resumable search, 100-agent FIFO batch, soft budgets, stale-state rejection");
        Path temp=Files.createTempDirectory("a09-tests-");try{
            Path p=temp.resolve("map.txt");weighted.save(p);Grid read=Grid.load(p);
            check(read.width==weighted.width&&read.height==weighted.height,"roundtrip dimensions");for(int i=0;i<read.size();i++)check(read.weight(i)==weighted.weight(i),"roundtrip weight");
            Files.writeString(p,"..\n.\n");try{Grid.load(p);throw new AssertionError("ragged accepted");}catch(java.io.IOException e){checks++;}
            Files.writeString(p,".x\n..\n");try{Grid.load(p);throw new AssertionError("bad char accepted");}catch(java.io.IOException e){checks++;}
            Files.delete(p);
        }finally{Files.delete(temp);}
        System.out.println("PASS ASCII import/export and malformed-input rejection");
        System.out.println("ALL CHECKS PASSED: "+checks+" assertions (frame count can vary with host load)");
    }
}
