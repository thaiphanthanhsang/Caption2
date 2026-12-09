# 30 câu bắt buộc nắm trước buổi bảo vệ

Đây là 30 tham chiếu chọn từ bộ 100 câu, không phải 30 câu hỏi mới. Học ý chính, sau đó mở câu gốc để xem code và câu hỏi nối tiếp.

[Hướng dẫn](README.md) · [Tra cứu code](05-SOURCE-CODE-QUICK-REFERENCE.md)

| Thứ tự | Câu gốc | Điều cần nhớ |
|---|---|---|
| 1 | [Q001](01-COMMON-DEFENSE-QUESTIONS.md#q001) — Đề tài OfficeHours là gì? | Bài toán tư vấn, ba vai trò, frontend Next.js, backend V2 và PostgreSQL. |
| 2 | [Q003](01-COMMON-DEFENSE-QUESTIONS.md#q003) — Vấn đề thực tế cụ thể mà hệ thống giải quyết là gì? | UI trống chưa đủ; phải kiểm lại khi ghi và bảo vệ overlap ở DB. |
| 3 | [Q005](01-COMMON-DEFENSE-QUESTIONS.md#q005) — Ai sử dụng hệ thống và mỗi người được làm gì? | Role kết hợp ownership; không suy ra quyền từ việc thấy menu. |
| 4 | [Q007](01-COMMON-DEFENSE-QUESTIONS.md#q007) — Điểm nổi bật của đồ án là gì? | Audit/replay có giá trị giải thích; không nhận thuật toán quen thuộc là phát minh. |
| 5 | [Q017](01-COMMON-DEFENSE-QUESTIONS.md#q017) — Kiến trúc tổng thể của OfficeHours là gì? | Modular monolith, không phải microservices. |
| 6 | [Q018](01-COMMON-DEFENSE-QUESTIONS.md#q018) — Bốn layer V2 có trách nhiệm gì? | Domain → quy tắc; Application → điều phối; Infrastructure → I/O; Web → HTTP/wiring. |
| 7 | [Q020](01-COMMON-DEFENSE-QUESTIONS.md#q020) — Một request đi từ frontend đến backend như thế nào? | Theo request qua UI, BFF, controller, use case/service, port, adapter và DB. |
| 8 | [Q029](01-COMMON-DEFENSE-QUESTIONS.md#q029) — Hệ thống bảo đảm tính toàn vẹn dữ liệu bằng những lớp nào? | Validation, kiểm nghiệp vụ và constraint bổ sung cho nhau. |
| 9 | [Q031](01-COMMON-DEFENSE-QUESTIONS.md#q031) — JWT là gì và OfficeHours kiểm nó như thế nào? | JWT hợp lệ còn cần user active, role và authVersion hiện tại. |
| 10 | [Q032](01-COMMON-DEFENSE-QUESTIONS.md#q032) — Trình bày quy trình đăng nhập từ giao diện đến token? | Login form → AuthProvider → BFF → backend → httpOnly cookies. |
| 11 | [Q033](01-COMMON-DEFENSE-QUESTIONS.md#q033) — Phân quyền theo role và ownership được thực thi ở đâu? | RBAC không thay kiểm chủ sở hữu của từng object. |
| 12 | [Q038](01-COMMON-DEFENSE-QUESTIONS.md#q038) — Nhóm có những loại kiểm thử nào? | Báo cáo test lịch sử còn lỗi môi trường; không nói toàn bộ test PASS. |
| 13 | [Q044](01-COMMON-DEFENSE-QUESTIONS.md#q044) — Cách chạy toàn bộ dự án chỉ với Backend V2? | Dùng compose.yaml cùng compose.version2.yaml và profile demo; không lộ .env. |
| 14 | [Q050](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q050) — Nhấn nút đặt lịch sẽ chạy những file/method nào? | Tạo yêu cầu PENDING, idempotency khác confirm. |
| 15 | [Q051](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q051) — Luồng xác nhận booking thực sự đi qua đâu trong V2? | Route confirm thực tế gọi ConfirmBooking → BookingConfirmation → JdbcBookingGateway. |
| 16 | [Q055](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q055) — Kiểm tra trùng lịch và múi giờ có gì cần chú ý? | Khoảng nửa mở cho phép hai lịch chạm biên; xử lý timezone nhất quán. |
| 17 | [Q058](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q058) — Group booking kiểm capacity và quyền thành viên ra sao? | Capacity là số người của buổi nhóm, không mặc nhiên nhiều cuộc hẹn độc lập. |
| 18 | [Q061](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q061) — Waitlist có vòng đời nào và khi nào được tham gia? | Waitlist có eligibility, policy, offer và lịch sử quyết định. |
| 19 | [Q062](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q062) — Offer version và expiry giải quyết lỗi gì? | Offer version/expiry khác authVersion; reject stale request. |
| 20 | [Q066](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q066) — Khi access token hết hạn, frontend refresh và retry ra sao? | BFF refresh một lần sau 401; coalescing chỉ trong một process. |
| 21 | [Q068](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q068) — FCFS và ROUND_ROBIN trong engine thực sự hoạt động thế nào? | FCFS dùng thứ tự; RR triển khai cap lịch sử, không phải con trỏ vòng tròn. |
| 22 | [Q069](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q069) — NEED tính mức ưu tiên như thế nào? | NEED dùng proxy lịch sử và waiting; biết clamp/fallback và weights. |
| 23 | [Q070](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q070) — HYBRID kết hợp các thành phần ra sao? Minh họa bằng số? | HYBRID ghép fairness, waiting, seeded random; randomness không tự là fairness. |
| 24 | [Q073](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q073) — Gini và Lorenz được tính thế nào? Có ví dụ đơn giản không? | Biết công thức Gini, Lorenz, population gồm zero-access và ví dụ [0,1,3]. |
| 25 | [Q076](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q076) — Một research experiment được chạy, lưu và replay như thế nào? | Dataset/config/decision snapshot phục vụ replay và export; không chỉ lưu metric cuối. |
| 26 | [Q081](03-ADVANCED-DEFENSE-QUESTIONS.md#q081) — V2 thực sự có Clean Architecture hay chỉ đổi thư mục? | Ranh giới dependency có test; semantic coupling/operation strings vẫn là trade-off. |
| 27 | [Q083](03-ADVANCED-DEFENSE-QUESTIONS.md#q083) — Hai request cùng thấy slot trống thì ngăn double booking thế nào? | Locks kết hợp exclusion constraints; kiểm trước không đủ chống race. |
| 28 | [Q088](03-ADVANCED-DEFENSE-QUESTIONS.md#q088) — httpOnly, CORS và prepared queries có nghĩa đã chống hết XSS/CSRF/SQL injection không? | httpOnly/CORS/parameter binding không chứng minh an toàn tuyệt đối. |
| 29 | [Q094](03-ADVANCED-DEFENSE-QUESTIONS.md#q094) — Làm sao chứng minh kết quả mô phỏng có giá trị nghiên cứu? | Replay khác external validity; nhiều seed và sensitivity là việc cần bổ sung. |
| 30 | [Q095](03-ADVANCED-DEFENSE-QUESTIONS.md#q095) — Nếu báo cáo ghi Gini giảm 0,25 xuống 0,10 thì em chứng minh thế nào? | Claim 0,25 → 0,10 trong DOCX chưa có artifact xác nhận; không trình bày như kết quả mới. |

## Cách ôn theo thời gian

- Lượt 1: nói lại mỗi ý trong 30–60 giây, đánh dấu phần chưa hiểu.
- Lượt 2: mở đúng method cho login, create booking, confirm và allocation.
- Lượt 3: luyện câu nối tiếp và nói rõ đâu là source, đâu là ví dụ tính tay, đâu là kết quả đã chạy.
- Trước demo: xem [hạn chế](06-KEY-LIMITATIONS.md), kiểm môi trường riêng và chỉ ghi PASS sau khi quan sát thật.
