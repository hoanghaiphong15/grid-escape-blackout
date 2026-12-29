# BLACKOUT v0.2 - measured coursework evidence

Full run on the local Windows/JDK environment recorded in `environment.txt`:

- `benchmark.csv`: 16 static aggregate rows, 240 measured queries per row.
- `queries.csv`: 3,840 individual query records, 1,920 paired observations. Endpoints and costs agree across methods; runtime code validates returned paths.
- `frames.csv`: every timed scheduler call, with pending/completed/overrun counters.
- `frame-summary.csv`: 216 configurations (4 sizes x 3 seeds x 2 methods x 3 agent counts x 3 budgets), 12,240 completed routes. Untimed Dijkstra cost checks follow each batch.
- `dynamic.csv`: three streams of 100 effective edits, paired route costs and elapsed query time.
- `validation.json`: coverage counts, input/CSV/source/JAR hashes and measured core bytecode fingerprints.
- `measured-core.json`: SHA-256 of the Grid/Pathfinder/BatchScheduler classes actually loaded by the benchmark before measuring. Revalidation rejects a rebuilt core that differs from these fingerprints.

Run `java -Xmx1g -cp GridEscape.jar Benchmark evidence/coursework`, then `python tools/verify_benchmark.py evidence/coursework`. Do not mix files from different runs. Static cases run in separate JVMs (`-Xms64m -Xmx1g`); intermediate `runs/` files are excluded from Git and packages because all raw queries are merged into `queries.csv`.

Static timing includes initialization/search/path recovery. Batch timing covers one scheduler call. Neither includes painting, input-to-screen latency or real frame sleeps. p95 is nearest-rank over pooled observations. Heap values sum JVM heap-pool peaks and include runtime/formatting allocations; they are not exact algorithm live memory or RSS. Overrun counts include tiny positive deadline-check excesses; consult maximum duration/excess as well as percentages.

The two algorithms share product infrastructure. Independent correctness is checked on small maps by ProjectTests/Bellman-Ford. These are synthetic experiments, not human playtests. Quick CI data goes under `build/benchmark-smoke` and is rejected by the final report renderer.
