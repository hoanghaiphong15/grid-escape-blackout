# GRID ESCAPE - Hợp đồng triển khai v0.1

Tài liệu này chuyển thiết kế sang trách nhiệm lớp, dữ liệu và ca kiểm thử. Các chữ ký dưới đây là pseudocode Java để định hướng, chưa phải API đã có trong mã nguồn. Nền hiện tại vẫn là Grid, Pathfinder.Search và BatchScheduler.

## 1. Cấu trúc mã dự kiến

```text
src/
  Grid.java                     có sẵn: đồ thị địa hình
  Pathfinder.java               có sẵn: Search A*/Dijkstra và validate path
  BatchScheduler.java           có sẵn: batch endpoint cố định cho Lab
  SandboxApp.java               có sẵn: cần bổ sung lifecycle khi gắn vào shell
  GameLauncher.java             mới: entry point, --lab, cấu hình cửa sổ
  GameShell.java                mới: CardLayout, chuyển màn
  GameController.java           mới: input, clock, fixed ticks, điều phối
  GameModel.java                mới: luật chơi, entities, phase, mục tiêu
  GamePanel.java                mới: render snapshot, không sửa domain
  GamePathScheduler.java        mới: request động, coalescing, budget
  LevelDefinition.java          mới: dữ liệu level đã kiểm tra
  LevelLoader.java              mới: ASCII + Properties resource
  LevelValidator.java           mới: cấu trúc, ô spawn và connectivity
  GameMetrics.java              mới: mẫu đo và snapshot export
  GameTests.java                mới: test logic và tích hợp game
resources/
  levels/level01.txt
  levels/level01.properties
```

Giữ default package trong tuần này để tương thích lớp nền; không trộn class game trong named package với Grid ở default package. Không tạo một class cho mỗi nút hoặc mỗi màu. Entity, move intent, command, request và snapshot có thể là nested record hoặc static class trong lớp sở hữu.

## 2. Lệnh, thời gian và trạng thái

Các lệnh tối thiểu: MoveDirection, Pause, Resume, Restart, ReturnToMenu, OpenLab, ToggleInspector, ChangeAlgorithm. Bàn phím chỉ cập nhật trạng thái hướng đang giữ; controller phát ý định di chuyển tại ranh giới bước. Ưu tiên hướng nhấn gần nhất, không kết hợp hai hướng thành đường chéo. Key release, focus lost và restart phải xóa hướng đang giữ.

```java
// Pseudocode - chưa có trong source hiện tại
GameModel.start(LevelDefinition level, long runId);
GameModel.advanceSimulation(long stepMillis, InputState input);
GameModel.elapseActiveTime(long elapsedMillis);
GameModel.snapshot();
GameModel.applyPath(ValidatedAgentPath path);
GameModel.trySetGate(int cell, boolean blocked);
GameController.onPulse(long nowNanos);
```

GameModel không tự gọi System.nanoTime, Timer, sleep hoặc Swing. Test truyền thời gian vào trực tiếp. Controller sở hữu một mốc đo thực và accumulator. Khi pause/resume reset mốc đo để không trừ thời gian đã pause. Một pulse bị trễ có thể làm đồng hồ thực giảm nhiều hơn số tick simulation đã chạy: ghi simLag và chấp nhận game không hard real-time, không bù bằng việc cho thực thể nhảy xuyên ô.

Phase hợp lệ: Menu, Loading, Running, Paused, Won, Lost. Lab là màn giao diện riêng: nếu có lượt thì lượt giữ phase Paused. Won/Lost là terminal, không tiếp tục AI, trừ máu, lấy lõi hay cộng điểm. Restart tăng runId và làm lượt mới; không sửa runId cũ rồi dùng lại các result đang chờ.

## 3. Chuyển động, bắt người chơi và cổng

MoveIntent giữ fromCell, toCell, startSimulationMs và durationMs. Duration là baseStepMs x weight[toCell]. Phím mới chỉ ảnh hưởng bước tiếp theo, không đổi đích giữa một bước. Một pulse có thể chạy nhiều tick; va chạm phải xét sau từng tick, không chỉ sau tick cuối.

P0 dùng mô hình va chạm theo ô, không hitbox liên tục: bị bắt nếu hai thực thể commit cùng ô, hoặc thực hiện đổi chỗ đối ứng trong một bước logic. Khi một NPC và player có ý định đi ngược nhau trên cùng cạnh đang hoạt động, coi là bắt ngay khi hai ý định chồng thời gian; không đợi cùng frame commit để tránh bỏ lọt do tốc độ khác nhau. Render nội suy không phải nguồn quyết định va chạm.

Trước khi gate đóng, lập tập reserved = mọi ô đang chiếm + mọi toCell của bước đang chạy. Nếu ô cổng thuộc reserved thì bỏ lần đóng. Nếu không, thử graph change trên bản sao, flood-fill từ ô người chơi và xác nhận các lõi chưa lấy cùng exit còn reachable. Chỉ commit thay đổi khi hợp lệ; sau đó revision tăng và hủy path/query cũ. Chỉ làm kiểm tra này khi có sự kiện cổng, không phải mỗi repaint.

Khi bị bắt: kiểm tra bất tử; giảm đúng một máu; nếu hết máu chuyển Lost; nếu còn thì xóa move/path/request và hồi sinh các thực thể, giữ collected/score và đồng hồ. Spawn phải được đánh dấu reserved khi xây màn; cổng không được nằm trên spawn. Sau respawn tăng request generation của NPC hoặc hủy active request để kết quả nguồn cũ không được áp dụng.

## 4. Query NPC và vòng đời kết quả

```java
// Pseudocode - service mới bao quanh Pathfinder.Search
record PathIdentity(long runId, long requestId, long mapRevision,
                    int agentId, int source, int goal,
                    Pathfinder.Algorithm algorithm) {}
GamePathScheduler.requestLatest(agentId, desiredGoal);
GamePathScheduler.invalidateMap(newRevision);
GamePathScheduler.cancelRun(runId);
GamePathScheduler.advanceFrame(budgetMillis);
GamePathScheduler.drainCompleted();
```

Trong game chỉ có một active Search của scheduler để hạn chế RAM; một hàng FIFO giữ các agentId cần xử lý, không chứa một entry mới cho mỗi sample mục tiêu. Mỗi agent có cờ queued và latestDesiredGoal. Cập nhật mục tiêu cho agent đã queued chỉ thay dữ liệu, không thêm bản sao vào queue. Active search giữ goal snapshot; mục tiêu mới vào pending.

Phải phân biệt:

| Sự kiện | Active search | Tuyến đang có |
|---|---|---|
| Chỉ player đổi goal | Cho phép hoàn thành về goal snapshot | Có thể dùng nếu revision không đổi và bước kế hợp lệ |
| Map đổi revision | Hủy | Bỏ; replan từ ranh giới ô an toàn |
| Restart/respawn | Hủy theo run/request | Bỏ |
| Đổi thuật toán khi pause | Hủy và khởi tạo lại | Không gắn kết quả cũ dưới nhãn thuật toán mới |
| NO PATH | Hoàn thành trạng thái thất bại | Chờ goal/map thay đổi rồi query mới |

Trước khi bắt đầu active search, NPC hoàn thành bước đang đi và chờ ở source. Trước commit xác nhận đủ runId, requestId, mapRevision, agentId, algorithm và source. Nếu sai, bỏ kết quả và ghi số staleDiscarded. Nếu chỉ goal snapshot cũ hơn latestDesiredGoal thì kết quả vẫn hợp lệ cho snapshot đó; có thể cho NPC đi ít nhất một bước an toàn trước khi dừng để query lại, tránh vòng lập kế hoạch khiến NPC đứng mãi. Inspector phải ghi rõ goal đã dùng và tuổi query.

Không tính latency đường đi bằng thời gian vẽ. Đo queueWait từ lúc query được enqueue tới lúc khởi tạo Search; routeElapsed từ khởi tạo tới result; nếu search bị chia frame, routeElapsed có cả thời gian chờ giữa các frame. Dùng computeNanos riêng cho CPU-work trong constructor/step, ghi rõ chưa gồm toàn bộ reconstruction. End-to-end và compute phải là hai cột riêng.

## 5. Resource, build và phát hành

LevelLoader đọc getResourceAsStream từ JAR. Nếu tham số Lab import là đường dẫn người dùng chọn, xử lý đó như nguồn ngoài và validate trước khi thay state. Thiếu resource phải báo tên resource và trở lại menu, không tiếp tục với level rỗng.

build.ps1 hiện tại đóng entry point SandboxApp. Khi game đạt vertical slice mới đổi main sang GameLauncher và thêm tài nguyên vào JAR. GameLauncher hỗ trợ --lab để giữ khả năng kiểm tra sandbox. Resource phải được đóng trong JAR, không chỉ copy bên cạnh rồi giả định cwd đúng.

Bản game đầu tiên dùng tên artifact mới GridEscape.jar để tránh nhầm với PathfindingSandbox.jar baseline. Có launcher riêng run-game.cmd; run.cmd hiện tại có thể tiếp tục chạy baseline đến khi chuyển giao chính thức. README phải ghi rõ lệnh nào mở bản nào và tính năng nào đã kiểm tra.

Người thực hiện có thể chỉ có Java 17+ để chạy, không cần JDK. Người build cần JDK. Thử clean launch từ thư mục khác và đường dẫn có khoảng trắng. Bản đóng gói phải gồm source, resources, artifact, hướng dẫn và số liệu gắn phiên bản. Chưa cần tự phân phối Java runtime trong phạm vi P0.

## 6. Thứ tự thực hiện và cổng nghiệm thu

1. **Native probe:** mở cửa sổ nền thật, nhận phím và focus; ghi kết quả. Nếu công cụ không thấy cửa sổ, tiếp tục phần model độc lập nhưng chưa đánh dấu native hoàn tất.
2. **Walking slice:** level resource + model clock + input + renderer, đi được và chặn tường đúng. Test model trước hiệu ứng.
3. **Playable slice:** một lõi, một NPC, cửa thoát, bắt/respawn, thắng/thua, pause/restart. Hoàn thành một lượt bằng thao tác thật.
4. **Game P0:** ba lõi/ba NPC, địa hình trọng số, cổng an toàn, request lifecycle và inspector.
5. **Lab integration:** activate/deactivate/dispose, no hidden timers, 20-100 agents; benchmark không chạy trên paint/EDT.
6. **Release:** T01-T18, phiên đo performance có phạm vi rõ, ảnh game thật, cập nhật báo cáo, rehearsal và checksum.

Mỗi mốc ghi trạng thái planned / in_progress / passed / blocked cùng bằng chứng. Chỉ sửa status của việc thực sự đã hoàn tất. Không dùng “đã có thiết kế” để đánh dấu “đã có tính năng”.

## 7. Chống lệch yêu cầu học phần

Game một màn là sản phẩm P0; 20-100 agents và các grid 50..500 nằm ở Lab/CLI. Phải bàn giao cả hai. Game phải có sự kiện đổi vật cản thực sự và replan, không chỉ minh họa trong slide. Thuật toán phải là cùng core được benchmark.

Báo cáo hiện tại về sandbox được giữ làm baseline. Sau khi triển khai game, thay ảnh, mô tả luật và kết quả performance bằng bằng chứng của build game; không sửa số liệu cũ thành số liệu game. Báo cáo design này không thay báo cáo kỹ thuật khoảng 20 trang theo yêu cầu học phần.
