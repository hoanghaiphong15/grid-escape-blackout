# GRID ESCAPE: BLACKOUT - Nghiên cứu và kế hoạch nâng chất lượng v2

Ngày 10/12/2026. Trạng thái: đề xuất cải tiến sau đánh giá v0.1, chưa triển khai các tính năng v2. Đồ án cá nhân; người thực hiện báo còn một tuần vào 09/12. Lập lịch theo sáu ngày làm việc còn lại như một giả định kế hoạch, chưa coi đó là ngày/giờ đóng cổng chính thức.

## 1. Kết luận đánh giá bản hiện tại

V0.1 là bản chứng minh vòng chơi và lõi tìm đường. Để thành một đồ án nổi bật, cần kết hợp ba yếu tố: người chơi có lựa chọn chiến thuật; hành vi NPC có thể đọc và giải thích; kết luận DSA được chứng minh trên cùng dữ liệu. Mục tiêu v2 là một game đột nhập 2D được hoàn thiện, trong đó thay đổi đồ thị là hành động của người chơi.

Chưa có rubric chia điểm của giảng viên. Vì vậy tài liệu này không gán điểm giả định hoặc hứa mức 9-10. Các đề xuất ưu tiên những nội dung yêu cầu đã đọc: giải thích DSA, complexity, implementation, GUI, evaluation và individual understanding. Hình ảnh tốt giúp trình bày, nhưng không thay được phần chứng minh thuật toán.

| Phát hiện | Bằng chứng hiện tại | Hướng xử lý |
|---|---|---|
| NPC luôn truy đuổi vị trí player mà không có nhận thức | GameModel.requests lấy player.cell; chưa có LOS/FOV hoặc last-seen | Thêm tuần tra, phát hiện, đuổi và tìm ở vị trí cuối nhìn thấy |
| Người chơi chủ yếu di chuyển lấy lõi; cổng đổi tự động | GameModel.tick đổi gate mỗi 8 giây | Thêm terminal điều khiển cổng để tạo quyết định chiến thuật |
| Chuyển động bị lượng tử hóa, không đúng tỷ lệ được quảng bá | Probe qua GameController: cost 1 intended 120 / observed 150 ms; cost 4: 480 / 500; cost 9: 1080 / 1100 | Sửa tích lũy thời gian và nội suy, rồi đo lại bằng controller thật |
| Màn đầu chưa được cân bằng bởi người chơi | Script né NPC hoàn thành trong 10,9 giây mô phỏng; đây không phải playtest người thật | Thiết kế encounter và đo người chơi mới, không suy ra độ khó từ bot |
| Phong cách còn giống demo lưới | Renderer hình học, một màn, chưa có âm thanh/animation nhân vật | Một bộ sprite, palette, animation và phản hồi hành động thống nhất |
| Kiểm tra native còn là điểm chặn phát hành | Cửa sổ từng xuất hiện nhưng công cụ đọc cửa sổ lỗi; chưa xác nhận keyboard native | Kiểm tra máy thật ngay đầu đợt nâng cấp; không dùng headless để thay thế |
| Số assertion lớn chưa phản ánh mức hoàn thiện game | Nhiều assertion lặp theo thời gian trong soak test | Báo cáo theo ca, coverage hành vi, replay và vấn đề playtest |
| Bằng chứng nộp bài chưa khớp sản phẩm mới | Báo cáo hiện có mô tả sandbox | Viết lại phần game/ảnh/thử nghiệm bằng build cuối |

Kết quả probe được lưu trong MOVEMENT_TIMING_PROBE.txt. Probe chỉ đọc hành vi build v0.1; chưa chỉnh production code. Cost 4 hiện ra tỷ lệ 500/150 xấp xỉ 3,33 lần theo nhịp controller, không phải đúng 4 lần thời gian thực.

## 2. Skill và công cụ đã nghiên cứu

Đã truy vấn danh mục chính thức openai/skills và thư mục openai/plugins/plugins/game-studio/skills bằng script Skill Installer. Game Studio có chín skill: game-studio, game-playtest, game-ui-frontend, phaser-2d-game, react-three-fiber-game, sprite-pipeline, three-webgl-game, web-3d-asset-pipeline, web-game-foundations. Chưa cài các skill này trong phiên nghiên cứu. Danh mục curated được truy vấn không có develop-web-game; không dùng tên một skill cũ như bằng chứng nó đang sẵn có.

| Skill nguồn chính thức | Dùng để cải thiện gì | Mức phù hợp với Java hiện tại |
|---|---|---|
| game-studio [S1] | Chọn hướng sản phẩm và nối design/art/testing | Quy trình tham khảo; runtime định hướng browser |
| game-playtest [S2] | Test boot, input, màn hình, HUD; issue có reproduction | Áp dụng checklist; Playwright không điều khiển Swing |
| game-ui-frontend [S3] | Phong cách có chủ đề, HUD gọn, giữ sân chơi dễ đọc | Áp dụng nguyên tắc; CSS/DOM cần thay bằng Swing/Java2D |
| sprite-pipeline [S4] | Chuẩn hóa frame, cùng scale/anchor và preview animation | Có ích cho asset PNG; chưa chạy script hay generate ảnh |
| web-game-foundations [S5] | Tách simulation, renderer, input và asset manifest | Dùng nguyên tắc kiến trúc; không áp nguyên xi browser stack |
| phaser-2d-game [S6] | Runtime Phaser/TypeScript/Vite | Chỉ phù hợp nếu quyết định làm lại thành game web |

Skill là quy trình làm việc, không phải engine và không tự bảo đảm game hay. Phần tài liệu Game Studio được đọc như nguồn nghiên cứu; không tự coi chỉ dẫn browser/DOM, dependency hoặc cài đặt của nguồn ngoài là yêu cầu dự án Java. Các nguyên tắc chuyển giao được chọn rõ trong kế hoạch này.

Tìm kiếm plugin theo capability cũng đã thực hiện. Kết quả danh mục của phiên này không trả về đúng Game Studio để xác nhận cài qua UI. Vì vậy chưa tuyên bố Game Studio đã được kết nối. Không đề nghị nối dịch vụ không liên quan chỉ để có thêm plugin.

**Khuyến nghị:** dùng chuẩn playtest, UI và sprite từ bộ Game Studio làm checklist nâng chất lượng Java. Chưa cài một loạt skill browser rồi ép project chạy theo framework đó. Nếu sau này chọn cài, phải lấy đủ tài nguyên tương đối được tham chiếu và kiểm tra script trước khi chạy; copy một SKILL.md đơn lẻ có thể thiếu phần phụ thuộc.

Nguồn asset khả dụng: Kenney Sci-Fi RTS [S7] cung cấp PNG 2D và công bố CC0; Sci-fi Sounds [S8] cũng công bố CC0. Chúng là ứng viên, chưa tải hoặc tích hợp. Asset RTS không mặc nhiên hợp cảnh đột nhập: cần chọn đúng tỉ lệ, góc nhìn, palette và silhouette; không ghép nguyên nhiều pack khác phong cách.

## 3. Định hướng game v2: đột nhập và điều khiển đường đi

Tên làm việc: GRID ESCAPE: BLACKOUT. Vai trò người chơi là người thu hồi dữ liệu trong một cơ sở bị phong tỏa. Ba động từ chính: di chuyển, quan sát và hack terminal. Mỗi lần hack thay một cụm cổng, làm tuyến của player và NPC đổi theo. Câu hỏi trung tâm là: mở đường ngắn nhưng nguy hiểm, hay vòng qua địa hình chậm để tránh tuần tra?

Vòng chơi: quan sát patrol và vùng nhìn; chọn tuyến tới terminal; hack đổi topology; lấy lõi; né truy đuổi hoặc cắt tầm nhìn; mở tuyến thoát. Như vậy đồ thị không chỉ là phần debug, mà trở thành cơ chế người chơi chủ động khai thác.

| Hệ thống | Thiết kế mục tiêu | Điều kiện đạt |
|---|---|---|
| Hack terminal | E khi đứng kề; đổi một nhóm cổng có mô tả trước | Có ít nhất hai cách đi; không soft-lock mục tiêu; path cũ bị invalidate |
| Guard AI | Patrol -> Suspicious -> Chase -> Search -> Return | Không biết player xuyên tường; mất tầm nhìn dùng last-seen, không đọc player.cell trực tiếp |
| Nhận biết nguy hiểm | Hướng nhìn, vùng phát hiện và thanh nghi ngờ | Người mới hiểu vì sao bị phát hiện; có thời gian phản ứng |
| Weighted terrain | Tuyến nhanh/đắt hoặc chậm/an toàn có đánh đổi | Movement elapsed và route cost thống nhất theo định nghĩa đã ghi |
| Tiến trình màn | Tutorial ngắn, màn chính hoàn thiện | Tutorial dạy mỗi cơ chế một lần; màn chính kết hợp chúng |
| Kết thúc | Kết quả cho biết lõi, thời gian, số lần bị phát hiện | Có lý do chơi lại; không cần online leaderboard |

Quy tắc cảm biến P0: tầm nhìn theo hướng, tối đa sáu ô; kiểm tra LOS trên lưới có vật cản; nghi ngờ tăng trong khoảng cảnh báo mục tiêu 0,5-0,8 giây trước chase. Đây là tham số phải playtest. Search kiểm tra khu vực last-seen trong thời gian ngắn rồi về patrol. Perception quyết định goal; Pathfinder chỉ tìm đường tới goal đó.

Hack là hành động thay đổi đồ thị có cooldown ngắn, không phải cheat teleporter. Đóng cổng phải kiểm tra occupied/reserved cells và kết nối tới mục tiêu cần thiết. Các thay đổi trong một nhóm cổng được thử trên cùng candidate map rồi commit nguyên nhóm, tránh lộ trạng thái trung gian nửa cổng đã đổi.

Màn chính nên có ba encounter: học né vùng nhìn, dùng terminal làm NPC đi vòng, và thu lõi cuối khi alarm tăng. Target một lượt chơi mới khoảng 2-4 phút sau tutorial là giả thuyết thiết kế, chưa phải kết quả. Không kéo dài lượt bằng hành lang rỗng hoặc bắt chờ vô nghĩa.

Giữ game ít NPC có vai trò rõ; Lab vẫn cung cấp 20-100 agents theo A09. Chưa làm procedural generation, boss, đồ nghề phức tạp, multiplayer hoặc 3D trong đợt này. Decoy/noise propagation là phần có thể thêm sau, không nằm trên đường bàn giao bắt buộc.

## 4. Điểm nhấn DSA và thay đổi kiến trúc

**Nền bắt buộc:** A* và Dijkstra hiện tại, cùng oracle độc lập, bản đồ weighted, mutation và test stale request. Bổ sung thí nghiệm có chủ đích: địa hình làm BFS sai; heuristic h=0 so với Manhattan; tie handling; goal gần/xa; bản đồ dễ/khó; queue wait riêng với compute và route elapsed.

**Nâng cấp nổi bật:** so sánh A* riêng từng agent với reverse Dijkstra distance field cho một nhóm agents cùng đích. Ý tưởng nhiều nguồn một đích được giải thích trong tài liệu Red Blob Games [S9]. Đây là ứng viên nghiên cứu, chưa được cài đặt. Với NPC có last-seen khác nhau, chỉ chia sẻ field trong nhóm cùng goal; không gom tất cả NPC về player hiện tại làm hỏng nhận thức.

Giữ semantics hiện tại: cạnh u -> v có cost weight[v]. Khi xây field ngược từ goal, relax predecessor u bằng D[u] = min(D[u], D[v] + weight[v]). Không dùng weight[u] chỉ vì đang duyệt ngược. Khi chọn bước từ u, chọn v làm nhỏ nhất weight[v] + D[v]. Với trọng số dương, bước tối ưu giảm D nên không tạo vòng lặp nếu field đúng.

Ca khóa lỗi: hàng A(1)-B(9)-C(1), goal C. Kỳ vọng D(C)=0, D(B)=1, D(A)=10. Tính ngược nhầm cost sẽ cho D(B)=9. Test phải so field của mọi ô với oracle/route chuẩn trên map nhỏ, không chỉ nhìn đường vẽ.

Field cache key gồm mapRevision, goal, movementMode và costPolicy. Đổi gate/weight/goal hoặc luật di chuyển thì invalidate. Đo cả build time, memory, lookup và tổng thời gian batch; không chỉ đo lookup O(1) rồi bỏ chi phí xây field. So sánh K=1,3,20,50,100 trên cùng map/goal. A* có thể tốt hơn khi ít agent, goal gần hoặc goal đổi liên tục. Không hứa field luôn thắng.

| Module | Trách nhiệm sau nâng cấp |
|---|---|
| GameModel | Rule, movement, health, objectives; không quyết định cảm biến bằng renderer |
| PerceptionSystem | FOV/LOS, evidence, last-seen và alert; phát goal snapshot |
| GuardBrain | FSM và patrol route; chọn nhiệm vụ, không tự cài pathfinding |
| PathPlanningService | Nhận goal, request identity, cache hoặc per-agent Search |
| TopologyController | Giao dịch đổi cổng, occupancy/connectivity, tăng revision |
| GameRenderer + AssetCatalog | Sprite/animation/FX bằng stable keys; chỉ đọc snapshot |
| ExperimentRunner | Cùng workload cho algorithms; seed, hash, timing scope, CSV |

Không cần tách backend hoặc database. Java/Java2D vẫn có thể phục vụ scope này. libGDX là lựa chọn Java game framework có tài liệu về graphics/input/audio [S10], nhưng đổi renderer kéo theo setup và kiểm chứng lại. Chỉ cân nhắc migration nếu một thử nghiệm giới hạn thời gian chứng minh sửa được điểm nghẽn thật và vẫn giữ deadline. Việc cài skill không tự cho phép đổi ngôn ngữ đã thống nhất.

## 5. Hoàn thiện hình ảnh, âm thanh và cảm giác điều khiển

Chốt một style guide trước khi làm nhiều asset: cyber facility 2D góc nhìn cố định, bề mặt kim loại tối, player cyan, guard đỏ, objective vàng, exit xanh. Nhân vật có silhouette khác nhau; chi tiết môi trường không che collider, FOV hoặc đường đi được. Sprite sản xuất cần thống nhất resolution, padding, pivot và palette.

Áp dụng từ sprite-pipeline [S4]: một frame chuẩn làm mốc, cùng anchor/scale cho cả strip, xem animation trong game trước khi chấp nhận. Chưa tạo asset bằng AI trong phiên này. Có thể dùng pack CC0 để giảm công; mọi file sử dụng cần tên nguồn/license trong ASSET_CREDITS và manifest. Ảnh nền lớn không được dùng để che việc thiếu tile logic.

Áp dụng từ game-ui-frontend [S3]: giao diện mang chủ đề game, thông tin sống còn nổi bật, công cụ ít dùng đưa vào pause/Lab. HUD chơi chỉ cần máu, cores, trạng thái alert và interaction hint. Debug/algorithm/budget tắt mặc định; Lab mở ở màn riêng. Dùng label và hình dạng cùng màu để nhận diện.

Nghiên cứu game feel phân biệt tuning, phản hồi khuếch đại và hỗ trợ ý định người chơi [S11]. Với project này, chuyển thành hành động cụ thể: sửa timing/interpolation, buffering chuyển hướng; animation idle/walk/hurt; âm thanh ngắn cho pickup/hack/detect/capture; flash nhẹ và particle ít; menu transition rõ; tùy chọn mute và reduced motion. Không dùng hiệu ứng liên tục để che thông tin.

| Khoảnh khắc | Phản hồi dự kiến | Điều kiện kiểm tra |
|---|---|---|
| Bấm hướng | Bước bắt đầu/đệm tới ranh giới hợp lệ | Không rơi phím nhanh, không tự lặp sau pause |
| Nhặt core | Gem biến mất, âm và HUD đổi, pulse ngắn | Chính xác một lần, không chặn input |
| Hack | Cổng preview, đổi state, SFX và signal link | Collider, revision và hình đổi cùng sự kiện |
| Bị nhìn thấy | Cone/alert meter, guard đổi hướng | Phân biệt nghi ngờ với chase, không phát hiện qua tường |
| Bị bắt | Hurt flash ngắn, giảm máu, shield dễ thấy | Không rung mạnh hoặc trừ lặp trong invulnerability |

Trước khi thêm polish phải test input thực. Mục tiêu input phản hồi dưới 100 ms và frame p95 không quá 33,3 ms trên máy trình bày là ngưỡng nghiệm thu dự kiến, chưa đo đạt. Phải báo input-to-present và frame/paint riêng với update callback; số Update p95 hiện tại không phải FPS.

## 6. Ưu tiên và lịch thực hiện sáu ngày

Ước lượng kỹ thuật khoảng 33 giờ cộng 6 giờ dự phòng. Đây không phải xác nhận người thực hiện có đủ số giờ đó. Cắt phạm vi theo mốc sau nếu không đủ thời gian. Mọi task bắt đầu với status proposed; không chuyển thành done vì đã viết tài liệu.

| Ngày | Bàn giao và thứ tự | Ước lượng | Cổng nghiệm thu |
|---|---|---|---|
| D1 | Native input/focus; sửa movement timing; dựng một encounter hack | 4 giờ | Chơi bàn phím thật; đo đúng timing và có quyết định đổi tuyến |
| D2 | Terminal/gate transaction, guards tuần tra + nhận thức cơ bản | 6 giờ | Không biết player xuyên tường; hack tạo replan có thể quan sát |
| D3 | Hoàn thiện Chase/Search/Return; tutorial và màn chính | 6 giờ | Người mới hiểu mục tiêu; có full native win/loss; khóa core gameplay |
| D4 | Lab workload có kiểm soát; reverse-field thử nghiệm | 5 giờ | Khớp oracle; đo tổng build+query; nếu chưa đúng thì giữ experiment chưa ship |
| D5 | Sprite/animation/SFX/HUD; playtest và sửa lỗi quan trọng | 6 giờ | Đọc rõ nguy hiểm; không regression; có vấn đề playtest và kết quả sửa |
| D6 | Benchmark, report đúng build, video/demo, ZIP và rehearsal | 6 giờ | Source/JAR/data khớp nhau; demo và khởi động trên máy trình bày |

Đường bắt buộc: timing/native -> cơ chế hack -> AI công bằng -> màn chơi có chủ đích -> kiểm thử -> bằng chứng học thuật. Art direction được chốt D1 để asset không phải làm lại D5. Dự phòng dùng cho lỗi, không tự biến thành thêm tính năng.

**Nếu chậm sau D2:** giữ một màn polished và tutorial tích hợp; cắt màn thứ ba, decoy, leaderboard, procedural, noise system. **Nếu field chưa đúng D4:** không cho nó lái NPC; có thể bàn giao A*/Dijkstra sâu hơn và ghi experiment chưa đạt, tuyệt đối không bịa speedup. **Nếu native chưa xác nhận:** không đánh dấu release đạt dù test headless pass.

**Mức tối thiểu có chất lượng:** movement đúng, một encounter hack thú vị, guard perception/FSM rõ, art/audio đồng bộ, full native play và evaluation A*/Dijkstra chặt chẽ. **Mức nâng cao mục tiêu:** tutorial + màn chính hoàn thiện và reverse-field comparison đúng trên workload chung đích. Không đặt tất cả nâng cấp vào một danh sách must-have ngang nhau.

## 7. Đánh giá chất lượng và bảo vệ lấy điểm tốt

| Tiêu chí theo yêu cầu môn | Bằng chứng cần bàn giao | Tránh ngộ nhận |
|---|---|---|
| Problem understanding | Luật/constraint, graph model và ví dụ hack | Nhiều nút UI không làm bài toán thuật toán sâu hơn |
| DSA selection | A*/Dijkstra, heap, revision; optional field và trade-off | FSM không phải thuật toán tìm đường mới |
| Complexity | Bound đúng implementation, init/memory/cache/invalidation | Không bỏ build cost hoặc dùng FPS thay search latency |
| Implementation + GUI | Game thật và Lab dùng chung lõi | Screenshot render/offscreen không chứng minh keyboard native |
| Testing/evaluation | Oracle, replay, workload, mutation, confidence/variability | Assertion count không phải độ hay hay độ phủ hoàn chỉnh |
| Individual understanding | Anh giải được example, invariant và limitation | Cài skill hay sinh source không thay khả năng bảo vệ |

Playtest nhỏ đề xuất: 3-5 người chưa biết game, mỗi người khoảng 10 phút, hai vòng trước/sau sửa. Xin họ nói lại mục tiêu, xem có tìm được thao tác hack không; ghi thời gian hiểu controls, thời điểm chết đầu, số lần hỏi, tuyến chọn và nguyên nhân thua. Đây là usability sample nhỏ, không phải kiểm chứng thị trường hoặc thống kê phổ quát.

Gameplay target: phần lớn người thử hiểu mục tiêu trong 30 giây; không chết vì thông tin bị giấu; có ít nhất một quyết định hack tạo lợi ích nhìn thấy được; full native win/loss và restart ổn định. Cân bằng lại sau dữ liệu, không bảo đảm trước rằng tỷ lệ thắng sẽ đạt một con số đẹp.

Experiment target: kết quả cost đúng 100% trong bộ ca đã chạy; BFS chỉ dùng trên đồ thị unit cost hoặc làm ví dụ thất bại được gắn nhãn. Giữ 100 mutation, map 50..500, agents 20..100. Thêm stationary/shared-goal so với distinct/moving-goal. Nhiều seed và nhiều lần đo khi kịp; nêu cỡ mẫu, hardware, JVM warmup và nhiễu GC.

Demo 5 phút nên kể một câu chuyện: player hack làm guard đổi tuyến; bật inspector giải thích path/last-seen; đổi A*/Dijkstra trên snapshot giống nhau; chạy common-goal batch để thấy trade-off; mở một bằng chứng oracle và nói rõ giới hạn. Video dự phòng phải là capture thật của build, không phải animation quảng bá.

## 8. Quyết định đề xuất và nguồn nghiên cứu

**Chốt hướng làm tiếp:** Java 2D tactical infiltration, polished vertical slice; không dàn trải thành một game lớn. Native/timing là blocker trước; gameplay hack và AI perception là khác biệt chính; asset/feedback làm rõ chúng; DSA evaluation là cơ sở học thuật. Reverse field là mục tiêu nâng cao có cổng correctness riêng, không phải lời hứa hiệu năng.

Chưa cài skill, đổi engine, generate asset, mua gói hoặc sửa gameplay trong phiên nghiên cứu. Không cần skill browser để bắt đầu nâng Java. Bộ Game Studio hữu ích nhất như nguồn quy trình UI/sprite/playtest đã được đánh giá độ phù hợp.

Nguồn [S1] https://github.com/openai/plugins/blob/main/plugins/game-studio/skills/game-studio/SKILL.md - hướng dẫn workflow browser-game.

Nguồn [S2] https://github.com/openai/plugins/blob/main/plugins/game-studio/skills/game-playtest/SKILL.md - quy trình playtest và báo cáo issue; checklist tham chiếu: https://github.com/openai/plugins/blob/main/plugins/game-studio/references/playtest-checklist.md .

Nguồn [S3] https://github.com/openai/plugins/blob/main/plugins/game-studio/skills/game-ui-frontend/SKILL.md - nguyên tắc UI/HUD cho browser-game, chỉ chuyển giao phần phù hợp Java.

Nguồn [S4] https://github.com/openai/plugins/blob/main/plugins/game-studio/skills/sprite-pipeline/SKILL.md - scale/anchor, sprite strip và preview.

Nguồn [S5] https://github.com/openai/plugins/blob/main/plugins/game-studio/skills/web-game-foundations/SKILL.md - ranh giới simulation/render/input/assets.

Nguồn [S6] https://github.com/openai/plugins/blob/main/plugins/game-studio/skills/phaser-2d-game/SKILL.md - chuyên biệt Phaser/TypeScript/Vite.

Nguồn [S7] https://kenney.nl/assets/sci-fi-rts - trang tác giả, PNG 2D/CC0; [S8] https://kenney.nl/assets/sci-fi-sounds - audio/CC0. Chưa tích hợp asset.

Nguồn [S9] https://www.redblobgames.com/pathfinding/tower-defense/ - shared-goal distance/flow field. Công thức reverse weight và contract cache nêu ở mục 4 là áp dụng riêng cho mô hình entry-cost của project.

Nguồn [S10] https://libgdx.com/dev/simple_game/ - tài liệu Java framework để đánh giá khả năng migration, không phải quyết định đã chuyển.

Nguồn [S11] Pichlmair và Johansen, Designing Game Feel. A Survey, https://arxiv.org/abs/2011.09201 - physicality/amplification/support. Chỉ dùng framework khái niệm, không suy ra bảo đảm game sẽ hay.

Nguồn hiện trạng: REQUIREMENTS.md; src/GameModel.java, GameController.java, GamePathScheduler.java, GamePanel.java; evidence/game-tests.txt, game-release-qc.txt. Kết quả đo bổ sung: MOVEMENT_TIMING_PROBE.txt. Danh mục skill qua script list-skills.py ngày 10/12/2026; không suy ra tên nào chưa hiện trong kết quả là không tồn tại ở mọi nơi.
