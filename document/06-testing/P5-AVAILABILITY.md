# P5 — Availability, BLOCK/ADD và sinh slot

Trạng thái 26/10/2026: backend đã kiểm chứng; UI đã nối API và review source, chưa kiểm chứng runtime frontend. Theo API §3, plan §P5 và quy ước class Lombok/if/for trong BACKEND-STRUCTURE.md.

## Hợp đồng

- Rule CRUD theo API baseline. Create nhận semesterId UUID, dayOfWeek ISO 1–7, HH:mm, slotLengthMinutes 1–1440, effectiveFrom/effectiveTo (null = cuối semester), meetingUrl nullable. PATCH giữ field vắng, null chỉ xóa effectiveTo/meetingUrl; không chuyển owner/semester. Ngày và khoảng giờ phải hợp lệ trong semester. Chỉ sinh các slot đầy đủ độ dài, bỏ phần dư cuối khoảng. Một effective range tối đa 730 ngày; mỗi lần regenerate xét tối đa 20.000 candidate (kể cả candidate bị trừ bởi busy/BLOCK); vượt giới hạn trả 422 AVAILABILITY_LIMIT_EXCEEDED và rollback.
- Exception list/create/delete theo baseline. Create nhận thêm semesterId tùy chọn để kiểm ngày (mặc định active); exception vẫn áp dụng theo lecturer + ngày, như storage hiện có. BLOCK cấm giờ của rule; ADD mở riêng một slot toàn khoảng, capacity 1 và có thể mở lại bên trong BLOCK (đúng thứ tự baseline: rule → trừ BLOCK → thêm ADD → trừ timetable). ADD giao lịch dạy trả 422, không tạo availability giả mà không có slot. Ngày exception phải thuộc semester đã chọn.
- GET rules/exceptions mặc định scope active semester, hỗ trợ semesterId. Mọi authenticated user đọc được cấu trúc availability; meetingUrl chỉ xuất hiện cho owner/admin để không lộ link họp. Exception reason cũng chỉ trả owner/admin (có thể là thông tin nghỉ riêng).
- Lecturer chỉ sửa dữ liệu của mình; admin sửa lecturer active, kiểm role sau user lock. Student không tạo availability. Tên thứ hỗ trợ đủ 7 ngày. Link phải là URL HTTPS tuyệt đối, host hợp lệ, không có userinfo, tối đa 500 ký tự. Prefix HTTPS không phân biệt hoa/thường được chuẩn hóa về https:// để khớp constraint DB.
- Thêm POST /lecturers/{lecturerId}/availability-rules/regenerate cho owner/admin, trả {createdCount, updatedCount, deletedCount, withdrawnCount, retainedCount}. Tính lại toàn bộ availability tương lai của lecturer, không giới hạn một semester vì slot không có semester_id và các semester có thể giao ngày.

## Slot generation và an toàn dữ liệu

- Migration mới V11, không sửa V1–V10: slots.exception_id nullable FK SET NULL, slots.published boolean mặc định true, check không đồng thời có cả rule_id và exception_id. Published là cờ cho phép nhận yêu cầu mới; P6/P7 phải kiểm cờ này, ngoài status.
- Giờ rule/exception giữ LocalTime, đổi thành Instant qua institution ZoneId. Chỉ sinh startAt > now; khoảng [start,end), không chồng slot. Block/schedule chạm một phần slot của rule thì bỏ toàn slot, không đổi độ dài hoặc dịch lưới bắt đầu.
- Sinh lại theo tập slot mong muốn và đối chiếu slot hiện hữu. Cùng khoảng giờ giữ UUID. Slot tương lai không có booking/waitlist có thể cập nhật metadata hoặc xóa để tạo lại khi đổi độ dài. Xóa phải flush trước insert để không đụng exclusion constraint.
- Slot có bất kỳ booking hoặc waitlist (kể cả đã hủy/hết hạn) giữ ID/giờ/status/capacity/link. Khi khoảng đó không còn được công bố, chỉ đổi published=false; dữ liệu lịch sử vẫn tồn tại. Nếu công bố lại đúng khoảng, có thể dùng lại UUID và liên kết nguồn hiện tại, vẫn giữ metadata cuộc hẹn. Candidate chồng khoảng slot lịch sử được giữ thì bỏ candidate, không sửa/chia slot lịch sử. Legacy slot không có nguồn cũng được giữ, không âm thầm xóa.
- Xóa rule/ADD ngoại lệ thực sự sau khi regenerate bỏ nguồn đó; FK SET NULL giữ các slot lịch sử. Slot quá khứ/đang diễn ra không regenerate. Exclusion constraint cũ vẫn áp dụng cho mọi status, không nới lỏng để làm mất chống overlap.
- Hai định nghĩa tương lai sinh ra slot chồng nhau bị từ chối 409 AVAILABILITY_OVERLAP và rollback toàn bộ. Rule/ADD không được công bố chồng slot khác; ADD trong BLOCK là hợp lệ nếu không giao candidate khác hoặc lịch dạy.
- BLOCK chạm booking PENDING/CONFIRMED còn tương lai/đang diễn ra của lecturer trả 422 AVAILABILITY_HAS_BOOKINGS; không tự hủy hay dời booking. Rule sửa/xóa vẫn giữ các booking đã có như baseline.
- Timetable lecturer create/PATCH/delete/clear/import gọi cùng generator trong transaction: trừ lịch dạy và khôi phục slot khi gỡ busy block. Nếu timetable mới chạm PENDING/CONFIRMED booking của lecturer thì reject để không tạo lịch trái cuộc hẹn. Student giữ guard CONFIRMED ở P4; P7 sẽ kiểm lại conflict khi request/confirm.
- Shared semester catalog lock bảo vệ cả tính toán rule/exception và timetable; admin advisory → actor/lecturer → catalog → slots theo thứ tự thời gian/id. P6/P7/P9 phải giữ user trước slot để không đua với regenerate.
- Exception theo ngày được tính là dependency của các semester chứa ngày đó, để không xóa/đổi biên semester làm ADD bị mồ côi. Capacity >1 trên rule/ADD thuộc P11, chưa thêm cấu hình nhóm trong P5.

## Checklist

- [x] Migration/entity/repository/DTO/error categories.
- [x] Rule/exception service, ownership, URL/date/time validation và regenerate.
- [x] Tích hợp regenerate vào mọi mutation timetable lecturer.
- [x] Kiểm thử migration/JPA/HTTP/timezone/idempotence/overlap/concurrency/booking-history.
- [x] Nối BFF và UI availability, semester/lecturer selection, lỗi/pending state và meeting URL.
- [x] Cập nhật API/schema/catalog/decisions/checklist/handoff bằng kết quả thật.

Frontend chưa tự chạy build/test/typecheck/browser theo frontend/CODEX.md. Tab waitlist thuộc P9, không dùng dữ liệu giả làm số liệu vận hành thật ở trang P5.

## Kiểm chứng và giới hạn

- Javac biên dịch mới 144 main + 7 test Java; `mvn package` thành công. 43 tests (12 availability, 9 timetable, 10 auth, 7 foundation, 5 unit) đạt, 0 failures/errors/skipped. Log: backend/target/p5-check.log. Flyway validate đủ V1–V11, Hibernate validate và migration idempotence đạt trên PostgreSQL cô lập; test cluster đã dừng.
- Test dùng Clock cố định cho P5 để timezone/date không thay theo ngày chạy. Đã kiểm Monday/Sunday, LocalTime SQL và Instant UTC, null PATCH, private link/reason, ownership/inactive/semester dependencies, overlap rollback, BLOCK → ADD precedence, canceled/confirmed booking, waitlist/allocation audit, ongoing/past slots, republish cùng UUID, import/CRUD/clear regeneration, hai request đồng thời và BLOCK băng qua now khi booking cũ đã kết thúc.
- `retainedCount` đếm slot hiện hữu còn giữ, gồm slot đang diễn ra; `updatedCount` đếm các slot giữ được thay đổi nguồn/metadata/cờ công bố; `withdrawnCount` là phần updated chuyển published từ true sang false. Các count không phải các nhóm rời nhau.
- Rule/ADD delete giữ booking hiện hữu để tiếp tục lifecycle. P6/P7/P9 phải kiểm published cho thao tác mới (discovery/request/reschedule target/join/offer acceptance tạo booking), cùng status/account/conflict. Không mặc định từ chối thao tác hợp lệ trên booking đã tồn tại chỉ vì availability bị rút; P7 sẽ kiểm lịch hiện tại khi confirm/cancel/complete.
- UI cho lecturer và admin dùng UUID thật, chọn semester và admin chọn lecturer; thêm/sửa/xóa rule, thêm/xóa exception, meeting URL và nút regenerate gọi BFF thật. Form giữ input/lỗi khi ghi thất bại, refetch sau thành công. Tab waitlist không còn dựng danh sách/số sinh viên giả; P9 chưa triển khai nên hiển thị chưa có tính năng và số liệu chưa có.

- [x] Bổ sung sau mốc này: frontend build/typecheck/shared vectors đã kiểm ở P13 và13/11. Browser coverage/giới hạn cụ thể xem PORTABLE-DEMO-CHECKLIST.md; không coi đây là kiểm mọi form trên mọi device.

Không sửa V1–V10, .env, database thật hoặc project mẫu. Capacity >1/config rule và ADD còn thuộc P11; lecturer directory/public/slot discovery là P6.
