# BLACKOUT v0.5 · Hướng dẫn chơi

Giải nén toàn bộ **BLACKOUT_Playable_v0.5.zip** vào thư mục có quyền ghi. Mở thư mục **BLACKOUT**, nhấp đúp **run-game.cmd**. Game chạy offline trên Java 17 trở lên. Có thể mở trong terminal bằng `java -jar GridEscape.jar`.

**Nhấn Enter hai lần để chơi màn đầu.** Ở màn chọn nhiệm vụ, dùng phím mũi tên, phím số 1–5 hoặc bấm chuột vào một màn, sau đó nhấn Enter hoặc bấm Start Mission. Xem được bản đồ của màn đang khóa. Thắng màn trước mới vào được màn tiếp theo.

## Relay Demo

Mở **run-demo.cmd** hoặc nhấn **F5** ở menu. Bản demo dùng hai vị trí xuất phát cố định ở Blackout. Đồng hồ và nhân vật đứng yên trước và sau khi so sánh.

- Nhấn **E** để đổi cổng A. Theo dõi lính 02 đi từ chi phí 26 xuống 7. Số âm ở CHANGE là mức giảm chi phí.
- Nhấn **F6** rồi **E** để thử cổng B. Lính 01 phải đi vòng từ 7 lên 19. Lính 03 nghe tiếng động cơ. Nhấn **3** để xem đích điều tra, **0** để xem lại so sánh.
- **F2** đổi thuật toán và đặt lại cảnh khi đang so sánh. **F4** giảm chuyển động. **Tab** bật tắt bảng phân tích.
- Khi đã xem xong, **Enter** chuyển sang chơi trực tiếp trong màn này. **R** dựng lại cảnh. **L** về menu. Demo không lưu thành tích hoặc mở khóa màn.
- Muốn chơi năm màn theo thứ tự, dùng **run-game.cmd** và chọn Missions. Bản thử có tệp lưu riêng.

## Năm nhiệm vụ

| Màn | Thời gian | Lính | Mục tiêu và cách chơi |
|---|---:|---:|---|
| 01 Training Facility | 3 phút 30 | 1 | Đi sang phải tới A, bấm E, đi vòng qua tường lấy hai lõi. Quan sát hình nón trước khi băng qua. |
| 02 Blackout | 3 phút | 3 | Lấy ba lõi, kích hoạt A/B. Mở lối tắt cũng có thể giúp lính áp sát. Thử Tab ngay sau khi hack. |
| 03 Silent Warehouse | 2 phút 35 | 3 | Lấy ba lõi và hai relay. Ẩn ở vạch xanh lam. Quay mặt về một lối thông rồi bấm Space để dụ lính ra xa. |
| 04 Security Complex | 2 phút 10 | 4 | Lấy ba lõi và hai relay. Tránh vùng quét xanh nhạt và vượt laser khi xanh lá. Tận dụng lúc cảm biến tắt sau khi hack. |
| 05 Final Protocol | 1 phút 50 | 5 | Lấy bốn lõi và kích hoạt A/B/C. Chọn trước đường rút. Khi đủ mục tiêu, lính tăng tốc và áp sát cửa thoát. Đồng hồ giảm còn tối đa 25 giây. |

Bạn là nhân vật xanh ngọc đeo khăn đỏ. Thu đủ các lõi vàng, kích hoạt từng relay ít nhất một lần rồi tới cửa **GO** màu xanh lá. Mỗi màn có ba máu. Bị bắt thì trở về điểm vào, giữ các lõi và relay đã kích hoạt. Hết giờ hoặc hết máu thì chơi lại màn hiện tại.

## Phím điều khiển

| Phím | Tác dụng |
|---|---|
| WASD hoặc mũi tên | Di chuyển, thả phím để dừng khi hết bước |
| E | Đảo hai cổng khi đứng trên hoặc cạnh relay |
| Space | Ném mồi nhử theo hướng nhìn ở màn 3 |
| Tab | Bật hoặc tắt bảng phân tích tìm đường |
| 1–5 trong khi chơi | Theo dõi trực tiếp lính theo số thứ tự |
| 0 | Tự chọn đường thay đổi nhiều nhất sau lần hack gần nhất |
| P hoặc Escape | Tạm dừng, mở cài đặt hoặc tiếp tục |
| L | Về danh sách nhiệm vụ khi đang tạm dừng hoặc ở màn kết quả. Lượt đang chơi sẽ kết thúc |
| R | Chơi lại màn hiện tại |
| Enter | Bắt đầu, tiếp tục, chơi lại khi thua hoặc sang màn kế sau khi thắng |
| M | Bật hoặc tắt âm thanh |
| F2, F3, F4 | Đổi A*/Dijkstra, mở Algorithm Lab, bật hoặc tắt giảm chuyển động |

## Cách đọc tín hiệu

- **WILL OPEN / WILL SHUT** báo cổng nào sẽ đổi khi bấm E. Sọc chéo cam là cổng khóa. Hai vạch xanh ngọc là cổng mở. **BUSY** báo có người đang đi qua. Chờ cổng trống và bấm lại. Mỗi lần đảo thành công cần 1,2 giây để nạp lại.
- Vùng hổ phách là tầm nhìn. Dấu **?** báo lính nghi ngờ. Nấp sau góc tường để cắt tầm nhìn. **CHECK** là kiểm tra chỗ vừa thấy bạn. **SOUND** là đi tìm nguồn âm. **CHASE** là truy đuổi. Khi mất dấu, lính tìm quanh vị trí cuối đã nhìn thấy.
- Màn 3 có bóng tối gạch chéo xanh lam. Lính vẫn thấy bạn khi đứng kề. Ô tím làm chậm và gây tiếng động. Mồi nhử đi tối đa năm ô, dừng trước tường, hồi sau năm giây. Tối đa hai lính gần đó có thể nghe qua lối thông. Lính đang truy đuổi không bỏ mục tiêu vì mồi nhử.
- Màn 4–5 có vùng camera xanh nhạt. Ở trong vùng quét liên tục 0,4 giây sẽ bị báo động. Laser xanh lá an toàn, vàng sắp bật, đỏ trừ 5 giây và báo động. **PING** là vị trí được báo qua bộ đàm. **RADIO** là lính đến kiểm tra. Lần đầu kích hoạt mỗi relay sẽ làm camera và laser ngừng hoạt động trong 3 giây.
- Tab hiển thị ảnh chụp đường trước và sau hack trên cùng nguồn, đích. Đường đứt vàng là tuyến cũ, đường liền xanh là tuyến mới. Các số là tổng chi phí đi vào ô. Ở màn 2, nếu bật A đủ sớm có thể thấy chi phí của lính 02 từ 26 xuống 7.

## Tiến độ và sao

- **1 sao** khi thoát thành công.
- **2 sao** khi thắng mà không bị bắt.
- **3 sao / Ghost** khi thắng mà không bị bắt, không bị phát hiện và không kích hoạt báo động.

Game tự lưu sau khi thắng. Số sao cao nhất, điểm cao nhất và thời gian nhanh nhất được lưu riêng. Không lưu giữa lượt. Nếu dùng launcher, tệp nằm tại `BLACKOUT/save/campaign-v05.properties`. Nếu chạy Java bằng lệnh, game dùng thư mục `save` dưới thư mục làm việc hiện tại. Giữ tệp khi chuyển thư mục game. Nếu hiện SAVE FAILED, tiến độ mới chỉ còn trong phiên đang mở.

## Kiểm thử

Có thể chạy `verify-game.ps1` bằng JDK 17+ để build và kiểm tra campaign, Sector 07, lõi tìm đường và Lab. Các màn chơi tự động kiểm tra khả năng hoàn thành. Cảm giác điều khiển, độ khó và âm thanh cần thử trực tiếp.
