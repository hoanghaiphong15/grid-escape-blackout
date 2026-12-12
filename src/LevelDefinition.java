import java.util.*;

/** Validated level template. Each run receives its own terrain copy. */
public final class LevelDefinition {
    final Grid terrain;
    final String name;
    final int spawn, exit;
    final int[] cores, npcSpawns, gates;
    final Terminal[] terminals;
    final int[][] patrols;
    final int[] initiallyClosed;
    final long timeLimitMs;
    final Mission stage;
    final BitSet shadows=new BitSet();
    final int[] cameras;
    final int[][] beams;
    public record Terminal(String name,int cell,int[] gates){
        public Terminal {gates=gates.clone();}
        @Override public int[] gates(){return gates.clone();}
    }
    public LevelDefinition(String name, Grid grid, int spawn, int exit, int[] cores,
                           int[] npcSpawns, int[] gates, long timeLimitMs) {
        this(name,grid,spawn,exit,cores,npcSpawns,gates,timeLimitMs,new Terminal[0],
            Arrays.stream(npcSpawns).mapToObj(v->new int[]{v}).toArray(int[][]::new),new int[0]);
    }
    public LevelDefinition(String name,Grid grid,int spawn,int exit,int[] cores,int[] npcSpawns,
            int[] gates,long timeLimitMs,Terminal[] terminals,int[][] patrols,int[] initiallyClosed){
        this(name,grid,spawn,exit,cores,npcSpawns,gates,timeLimitMs,terminals,patrols,initiallyClosed,
             Mission.BLACKOUT,new int[0],new int[0],new int[0][]);
    }
    LevelDefinition(String name,Grid grid,int spawn,int exit,int[] cores,int[] npcSpawns,
            int[] gates,long timeLimitMs,Terminal[] terminals,int[][] patrols,int[] initiallyClosed,
            Mission stage,int[] shadows,int[] cameras,int[][] beams){
        this.stage=stage;this.cameras=cameras.clone();
        this.beams=Arrays.stream(beams).map(int[]::clone).toArray(int[][]::new);
        for(int v:shadows)this.shadows.set(v);
        this.name=Objects.requireNonNull(name);this.terrain=grid.copy();this.spawn=spawn;this.exit=exit;
        this.cores=cores.clone();this.npcSpawns=npcSpawns.clone();this.gates=gates.clone();
        this.terminals=terminals.clone();this.patrols=Arrays.stream(patrols).map(int[]::clone).toArray(int[][]::new);
        this.initiallyClosed=initiallyClosed.clone();
        this.timeLimitMs=timeLimitMs;validate();
    }
    private void validate() {
        if(timeLimitMs<=0||cores.length==0)throw new IllegalArgumentException("Level needs a timer and at least one core");
        Set<Integer> special=new HashSet<>();special.add(spawn);
        for(int v:combine(new int[]{exit},cores,npcSpawns,gates))
            if(!special.add(v))throw new IllegalArgumentException("Overlapping special cells: "+v);
        for(int v:special)if(!terrain.walkable(v))throw new IllegalArgumentException("Special cell is blocked: "+v);
        boolean[] seen=reachable(terrain,spawn);
        for(int v:special)if(!seen[v])throw new IllegalArgumentException("Unreachable special cell: "+v);
        Set<Integer> gateSet=new HashSet<>();for(int v:gates)gateSet.add(v);
        Set<Integer> assigned=new HashSet<>();
        for(Terminal t:terminals){
            if(!special.add(t.cell())||!terrain.walkable(t.cell())||!seen[t.cell()])throw new IllegalArgumentException("Invalid terminal cell");
            if(t.gates().length==0)throw new IllegalArgumentException("Terminal needs a gate circuit");
            for(int v:t.gates())if(!gateSet.contains(v)||!assigned.add(v))throw new IllegalArgumentException("Invalid/duplicate circuit gate");
        }
        if(terminals.length>0&&assigned.size()!=gates.length)throw new IllegalArgumentException("Every gate needs one circuit");
        if(patrols.length!=npcSpawns.length)throw new IllegalArgumentException("Patrol count differs from NPC count");
        for(int[] route:patrols){if(route.length==0)throw new IllegalArgumentException("Empty patrol");for(int v:route)if(!terrain.walkable(v)||!seen[v])throw new IllegalArgumentException("Invalid patrol waypoint");}
        for(int v:initiallyClosed)if(!gateSet.contains(v))throw new IllegalArgumentException("Closed cell is not a gate");
        Grid initial=terrain.copy();for(int v:initiallyClosed)initial.block(v);seen=reachable(initial,spawn);
        for(int v:combine(new int[]{exit},cores,npcSpawns))if(!seen[v])throw new IllegalArgumentException("Initial state soft-locks objectives");
        for(Terminal t:terminals)if(!seen[t.cell()])throw new IllegalArgumentException("Initial state blocks terminal");
        for(int v:combine(cameras,shadows.stream().toArray()))if(!seen[v]||special.contains(v))
            throw new IllegalArgumentException("Invalid sensor or shadow "+v);
        for(int[] beam:beams)for(int v:beam)if(!seen[v]||special.contains(v))throw new IllegalArgumentException("Invalid beam "+v);
    }
    private static int[] combine(int[]...arrays){return Arrays.stream(arrays).flatMapToInt(Arrays::stream).toArray();}
    static boolean[] reachable(Grid g,int source) {
        boolean[] seen=new boolean[g.size()];if(!g.walkable(source))return seen;
        int[] queue=new int[g.size()];int head=0,tail=0;queue[tail++]=source;seen[source]=true;
        while(head<tail){int v=queue[head++];for(int d=0;d<4;d++){int n=g.neighbor(v,d);
            if(n>=0&&g.walkable(n)&&!seen[n]){seen[n]=true;queue[tail++]=n;}}}
        return seen;
    }
}
