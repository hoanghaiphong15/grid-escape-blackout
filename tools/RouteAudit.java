import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Additional A09 controls. Run with java -cp GridEscape.jar tools/RouteAudit.java */
class RouteAudit {
    static void check(Grid g, int from, int to, Pathfinder.Result r, int expected) {
        if (!r.found() || r.cost() != expected || Pathfinder.pathCost(g, r.path(), from, to) != expected)
            throw new AssertionError("Wrong path for " + from + " -> " + to);
    }
    public static void main(String[] args) {
        for (var method : Pathfinder.Algorithm.values()) {
            Grid g = new Grid(50, 50);
            int wall = g.id(25, 0);
            for (int change = 1; change <= 100; ++change) {
                boolean blocked = change % 2 != 0;
                if (blocked) g.block(wall); else g.unblock(wall);
                var path = Pathfinder.route(g, 0, 49, method, false);
                check(g, 0, 49, path, blocked ? 51 : 49);
                if (blocked && Arrays.stream(path.path()).anyMatch(v -> v == wall))
                    throw new AssertionError("Route through a wall");
            }
            System.out.println("PASS " + method + " 100 effective edits, 50 detours at 51 and 50 direct routes at 49");
            for (int count : new int[]{20, 50, 100}) {
                int[] at = new int[count];
                for (int i = 0; i < count; ++i) at[i] = i;
                for (int round = 0; round < 3; ++round) {
                    List<BatchScheduler.Query> queries = new ArrayList<>();
                    for (int i = 0; i < count; ++i) {
                        int goal = (at[i] + 137 + round * 29 + i) % g.size();
                        queries.add(new BatchScheduler.Query(at[i], goal));
                    }
                    BatchScheduler batch = new BatchScheduler(g, queries, method);
                    while (!batch.done()) {
                        if (batch.advanceFrame(4).number() > 100000) throw new AssertionError("Stalled batch");
                    }
                    for (int i = 0; i < count; ++i) {
                        int s = at[i], t = queries.get(i).goal();
                        check(g, s, t, batch.results.get(i),
                              Math.abs(g.x(s) - g.x(t)) + Math.abs(g.y(s) - g.y(t)));
                        at[i] = t;
                    }
                }
                System.out.println("PASS " + method + " " + count + " agents x 3 consecutive goals, Manhattan reference");
            }
        }
    }
}
