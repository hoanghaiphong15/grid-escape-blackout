# BLACKOUT v0.2 - 10/12/2026

## Gameplay

- E hack tại hai terminal, mỗi terminal đảo một cặp cổng; đường nối hiện khi đứng gần.
- Gate transaction có kiểm tra occupied/reserved cells và kết nối tới mục tiêu; thất bại không đổi nửa mạch.
- Relay dùng lần đầu cộng điểm; cần cả hai relay cùng ba lõi mới mở extraction.
- Không còn cổng tự đảo mỗi tám giây; cooldown hack 1,2 giây.

## Guard AI

- Tuần tra theo waypoint, cone 90 độ/range sáu ô, tường/cổng chặn LOS.
- Có 600ms nghi ngờ trước truy đuổi; mất dấu thì tìm ở last-seen rồi trở về patrol.
- Perception chọn goal, A*/Dijkstra chọn route; hidden player không được tự động dùng làm goal.
- Kết quả thuộc map/lượt/thuật toán cũ vẫn bị từ chối. Không có phối hợp tránh va chạm giữa guard.

## Presentation

- Pixel-art nhân vật có walk frames; tiles/tường, relay, laser gate, core và HUD/menu BLACKOUT.
- Vision overlay, suspicion meter, nhãn FSM và hiệu ứng phản hồi sự kiện.
- Âm báo WAV gốc cho pickup/hack/alert/hit/win, chạy ngoài EDT; có mute và reduced motion.

## Correctness và giới hạn

- Cập nhật học phần: Lab có năm preset, bảng so sánh hai thuật toán, cột điều khiển cuộn và test live edit 4->6->4 không pause.
- Benchmark học phần: 3.840 query tĩnh, 216 cấu hình batch qua bốn kích thước/hai thuật toán/ba seed, 12.240 route batch và 300 edits; có kiểm tra coverage/pair/frame accounting và hash.
- Đóng gói bằng allowlist, bỏ dữ liệu local và xác minh CRC/SHA-256 trước khi thay ZIP; có test regression.
- Báo cáo PDF/HTML/JSON cập nhật theo v0.2, 20 trang nội dung, có chặn số liệu/source/JAR không khớp.

- Nhịp simulation 20ms: kiểm tra thời gian bước và hành trình dài qua controller, sửa mất thời gian ở ranh giới bước cũ.
- Chống autorepeat cho E/P/R và giữ buffering chuyển hướng.
- Full mission, mutation/LOS/FSM, atomic hack, Swing actions và 10-minute simulation qua test.
- Build game dùng thư mục class riêng, sạch; resource đóng trong JAR, baseline v0.1 được giữ.
- Native window được thấy, nhưng công cụ đọc cửa sổ lỗi; native keyboard, audio-device và human playtest chưa xác nhận.
- Chưa triển khai flow field, tutorial/campaign riêng; native/human playtest và thông tin hành chính nộp bài còn cần xác nhận. Xem PLAY_GAME.md và docs/DELIVERY_QA.md. Các log release-qc cũ là snapshot trước cập nhật học phần.
