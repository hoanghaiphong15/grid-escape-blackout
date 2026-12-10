# Hướng dẫn demo và bảo vệ A09

## Chạy và tập demo

1. Nhấp đúp `run.cmd`. Màn hình có bản đồ 30x30, A*, đất thường và swamp. Bấm Run, Step vài lần rồi Play để thấy vùng tìm kiếm và NPC đi trên tuyến xanh.
2. Bấm Compare optimal costs. Nói: “A* và Dijkstra cho cùng chi phí; khác nhau ở số ô mở rộng và thời gian. Số đo đơn lẻ trên GUI có nhiễu, em dùng CSV benchmark để đánh giá.”
3. Trong lúc NPC chạy, chọn Toggle wall rồi bấm một ô phía trước trên đường xanh. Không bấm vào vị trí NPC hoặc goal vì GUI bảo vệ hai ô đó. Quan sát đường đổi hoặc NO PATH. Bấm lại ô tường để mở.
4. Chọn Road/Swamp để đổi chi phí. Chọn Set start và Set goal rồi bấm vị trí mong muốn. NPC sẽ tìm lại từ vị trí hiện tại, không nhất thiết từ start cũ nếu nó đã di chuyển.
5. Chọn 20 rồi 100 NPC; đặt budget 1 ms, bấm New goals + run batch. Đọc số completed/pending và overrun. Bấm Play để NPC di chuyển. Bấm New goals lần nữa để có mục tiêu khác. Có thể thử budget 16 ms và giải thích trade-off: nhiều việc hơn mỗi frame, nhưng chiếm CPU lâu hơn.
6. Mở `data/no_path.txt`, đặt start bên trái và goal bên phải tường; nhận NO PATH. Chọn Set goal trùng vị trí NPC: chi phí 0 nếu ô đi được.

## Ví dụ catalog thật chính xác

Mở `data/catalog_detour.txt` (5 cột, 2 hàng). Dùng Set goal chọn (4,0), start ở (0,0). Giữ pause: Run rồi Step/Play để hiện đường, chi phí 4. Toggle wall tại (2,0): chi phí 6, tuyến vòng hàng dưới. Bỏ tường: chi phí về 4. Nếu đang Play và NPC đã di chuyển thì số đo là từ vị trí hiện tại; muốn lặp đúng 4->6 hãy Set start về (0,0).

Mở `data/weighted_detour.txt`. Set start=(0,1), goal=(4,1). Đi thẳng qua ba ô cost9 tốn 28, còn đi vòng qua hàng trên/dưới tốn 6. Kết quả cần là 6. Đây là lý do không thể dùng BFS thường cho bản đồ trọng số.

## Lời giới thiệu khoảng 45 giây

“Project của em mô hình hóa bản đồ như một đồ thị ẩn. Mỗi ô đi được là một đỉnh và bốn ô kề tạo cạnh. Trọng số cạnh là chi phí đi vào ô đích. Em cài Dijkstra làm baseline và A* dùng khoảng cách Manhattan làm cận dưới. GUI cho phép thay vật cản hoặc địa hình rồi tìm lại đường. Với nhiều NPC, em không xử lý tất cả một lần mà chia tìm kiếm thành các bước, giữ lại frontier giữa các simulated frame. Em kiểm tra chi phí bằng Bellman-Ford độc lập trên bản đồ nhỏ, rồi đo hiệu năng đến 500x500.”

## Các câu cần nắm

**1. Vì sao A* đúng?** h(v)=|xv-xg|+|yv-yg|. Mỗi bước chỉ thay đổi Manhattan tối đa 1, chi phí bước ít nhất 1. Vì vậy h(u)<=cost(u,v)+h(v), tức consistent. Khi goal được pop hợp lệ khỏi heap, g(goal) là tối ưu. Không dừng ngay lúc goal vừa được phát hiện.

**2. Dijkstra khác A* ở đâu?** Cùng một engine; Dijkstra đặt h=0, ưu tiên g; A* ưu tiên f=g+h. Heap hòa f thì ưu tiên g lớn hơn, sau đó cell ID nhỏ hơn. Quy tắc hòa chỉ đổi thứ tự giữa ứng viên cùng f, không cộng trọng số vào f.

**3. Vì sao không dùng BFS?** BFS tối ưu số cạnh khi mọi cạnh bằng nhau. Nếu đi thẳng ít bước nhưng đi vào swamp, chi phí có thể cao hơn đường vòng. Có thể dùng BFS cho chế độ toàn cost1, nhưng không dùng làm nghiệm chuẩn chung.

**4. Dùng cấu trúc dữ liệu gì?** byte[] lưu địa hình; long[] lưu khoảng cách; int[] lưu parent; boolean[] đánh dấu closed; PriorityQueue làm binary min-heap; List lưu query FIFO và các đường kết quả. Không tạo object Edge cho từng cạnh; tính hàng xóm khi cần.

**5. Tại sao có entry cũ trong heap?** Java PriorityQueue không cung cấp decrease-key theo vị trí. Khi có g tốt hơn, đẩy entry mới. Khi pop, bỏ entry nếu g cũ không bằng distance hiện tại hoặc đỉnh đã closed. Điều này tăng heap nhưng tránh phải tìm/xóa phần tử tùy ý.

**6. Độ phức tạp?** Tổng quát lazy-heap: O(V + E log(E+1)) thời gian, O(V+E) bộ nhớ. Trên lưới 4 hướng E<=4V nên O(V log V), O(V). Khởi tạo các mảng vẫn O(V) dù A* chỉ mở rất ít ô. Trace thêm O(V). K NPC: CPU tổng xấp xỉ tổng K tìm kiếm; scheduler không giảm lượng công việc thuật toán.

**7. Vật cản thay đổi có tái dùng tìm kiếm không?** Chưa. Chỉ lưu bản đồ, tạo lại tìm kiếm. Mỗi map có revision; search hoặc batch có revision cũ bị từ chối. Single route chạy snapshot ở worker; generation token chặn kết quả cũ ghi vào GUI. D* Lite là hướng phát triển, không được nói đã cài.

**8. Budget có bảo đảm cứng không?** Không. Search kiểm tra deadline mỗi lần pop, tối đa 64 pop mỗi quantum. Khởi tạo mảng, GC, một expansion hay dựng path có thể vượt. Chương trình đo lại và báo overrun kể cả vượt vài microsecond. Đây là mô phỏng budget mềm, không chứng minh hard real-time.

**9. Tại sao FIFO một search active?** Tránh giữ 100 bộ distance/parent cùng lúc. Đổi lại có head-of-line blocking: query khó làm query sau chờ. Round robin nhiều search sẽ công bằng hơn nhưng tốn RAM.

**10. NPC có tránh nhau không?** Không. Đây là nhiều truy vấn tìm đường độc lập trên cùng bản đồ. Muốn tránh nhau phải đưa thời gian/đặt chỗ vào trạng thái hoặc dùng thuật toán multi-agent khác.

**11. Kết quả benchmark có ý nghĩa gì?** Dữ liệu synthetic cố định seed. Đo 40 query mỗi workload, warmed JVM, CSV có mean/p50/p95, expanded, peak heap và cost agreement. Thời gian phụ thuộc máy; không được nói A* luôn nhanh hơn trên mọi bản đồ. Peak heap là JVM pool peak gần đúng, không phải số byte RAM chính xác của index/thuật toán.

**12. Chứng minh test không tự kiểm tra chính nó?** Test bản đồ nhỏ dùng Bellman-Ford không dùng heap và không gọi Pathfinder. Hai thuật toán sản phẩm dùng chung engine nên chỉ so A* với Dijkstra là chưa đủ; mới cần oracle độc lập và kiểm tra đường đi không xuyên tường, kề đúng 4 hướng, tổng weight đúng.

## Trước khi gặp thầy

Đây là bài cá nhân, còn một tuần theo anh xác nhận ngày 09/12/2026. Đọc src/Grid.java, Pathfinder.java, BatchScheduler.java trước; SandboxApp chủ yếu là giao diện. Tự giải ví dụ 5x2 và weighted 5x3 trên giấy. Chạy `run.cmd` trên chính máy sẽ dùng trình bày; phiên này đã kiểm thử Swing headless nhưng chưa xác nhận cửa sổ desktop. Điền MSSV, xác nhận ngày/giờ nộp cụ thể và cách đăng ký đề tài. Chưa bấm nộp trên Blackboard.
