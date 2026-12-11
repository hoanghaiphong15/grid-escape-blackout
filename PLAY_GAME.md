# GRID ESCAPE: BLACKOUT - Bản chơi thử v0.2

## Chạy ngay

Giải nén gói `BLACKOUT_Playable_v0.2.zip`, mở thư mục `BLACKOUT`, nhấp đúp **run-game.cmd**. Cần Java **17 trở lên**; không cần Internet hoặc cài thêm thư viện.

```text
java -jar GridEscape.jar
```

Bản trước được giữ riêng trong workspace. Game mới nằm trong `GridEscape.jar` và mở bằng `run-game.cmd`. Algorithm Lab có sẵn qua nút trên toolbar hoặc `java -jar GridEscape.jar --lab`; không cần JAR thứ hai. Repo/gói đồ án đầy đủ còn có launcher Lab độc lập `PathfindingSandbox.jar`/`run.cmd`.

## Nhiệm vụ và cách chơi

Đột nhập Sector 07, lấy **ba lõi vàng**, kích hoạt **hai terminal A/B**, rồi tới **EXIT** phía phải dưới. Có ba máu và ba phút. Mất máu thì về điểm vào, nhưng giữ các lõi và relay đã kích hoạt. Hết giờ hoặc hết máu thì thua.

| Phím / nút | Tác dụng |
|---|---|
| Enter / BEGIN INFILTRATION | Bắt đầu; chơi lại khi thắng/thua |
| WASD / mũi tên | Di chuyển bốn hướng; giữ để đi liên tục |
| **E** | Đứng trên hoặc sát terminal rồi hack mạch cổng của nó |
| P / Escape | Pause / tiếp tục |
| R / New run | Chơi lại từ đầu |
| Tab / AI trace | Hiện goal, nhận thức và đường đi của guard 01 |
| M / Sound on/off | Tắt/bật âm thanh |
| Less motion | Giảm animation trang trí và hiệu ứng |
| NPC routing | Chọn A* hoặc Dijkstra; các đường cũ được vô hiệu hóa |
| Algorithm Lab | Mở phòng DSA, pause game; đóng Lab rồi bấm P để tiếp tục |

Phím E được đệm nếu anh đang đi dở một bước. Khi dừng ở ranh giới ô, game thử hack terminal gần đó. Đừng giữ hướng di chuyển nếu muốn đứng yên để thao tác. Nhấn giữ E/P/R không lặp hành động liên tục theo autorepeat bàn phím.

## Hack cổng là cơ chế chính

Terminal **A** ở khu trên bên trái. Terminal **B** ở khu dưới bên phải. Khi đứng gần, đường nét đứt cho biết các cổng thuộc cùng mạch.

- Cổng **cyan** đang mở; cổng **hổ phách có tia ngang** đang đóng.
- Một lần E sẽ đảo trạng thái hai cổng của mạch, mở lối này và khóa lối kia.
- Sau mỗi hack có cooldown 1,2 giây; hack lần đầu mỗi terminal được +75 điểm.
- Mạch được đổi toàn bộ hoặc giữ nguyên. Nếu guard/player đang đi qua cổng sẽ đóng, game báo circuit busy; chờ nó đi khỏi rồi thử lại.
- Cổng không tự đổi theo đồng hồ như v0.1. Anh chủ động chọn thời điểm để đổi tuyến.
- Cần kích hoạt cả A và B ít nhất một lần để mở EXIT, cùng với việc lấy đủ ba lõi.

Gợi ý lượt đầu: đi tới A trước; nhìn vị trí guard rồi mở lối trên hoặc đi vòng xuống dưới. Lấy các lõi ở khu trái dưới và giữa dưới; tìm đường tới B trước khi quay lên lấy lõi bên phải trên. Đây là một gợi ý, không phải tuyến duy nhất.

## NPC thông minh hơn ở đâu?

Guard có năm trạng thái hiển thị trên đầu: **PATROL, SUSPICIOUS (?), CHASE, SEARCH, RETURN**.

Vùng sáng hổ phách là tầm nhìn theo hướng, tối đa sáu ô; tường và cổng đóng che tầm nhìn. Đi vào vùng nhìn làm tăng nghi ngờ; bị nhìn liên tục 0,6 giây sẽ bị truy đuổi. Khi mất dấu, guard đi tới vị trí cuối nhìn thấy, quay tìm quanh một lúc rồi trở về tuần tra. Nó không tiếp tục đọc vị trí người chơi sau tường.

Vùng nhìn đỏ là guard đang đuổi. Hãy cắt tầm nhìn bằng tường/cổng và đổi tuyến. Các guard đi độc lập; chưa có phối hợp chiến thuật hoặc tránh va chạm giữa guard.

Địa hình hổ phách có vạch là vùng chậm cost 4, khác với lớp tầm nhìn trong suốt. Chi phí bước di chuyển giờ khớp mô phỏng: cost 1 = 120 ms, cost 4 = 480 ms, cost 9 = 1080 ms. Đây là thời gian simulation, không phải cam kết độ trễ bàn phím/màn hình.

## Đồ họa và âm thanh

Pixel art mới cho nhân vật, sàn/tường, relay và mạch cổng; walk frames, vùng nhìn, cảnh báo, pulse/particle khi hack/nhặt đồ và menu BLACKOUT. Artwork do project tự tạo, không có asset bên ngoài. Năm âm báo điện tử ngắn là WAV tổng hợp gốc; xem ASSET_CREDITS.md.

Âm thanh tải ở luồng riêng và tự im lặng nếu máy không có thiết bị/driver phù hợp. Có mute. Chưa có nhạc nền hoặc lồng tiếng. Less motion tắt particle trang trí, bobbing và đổi walk frame; logic game giữ nguyên.

## Bằng chứng kiểm tra trong gói

`evidence/v2/game-tests.txt`: timing qua controller, rollback mạch cổng, cooldown, relay/score, LOS/FOV, state machine, stale result, phím E qua Swing, restart/pause và mô phỏng ngẫu nhiên 10 phút.

Hai lượt mission hoàn chỉnh có ba guard và perception thật, hack cả hai mạch, thu đủ lõi và thắng với A*/Dijkstra. Trình điều khiển test dùng lệnh hướng/E bình thường và tránh các vùng nguy hiểm đang thấy; không tắt AI hoặc sửa máu để thắng. CSV từng nhịp nằm trong `mission-ASTAR.csv` và `mission-DIJKSTRA.csv`.

Ảnh `first-hack.png`, `first-detection.png`, `mission-complete.png` lấy từ component renderer tại các trạng thái thật của lượt simulation đó. Chúng không phải ảnh chụp thao tác native hoặc bằng chứng playtest người thật.

`evidence/v2/core-regression.txt`: bộ test lõi A*/Dijkstra đối chiếu Bellman-Ford, 100 thay đổi bản đồ và batch. `evidence/v2/native-check.txt` ghi riêng phần cửa sổ native đã/chưa xác nhận.

## Giới hạn bản chơi thử

Một màn được nâng cấp; chưa có tutorial riêng, campaign, save/high score hoặc flow field dùng chung. Báo cáo học phần đã cập nhật theo BLACKOUT v0.2 trong gói đồ án đầy đủ. Lab có năm preset, bảng so sánh A*/Dijkstra và batch 20-100 agents. Chỉ số Update p95 loại trừ paint, không phải FPS. Budget tìm đường 4 ms là giới hạn mềm.

Công cụ đã thấy cửa sổ native BLACKOUT v0.2 nhưng lỗi khi chụp/đọc cửa sổ; bàn phím và âm thanh trên thiết bị thực chưa được xác nhận trong phiên này. Anh cần chạy thử trên máy trình bày. Đây là bản chơi được để góp ý, chưa phải kết luận đã nghiệm thu toàn bộ đồ án. Chưa nộp Blackboard.

## Build và kiểm chứng lại

Đóng game dùng JAR cần rebuild. Cần JDK 17+:

```powershell
.\build-game.ps1
java '-Djava.awt.headless=true' -cp GridEscape.jar GameV2Tests evidence\v2
java -cp GridEscape.jar ProjectTests
```

Hoặc chạy `verify-game.ps1` để build và lưu test log. Nội dung level, patrol, terminals và circuits nằm trong `resources/levels/level01.properties`; thay đổi phải qua validation. Cần có cả source và resources khi build lại.

## Demo DSA trong Algorithm Lab

Chọn preset rồi bấm **Load selected scenario**. Có detour `4 -> 6 -> 4`, weighted detour cost 6, NO PATH, start=goal cost 0 và map batch 100x100. **Compare A* / Dijkstra** đo hai thuật toán trên cùng snapshot/endpoints, hiển thị cost, expanded, peak open và search ms. Search ms chưa gồm phục hồi đường; CSV benchmark đo cả route call.

Với preset detour, nhấn Play rồi toggle ô (2,0) trước khi NPC đi tới nó: playback tiếp tục và đường đổi. Nếu NPC đã đi khỏi start, chi phí tính cho phần đường còn lại; load lại preset khi cần tái lập đúng ví dụ số. Các nút batch và legend nằm trong cột điều khiển có scrollbar.
