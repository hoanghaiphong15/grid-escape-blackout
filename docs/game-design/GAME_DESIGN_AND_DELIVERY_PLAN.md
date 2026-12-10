# GRID ESCAPE - Kế hoạch sản phẩm, thiết kế và kiến trúc

Phiên bản 0.1 - 09/12/2026. Đồ án cá nhân, thời gian còn một tuần theo người thực hiện xác nhận. Tài liệu thiết kế để triển khai; chưa phải bằng chứng game đã được cài đặt. Đề tài học phần giữ A09: Reactive NPC Pathfinding Sandbox.

## 1. Định hướng sản phẩm và hiện trạng

**Sản phẩm đề xuất:** GRID ESCAPE, game 2D nhìn từ trên xuống. Người chơi thu thập ba lõi dữ liệu và tới cửa thoát trong khi NPC truy đuổi trên bản đồ có địa hình trọng số và cổng đóng/mở. Hành vi tìm đường là cơ chế chính của game và cũng là đối tượng đánh giá DSA.

**Mục tiêu sản phẩm:** người xem nhận ra đây là một game có điều khiển, thử thách và điều kiện thắng/thua; sau đó có thể quan sát tại sao NPC chọn đường và kiểm chứng tính đúng của thuật toán. Đồ họa phục vụ khả năng đọc bản đồ và phản hồi hành động.

**Mục tiêu học thuật:** giải thích được mô hình đồ thị, priority queue, relaxation, Manhattan heuristic, tái lập đường đi và giới hạn thời gian xử lý. Phải có kiểm thử và bằng chứng hiệu năng, không chỉ một màn chơi đẹp.

**Hiện trạng đã có:** Grid, Pathfinder, BatchScheduler, chương trình SandboxApp, kiểm thử lõi, benchmark và báo cáo về sandbox. Bộ kiểm thử lõi đã có oracle Bellman-Ford độc lập. GUI sandbox mới được kiểm tra headless; tương tác trên cửa sổ Windows chưa được xác nhận.

**Phần chưa có:** luật game, input người chơi, va chạm, máu, vật phẩm, thắng/thua, thiết kế màn chơi và vòng đời màn hình game. JAR hiện tại mở sandbox, chưa mở GRID ESCAPE. Các biểu đồ benchmark hiện có là kết quả của lõi sandbox, không chứng minh FPS hay độ ổn định của game tương lai.

Tên GRID ESCAPE và hướng trốn thoát là phương án mặc định của bản v0.1. Nếu người thực hiện chọn một thể loại khác, giữ lại các quyết định về lõi tìm đường, phòng thí nghiệm và quy trình nghiệm thu; điều chỉnh vòng chơi trước khi lập trình gameplay.

## 2. Mục tiêu đo được và phạm vi phát hành

| Mã | Kết quả cần đạt | Bằng chứng nghiệm thu |
|---|---|---|
| G01 | Chơi được một màn hoàn chỉnh | Từ menu vào game, di chuyển, lấy đủ vật phẩm, tới cửa, hiện kết quả |
| G02 | Có thử thách và thất bại rõ ràng | NPC bắt được người chơi; hết máu hoặc hết giờ kết thúc lượt |
| G03 | NPC dùng thuật toán thật | Cùng một Pathfinder phục vụ game và Lab; inspector hiển thị tuyến, chi phí, expansions |
| G04 | Thay đổi đồ thị trong lúc chạy | Cổng thay đổi; tuyến cũ bị vô hiệu; NPC không đi xuyên ô chặn |
| G05 | Giữ đủ quy mô A09 | Lab có 20-100 agents, mục tiêu thay đổi, budget và overrun |
| G06 | So sánh có thể tái lập | Cùng map, endpoints và chi phí cho A*/Dijkstra; CSV kèm seed và phiên bản |
| G07 | Nộp và bảo vệ được | Source, JAR, hướng dẫn, báo cáo khoảng 20 trang nội dung, demo 5 phút |

**P0 - bắt buộc:** một màn 25x17; ba lõi; ba NPC; ba máu; giới hạn thời gian; pause/restart; NPC đuổi người chơi; một loại địa hình chậm; cổng động; A*/Dijkstra; Lab kế thừa yêu cầu A09; test và đóng gói. Các con số cân bằng là tham số thiết kế ban đầu, sẽ điều chỉnh sau playtest.

**P1 - làm sau khi P0 ổn định:** thêm hai màn, EMP làm choáng ngắn hạn, âm thanh, hiệu ứng chuyển cảnh, lưu điểm cao, thêm tính cách tuần tra. Nếu ngày 4 chưa có vòng chơi hoàn chỉnh, loại toàn bộ P1 khỏi bản nộp.

**Ngoài phạm vi tuần này:** 3D, multiplayer, tài khoản, API server, database, leaderboard online, procedural world lớn, tránh va chạm tối ưu giữa các NPC, D* Lite, phần cứng hard real-time. Không cần những thành phần này để chứng minh A09.

Gameplay có ít NPC để người chơi đọc tình huống. Lab có nhiều agents để đánh giá tải. Không biến chế độ 100 NPC thành yêu cầu bắt người chơi phải sống sót giữa 100 kẻ địch.

## 3. Gameplay và quy tắc vận hành

**Vòng chơi:** xem mục tiêu, di chuyển, chọn đường an toàn, lấy lõi, né NPC/cổng, đủ ba lõi thì mở cửa thoát, thắng hoặc thất bại, chơi lại. Một lượt mục tiêu dài khoảng 2-4 phút; đây là mục tiêu playtest, chưa phải số liệu thực nghiệm.

| Thành phần | Quy tắc P0 |
|---|---|
| Người chơi | WASD hoặc phím mũi tên; chỉ bốn hướng; không đi chéo |
| Vật phẩm | Ba vị trí cố định, nhặt đúng một lần khi đến ô; mỗi lõi +100 điểm |
| Cửa thoát | Chỉ thắng khi tới cửa sau khi thu đủ ba lõi |
| NPC | Ba NPC truy đuổi vị trí người chơi được lấy mẫu; biết toàn bản đồ, chưa có tầm nhìn |
| Địa hình | Đường cost 1; vùng chậm cost 4; thời gian đi vào ô tỷ lệ với cost cho cả hai phía |
| Va chạm | Cùng ô hoặc đổi chỗ trong cùng bước logic được coi là bị bắt |
| Bị bắt | Mất một máu; hồi về spawn; thời gian bất tử ngắn; NPC trở về spawn; giữ lõi đã nhặt |
| Kết thúc | Không còn máu hoặc đồng hồ về 0 thì thua; tới cửa đủ lõi thì thắng |
| Điểm | +100/lõi, +500 thoát; cộng thời gian còn lại làm thưởng; không âm |
| Pause | Dừng đồng hồ gameplay, NPC, cổng và chuyển động; không tự mất thời gian khi mở Lab |

Thông số ban đầu: 120 giây/màn; player 120 ms/ô cost 1; NPC 220 ms/ô cost 1; bất tử sau va chạm 1,5 giây; cổng đổi trạng thái mỗi 8 giây. Chưa coi đây là cân bằng cuối. Chỉ chỉnh giá trị cấu hình trong playtest, không thay đổi luật tìm đường để tạo lợi thế bí mật.

**Chuyển động:** mỗi thực thể giữ ô đã đến và ý định đi tới ô kế tiếp. Khi bắt đầu bước, kiểm tra ô đích đi được; thời lượng bước = thời gian cơ bản x trọng số ô đích. Render nội suy giữa hai ô, còn logic va chạm theo ô. Chỉ commit ô mới sau khi hết thời lượng bước.

**Cổng:** không đóng vào ô đang được chiếm hoặc đang là đích của một bước chưa xong. Không đóng nếu làm các vật phẩm còn lại hoặc cửa thoát mất khả năng tiếp cận từ người chơi; dùng kiểm tra flood-fill. Bỏ qua lần đóng và báo trạng thái nếu không an toàn. Cổng không tạo ra màn thua chỉ vì một thay đổi đồ thị không thể giải.

**Luật va chạm có thứ tự:** cập nhật vị trí, kiểm tra bắt, áp dụng hồi sinh nếu bị bắt; nếu không bị bắt mới nhặt lõi và xét cửa thoát. Máu chỉ giảm một lần trong khoảng bất tử. Hết giờ được xử lý trước các hành động mới của tick đó.

## 4. Luồng màn hình và thiết kế tương tác

| Màn hình | Nội dung chính | Hành động chính |
|---|---|---|
| Menu | Tên game, mục tiêu ngắn, cách chơi | Chơi, Lab, thoát |
| Chơi | Bản đồ, người chơi, NPC, lõi, cổng, cửa thoát | Di chuyển, pause, bật/tắt overlay |
| Pause | Giữ hình bàn chơi, dừng đồng hồ | Tiếp tục, khởi động lại, về menu |
| Kết quả | Thắng/thua, điểm, số lõi, thời gian | Chơi lại, về menu |
| Lab | Editor bản đồ, start/goal, thuật toán, trace, agents/budget, bảng số liệu | Step, play, sửa map, batch, export |

HUD game chỉ hiện thông tin phục vụ người chơi: máu, thời gian, số lõi, trạng thái cửa. Tên lớp Java, map revision và backlog không nằm trong HUD mặc định. Inspector DSA là panel riêng bật bằng Tab hoặc nút quan sát, dùng trong demo học thuật.

WASD/mũi tên di chuyển; P hoặc Escape pause; R restart; Tab bật inspector. Trong Lab, có nút A*/Dijkstra, Step và Play; có thể chọn NPC đang quan sát. Restart xóa phím đang giữ, accumulator, công việc tìm đường và dữ liệu lượt cũ trước khi tạo lượt mới.

Mở Lab sẽ pause lượt chơi. Rời Lab chỉ tiếp tục khi người dùng bấm tiếp tục; không âm thầm chạy các timer của màn hình đang ẩn. Thay thuật toán trong game thực hiện khi pause hoặc ở ranh giới tick, hủy công việc cũ và lên kế hoạch lại; không đổi comparator của heap đang tồn tại.

Trạng thái thắng/thua phải vừa có chữ vừa có màu. Lõi dùng hình thoi, NPC dùng ký hiệu riêng, người chơi dùng biểu tượng khác NPC. Tập trung phím phải được giữ sau thao tác menu; mất focus cửa sổ sẽ pause để tránh chết khi người chơi đang ở ứng dụng khác.

Hình gameplay kèm theo là wireframe thiết kế. Các ô, số HUD và đường đi minh họa bố cục, không phải ảnh game đã chạy hoặc số đo benchmark.

## 5. Định hướng mỹ thuật và thiết kế màn

**Chủ đề:** phòng thí nghiệm dữ liệu có hệ thống tuần tra. Người chơi lấy lõi rồi rời khỏi khu vực. Không cần cốt truyện dài hoặc asset bên ngoài để giải thích nhiệm vụ.

| Vai trò | Cách thể hiện | Mã màu đề xuất |
|---|---|---|
| Nền | Tối, ít chi tiết; không cạnh tranh với nhân vật | #0B1220 |
| Sàn | Các ô rõ nhịp, họa tiết nhẹ | #172538 |
| Tường | Khối đặc, viền sáng vừa đủ | #334761 |
| Người chơi | Hình tròn/nhân vật cyan, ký hiệu P | #52D9E9 |
| NPC | Dạng tuần tra đỏ, ký hiệu N | #F27786 |
| Lõi | Hình thoi vàng, ký hiệu C | #F3CA68 |
| Cửa mở | Khung xanh lá, chữ EXIT | #6ED6A8 |
| Trace | Lớp phủ xanh tím, không che vật cản | #91A7F5 |

Thiết kế cơ sở ở 1280x800; phải sử dụng được tại 1024x768. HUD chữ tối thiểu 16 px ở kích thước thiết kế. Không phụ thuộc duy nhất vào màu để nhận diện vật thể. Tắt nhấp nháy nhanh; hiệu ứng chỉ dùng để xác nhận nhặt lõi, bị bắt và mở cửa.

Màn P0 là 25x17, có nhiều vòng đi để có thể né NPC. Bố trí ba lõi ở ba nhánh khác nhau, ít nhất một đường thường và một đường qua vùng chậm để tạo lựa chọn. Cổng nằm trên đường có phương án vòng, không nằm ngay spawn/exit hoặc chồng vật phẩm. NPC spawn đủ xa để người chơi có vài giây đọc hướng dẫn.

LevelValidator kiểm tra: kích thước, ký tự hợp lệ, spawn/exit/lõi không trùng sai quy định, endpoints đi được, các mục tiêu truy cập được, NPC có ô xuất phát hợp lệ. Màn hỏng bị từ chối trước khi bắt đầu; hiện lỗi cụ thể thay vì vào một lượt không thể hoàn thành.

## 6. Kiến trúc ứng dụng và ranh giới trách nhiệm

Đây là ứng dụng desktop một tiến trình. Chia bốn lớp logic: presentation, application, domain và algorithm/infrastructure. Không cần HTTP backend hay database. Khái niệm fullstack ở đây được áp dụng bằng cách sở hữu toàn bộ trải nghiệm, mô hình trạng thái, thuật toán, dữ liệu, kiểm thử và phát hành.

| Thành phần | Sở hữu | Không được làm |
|---|---|---|
| GamePanel / GameRenderer | Vẽ snapshot, HUD, overlay | Không sửa Grid hoặc tự tính đường trong paint |
| GameController | Phím, vòng lặp, chuyển màn, pause/focus | Không tự cài lại A*/Dijkstra |
| GameModel | Máu, lõi, điểm, movement, kết thúc, clock | Không import Swing/AWT hoặc dùng thời gian thật trực tiếp |
| PathPlanningService | Query NPC, coalescing, revision, budget, kết quả | Không cập nhật điểm/máu hoặc vẽ |
| Pathfinder | Search/step/result, tối ưu chi phí | Không biết người chơi, màn hình hay bàn phím |
| LevelLoader / Validator | Đọc tài nguyên, kiểm tra màn | Không khởi động lượt với dữ liệu chưa kiểm tra |
| Metrics / RunRecorder | Snapshot số đo, CSV, thông tin phiên bản | Không chặn EDT bằng I/O lớn |

Một Shell dùng CardLayout cho Menu, Game, Lab và Results. SandboxApp cần thêm hook activate/deactivate/dispose để dừng timer/worker khi ẩn. Giữ một màn hoạt động tại một thời điểm. Main mới dự kiến là GameLauncher; main SandboxApp vẫn dùng được cho chẩn đoán.

Để tránh refactor lan rộng trong một tuần, giữ cấu trúc src hiện tại và ranh giới lớp rõ ràng. Tên layer trong sơ đồ là ranh giới logic, không phải cam kết chuyển toàn bộ mã sang hệ package mới. Không để class mới trong named package import class cũ ở default package.

**Nguyên tắc dependency:** giao diện gọi controller; controller ra lệnh model và planning; planning gọi Pathfinder/Grid. Domain không gọi ngược giao diện. I/O nhận snapshot, không nhận tham chiếu GameModel đang thay đổi. Lõi A*/Dijkstra chỉ có một bản cài đặt.

## 7. Vòng lặp, ownership và luồng dữ liệu

**Ownership:** EDT sở hữu duy nhất trạng thái game đang sống. GameModel không có thread riêng. Người kiểm thử gọi model với delta/tick được truyền vào để chạy không cần cửa sổ. Benchmark là chương trình riêng, không chạy hàng trăm truy vấn nặng ngay trong callback vẽ.

Timer Swing yêu cầu repaint khoảng 16 ms/lần. Controller dùng System.nanoTime để đo thời gian thực và accumulator để chạy tick logic 50 ms. Mỗi callback chỉ xử lý tối đa ba tick tích lũy; phần vượt được ghi là simulation lag. Đồng hồ hết giờ trừ thời gian thực đang chơi, không phụ thuộc số frame vẽ; pause sẽ reset mốc thời gian và không cộng thời gian đã pause.

Thứ tự callback: nhận lệnh đã xếp hàng; xử lý pause/restart; tính elapsed đang chơi; xử lý hết giờ; bước mô phỏng movement/va chạm/nhặt đồ; phát yêu cầu replanning; cấp budget tìm đường; commit kết quả hợp lệ; tạo snapshot render và repaint. Tất cả thao tác commit trạng thái diễn ra trên EDT.

Budget tìm đường mặc định 4 ms/callback là mục tiêu mềm. Đo toàn bộ phần planning, gồm khởi tạo search và dựng path. Kiểm tra deadline giữa các heap pop. Không khẳng định 60 FPS chỉ vì Timer được đặt 16 ms; p95 callback/frame thực tế phải được đo riêng. Nếu bị quá tải, giữ đường an toàn hiện có hoặc cho NPC chờ, không bỏ kiểm tra tường để bù tốc độ.

Ghi log/export và benchmark dùng worker sau khi đã chụp snapshot bất biến. Khi worker hoàn thành, trả thông báo về EDT. Không giữ Grid sống để worker vừa đọc vừa bị chỉnh sửa. Tạm thời không mở thêm thread tìm đường cho từng NPC.

## 8. NPC AI, mục tiêu thay đổi và an toàn tuyến đường

NPC P0 có các trạng thái NeedsPath, Planning, Following, NoPath và Respawning. NPC biết vị trí mục tiêu được lấy mẫu, chưa có tầm nhìn/stealth. Mỗi NPC có id, cell, spawn, moveIntent, path, pathIndex, activeRequestId, plannedGoal và latestDesiredGoal.

Lấy mẫu vị trí người chơi mỗi 250 ms và khi có sự kiện quan trọng. Mỗi NPC chỉ có một query đang thực thi và một mục tiêu chờ mới nhất. Không khởi tạo lại toàn bộ search sau mỗi pixel hay mỗi repaint.

**Chống kết quả cũ:** PathRequest mang runId, requestId, mapRevision, agentId, source và goal snapshot. Chỉ commit nếu lượt còn đúng, request còn active, revision còn đúng và NPC còn ở source. NPC dừng ở ranh giới ô khi cần replan để nguồn không tự thay đổi trong lúc chờ.

**Tránh hủy mãi không xong:** nếu chỉ người chơi đổi mục tiêu, lưu latestDesiredGoal cho lượt kế tiếp; không hủy search đang chạy sau mỗi mẫu. Kết quả vẫn là đường tối ưu tới goal snapshot đã chụp, không được gọi là đường tối ưu tới vị trí người chơi hiện tại. Inspector hiển thị plannedGoal và độ cũ mục tiêu. Sau khi áp dụng kết quả, enqueue mục tiêu mới nếu cần.

Nếu bản đồ đổi, hủy query thuộc revision cũ, bỏ tuyến không còn tối ưu theo map mới, lên query mới. Trước khi bắt đầu mỗi bước NPC vẫn kiểm tra ô kế tiếp và revision. NO PATH khiến NPC chờ sự kiện đổi map/goal, không retry cùng query mỗi frame.

GamePathScheduler bổ sung điều phối mục tiêu động. BatchScheduler hiện tại phù hợp batch endpoint cố định nhưng chưa có request identity và coalescing theo NPC. Tái sử dụng Search, kết quả và deadline contract; không coi việc gắn trực tiếp BatchScheduler hiện tại vào game là đã giải quyết toàn bộ AI.

NPC chưa tránh nhau. Va chạm giữa NPC và người chơi là luật game, còn chống va chạm giữa các NPC là một bài toán khác. Không quảng bá tính năng multi-agent collision-free trong bản nộp.

## 9. Hợp đồng dữ liệu và lưu trữ

| Dữ liệu | Trường chính | Quy tắc |
|---|---|---|
| LevelDefinition | schemaVersion, grid, spawn, exit, cores, npcSpawns, gates | Tất cả cell id hợp lệ và mục tiêu cần thiết truy cập được |
| GameState | runId, phase, levelId, health, score, remainingMs, collected | Chỉ thay đổi qua lệnh/tick; một trạng thái terminal mỗi lượt |
| EntityState | id, cell, previousCell, moveIntent, moveRemainingMs | Không bắt đầu move vào tường; không hai move chồng nhau |
| PathRequest | runId, requestId, mapRevision, source, goal, algorithm | Snapshot bất biến cho một lần search |
| PathResult | identity, found, cost, path, metrics | Phải xác thực identity trước commit |
| FrameMetrics | elapsedMs, simLagMs, planningMs, completed, pending, overBudget | Phân biệt mục tiêu budget và thời gian đo thực tế |

P0 đọc level từ tài nguyên đóng trong JAR: bản đồ ASCII và metadata .properties theo schemaVersion=1. Java Properties hỗ trợ sẵn, tránh thêm thư viện JSON trong tuần này. Dữ liệu level gồm spawn=x,y; exit=x,y; danh sách cores và npcSpawns; cặp ô cổng. Tọa độ dùng zero-based (x,y). Không dùng parser kiểu split đơn giản cho định dạng CSV tổng quát.

Lab giữ ASCII import/export hiện có. Bổ sung giới hạn kích thước file trước khi đọc, tối đa 500x500, giới hạn ký tự và thông báo lỗi hàng/cột. Import chỉ thay thế bản đồ sau khi validate xong; không để lỗi nửa chừng làm hỏng lượt hiện tại.

CSV kết quả dùng header ổn định và Locale.ROOT cho số thập phân; gồm mode, runId, mapHash, seed, algorithm, grid size, sampleCount, latency scope, average, p95, expansions, budget, overruns và runtime. Không đưa dữ liệu cá nhân vào log. Map hash và phiên bản build giúp tránh so sánh số liệu từ hai bản đồ hoặc hai bản mã khác nhau.

Game không cần lưu tiến trình hoặc điểm cao ở P0. Thiếu quyền ghi export không làm crash game; giữ dữ liệu trong bộ nhớ và cho chọn vị trí khác. Thông tin game, pause và input không phụ thuộc mạng.

## 10. Phòng thí nghiệm DSA và phương pháp đánh giá

Lab giữ editor, start/goal, Step/Play và so sánh A*/Dijkstra. Mặc định trace một NPC được chọn; batch 20-100 agents không lưu toàn bộ trace cho mọi người vì có thể tốn O(KV) bộ nhớ. Trên game, overlay mặc định tắt; bật lên chỉ thay cách vẽ, không đổi kết quả AI.

Truy vấn chuẩn: cùng Grid snapshot, source, goal và chi phí cho hai thuật toán. So sánh found và cost; không bắt buộc cùng chuỗi ô khi có nhiều đường tối ưu. Kiểm tra trực tiếp adjacency, ô chặn và tổng entry cost. Bản đồ nhỏ dùng Bellman-Ford độc lập; so sánh hai chế độ của cùng một engine chưa đủ để phát hiện lỗi dùng chung.

Đo riêng: latency route end-to-end; queue wait; planning per frame; callback/frame elapsed; expansions; peak open entries; p50/p95; backlog; số overrun; heap proxy. Không dùng con số constructor/step làm đại diện cho cả frame game. Không xem peak heap-pool là RSS hoặc số byte chính xác của thuật toán.

Giữ các quy mô catalog: 50x50, 100x100, 250x250, 500x500; no path; weighted detour; start=goal; 100 thay đổi liên tiếp; 20/50/100 agents và budget 1/4/16 ms. Chế độ game chuẩn chỉ dùng 25x17 với ba NPC; benchmark lớn chạy ở Lab/CLI.

Mục tiêu nghiệm thu hiệu năng game: p95 callback không quá 33,3 ms trong phiên đo 60 giây trên máy trình bày, 1280x800, màn P0, ba NPC; input phản hồi ở bước logic kế tiếp nếu không đang đi dở. Đây là ngưỡng thiết kế phải đo, chưa phải kết quả đã đạt. Ghi warmup, số mẫu, runtime và cấu hình máy. Budget 4 ms vẫn được báo overrun nếu vượt, không làm tròn để che.

Nếu không đạt: giảm hiệu ứng/trace, giảm số repaint dư và tối ưu vùng vẽ; tiếp theo điều chỉnh cadence lấy mục tiêu. Không giảm bài toán chuẩn hoặc bỏ dữ liệu benchmark để tạo số đẹp. Mọi thay đổi cấu hình phải ghi vào kết quả.

## 11. Ma trận kiểm thử và tiêu chí nghiệm thu

| Mã | Ca kiểm thử bắt buộc | Kết quả mong đợi |
|---|---|---|
| T01 | Nhấn/giữ bốn hướng, góc map, tường | Không xuyên tường/đi chéo hoặc ra ngoài |
| T02 | Đi vào cost 4 và cost 1 | Thời gian bước đúng tỷ lệ, route cost đúng định nghĩa |
| T03 | Lấy cùng lõi nhiều lần | Chỉ cộng điểm và số lõi một lần |
| T04 | Tới cửa trước/sau đủ lõi | Trước: chưa thắng; sau: thắng đúng một lần |
| T05 | NPC cùng ô hoặc đổi chỗ với player | Mất máu theo luật, không trừ liên tiếp trong bất tử |
| T06 | Hết máu, hết giờ, restart | Terminal đúng; restart xóa trạng thái lượt cũ |
| T07 | Pause/mất focus/mở Lab | Clock và AI không tiếp tục chạy ngầm |
| T08 | Cổng đóng vào ô occupied/reserved | Từ chối lần đóng, không kẹt thực thể trong tường |
| T09 | Cổng làm mất đường tới mục tiêu | Từ chối hoặc báo rõ; màn P0 luôn còn khả năng hoàn thành |
| T10 | Edit/đổi thuật toán/restart khi search chưa xong | Kết quả cũ không commit vào lượt mới |
| T11 | Player đổi ô liên tục | Query không bị hủy vô hạn; backlog được coalesce |
| T12 | NPC nhận NO PATH | Chờ thay đổi map/goal, không lặp lại mỗi frame |
| T13 | 300 random + 100 mutation trên lõi | Khớp oracle, đường hợp lệ |
| T14 | 20/50/100 query và soft budget | Hoàn thành đúng; đo pending, elapsed và overrun |
| T15 | File sai/cỡ lớn/không ghi được | Từ chối có thông báo; trạng thái cũ còn nguyên |
| T16 | Chạy JAR từ thư mục khác | Đọc resource level trong JAR đúng, không lệ thuộc cwd |
| T17 | Native Windows, resize, DPI, bàn phím | Chơi được qua cửa sổ thật, không chỉ headless |
| T18 | Soak 10 phút, pause/restart nhiều lần | Không tăng timer/worker vô hạn hoặc giữ trạng thái cũ |

Unit test dùng model clock được truyền vào, không sleep để chờ luật game. Integration test nối model-planning-input-render headless; native test kiểm tra phần mà headless không chứng minh được. Manual playtest tập trung dễ hiểu mục tiêu, cân bằng tốc độ và cảm giác bị bắt.

Definition of Done: P0 pass toàn bộ ca bắt buộc; có một lượt thắng và một lượt thua trên cửa sổ thật; có video hoặc ghi nhận thao tác; A09 không mất yêu cầu; không lỗi stale path; report khớp build hiện tại; JAR chạy trên máy trình bày; ZIP mở và checksum đúng. Nếu native test chưa làm, không đánh dấu game hoàn thành.

## 12. Kế hoạch một tuần và critical path

Đánh số D1-D7 tương đối từ lúc bắt đầu triển khai. Người thực hiện báo còn một tuần nhưng chưa cung cấp giờ đóng cổng, nên không tự tạo lịch nộp theo ngày/giờ tuyệt đối. Kế hoạch giả định có thể dành khoảng 30 giờ thực thi và 6 giờ dự phòng trong tuần; đây là ước lượng cần điều chỉnh theo thời gian thực tế.

| Ngày | Kết quả bàn giao | Ước lượng | Điều kiện qua mốc |
|---|---|---|---|
| D1 | Chốt thiết kế, test mở native, skeleton model/input/render | 4 giờ | Cửa sổ thật mở, input hoạt động, level resource tải được |
| D2 | Một vertical slice: di chuyển, một lõi, một NPC, cửa thoát | 5 giờ | Có lượt thắng/thua thật, chưa cần mỹ thuật đầy đủ |
| D3 | Đủ luật P0, weighted movement, cổng, request identity | 5 giờ | Không stale path/xuyên tường, pause/restart đúng |
| D4 | Hoàn thiện giao diện, nối Lab, trace, chọn thuật toán | 4 giờ | Chơi và quan sát DSA trong cùng gói; khóa thêm tính năng |
| D5 | Test tự động, native/playtest, benchmark và sửa lỗi | 5 giờ | Các ca P0 pass; số liệu và build được ghi nhận |
| D6 | Cập nhật báo cáo, ảnh thật, hướng dẫn và tập demo | 4 giờ | Tài liệu mô tả đúng game đã build, demo 5 phút trọn vẹn |
| D7 | Regression gọn, đóng gói, rehearsal, dự phòng | 3 giờ + 6 giờ dự phòng | Có gói nộp kiểm chứng, còn thời gian xử lý lỗi |

Critical path: native launch -> vertical slice -> AI/cổng an toàn -> tích hợp Lab -> nghiệm thu -> báo cáo -> đóng gói. Mỹ thuật nâng cao không được chặn đường này. P1 chỉ vào nếu có thể giữ nguyên ngày khóa tính năng D4 và dự phòng D7.

Nếu D1 bị chặn native, xử lý trước việc làm asset. Nếu hết D2 chưa có vòng chơi, cắt màn bổ sung, EMP, âm thanh, lưu điểm. Nếu D4 chưa ổn, chỉ giữ một màn, dùng hình học thay sprite, giữ nguyên thuật toán và kiểm thử A09. Không cắt test correctness, trạng thái thắng/thua hoặc native check để kịp thêm hiệu ứng.

Anh cần tham gia ba điểm: xác nhận loại game/phạm vi, chạy bản native nếu công cụ không tiếp cận desktop, và luyện giải thích thuật toán. Việc xác nhận MSSV/cách đăng ký/giờ nộp không được để tới lúc đóng gói.

## 13. Quyết định kiến trúc, rủi ro và kế hoạch dự phòng

| ADR | Quyết định | Lý do và đánh đổi |
|---|---|---|
| ADR-01 | Java 17 + Swing/Java2D | Tái sử dụng mã, không thêm engine/dependency; tự quản lý input/render |
| ADR-02 | Game và Lab dùng một Pathfinder | Bằng chứng DSA gắn với hành vi; phải quản lý trace và lifecycle rõ |
| ADR-03 | EDT là owner trạng thái, search có budget | Tránh race; giới hạn mềm và cần đo callback thật |
| ADR-04 | Game ít NPC, Lab 20-100 | Chơi được và kiểm chứng tải riêng; phải nói rõ hai chế độ |
| ADR-05 | Replan toàn bộ sau đổi map | Dễ chứng minh đúng; chưa tái sử dụng search tree |
| ADR-06 | ASCII + Properties, không server/database | Đủ dữ liệu offline, ít công cài đặt; không có đồng bộ online |
| ADR-07 | Chưa refactor toàn bộ package trong tuần | Giảm rủi ro migration; layer được giữ bằng trách nhiệm và test |

| Rủi ro | Dấu hiệu cần theo dõi | Hành động |
|---|---|---|
| Phạm vi vượt một tuần | D2 chưa có vòng chơi | Cắt P1, giữ một màn và đồ họa hình học |
| Cửa sổ thật chưa kiểm tra | Chỉ có ảnh offscreen | Native probe D1; phối hợp người thực hiện nếu cần |
| NPC giật/chờ lâu | Callback p95 cao, pending tăng | Coalesce goal, giảm overlay, đo init/recovery, ưu tiên sửa scheduler |
| NPC tìm mãi do target đổi | Hủy query nhiều hơn hoàn thành | Không hủy active vì goal-only; dùng goal snapshot và pending latest |
| Game không công bằng | Spawn bị bắt ngay, cổng khóa mục tiêu | Khoảng cách spawn, bất tử, connected-map guard và playtest |
| Báo cáo lệch sản phẩm | Ảnh/title còn sandbox nhưng nộp game | Ghi nhãn baseline, tạo ảnh game thật và benchmark cho build cuối |
| Nhiều timer vẫn chạy | Mở/đóng Lab làm CPU tăng | Lifecycle activate/deactivate/dispose và soak test |

Chỉ thêm concurrency tìm đường khi đo được nghẽn và có test ownership. Không dùng đa luồng để che thiết kế request/revision chưa rõ. Benchmark hiện tại là mốc so sánh, không phải cam kết hiệu năng bản game.

## 14. Bàn giao, báo cáo và kịch bản bảo vệ

Gói cuối dự kiến có executable JAR mở game/menu; mã nguồn; tài nguyên level; Lab; kiểm thử và lệnh chạy; CSV/ảnh/log cùng phiên bản; báo cáo tiếng Anh khoảng 20 trang nội dung; hướng dẫn tiếng Việt; ZIP và manifest. Có thể mở Lab trực tiếp bằng tham số --lab để thuận tiện bảo vệ.

Báo cáo game cần sửa phần bài toán, implementation, GUI, thử nghiệm và limitations so với bản sandbox. Giữ phân tích A*/Dijkstra đúng với code thực tế. Bổ sung movement theo weight, state machine, cổng và request lifecycle. Không dùng wireframe thiết kế làm ảnh chứng minh game đã chạy. Không thay báo cáo hiện tại thành báo cáo hoàn thành game trước khi triển khai và test.

| Mục báo cáo | Số trang nội dung dự kiến |
|---|---|
| Bài toán game, mục tiêu, ràng buộc | 2 |
| Mô hình đồ thị và DSA | 3 |
| Thiết kế thuật toán và tính đúng | 4 |
| Độ phức tạp và trade-off | 2 |
| Game/GUI/kiến trúc và luồng xử lý | 3 |
| Kiểm thử, benchmark, diễn giải | 4 |
| Giới hạn và kết luận | 2 |

Demo 5 phút: 30 giây giới thiệu nhiệm vụ; 90 giây chơi lấy lõi và tránh NPC; 45 giây cho cổng đổi và xem NPC replan; 60 giây bật inspector/đổi thuật toán trên cùng query; 45 giây Lab 100 agents và overrun; 30 giây bằng chứng test/giới hạn. Dùng kịch bản có seed/map cố định, có phương án no-path trong Lab.

Thông điệp bảo vệ: “Em phát triển game trốn thoát trong đó NPC dùng A*/Dijkstra để tìm đường trên đồ thị có trọng số và thay đổi theo thời gian. Em tách luật game khỏi thuật toán, quản lý request theo revision và đo độ đúng, số ô mở rộng, latency cùng tải xử lý nhiều agents.”

Nguồn yêu cầu: catalog A09 trang 17-18 trong reference/A09_Requirements.pdf và REQUIREMENTS.md của project. Nguồn hiện trạng: src/Grid.java, Pathfinder.java, BatchScheduler.java, SandboxApp.java, evidence/QC.txt và các CSV hiện có. Thông tin cá nhân/một tuần và yêu cầu chuyển thành game do người thực hiện cung cấp trong chat. Tất cả tham số gameplay và class game trong bản này là thiết kế đề xuất, chưa được xác nhận bằng build game.
