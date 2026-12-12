# GRID ESCAPE: BLACKOUT v0.4 · Campaign playtest

Five missions run on the same Java pathfinding engine. Navigate Training Facility, reroute guards in Blackout, throw lures in Silent Warehouse, dodge cameras in Security Complex and escape the lockdown in Final Protocol. See [the v0.4 changes](CHANGELOG_V0_4.md). The coursework report, recorded benchmark fingerprints and submission ZIP still describe v0.2.

Collect every gold core, activate each relay and escape. Clear a mission to unlock the next. The campaign saves the best stars, score and time for each mission to `save/campaign-v04.properties` in the working directory.

Java 17+ · Swing / Java2D · No external runtime libraries · Offline

![BLACKOUT campaign selection](evidence/v4/missions.png)

## Play

Download or clone this repository, then run the included game JAR:

```sh
java -jar GridEscape.jar
```

On Windows, double-click `run-game.cmd`. See [PLAY_GAME.md](PLAY_GAME.md) for the Vietnamese walkthrough.

| Control | Action |
|---|---|
| Enter | Open mission select / start / advance / retry |
| L | Mission select from pause or results |
| Space | Throw a sound lure in Silent Warehouse |
| WASD / arrows | Move |
| E | Hack a nearby terminal |
| P / Escape | Pause / resume |
| R | Restart |
| Tab | Toggle guard AI trace |
| 1–5 / 0 | Select a mission in the list or pin a live guard during play / restore auto trace |
| F2 / F3 / F4 | Switch routing / open Algorithm Lab / toggle less motion |
| M | Toggle sound |

You have three lives per mission. Gates swap atomically. Occupied gates cannot close. Walls and closed gates block guard sight. In the last two missions a fresh relay hack disables sensors for three seconds. The final exit triggers a maximum 25-second escape window.

## Build and verify

Install a **JDK 17 or newer** with `java`, `javac` and `jar` available. On Windows PowerShell:

```powershell
.\build-game.ps1
.\verify-game.ps1
```

The verification script rebuilds the JAR and writes test evidence to `evidence/v4/`. Alternatively, from the repository root on Linux/macOS:

```sh
mkdir -p build/game
javac -encoding UTF-8 --release 17 -d build/game src/*.java
jar --create --file GridEscape.jar --main-class GameLauncher -C build/game . -C resources .
java -Djava.awt.headless=true -cp GridEscape.jar GameV2Tests
java -Djava.awt.headless=true -Xmx512m -cp GridEscape.jar CampaignTests
java -Djava.awt.headless=true -cp GridEscape.jar ProjectTests
```

## DSA and architecture

- **A* and Dijkstra:** four-direction weighted grid search, Manhattan heuristic, Java `PriorityQueue`, resumable searches and path reconstruction.
- **Dynamic maps:** gate changes increment the map revision; asynchronous results are checked against the current run, request, source and algorithm before acceptance.
- **Guard AI** uses directional vision, occlusion and last sighting memory. A brief glimpse can trigger INVESTIGATE. Guard 03 also hears a gate motor within eight walkable edges using bounded BFS.
- **Simulation:** fixed 20 ms steps, bounded catch-up, movement duration proportional to terrain cost, and a soft pathfinding budget.
- **Presentation:** Swing shell, Java2D pixel patterns, optional asynchronous sound, reduced-motion option and an Algorithm Lab for 20–100 agents.

| Location | Purpose |
|---|---|
| `src/` | Algorithms, model/controller, rendering, UI and executable tests |
| `resources/` | Validated level configuration and original synthesized audio |
| `data/` | Sample ASCII maps for the Algorithm Lab |
| `docs/game-design/` | Architecture, implementation contracts and design roadmap |
| `evidence/v4/` | Campaign, core, Lab and Sector 07 checks and simulation renders. Images ending in `-fixture` use isolated test setups. |
| `report/` | BLACKOUT v0.2 report: 20 content pages, editable chapters, HTML and figures |
| `tools/` | Asset, report and packaging helpers |

Run `java -jar GridEscape.jar --lab` for the Algorithm Lab. The earlier standalone sandbox remains available through `PathfindingSandbox.jar` and `run.cmd`.

The Lab now provides five reproducible presets (catalog detour, weighted detour, NO PATH, identical endpoints and a batch map), live obstacle editing during playback, and a paired A*/Dijkstra table. Load the catalog preset and toggle cell (2,0) while playback continues to demonstrate `4 -> 6 -> 4`. Reload if the NPC has already moved: remaining-route cost uses its current position.

## Coursework measurements and report from v0.2

These measurements predate the playtest. Revalidate the new JAR and sources before regenerating the report. Use `python tools/package_game.py` and `python tools/verify_delivery.py ../BLACKOUT_Playable_v0.4.zip` for the playable ZIP alone.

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

The executable suites check search correctness against an independent Bellman–Ford oracle, dynamic maps, scheduling, stale results, gate transactions, perception, movement, Swing actions and an accelerated ten-minute simulation. [Campaign tests](evidence/v4/campaign-tests.txt) use a scripted player and vary the initial delay until a winning run is found for each mission with each guard planner. They also check save persistence and sensors. Reported times are simulated times for successful runs.

Screenshots are offscreen component renders, including states captured during mission simulations. These checks do not establish native keyboard handling, device audio quality or human playtest acceptance on every machine. CI results apply only to the workflow run that produced them.

Patrols share sightings in the last two missions. Guard-to-guard collision avoidance and shared flow fields remain future work. Design documents contain historical plans. Physical input and audio acceptance, student identification, topic approval and the official submission cutoff still need confirmation.

Runtime art and audio are original project assets; see [ASSET_CREDITS.md](ASSET_CREDITS.md). Downloaded course materials, local backups and duplicate build directories are excluded from this repository.
