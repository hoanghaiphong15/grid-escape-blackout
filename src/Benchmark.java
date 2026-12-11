import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.lang.management.*;
import java.security.MessageDigest;

/** Paired reproducible workloads; static cases run in separate JVMs. No rendering is timed. */
public final class Benchmark {
    private static final long BASE_SEED=20261210L;
    private static double percentile(List<Double> values,double p){var s=new ArrayList<>(values);Collections.sort(s);return s.get(Math.max(0,(int)Math.ceil(p*s.size())-1));}
    private static double mean(List<Double> values){return values.stream().mapToDouble(Double::doubleValue).average().orElseThrow();}
    private static long peakHeap(){long bytes=0;for(var p:ManagementFactory.getMemoryPoolMXBeans())if(p.getType()==MemoryType.HEAP)bytes+=p.getPeakUsage().getUsed();return bytes;}
    private static void resetPeak(){for(var p:ManagementFactory.getMemoryPoolMXBeans())p.resetPeakUsage();}
    private static void recordCore(Path out)throws Exception{
        var classes=new TreeMap<String,Class<?>>();var pending=new ArrayDeque<Class<?>>();
        pending.add(Grid.class);pending.add(Pathfinder.class);pending.add(BatchScheduler.class);
        while(!pending.isEmpty()){Class<?> c=pending.remove();classes.put(c.getName()+".class",c);pending.addAll(Arrays.asList(c.getDeclaredClasses()));}
        var entries=new ArrayList<String>();
        for(var entry:classes.entrySet())try(var input=entry.getValue().getResourceAsStream("/"+entry.getKey())){
            if(input==null)throw new IOException("Cannot fingerprint loaded core");
            String digest=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(input.readAllBytes()));
            entries.add("  \""+entry.getKey()+"\": \""+digest+"\"");
        }
        Files.writeString(out.resolve("measured-core.json"),"{\n"+String.join(",\n",entries)+"\n}\n");
    }
    private static PrintWriter writer(Path p)throws IOException{return new PrintWriter(Files.newBufferedWriter(p));}
    private static Grid map(int n,String work,int seed){return work.equals("open_unit")?new Grid(n,n):Grid.random(n,n,BASE_SEED+seed*1009L+n,.18,true);}
    private static List<BatchScheduler.Query> queries(Grid g,int count,long seed){
        Random r=new Random(seed);var qs=new ArrayList<BatchScheduler.Query>();
        while(qs.size()<count){int s=r.nextInt(g.size()),t=r.nextInt(g.size());if(g.walkable(s)&&g.walkable(t))qs.add(new BatchScheduler.Query(s,t));}return qs;
    }
    private static void validate(Grid g,BatchScheduler.Query q,Pathfinder.Result result){
        if(result.found()&&Pathfinder.pathCost(g,result.path(),q.start(),q.goal())!=result.cost())throw new AssertionError("Invalid route");
        if(!result.found()&&(result.cost()!=-1||result.path().length!=0))throw new AssertionError("Invalid NO PATH");
    }
    private static String caseName(int n,String work,Pathfinder.Algorithm a){return n+"-"+work+"-"+a;}
    private static void staticCase(Path out,int n,String work,Pathfinder.Algorithm a,int seeds,int repetitions,int count)throws Exception{
        var warm=map(50,"weighted_obstacles",0);for(int i=0;i<30;i++)Pathfinder.route(warm,0,warm.size()-1,a,false);
        System.gc();resetPeak();var times=new ArrayList<Double>();long expanded=0;int found=0,peak=0;
        String name=caseName(n,work,a);
        try(var raw=writer(out.resolve("raw-"+name+".csv"))){
            raw.println("size,workload,algorithm,seed,repetition,query,source,goal,cost,expanded,peak_open,elapsed_ms");
            for(int seed=0;seed<seeds;seed++){
                Grid g=map(n,work,seed);var qs=queries(g,count,BASE_SEED+n+seed*37L);
                for(int rep=0;rep<repetitions;rep++){
                    var order=new ArrayList<Integer>();for(int i=0;i<count;i++)order.add(i);Collections.shuffle(order,new Random(200L+rep));
                    for(int index:order){var q=qs.get(index);long begin=System.nanoTime();var r=Pathfinder.route(g,q.start(),q.goal(),a,false);double ms=(System.nanoTime()-begin)/1e6;
                        validate(g,q,r);times.add(ms);expanded+=r.expanded();peak=Math.max(peak,r.peakOpen());if(r.found())found++;
                        raw.printf(Locale.ROOT,"%d,%s,%s,%d,%d,%d,%d,%d,%d,%d,%d,%.6f%n",n,work,a,seed,rep,index,q.start(),q.goal(),r.cost(),r.expanded(),r.peakOpen(),ms);
                    }
                }
            }
        }
        try(var summary=writer(out.resolve("summary-"+name+".csv"))){
            summary.printf(Locale.ROOT,"%d,%s,%s,%d,%d,%.6f,%.6f,%.6f,%.2f,%d,%d,%d%n",n,work,a,times.size(),found,mean(times),percentile(times,.5),percentile(times,.95),expanded/(double)times.size(),peak,peakHeap(),times.size());
        }
        System.out.printf(Locale.ROOT,"STATIC %s: %d queries, mean %.3f ms, p95 %.3f ms%n",name,times.size(),mean(times),percentile(times,.95));
    }
    private static void runChild(Path out,int n,String work,Pathfinder.Algorithm a,int seeds,int reps,int count)throws Exception{
        String java=Path.of(System.getProperty("java.home"),"bin",System.getProperty("os.name").startsWith("Windows")?"java.exe":"java").toString();
        int exit=new ProcessBuilder(java,"-Xms64m","-Xmx1g","-Djava.awt.headless=true","-cp",System.getProperty("java.class.path"),"Benchmark","--static",out.toAbsolutePath().toString(),""+n,work,a.name(),""+seeds,""+reps,""+count).inheritIO().start().waitFor();
        if(exit!=0)throw new IOException("Static benchmark child failed: "+exit);
    }
    public static void main(String[] args)throws Exception{
        if(args.length>0&&args[0].equals("--static")){staticCase(Path.of(args[1]),Integer.parseInt(args[2]),args[3],Pathfinder.Algorithm.valueOf(args[4]),Integer.parseInt(args[5]),Integer.parseInt(args[6]),Integer.parseInt(args[7]));return;}
        Path out=Path.of(args.length>0?args[0]:"evidence/coursework");Files.createDirectories(out);Path runs=out.resolve("runs");Files.createDirectories(runs);
        Files.deleteIfExists(out.resolve("validation.json"));recordCore(out);
        boolean quick=args.length>1&&args[1].equals("--quick");int[] sizes=quick?new int[]{50}:new int[]{50,100,250,500};
        int seeds=quick?1:3,repetitions=quick?1:2,count=quick?8:40;
        Files.writeString(out.resolve("environment.txt"),"BLACKOUT v0.2 coursework experiment\nJava "+System.getProperty("java.version")+"\nVM "+System.getProperty("java.vm.name")+"\nOS "+System.getProperty("os.name")+" "+System.getProperty("os.arch")+"\nCPUs "+Runtime.getRuntime().availableProcessors()+"\nBase seed "+BASE_SEED+"\nSeeds "+seeds+"; repetitions "+repetitions+"; queries per seed "+count+"; warmups 30 on 50x50 per static child\nStatic: separate JVM per size/workload/algorithm; -Xms64m -Xmx1g. GC requested after warmup; not a GC guarantee.\nStatic query wall time includes array initialization, search and recovery; excludes validation/CSV/rendering. Nearest-rank pooled p95.\nBatch: same endpoints for both methods and budgets; scheduler-call time only, no drawing, no real frame sleep.\nPeak heap: sum of heap-pool peak used bytes in each isolated case, includes map/CSV/runtime allocations; pool peaks may be asynchronous. Not exact algorithm live memory or RSS.\n");
        try(var summary=writer(out.resolve("benchmark.csv"));var raw=writer(out.resolve("queries.csv"))){
            summary.println("size,workload,algorithm,queries,found,mean_ms,p50_ms,p95_ms,mean_expanded,peak_open,peak_heap_bytes,cost_agreements");
            raw.println("size,workload,algorithm,seed,repetition,query,source,goal,cost,expanded,peak_open,elapsed_ms");
            for(int n:sizes)for(String work:new String[]{"open_unit","weighted_obstacles"}){
                Map<String,String> expected=new HashMap<>();
                for(var a:Pathfinder.Algorithm.values()){
                    runChild(runs,n,work,a,seeds,repetitions,count);String name=caseName(n,work,a);
                    var lines=Files.readAllLines(runs.resolve("raw-"+name+".csv"));
                    for(String line:lines.subList(1,lines.size())){String[] v=line.split(",");String key=v[3]+":"+v[4]+":"+v[5]+":"+v[6]+":"+v[7];
                        if(a==Pathfinder.Algorithm.ASTAR)expected.put(key,v[8]);else if(!Objects.equals(expected.get(key),v[8]))throw new AssertionError("Paired cost disagreement "+key);raw.println(line);
                    }
                    summary.print(Files.readString(runs.resolve("summary-"+name+".csv")));summary.flush();
                }
            }
        }
        try(var frames=writer(out.resolve("frames.csv"));var summary=writer(out.resolve("frame-summary.csv"))){
            frames.println("grid,seed,algorithm,agents,budget_ms,frame,completed,pending,elapsed_ms,over_budget");
            summary.println("grid,seed,algorithm,agents,budget_ms,frames,overruns,completed,total_ms,mean_frame_ms,p95_frame_ms,max_frame_ms,queries_per_frame,total_expanded,max_overrun_ms");
            for(int n:sizes)for(int seed=0;seed<seeds;seed++){
                Grid g=map(n,"weighted_obstacles",seed);
                for(int agents:quick?new int[]{20}:new int[]{20,50,100}){
                    var qs=queries(g,agents,BASE_SEED+agents+seed*37L+n);long[] expected=new long[agents];
                    for(int i=0;i<agents;i++){var q=qs.get(i);expected[i]=Pathfinder.route(g,q.start(),q.goal(),Pathfinder.Algorithm.DIJKSTRA,false).cost();}
                    for(var a:Pathfinder.Algorithm.values())for(double budget:new double[]{1,4,16}){
                        var batch=new BatchScheduler(g,qs,a);var times=new ArrayList<Double>();
                        while(!batch.done()){
                            var f=batch.advanceFrame(budget);double ms=f.elapsedNanos()/1e6;times.add(ms);
                            frames.printf(Locale.ROOT,"%d,%d,%s,%d,%.1f,%d,%d,%d,%.6f,%s%n",n,seed,a,agents,budget,f.number(),f.completed(),f.pending(),ms,f.overBudget());
                            if(times.size()>1_000_000)throw new AssertionError("Batch stalled");
                        }
                        long expanded=0;for(int i=0;i<agents;i++){var r=batch.results.get(i);validate(g,qs.get(i),r);if(r.cost()!=expected[i])throw new AssertionError("Batch cost disagreement");expanded+=r.expanded();}
                        double max=Collections.max(times),total=times.stream().mapToDouble(Double::doubleValue).sum();
                        summary.printf(Locale.ROOT,"%d,%d,%s,%d,%.1f,%d,%d,%d,%.6f,%.6f,%.6f,%.6f,%.6f,%d,%.6f%n",n,seed,a,agents,budget,times.size(),batch.overruns(),agents,total,mean(times),percentile(times,.95),max,agents/(double)times.size(),expanded,Math.max(0,max-budget));summary.flush();
                    }
                }
                System.out.println("BATCH complete: "+n+" seed "+seed);
            }
        }
        try(var csv=writer(out.resolve("dynamic.csv"))){
            csv.println("seed,change,cell,new_cost,astar_cost,dijkstra_cost,astar_expanded,replan_ms,dijkstra_ms");
            for(int seed=0;seed<seeds;seed++){
                Grid g=map(50,"weighted_obstacles",seed);Random random=new Random(BASE_SEED+seed);
                for(int i=0;i<100;i++){
                    int v=1+random.nextInt(g.size()-2),cost=g.walkable(v)?0:1;g.set(v,cost);long begin=System.nanoTime();
                    var a=Pathfinder.route(g,0,g.size()-1,Pathfinder.Algorithm.ASTAR,false);double ms=(System.nanoTime()-begin)/1e6;begin=System.nanoTime();
                    var d=Pathfinder.route(g,0,g.size()-1,Pathfinder.Algorithm.DIJKSTRA,false);double dms=(System.nanoTime()-begin)/1e6;
                    var q=new BatchScheduler.Query(0,g.size()-1);validate(g,q,a);validate(g,q,d);if(a.cost()!=d.cost())throw new AssertionError("Dynamic disagreement");
                    csv.printf(Locale.ROOT,"%d,%d,%d,%d,%d,%d,%d,%.6f,%.6f%n",seed,i+1,v,cost,a.cost(),d.cost(),a.expanded(),ms,dms);
                }
            }
        }
        System.out.println("BENCHMARK COMPLETE: "+out.toAbsolutePath());
    }
}
