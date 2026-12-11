# Backlog cải thiện v2 - 10/12/2026

Các tiêu chí dưới đây là kế hoạch ban đầu. Cập nhật 10/12: V2-02/03/04 đã triển khai và qua test; V2-06 có art/audio và toggles nhưng device QA còn thiếu; V2-07 đã có benchmark đầy đủ; V2-10 đã cập nhật báo cáo và đóng gói. V2-01/05/09 còn phần native/tutorial/human playtest; V2-08 và optional chưa triển khai. Trạng thái bằng chứng hiện tại xem `../DELIVERY_QA.md`.

| ID | Mức | Công việc | Xong khi |
|---|---|---|---|
| V2-01 | Blocker | Chơi native, focus/input, ghi evidence | Có keyboard/mouse và full win/loss thực tế |
| V2-02 | Blocker | Sửa timing và interpolation | Controller test xác nhận intended duration, không rơi input |
| V2-03 | Must | Interaction E và terminal hack | Player đổi nhóm cổng, topology commit nguyên giao dịch |
| V2-04 | Must | LOS/FOV, suspicion và FSM guard | Không phát hiện xuyên tường, last-seen/search/return đúng |
| V2-05 | Must | Thiết kế một encounter và tutorial | Người mới hiểu thao tác và nhận ra quyết định chiến thuật |
| V2-06 | Must | Style guide, sprite/animation, audio và HUD | Asset đồng bộ, feedback đọc được, có mute/reduced-motion |
| V2-07 | Must | Thí nghiệm A*/Dijkstra và evidence đúng build | Cùng workload, oracle, time scope và complexity rõ |
| V2-08 | Target | Reverse-field common-goal Lab | Mọi cost khớp oracle; cache invalidation và build cost đo đủ |
| V2-09 | Must | Playtest hai vòng và sửa issue | Ghi reproduction/severity, không chỉ đếm assertion |
| V2-10 | Must | Báo cáo game, demo/capture và ZIP | Tài liệu khớp code, ảnh thật, đóng gói chạy được |
| V2-X1 | Optional | Decoy/noise propagation | Chỉ làm sau must; định nghĩa graph âm thanh riêng |
| V2-X2 | Optional | Màn thứ ba hoặc save score | Không ăn vào dự phòng kiểm chứng/bảo vệ |

Nếu thiếu thời gian: cắt optional trước; giữ một màn chính polished và tutorial tích hợp. Reverse-field chưa qua correctness thì không quảng bá nó như feature đã ship.
