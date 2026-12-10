import java.util.*;

/** Original implementation of Dijkstra and consistent-heuristic A*, using a lazy binary heap. */
public final class Pathfinder {
    public enum Algorithm { ASTAR, DIJKSTRA }
    private record Entry(int cell, long g, long f) {}
    public record Result(boolean found, long cost, int[] path, int expanded, long relaxed,
                         int pushes, int peakOpen, long computeNanos, int[] expansionOrder,
                         int[] discoveredAt) {}
    public static final class Search {
        final Grid grid;
        final long version;
        final int start, goal;
        final Algorithm algorithm;
        final long[] distance;
        final int[] parent;
        final boolean[] closed;
        final int[] order, discovered;
        final PriorityQueue<Entry> open = new PriorityQueue<>(Comparator.comparingLong(Entry::f)
                .thenComparing(Comparator.comparingLong(Entry::g).reversed()).thenComparingInt(Entry::cell));
        int expanded, pushes, peakOpen;
        long relaxed, computeNanos;
        boolean done, found;
        public Search(Grid grid,int start,int goal,Algorithm algorithm,boolean trace) {
            long before=System.nanoTime();
            grid.weight(start); grid.weight(goal); Objects.requireNonNull(algorithm);
            this.grid=grid; this.version=grid.version(); this.start=start; this.goal=goal; this.algorithm=algorithm;
            distance=new long[grid.size()]; Arrays.fill(distance,Long.MAX_VALUE);
            parent=new int[grid.size()]; Arrays.fill(parent,-1); closed=new boolean[grid.size()];
            order=trace?new int[grid.size()]:new int[0]; discovered=trace?new int[grid.size()]:new int[0];
            if(trace) Arrays.fill(discovered,-1);
            if(grid.walkable(start)&&grid.walkable(goal)) {
                distance[start]=0; open.add(new Entry(start,0,heuristic(start))); pushes=peakOpen=1;
                if(trace) discovered[start]=0;
            } else done=true;
            computeNanos+=System.nanoTime()-before;
        }
        private long heuristic(int cell) {
            // Minimum legal entry cost is 1. No scan is needed when a terrain cell changes.
            return algorithm==Algorithm.DIJKSTRA?0:Math.abs(cell%grid.width-goal%grid.width)+Math.abs(cell/grid.width-goal/grid.width);
        }
        /** At most maxPops heap removals, respecting a soft absolute nanoTime deadline. */
        public void step(int maxPops,long deadline) {
            if(maxPops<1) throw new IllegalArgumentException("maxPops must be positive");
            if(grid.version()!=version) throw new IllegalStateException("Map changed: discard this search and replan");
            long before=System.nanoTime();
            int pops=0;
            while(!done && !open.isEmpty() && pops<maxPops && System.nanoTime()<deadline) {
                Entry e=open.remove(); pops++;
                if(closed[e.cell]||e.g!=distance[e.cell]) continue;
                closed[e.cell]=true;
                if(order.length>0) order[expanded]=e.cell;
                expanded++;
                if(e.cell==goal) {done=true;found=true;break;}
                for(int d=0;d<4;d++) {
                    int v=grid.neighbor(e.cell,d);
                    if(v<0||!grid.walkable(v)||closed[v])continue;
                    relaxed++;
                    long candidate=e.g+grid.weight(v);
                    if(candidate<distance[v]) {
                        distance[v]=candidate;parent[v]=e.cell;
                        open.add(new Entry(v,candidate,candidate+heuristic(v)));pushes++;
                        peakOpen=Math.max(peakOpen,open.size());
                        if(discovered.length>0&&discovered[v]<0)discovered[v]=expanded;
                    }
                }
            }
            if(open.isEmpty()) done=true;
            computeNanos+=System.nanoTime()-before;
        }
        public boolean done(){return done;}
        public Result result() {
            if(!done)throw new IllegalStateException("Search has not finished");
            int[] path=new int[0];
            if(found) {
                int count=1;for(int v=goal;v!=start;v=parent[v]) count++;
                path=new int[count];int v=goal;
                for(int i=count-1;i>=0;i--) {path[i]=v;if(i>0)v=parent[v];}
            }
            return new Result(found,found?distance[goal]:-1,path,expanded,relaxed,pushes,peakOpen,computeNanos,
                    order.length>0?Arrays.copyOf(order,expanded):new int[0],discovered);
        }
    }
    public static Result route(Grid g,int s,int t,Algorithm a,boolean trace) {
        Search search=new Search(g,s,t,a,trace);
        while(!search.done()) search.step(4096,Long.MAX_VALUE);
        return search.result();
    }
    /** Independent path validity check; includes the destination's weight, excludes the source. */
    public static long pathCost(Grid g,int[] path,int s,int t) {
        if(path.length==0||path[0]!=s||path[path.length-1]!=t) throw new IllegalArgumentException("Wrong path endpoints");
        long sum=0;
        for(int i=0;i<path.length;i++) {
            if(!g.walkable(path[i])) throw new IllegalArgumentException("Blocked path cell");
            if(i>0) {
                if(Math.abs(g.x(path[i])-g.x(path[i-1]))+Math.abs(g.y(path[i])-g.y(path[i-1]))!=1)
                    throw new IllegalArgumentException("Nonadjacent path cells");
                sum+=g.weight(path[i]);
            }
        } return sum;
    }
}
