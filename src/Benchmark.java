import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.lang.management.*;

/** Reproducible synthetic experiment; wall-clock results are machine-specific, never constants. */
public final class Benchmark {
    private static double percentile(List<Double> v,double p){List<Double>s=new ArrayList<>(v);Collections.sort(s);return s.get(Math.max(0,(int)Math.ceil(p*s.size())-1));}
    private static long peakHeap(){long bytes=0;for(MemoryPoolMXBean p:ManagementFactory.getMemoryPoolMXBeans())if(p.getType()==MemoryType.HEAP)bytes+=p.getPeakUsage().getUsed();return bytes;}
    private static void resetPeak(){for(MemoryPoolMXBean p:ManagementFactory.getMemoryPoolMXBeans())p.resetPeakUsage();}
    public static void main(String[] args)throws Exception{
        Path out=Path.of(args.length>0?args[0]:"evidence");Files.createDirectories(out);
        Files.writeString(out.resolve("environment.txt"),"Java "+System.getProperty("java.version")+"\nVM "+System.getProperty("java.vm.name")+"\nOS "+System.getProperty("os.name")+" "+System.getProperty("os.arch")+"\nCPUs "+Runtime.getRuntime().availableProcessors()+"\nMax heap bytes "+Runtime.getRuntime().maxMemory()+"\nSeed 20261209+n; queries=40 per workload; warmups=30; 4-way; destination entry costs; nearest-rank p95\nPeak heap: sum of JVM heap-pool peaks, approximate process-wide allocation high-water mark; includes GC/other allocations, not exact live algorithm memory.\n");
        Grid warm=Grid.random(50,50,1,0.15,true);for(int i=0;i<30;i++)for(var a:Pathfinder.Algorithm.values())Pathfinder.route(warm,0,warm.size()-1,a,false);
        try(PrintWriter csv=new PrintWriter(Files.newBufferedWriter(out.resolve("benchmark.csv")))){
            csv.println("size,workload,algorithm,queries,found,mean_ms,p50_ms,p95_ms,mean_expanded,peak_open,peak_heap_bytes,cost_agreements");
            for(int n:new int[]{50,100,250,500})for(String workload:new String[]{"open_unit","weighted_obstacles"}){
                Grid g=workload.equals("open_unit")?new Grid(n,n):Grid.random(n,n,20261209+n,0.18,true);
                Random r=new Random(6000+n);List<BatchScheduler.Query>qs=new ArrayList<>();
                while(qs.size()<40){int s=r.nextInt(g.size()),t=r.nextInt(g.size());if(g.walkable(s)&&g.walkable(t))qs.add(new BatchScheduler.Query(s,t));}
                long[] costs=new long[40];
                for(var a:new Pathfinder.Algorithm[]{Pathfinder.Algorithm.DIJKSTRA,Pathfinder.Algorithm.ASTAR}){
                    resetPeak();List<Double>times=new ArrayList<>();long expanded=0;int peak=0,found=0,agree=0;
                    for(int i=0;i<qs.size();i++){
                        var q=qs.get(i);long begin=System.nanoTime();var result=Pathfinder.route(g,q.start(),q.goal(),a,false);times.add((System.nanoTime()-begin)/1e6);
                        expanded+=result.expanded();peak=Math.max(peak,result.peakOpen());if(result.found()){found++;if(Pathfinder.pathCost(g,result.path(),q.start(),q.goal())!=result.cost())throw new AssertionError("invalid route");}
                        if(a==Pathfinder.Algorithm.DIJKSTRA)costs[i]=result.cost();else if(costs[i]==result.cost())agree++;else throw new AssertionError("cost disagreement");
                    }
                    double mean=times.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
                    csv.printf(Locale.ROOT,"%d,%s,%s,%d,%d,%.6f,%.6f,%.6f,%.2f,%d,%d,%d%n",n,workload,a,qs.size(),found,mean,percentile(times,.5),percentile(times,.95),expanded/40.0,peak,peakHeap(),a==Pathfinder.Algorithm.ASTAR?agree:40);csv.flush();
                    System.out.printf(Locale.ROOT,"%d %s %s: mean %.3f ms, p95 %.3f ms, expanded %.0f%n",n,workload,a,mean,percentile(times,.95),expanded/40.0);
                }
            }
        }
        try(PrintWriter csv=new PrintWriter(Files.newBufferedWriter(out.resolve("frames.csv")))){
            csv.println("grid,agents,budget_ms,frame,completed,pending,elapsed_ms,over_budget");
            Grid g=Grid.random(100,100,831,0.18,true);
            for(int count:new int[]{20,50,100}) {
                Random r=new Random(12+count);
                List<BatchScheduler.Query>qs=new ArrayList<>();while(qs.size()<count){int s=r.nextInt(g.size()),t=r.nextInt(g.size());if(g.walkable(s)&&g.walkable(t))qs.add(new BatchScheduler.Query(s,t));}
                for(double budget:new double[]{1,4,16}){
                var batch=new BatchScheduler(g,qs,Pathfinder.Algorithm.ASTAR);
                while(!batch.done()){var f=batch.advanceFrame(budget);csv.printf(Locale.ROOT,"100,%d,%.1f,%d,%d,%d,%.6f,%s%n",count,budget,f.number(),f.completed(),f.pending(),f.elapsedNanos()/1e6,f.overBudget());}
                }
            }
        }
        try(PrintWriter csv=new PrintWriter(Files.newBufferedWriter(out.resolve("dynamic.csv")))) {
            csv.println("change,cell,new_cost,astar_cost,dijkstra_cost,astar_expanded,replan_ms");
            Grid g=Grid.random(50,50,92,0.15,true);Random r=new Random(923);
            for(int i=0;i<100;i++) {
                int v=1+r.nextInt(g.size()-2),cost=g.walkable(v)?0:1;g.set(v,cost);
                long begin=System.nanoTime();var a=Pathfinder.route(g,0,g.size()-1,Pathfinder.Algorithm.ASTAR,false);double ms=(System.nanoTime()-begin)/1e6;
                var d=Pathfinder.route(g,0,g.size()-1,Pathfinder.Algorithm.DIJKSTRA,false);
                if(a.cost()!=d.cost())throw new AssertionError("dynamic disagreement");
                csv.printf(Locale.ROOT,"%d,%d,%d,%d,%d,%d,%.6f%n",i+1,v,cost,a.cost(),d.cost(),a.expanded(),ms);
            }
        }
        System.out.println("BENCHMARK COMPLETE: "+out.toAbsolutePath());
    }
}
