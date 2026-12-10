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

- Nhịp simulation 20ms: kiểm tra thời gian bước và hành trình dài qua controller, sửa mất thời gian ở ranh giới bước cũ.
- Chống autorepeat cho E/P/R và giữ buffering chuyển hướng.
- Full mission, mutation/LOS/FSM, atomic hack, Swing actions và 10-minute simulation qua test.
- Build game dùng thư mục class riêng, sạch; resource đóng trong JAR, baseline v0.1 được giữ.
- Native window được thấy, nhưng công cụ đọc cửa sổ lỗi; native keyboard, audio-device và human playtest chưa xác nhận.
- Chưa triển khai flow field, tutorial/campaign riêng hoặc cập nhật báo cáo nộp môn. Xem PLAY_GAME.md và evidence/v2/release-qc.txt.
