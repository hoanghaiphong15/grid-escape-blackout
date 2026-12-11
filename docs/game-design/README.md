# Bộ thiết kế GRID ESCAPE v0.1

**Nghiên cứu nâng chất lượng ngày 10/12/2026:** xem [đánh giá và kế hoạch v2](UPGRADE_RESEARCH_AND_PLAN_V2.md), [backlog ưu tiên v2](UPGRADE_BACKLOG_V2.md) và [probe timing](MOVEMENT_TIMING_PROBE.txt). V2 là đề xuất sau khi người thực hiện yêu cầu chất lượng cao hơn; các tính năng mới chưa được triển khai. Kế hoạch v0.1 bên dưới được giữ làm lịch sử thiết kế.

**Cập nhật bản chơi:** BLACKOUT v0.2 đã triển khai ba ưu tiên được chọn: hack mạch cổng, guard perception/FSM và pixel art/âm báo. Xem `../../PLAY_GAME.md` và `../../evidence/v2/release-qc.txt` cho phạm vi đã/chưa kiểm chứng. Các kế hoạch trong thư mục này là snapshot trước triển khai, không phải bảng nghiệm thu hiện tại.

Hướng mặc định: game Java 2D trốn thoát, dùng A*/Dijkstra cho NPC, giữ đề tài A09. Người thực hiện làm cá nhân và có một tuần. Đây là hồ sơ thiết kế v0.1 tại thời điểm lập kế hoạch. **Cập nhật triển khai:** đã có `GridEscape.jar` bản chơi thử; xem [PLAY_GAME.md](../../PLAY_GAME.md) và `evidence/game-release-qc.txt` cho trạng thái hiện tại. Bảng dưới là snapshot kế hoạch trước triển khai, không thay thế ghi nhận build mới.

## Đọc theo thứ tự

1. [Kế hoạch sản phẩm, gameplay, kiến trúc và lịch triển khai](GAME_DESIGN_AND_DELIVERY_PLAN.md).
2. [Hợp đồng triển khai theo lớp và vòng đời dữ liệu](IMPLEMENTATION_CONTRACTS.md).
3. [Backlog có thứ tự phụ thuộc và acceptance criteria](BACKLOG.csv).
4. [Sơ đồ kiến trúc](architecture.mmd) và [state machine](state-machine.mmd).
5. [Wireframe gameplay](figures/gameplay-wireframe.svg), [sơ đồ kiến trúc xuất SVG](figures/architecture.svg).

Bản PDF tiếng Việt để đọc/share nằm ở `../../output/pdf/GRID_ESCAPE_Game_Design_Plan.pdf`. PDF có 18 trang: bìa, mục lục, 14 mục thiết kế và hai phụ lục hình. Hợp đồng kỹ thuật chi tiết ở file riêng, tránh trộn proposal với source đã cài.

## Quyết định dùng làm chuẩn

- Một màn 25x17, ba lõi, ba NPC, ba máu và cửa thoát; các tham số thời gian chờ playtest.
- Menu, Game, Pause, Result và Lab; game ít NPC, Lab 20-100 agents.
- Java 17, Swing/Java2D, offline; một core tìm đường và state owner rõ ràng.
- Ưu tiên một vòng chơi hoàn chỉnh trong D2, khóa tính năng D4, dành D5-D7 cho kiểm chứng và bàn giao.
- Tên GRID ESCAPE và thể loại trốn thoát đang là phương án mặc định; chưa có lựa chọn thể loại khác từ người thực hiện.

## Hiện trạng

| Hạng mục | Trạng thái |
|---|---|
| Lõi Grid/Pathfinder và batch sandbox | Đã có và có test/log baseline |
| Thiết kế, wireframe, kiến trúc, backlog | Đã soạn, đã kiểm tra bố cục PDF |
| Luật game, điều khiển, collision, màn chơi | Đã triển khai v0.2; test rules/controller/mission pass |
| GridEscape.jar | Đã có v0.2; Lab preset/comparison và benchmark đã cập nhật |
| Báo cáo và đóng gói | Đã cập nhật; xem ../../docs/DELIVERY_QA.md |
| Chơi thử cửa sổ Windows thật | Đã mở được cửa sổ; native input/audio và human playtest chưa xác nhận |
| Đăng ký đề tài với thầy, MSSV, giờ đóng cổng | Chưa xác nhận |

Tạo lại PDF bằng `tools/build_game_design.py` với runtime Python có ReportLab và pypdf; script dùng font Arial của Windows cho tiếng Việt. Không cần chạy lại benchmark khi chỉ sửa hồ sơ thiết kế. Khi đổi luật hoặc contract, cập nhật tài liệu liên quan trước khi chuyển status backlog.
