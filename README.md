# GRID ESCAPE: BLACKOUT v0.5
IT013IU • G02 Lab01 • A09 • Trương Huy Hoàng • ITCSIU22228

Open a terminal at the repository root. Use Java 17 or later.
Run java -jar GridEscape.jar or double-click run-game.cmd on Windows.
Enter twice starts mission 1. Use the arrow keys to move and E to interact.

## Repeatable demo
Run java -jar GridEscape.jar --demo or run-demo.cmd. Press E for Relay A (26 to 7).
Press F6 then E for Relay B (7 to 19). Press 3 to inspect Guard 03 and 0 to return.
F2 changes the planner and resets the scene. Press E again to compare.
Use F3 or java -jar GridEscape.jar --lab. Load Catalog detour, toggle the wall
at (2,0), then remove it. Compare both planners at each step (4, 6, 4).
Use the batch preset for 100 independent requests and a soft 4 ms budget.

## Build separately from source (JDK 17+, Windows PowerShell)
Run these commands from BLACKOUT. The supplied JAR stays intact.

    New-Item -ItemType Directory -Force build/classes
    javac --release 17 -encoding UTF-8 -d build/classes src/*.java
    jar --create --file build/Rebuilt.jar --main-class GameLauncher -C build/classes . -C resources .
    java -jar build/Rebuilt.jar

## Verification (JDK 17+, Python 3 for the final command)
    java -cp GridEscape.jar ProjectTests
    java -cp GridEscape.jar DemoTests
    java -cp GridEscape.jar GameV2Tests
    java -Xmx512m -cp GridEscape.jar CampaignTests
    java -cp GridEscape.jar SandboxApp --gui-test
    java -cp GridEscape.jar tools/RouteAudit.java
    python tools/verify_benchmark.py evidence/coursework

The verifier writes validation.json. Use a copy to repeat the full experiment in
Appendix A. The supplied data are the original v0.4 measurements reused for v0.5
after checking the measured class hashes. The legacy v0.2 header in environment.txt
is a fixed label. Evidence for the v0.5 game and tests is in evidence/v5.

Earlier reports in report/ and v0.4 defense documents are historical. Use the separately submitted v0.5 PDF for this release.
