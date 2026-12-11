# GRID ESCAPE: BLACKOUT v0.2

A single-player Java stealth game built around reactive NPC pathfinding. Hack gate circuits, collect three cores, activate both relays and reach the exit before the guards catch you.

Java 17+ · Swing / Java2D · No external runtime libraries · Offline

![BLACKOUT gameplay rendered from a simulation state](evidence/v2/playing.png)

## Play

Download or clone this repository, then run the included game JAR:

```sh
java -jar GridEscape.jar
```

On Windows, double-click `run-game.cmd`. See [PLAY_GAME.md](PLAY_GAME.md) for the Vietnamese walkthrough.

| Control | Action |
|---|---|
| Enter | Start / retry |
| WASD / arrows | Move |
| E | Hack a nearby terminal |
| P / Escape | Pause / resume |
| R | Restart |
| Tab | Toggle guard AI trace |
| M | Toggle sound |

You have three lives and three minutes. Each terminal swaps two gates as one operation; occupied gates cannot close. Walls and closed gates block guard vision. Break line of sight to escape pursuit. Both relays and all three cores are required to unlock the exit.

## Build and verify

Install a **JDK 17 or newer** with `java`, `javac` and `jar` available. On Windows PowerShell:

```powershell
.\build-game.ps1
.\verify-game.ps1
```

The verification script rebuilds the JAR and writes test evidence to `evidence/v2/`. Alternatively, from the repository root on Linux/macOS:

```sh
mkdir -p build/game
javac -encoding UTF-8 --release 17 -d build/game src/*.java
jar --create --file GridEscape.jar --main-class GameLauncher -C build/game . -C resources .
java -Djava.awt.headless=true -cp GridEscape.jar GameV2Tests
java -Djava.awt.headless=true -cp GridEscape.jar ProjectTests
```

## DSA and architecture

- **A* and Dijkstra:** four-direction weighted grid search, Manhattan heuristic, Java `PriorityQueue`, resumable searches and path reconstruction.
- **Dynamic maps:** gate changes increment the map revision; asynchronous results are checked against the current run, request, source and algorithm before acceptance.
- **Guard AI:** directional vision and wall occlusion drive PATROL → SUSPICIOUS → CHASE → SEARCH → RETURN. Guards search the last observed player position after losing sight.
- **Simulation:** fixed 20 ms steps, bounded catch-up, movement duration proportional to terrain cost, and a soft pathfinding budget.
- **Presentation:** Swing shell, Java2D pixel patterns, optional asynchronous sound, reduced-motion option and an Algorithm Lab for 20–100 agents.

| Location | Purpose |
|---|---|
| `src/` | Algorithms, model/controller, rendering, UI and executable tests |
| `resources/` | Validated level configuration and original synthesized audio |
| `data/` | Sample ASCII maps for the Algorithm Lab |
| `docs/game-design/` | Architecture, implementation contracts and design roadmap |
| `evidence/v2/` | Recorded checks, mission traces and simulation renders |
| `report/` | BLACKOUT v0.2 report: 20 content pages, editable chapters, HTML and figures |
| `tools/` | Asset, report and packaging helpers |

Run `java -jar GridEscape.jar --lab` for the Algorithm Lab. The earlier standalone sandbox remains available through `PathfindingSandbox.jar` and `run.cmd`.

The Lab now provides five reproducible presets (catalog detour, weighted detour, NO PATH, identical endpoints and a batch map), live obstacle editing during playback, and a paired A*/Dijkstra table. Load the catalog preset and toggle cell (2,0) while playback continues to demonstrate `4 -> 6 -> 4`. Reload if the NPC has already moved: remaining-route cost uses its current position.

## Coursework measurements and report

The full measured experiment is in [evidence/coursework](evidence/coursework): 3,840 static queries, 216 batch configurations, 12,240 completed batch routes and 300 graph edits. It covers both methods, four sizes (50/100/250/500), three seeds, 20/50/100 agents and 1/4/16 ms batch budgets. Static cases run in separate JVMs; the memory metric remains a heap-pool proxy. Results depend on the machine and runtime.

```sh
java -Xmx1g -cp GridEscape.jar Benchmark evidence/coursework
python tools/verify_benchmark.py evidence/coursework
python tools/test_packaging.py
python tools/build_report.py
python tools/package_project.py
python tools/package_game.py
python tools/verify_delivery.py
```

Python 3.9+ runs the validation/packaging helpers without extra dependencies. Report generation needs `reportlab`, `Pillow` and `pypdf`. On Windows, `verify.ps1 -Python <python-path>` runs the complete game/Lab/core/benchmark/packaging checks. Benchmark `--quick` mode is for CI smoke testing and cannot supply final report data.

Edit `report/chapters.json` to revise prose. The renderer verifies measured CSV, Java source and JAR fingerprints before writing `report/Technical_Report.pdf` (24 pages: cover, contents, 20 main pages, references and appendix). Revalidate after rebuilding; rerun measurements if measured core bytecode changes. Packaging uses explicit allowlists and reopens both ZIPs to verify CRCs and SHA-256 manifests. See [delivery checks](docs/DELIVERY_QA.md).

## Verification scope and current limits

The executable suites check search correctness against an independent Bellman–Ford oracle, dynamic maps, scheduling, stale results, gate transactions, perception, guard states, movement timing, Swing actions, two complete missions (A*/Dijkstra) and an accelerated ten-minute simulation. Recorded results are in [evidence/v2](evidence/v2).

Screenshots are offscreen component renders, including states captured during mission simulations. These checks do not establish native keyboard handling, device audio quality or human playtest acceptance on every machine. CI results apply only to the workflow run that produced them.

This version has one level. Guard coordination/collision avoidance, a dedicated tutorial, campaign, saved scores and shared flow fields remain future work. The timing display measures updates rather than rendering FPS. Design documents may contain historical plans; [CHANGELOG_V0_2.md](CHANGELOG_V0_2.md) describes the delivered version. Human/native input and audio acceptance, student identification, topic approval and the official submission cutoff still need confirmation. Evidence outside `v2/` and `coursework/` is historical sandbox/v0.1 material.

Runtime art and audio are original project assets; see [ASSET_CREDITS.md](ASSET_CREDITS.md). Downloaded course materials, local backups and duplicate build directories are excluded from this repository.
