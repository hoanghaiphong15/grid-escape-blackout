# BLACKOUT v0.3 · Đổi đường tuần tra

**Review ngày 12/12/2026** · Java 17 · A09 · Một người thực hiện

**Bản được kiểm tra** [v0.2 tại commit 3ea8a24](https://github.com/hoanghaiphong15/grid-escape-blackout/tree/3ea8a247a4d68f6def1e58eff63e4d624de1549e)

**Trạng thái** Đề xuất sản phẩm và thiết kế kỹ thuật. Các tuyến thử chỉ chạy trong bộ kiểm tra riêng. Game, bản đồ phát hành, JAR, báo cáo và hai ZIP vẫn là v0.2.

## 1. Quyết định sản phẩm

**Một màn đủ hay để muốn chơi lần hai.** Ở Relay A, người chơi tự mở đường tắt và thấy lính cũng được lợi. Ở Relay B, chính người chơi có thể đóng đường trước mặt lính để giành thời gian thoát thân. Khi bảo vệ, có thể dừng ở đúng khoảnh khắc ấy và giải thích vì sao đường tối ưu đổi.

Giữ Sector 07, ba lính, ba lõi và hai relay. Người chơi dùng WASD hoặc phím mũi tên để di chuyển, E để hack và Tab để xem đường của lính. Giữ Java2D, chơi offline, thư viện chuẩn Java và một lõi tìm đường chung cho cả game và Lab. Phần đáng đầu tư trước là bố trí màn, phản hồi sau khi bấm E và cách người chơi đọc ý đồ của lính.

**Điều kiện để chọn v0.3 đem demo** là có một pha đổi đường nhìn thấy được trong lượt chơi bình thường, một lượt thắng với mỗi thuật toán, một lần thất bại có thể giải thích và một bản chạy ổn trên máy trình bày. Giữ nguyên gói v0.2 làm phương án dự phòng.

## 2. Review v0.2 theo mức ảnh hưởng

| Mức | Phát hiện đã kiểm tra | Tác động và quyết định |
|---|---|---|
| P0 | **Không chặng tuần tra mặc định nào đi qua cổng.** Trong 104 truy vấn kiểm tra, không có đường hoặc chi phí nào thay đổi khi đảo A/B. [Cấu hình màn](../../resources/levels/level01.properties) · [Mặt bằng](../../resources/levels/level01.txt) | Thuật toán vẫn tính lại sau khi đổi cổng nhưng người chơi có thể thấy lính đi y như cũ. Đặt hai chặng tuần tra cắt qua mạch. Kết quả này chỉ áp dụng cho các chặng PATROL đã cấu hình. CHASE và SEARCH có đích khác. |
| P0 | **Game che mất lý do hack thất bại.** Với người chơi tại (5,2) và lính giữ (7,8), model báo BLOCKED, giao diện tiếp tục mời bấm E. [GameModel, dòng 141–148](../../src/GameModel.java) · [GamePanel, dòng 179–189](../../src/GamePanel.java) | Người chơi có thể nghĩ phím E bị hỏng. Tách trạng thái nút khỏi thông báo sự kiện, đánh dấu đúng cổng bận, hiển thị thời gian chờ. |
| P0 | **Bài test thắng chưa kiểm tra giá trị chiến thuật của hack.** Cả hai lượt thắng đi qua cổng B dưới trước khi đảo B, bỏ qua cổng A và toàn bộ ô chậm. Hack A được ghi ở 380 ms, trước mốc lập tuyến 700 ms. [GameV2Tests, dòng 146–187](../../src/GameV2Tests.java) · [GameModel, dòng 170–178](../../src/GameModel.java) | Bài test hiện tại xác nhận có thể thắng và đổi cổng. Bổ sung một test yêu cầu đường của đúng lính thực sự thay đổi, thêm một lượt chơi từ spawn bình thường. |
| P1 | **Tab chỉ theo dõi Guard 01.** Lớp vẽ chọn phần tử 0, scheduler chỉ thu chi tiết mở rộng cho agent 0. [GamePanel, dòng 89–93 và 191–212](../../src/GamePanel.java) · [GamePathScheduler, dòng 33](../../src/GamePathScheduler.java) | Khi lính số 02 bị đổi đường ở A, người thuyết trình có thể đang nhìn nhầm lính. Tab ưu tiên lính chịu tác động và ghi rõ mã lính, đích, trạng thái. |
| P1 | **Cảm giác thắng chưa phản ánh cách chơi.** Lượt đã bị phát hiện một lần vẫn nhận “GHOST IN THE GRID”. Lúc thắng, ba dòng hướng dẫn mở màn chiếm phần lớn bảng kết quả. [Ảnh cuối lượt](../../evidence/v2/mission-complete.png) · [GamePanel, dòng 214–231](../../src/GamePanel.java) | Dành “Ghost” cho lượt sạch. Hiện thời gian, lần truy đuổi, lần bị bắt và một mục tiêu cho lượt kế tiếp. |
| P1 | **Khó đọc nhanh khi trình chiếu.** Vùng nhìn, cổng khóa và sàn chậm đều dùng màu hổ phách. Tên trạng thái nhỏ, thanh nghi ngờ cao 3 px. Thanh công cụ Swing luôn hiện phía trên. [Ảnh khi bị phát hiện](../../evidence/v2/first-detection.png) · [GamePanel](../../src/GamePanel.java) · [GameShell](../../src/GameShell.java) | Phân biệt nguy hiểm bằng hình khối và chuyển động, thu gọn công cụ phân tích, kiểm tra cả khi tắt chuyển động. |

**Điểm nên giữ.** Giao dịch đảo cổng kiểm tra ô đang bị chiếm, ô đã được đặt trước và khả năng tới mục tiêu. Lính có góc nhìn, vật cản che mắt, trạng thái nghi ngờ và vị trí nhìn thấy cuối cùng. Lab có đối chiếu A*/Dijkstra và ví dụ sửa vật cản khi đang chạy. Ba điểm này đủ làm nền cho cả trải nghiệm chơi lẫn phần học thuật.

### Cách đọc các số đo

Biên dịch riêng bằng JDK 21.0.8 với `--release 17`, chạy headless trên Windows. `GameV2Tests` qua 259.455 kiểm tra trong lượt này, `ProjectTests` qua 4.790 assertion và `SandboxApp --gui-test` qua cả năm preset, sửa ô lúc chạy cùng batch 20/50/100. Hai CSV tái tạo khớp SHA-256 với [A*](../../evidence/v2/mission-ASTAR.csv) và [Dijkstra](../../evidence/v2/mission-DIJKSTRA.csv). Số kiểm tra không phải số tình huống độc lập.

| Mốc trong lượt tự động | A* | Dijkstra |
|---|---:|---:|
| Kích hoạt A | 0,38 s | 0,38 s |
| Đi qua (15,13), sau đó kích hoạt B | 3,62 → 3,76 s | 3,62 → 3,76 s |
| Thu đủ ba lõi | 6,16 s | 6,16 s |
| Lần đầu có lính CHASE | 7,86 s | 7,88 s |
| Thoát thành công | 9,28 s | 9,28 s |

Đây là **thời gian mô phỏng của bot biết thứ tự mục tiêu**. Cả hai lượt giữ ba máu, không đi qua SEARCH hoặc RETURN. Chưa có cơ sở lấy 9,28 giây để kết luận người mới thấy game dễ. Do đó giữ giới hạn 180 giây và tốc độ hiện tại trong lần thử đầu.

**Kiểm tra bổ sung về nhịp chơi.** Một bot chỉ đi đường ngắn bằng A*, không xét vị trí lính, lần lượt tới A, lõi trái dưới, lõi giữa dưới, B, lõi phải trên và EXIT. Cho bot đợi từ 0 đến 9,8 giây, mỗi lần tăng 0,2 giây, sau đó tự bấm E khi kề relay. Nó thắng 18/50 lượt khi lính chạy A* và 15/50 khi lính chạy Dijkstra. Các lượt thắng mất 7,36 giây sau lúc bắt đầu di chuyển. Đây là 50 độ lệch pha trên cùng màn và chiến lược, không phải tỉ lệ thắng của người chơi hay cơ sở xếp hạng thuật toán. Ưu tiên để người chơi đọc được lúc nào nên băng qua.

## 3. Thiết kế một lượt chơi

### Nhịp 1 · Mở lối và nhận ra rủi ro

Ngay từ vị trí xuất phát, đặt một biển A sáng trên tường. Khi tới gần, chỉ hiện một lời nhắc ngắn. Vẽ đường nối đến hai cổng và ký hiệu **sẽ mở / sẽ đóng**. Khoảng sàn bên trên terminal phải có chỗ lùi khuất tầm nhìn. Sau thao tác E đầu tiên, dải đèn chạy tới cổng, khe cửa sáng lên và lính số 02 đổi hướng. Người chơi có thể cắt ngang trước mặt lính hoặc lùi né rồi băng qua sau lưng.

Cho lính lập kế hoạch ngay khi bắt đầu lượt, vẫn giữ mốc bắt đầu di chuyển 700 ms và lá chắn đầu lượt. Nếu chạm A rất sớm, lượt hướng dẫn dùng ảnh chụp trạng thái để tính đường đối chiếu. Không khóa phím E chỉ vì tuyến cũ chưa sẵn sàng. Không bắt dừng game để đọc hướng dẫn.

### Nhịp 2 · Cắt đuôi ở B

Lấy lõi dưới trước khi sang khu phải. Một lính tuần tra qua cửa dưới B. Người chơi phải quyết định có băng qua để đóng cửa sau lưng hay đi vòng chờ một nhịp an toàn. Đặt dấu cảnh báo trên chính cổng đã có lính chuẩn bị bước vào. Nếu E bị từ chối, giữ nguyên điểm, relay, cooldown và bản đồ. Sau khi cổng trống, cho người chơi tự bấm lại.

Nếu người chơi đóng cổng đúng lúc, tia nhìn bị chặn theo luật hiện có. Lính chỉ được đi theo vị trí nó từng thấy, hoặc tiếp tục tuần tra sau khi mất dấu. Khi Tab tắt, phản hồi là cửa sập, đèn đổi và lính quay đầu. Khi Tab bật, cho xem vì sao nó đi vòng.

### Nhịp 3 · Thoát khỏi khu tối

Khi đã đủ ba lõi và hai relay, đèn trang trí tắt theo khu, biển EXIT sáng cùng một tín hiệu âm thanh ngắn. Giữ nguyên độ rõ của tường, vùng nhìn, người chơi và ô nguy hiểm. Lính số 03 tiếp tục bảo vệ khu lõi cuối. Đường ngắn dễ lọt vào tầm nhìn, đường vòng có góc khuất. Không dịch chuyển lính hoặc cho biết vị trí người chơi xuyên tường.

Khi thiếu relay, HUD nêu đúng tên còn thiếu. Khi đủ điều kiện, chuyển sang “Reach EXIT”. Kết quả thắng có **Ghost** nếu không bị phát hiện và không bị bắt, **Escape** cho các lượt thắng còn lại. Khi thua, phân biệt hết giờ và mất hết máu, cho thử lại ngay bằng Enter. Điểm gốc được giữ ở vòng thử đầu để dễ so sánh.

### Hai tình huống đã kiểm tra độc lập trên địa hình hiện tại

Tọa độ bắt đầu từ (0,0) ở góc trái trên. Mỗi phép thử chỉ thay vị trí ban đầu và chặng tuần tra trong bộ nhớ cho một tình huống. Mạch còn lại ở trạng thái ban đầu. Nguồn và đích của lính được giữ cố định trước và sau E.

| Mạch | Lính và đích tuần tra thử | Chi phí trước → sau | Số ô mở rộng A* | Số ô mở rộng Dijkstra |
|---|---|---:|---:|---:|
| A · Mở đường tắt cho cả hai phía | 02 · (11,3) → (4,3) | **26 → 7** | 68 → 8 | 258 → 45 |
| B · Buộc lính đi vòng | 01 · (12,13) → (19,13) | **7 → 19** | 8 → 58 | 58 → 220 |

Tại B, hai thuật toán có thể chọn đường khác nhau với cùng chi phí 19. Đây là ví dụ dễ bảo vệ về tính tối ưu. Chi phí là tổng trọng số ô đi vào, không phải số mili-giây hoặc số ô mở rộng. Các số trên chỉ làm mốc hồi quy cho đúng hai tình huống này. Trong game thật, nếu lính đang đuổi và mục tiêu đổi thì kết quả sẽ khác.

**Rủi ro phải thử đầu tiên.** Một lượt chơi có thể tới A hoặc B khi lính đã sang chặng khác. Ghép hai tuyến trong một màn nguyên vẹn, thử E sớm, đúng lúc và muộn. Nếu khó nhận ra tác động, đổi vị trí waypoint, hướng nhìn và chỗ nấp trước khi tăng tốc hoặc tăng số lính. Khi đổi địa hình, đo lại cả hai tình huống.

## 4. Hình ảnh và âm thanh

| Hạng mục | Thiết kế | Kiểm tra khi demo |
|---|---|---|
| Bản đồ | Khu A có cáp điện và đèn tường trắng lạnh, khu giữa là sàn kim loại có rãnh, khu B là cửa công nghiệp với đèn cảnh giới. Mỗi khu có một dấu mốc lớn. Trang trí đặt ngoài ô đi được. | Nhìn ảnh tĩnh vẫn nhận ra hai relay, hướng thoát và góc tường dùng để nấp. |
| Tầm nhìn | Giữ đúng tập ô do `PerceptionSystem.sees` trả về. Vẽ viền ngoài vùng nhìn, mũi hướng và thanh nghi ngờ tăng trong 600 ms. Sàn chậm dùng chevron cùng nhãn ×4, cổng khóa có thanh chắn chéo. | Không có ô hiển thị an toàn trong khi logic thấy người. Thử ở thang xám và chế độ Less motion. |
| Hack | Một xung điện trên dây, cửa mở/tắt đèn, một tiếng đóng cơ khí. Mục tiêu thử 150–250 ms cho hiệu ứng trang trí. Cổng và tầm nhìn đổi ngay khi giao dịch thành công. | Bỏ toàn bộ animation vẫn hiểu cổng nào đổi. Lỗi bận hiển thị ngay cạnh terminal, tách khỏi dòng E. |
| Nhân vật và âm thanh | Làm rõ mặt trước của lính bằng đèn visor, dáng người chơi thấp hơn. Phân biệt tiếng nghi ngờ, báo động và mở EXIT. Tận dụng năm âm gốc trước, chỉ tổng hợp thêm khi cần. | Mute hoạt động. Tắt âm vẫn thấy đủ cảnh báo. Không để hai sự kiện cùng nhịp che mất thông tin sinh tử. |
| Giao diện | Màn chơi mặc định ưu tiên bản đồ. Đưa tùy chọn kỹ thuật vào Pause/Tab, giữ nút mở Lab dễ tìm. Menu ngắn, bảng thắng thua riêng. | Thử kích thước sử dụng thực tế trên 1366×768 và 1920×1080, DPI 100% và 125%. Cửa sổ Lab hiện đặt 1380×910 nên cần giới hạn theo vùng làm việc. |

## 5. Hợp đồng kỹ thuật và chống hồi quy

1. **Luật chơi.** Giữ `GameModel` làm nơi duy nhất quyết định hack. Trả lý do theo mã thành công, ngoài tầm, đang nạp, cổng bận hoặc mất kết nối tới mục tiêu. Kèm ô liên quan nếu có. Kiểm tra cả actor đang đứng lẫn đích của bước dở dang. Thành công mới đổi revision và hủy tuyến cũ.
2. **Thời gian và hiển thị.** `GameController` điều phối nhịp 20 ms. `GamePanel` chỉ đọc trạng thái, ưu tiên kết quả thao tác/cảnh báo hơn lời mời bấm phím. Cooldown có vị trí riêng. Kiểm tra phím giữ, nhấn E lúc đang đi, mất focus, dừng, đổi thuật toán và khởi động lại.
3. **So sánh trước/sau.** Khi Tab bật, lưu hai bản sao lưới quanh một giao dịch thành công, kèm run, mã hack, mã lính, nguồn, đích và revision. Với lính đang đi, so từ ô nó đã cam kết tới. So sánh hai đồ thị tại cùng nguồn và đích. Nếu dùng tuyến thực tế mới có đích khác thì ghi rõ “đổi mục tiêu”, không gán chênh lệch cho cổng.
4. **Chi phí tính toán.** Tách phép so sánh phục vụ Tab khỏi hàng đợi điều khiển lính. Chạy tìm kiếm từng phần, ưu tiên planner thật và giới hạn việc bổ sung trên mỗi nhịp. Chỉ giữ một so sánh mới nhất. Khi kết quả muộn, kiểm tra run, hack, revision, lính và thuật toán. Hủy khi restart hoặc đổi ngữ cảnh. Không tính đường trong hàm vẽ.
5. **Bản đồ.** Thử điều chỉnh dữ liệu cấp màn trước khi thêm lớp mới. Duyệt 4 trạng thái ổn định A/B và cả 8 lần đảo có hướng. Kiểm tra khả năng đi tới spawn, lõi, terminal, đích và waypoint. Kiểm tra riêng giao dịch bị chặn khi có actor. Tách test theo màn khỏi các bất biến của thuật toán.
6. **Phần học thuật.** Giữ nguyên `Grid`, `Pathfinder`, `BatchScheduler` và năm preset Lab ở vòng đầu. Đối chiếu chi phí và tính hợp lệ, cho phép khác tuyến khi đồng chi phí. Mọi hiển thị thời gian phân biệt tìm kiếm, update, paint và thời gian mô phỏng. Không diễn giải Update p95 là FPS.

## 6. Thứ tự thực hiện cho một người

Ngân sách đề xuất **18 giờ làm việc cộng 2 giờ dự phòng**. Đây là ước lượng công việc, chưa xác nhận giờ đóng Blackboard. Chia theo buổi để có thể ngừng sau mỗi bản ổn định. Nếu thời gian gấp, giảm trang trí và tính năng phụ, giữ thời gian kiểm tra và bàn giao.

| Buổi | Giờ | Sản phẩm thử được | Điều kiện chuyển bước |
|---|---:|---|---|
| 1 · P0 | 4 | Sửa thông báo E và trạng thái EXIT, lọc sự kiện. Thử riêng B, sau đó A. Cấu hình patrol trên cùng bản đồ. | Tái hiện cổng bận, thấy đúng lý do và thử lại được. Một lượt đi từ spawn thấy ít nhất một lính đổi lối. Cả hai thuật toán cho cùng chi phí ở hai tình huống đối chiếu. |
| 2 · P0 | 4 | Ghép pha A/B, nhắc theo vị trí, Tab theo đúng lính và đường trước/sau. Chơi thử vòng 1. | Có lượt thắng với cả hai planner, có đường bị chặn và phục hồi. Thử sớm/đúng/muộn. Không dùng tọa độ giả lập trong lượt nghiệm thu từ spawn. |
| 3 · P1 | 4 | Vùng nhìn, cửa, ánh sáng từng khu, âm báo, bảng kết quả, thu gọn thanh công cụ. | Không chồng chữ, không báo sai vùng an toàn, hiểu được khi tắt âm và bật Less motion. Kiểm tra native trên máy demo. |
| 4 · Bàn giao | 6 | Chơi thử vòng 2, chỉnh nhịp, chạy lại test, đồng bộ báo cáo, ảnh mới, đóng gói và tập demo. | Chỉ nhận bản đã kiểm tra từ ZIP giải nén. Có bằng chứng đúng build, biết lỗi còn lại và giữ v0.2 dự phòng. |

**Nếu còn dưới 8 giờ**, ưu tiên sửa phản hồi E, làm riêng pha B với Guard 01 để dùng được Tab hiện có, cải thiện màn kết quả và thử bản đóng gói. Hoãn A mới, Tab đa lính và hiệu ứng. Nếu chưa kịp cập nhật bằng chứng và báo cáo thì dùng v0.2 đồng bộ để nộp.

**Sau kỳ nộp** mới cân nhắc mồi nhử bằng âm thanh lan theo đồ thị, phối hợp lính qua tín hiệu có thời hạn, thử thách không bị phát hiện, lưu thành tích hoặc màn thứ hai. Chỉ thử reverse Dijkstra trong Lab khi có bài toán nhiều NPC chung một đích và kiểm chứng được trọng số cạnh đảo. Không đưa các phần này vào cam kết v0.3.

## 7. Tiêu chí chọn bản cuối

- **Vòng 1** quan sát ba người mới nếu sắp xếp được, không đọc hướng dẫn hộ. Ghi thời điểm tự hack lần đầu, có nhận ra cổng thay đổi không, lúc nào do dự và lý do chết. Mục tiêu thử là ít nhất 2/3 tự dùng E trong 30 giây và giải thích được một lần lính đổi lối. Ghi cả số người thực có, không suy rộng từ mẫu nhỏ.
- **Vòng 2** thử lại sau một thay đổi mỗi lần. So sánh thời gian tới A, B, lõi cuối và EXIT, số lần bị phát hiện/bị bắt và lý do chơi lại. Có ít nhất một lượt thắng và một lượt thua được quan sát trên thiết bị thật. Nếu không có người thử, đánh dấu phần đó chưa xác nhận.
- **Hồi quy** chạy test game, core, Lab, thử spam E, cổng đang được giữ, hết giờ, pause, restart giữa lúc Tab đang so sánh, đổi planner và mở/đóng Lab. Lưu ảnh trước/sau E và log gồm nguồn, đích, revision, thuật toán, chi phí, số ô mở rộng. Phân biệt ảnh render với ảnh cửa sổ thật.
- **Bàn giao** build sạch Java 17, đối chiếu bytecode đo với JAR mới. Nếu lõi, phương pháp đo hoặc workload thay đổi, chạy benchmark đầy đủ. Xác nhận lại CSV, hash source và JAR trước khi dựng báo cáo. Dùng [quy trình QA](../DELIVERY_QA.md) để kiểm cả hai ZIP. Cập nhật số phiên bản, script, tên ZIP, README, hướng dẫn và báo cáo cùng đợt. Kiểm tra đúng commit trên CI sau khi có yêu cầu push.

### Kịch bản bảo vệ 90 giây

| Thời gian | Thao tác và ý cần nói |
|---|---|
| 0–20 s | Cho thấy lính đang tới B. Dự đoán đường ngắn trước khi người chơi bấm E. |
| 20–40 s | Đảo B, chỉ cổng dưới bị đóng và hướng lính quay lại. Mở Tab, dừng trò chơi để so hai đường với cùng nguồn và đích. Dùng số thực trên màn hình. |
| 40–60 s | Phân biệt máy trạng thái chọn mục tiêu với A*/Dijkstra chọn đường. Giải thích chi phí đi vào ô và vì sao bản đồ mới làm tuyến cũ hết hiệu lực. |
| 60–80 s | Mở Lab, chạy detour 4 → 6 → 4 rồi chỉ ra cùng chi phí tối ưu có thể đi kèm số ô mở rộng khác nhau. Nạp lại preset nếu NPC đã rời điểm đầu. |
| 80–90 s | Chỉ một bằng chứng đối chiếu Bellman–Ford và giới hạn của phép đo. |

## Phụ lục · Cách tái hiện review

1. Với mỗi tổ hợp ban đầu, chỉ đảo A, chỉ đảo B, đảo cả hai, sao chép terrain và áp dụng đúng các cổng đang đóng. Duyệt từng cặp waypoint liên tiếp, kể cả chặng cuối về đầu. Gọi `Pathfinder.route` cho hai thuật toán, so đường và cost với cùng chặng cùng thuật toán ở trạng thái ban đầu. Có (4 + 4 + 5) × 4 × 2 = 104 truy vấn đối chiếu. Mỗi trạng thái có 297 ô đi được, cả 297 đều tới được từ spawn.
2. Với từng thử nghiệm A/B riêng, dùng `LevelDefinition` trong bộ nhớ. Đặt spawn người chơi lần lượt tại (5,2) hoặc (17,14). Đặt spawn lính và hai waypoint theo hàng tương ứng trong bảng ở mục 3, giữ các lính khác. Dùng `GameController` chạy từng 20 ms đến 700 ms, cho planner hoàn tất mà không tăng giờ mô phỏng. Gọi `interact()`, chạy nhịp 720 ms rồi chờ hết hàng đợi ở cùng mốc giờ. Kiểm tra giữ nguyên đích, nguồn, PATROL và đường hợp lệ. Lúc này còn lá chắn đầu lượt, nên chỉ kiểm chứng đổi tuyến.
3. Với tình huống cổng bận, dùng model mới, người chơi tại (5,2), lính đứng ở cổng (7,8), gửi E ở nhịp đầu tiên. Kiểm tra event BLOCKED, số hack bằng 0 và phần chân bảng vẫn hiển thị lời mời hack. Đây là sai sót hiển thị đã tái hiện ở v0.2.

Đối chiếu yêu cầu DSA dựa trên [bản ghi trong dự án](../../REQUIREMENTS.md). Chưa kiểm tra lại Blackboard trong lần review này. Chưa nghiệm thu bàn phím vật lý, âm thanh thiết bị hay độ khó với người chơi thật.
