# Đối chiếu yêu cầu đã đọc ngày 09/12/2026

Nguồn: bài “DSA Course Project – Suggested Topics & Requirements”, lớp Algorithms & Data Structures_S1_2026-27_G02_Lab01, course_id=_35279_1, content_id=_459575_1; tệp catalog 80 trang, A09 trang 17-18. Điểm tối đa hiển thị 100. Trang Upload Assignment không hiển thị ngày hạn nộp. Không suy ra rằng không có deadline ở nơi khác.

Kiểm tra bổ sung mục Announcements của chính lớp này ngày 09/12/2026: giao diện trả về “No Announcements found.” Vì vậy chưa xác nhận được deadline từ thông báo Blackboard của lớp này.

## Yêu cầu chung

| Yêu cầu | Phần đáp ứng |
|---|---|
| Hiểu bài toán, mục tiêu, ràng buộc | Báo cáo trang nội dung 1-3; hướng dẫn bảo vệ |
| Hiểu và giải thích DSA, lý do chọn, phương án khác | Báo cáo 4-10 |
| Phân tích thời gian và bộ nhớ | Báo cáo 11-12 |
| Cài đặt hoạt động, GUI đơn giản | src/, JAR, ảnh evidence/gui.png; kiểm thử Swing headless |
| Kiểm thử đúng và hiệu năng nhiều đầu vào | ProjectTests, Benchmark, CSV thô, báo cáo 15-19 |
| Mọi thành viên nắm thuật toán | Tài liệu hướng dẫn đã có; hiểu biết của người trình bày cần anh tự luyện |
| Báo cáo khoảng 20 trang, không tính bìa, mục lục, tài liệu tham khảo, phụ lục | report/Technical_Report.pdf có 20 trang nội dung chính |
| Mã nguồn, GUI, báo cáo và demo | Có source, executable JAR, báo cáo, kịch bản demo; buổi demo thực tế chưa diễn ra |

## A09

| Yêu cầu catalog | Phần đáp ứng / bằng chứng |
|---|---|
| route, block/unblock, tìm nhiều lần không restart | Grid và Pathfinder; test ví dụ 4->6->4 |
| Trọng số nguyên dương, 4 hướng | Giá đi vào ô 1..9; 0 biểu diễn ô chặn |
| 20-100 agents, thay mục tiêu, batch có budget và báo vượt | BatchScheduler, GUI New goals, frames.csv |
| Vùng được xét, explored cells, vật cản, đường đi từng bước | Trace discoveredAt + expansionOrder, Step, Play/pause |
| ASCII hoặc CSV import | ASCII import/export; không cần đồng thời cả hai |
| Bản đồ không đường, weighted detour, start=goal, 100 lần đổi | tests.txt |
| 50x50 đến 500x500, avg/p95, expansions, peak memory | benchmark.csv; peak heap JVM là số đo xấp xỉ, đã ghi giới hạn |
| Queries mỗi simulated frame | frames.csv 20/50/100 agents, 1/4/16 ms, lưới 100x100 |
| Sửa vật cản khi playback chạy và thấy đường mới | Swing integration test dispatch MouseEvent; kiểm tra desktop tương tác trực tiếp còn cần thực hiện |

Anh xác nhận làm cá nhân và còn một tuần vào ngày 09/12/2026. Chốt A09 theo ủy quyền của anh. Chưa có bằng chứng đăng ký/duyệt đề tài với thầy, ngày/giờ đóng cổng cụ thể hoặc MSSV. Chưa gửi dữ liệu hoặc nộp bài.
