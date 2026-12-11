# Đối chiếu yêu cầu đã đọc ngày 09/12/2026

Cập nhật triển khai ngày 10/12/2026: BLACKOUT v0.2 và Algorithm Lab dùng chung core; báo cáo đã viết lại theo game. Trạng thái nghiệm thu hiện tại xem `docs/DELIVERY_QA.md`. Các thông tin hành chính dưới đây giữ nguyên mức chưa xác nhận; không có lần kiểm tra Blackboard trực tiếp mới trong đợt cập nhật này.

Nguồn: bài “DSA Course Project – Suggested Topics & Requirements”, lớp Algorithms & Data Structures_S1_2026-27_G02_Lab01, course_id=_35279_1, content_id=_459575_1; tệp catalog 80 trang, A09 trang 17-18. Điểm tối đa hiển thị 100. Trang Upload Assignment không hiển thị ngày hạn nộp. Không suy ra rằng không có deadline ở nơi khác.

Kiểm tra bổ sung mục Announcements của chính lớp này ngày 09/12/2026: giao diện trả về “No Announcements found.” Vì vậy chưa xác nhận được deadline từ thông báo Blackboard của lớp này.

## Yêu cầu chung

| Yêu cầu | Phần đáp ứng |
|---|---|
| Hiểu bài toán, mục tiêu, ràng buộc | Báo cáo trang nội dung 1-3; hướng dẫn bảo vệ |
| Hiểu và giải thích DSA, lý do chọn, phương án khác | Báo cáo 4-10 |
| Phân tích thời gian và bộ nhớ | Báo cáo 11-12 |
| Cài đặt hoạt động, GUI đơn giản | src/, GridEscape.jar, Lab; ảnh evidence/v2/ và kiểm thử Swing headless |
| Kiểm thử đúng và hiệu năng nhiều đầu vào | ProjectTests/GameV2Tests/Lab suite, Benchmark; evidence/coursework/ CSV và validation.json |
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
| Bản đồ không đường, weighted detour, start=goal, 100 lần đổi | evidence/v2/core-regression.txt; preset Lab; ba stream x 100 edits trong coursework/dynamic.csv |
| 50x50 đến 500x500, avg/p95, expansions, peak memory | evidence/coursework/benchmark.csv: 3.840 query, ba seed/hai lần lặp; JVM riêng từng case, heap vẫn là proxy |
| Queries mỗi simulated frame | coursework/frames.csv và frame-summary.csv: 216 cấu hình qua cả bốn kích thước, hai thuật toán, 20/50/100 agents, 1/4/16 ms |
| Sửa vật cản khi playback chạy và thấy đường mới | evidence/v2/lab-tests.txt: MouseEvent khi playing=true, chi phí 4->6->4, giữ playback; thao tác native còn cần thực hiện |

Anh xác nhận làm cá nhân và còn một tuần vào ngày 09/12/2026. Chốt A09 theo ủy quyền của anh. Chưa có bằng chứng đăng ký/duyệt đề tài với thầy, ngày/giờ đóng cổng cụ thể hoặc MSSV. Chưa gửi dữ liệu hoặc nộp bài.
