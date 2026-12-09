# P6 — Lecturer directory, discovery và conflict

Trạng thái: backend đã kiểm chứng và UI đã nối API, 26/10/2026. Frontend runtime chưa kiểm chứng. Giữ cấu trúc theo tầng và cách viết dễ theo dõi trong BACKEND-STRUCTURE.md.

## Hợp đồng

- GET /lecturers trả PageResponse<LecturerResponse>: id UUID/slug/name/department/photoUrl/blurb. Chỉ user LECTURER active; q tìm tên/khoa (không tìm email), department exact. dayOfWeek ISO 1–7 và availableOnly kiểm slot còn đặt được trong tuần hiện tại của trường, có tính lịch của student đang gọi. Không có filter availability thì vẫn duyệt faculty khi chưa cấu hình semester.
- GET /lecturers/{id} trả cùng lecturer shape; inactive/non-lecturer/không tồn tại trả 404. Thiếu lecturer profile dùng UUID làm slug dự phòng, không tạo dữ liệu trong GET. photoUrl/blurb có thể null.
- GET /lecturers/{id}/slots nhận semesterId optional (mặc định active), week=YYYY-Www hoặc from/to là ISO date, bao gồm cả ngày to. Chỉ chọn một kiểu range, from/to phải đi cùng, tối đa 31 ngày. Mặc định tuần ISO hiện tại theo institution zone, clip theo semester. Trả BookableSlotResponse[] gồm id/lecturerId/startAt/endAt/available/conflict; chỉ slot available=true, conflict=false. Không lộ meeting URL.
- GET /slots/{id} authenticated trả status/capacity/waitlistCount cùng các field BookableSlot; có thể đọc slot full/closed/rút công bố, available=false. Không trả email, participant, meeting URL hoặc danh tính người được offer. Lecturer inactive/non-lecturer trả 404.
- GET /slots Admin trả page với lecturerName/department/status/capacity/published/available/conflict/waitlistCount. Filter lecturerId/q/department/status/semesterId/week/from/to, availableOnly mặc định true; false cho phép xem cả unavailable/historical trong range. Sort allowlist theo startAt/endAt/id, size tối đa 100.
- GET /users/me/suggested-slots Student trả page (size mặc định 6, tối đa 20), category ALL/CS/MATH/SOON. Mặc định 14 ngày địa phương từ hôm nay; SOON thêm giới hạn 48 giờ. CS = khoa có "computer"; MATH = "math"/"physic"/"econ" theo baseline. Trả các field gợi ý trong API §5.0, không bịa slot/tiểu sử/chuyên môn.
- GET /users/me/available-slots/today Student trả TodayAvailabilitySlot[] (lecturerId/name/department/startAt/endAt), tối đa 100 (mặc định 6), dùng đúng lịch cá nhân và ngày trường.
- GET /public/office-hours trả page trong tuần ISO hiện tại, future-only và active semester, filter department. Mỗi row đúng bốn field lecturerName/department/startAt/endAt; không có ID/email/photo/link/student. Không có active semester thì trả trang rỗng. Suggestions/today cũng trả rỗng khi chưa có active semester; lecturer slots/admin search cần resolve semester hợp lệ.

## Conflict và truy vấn

- Cần published, OPEN, startAt>now, lecturer active, interval đúng semester và nguồn rule/ADD hợp lệ. BLOCK chặn rule/legacy; ADD có provenance được mở lại trong BLOCK. Lịch dạy luôn được trừ.
- CONFIRMED booking của lecturer ngăn slot kể cả status slot chưa FULL. Student cũng loại lịch học và CONFIRMED booking với tư cách owner hoặc group participant. Active request PENDING/CONFIRMED cùng slot cũng được loại để không gợi ý request trùng; pending ở slot khác không giữ lịch cả người dùng.
- OFFERED chưa hết hạn giữ slot riêng, bị loại khỏi luồng request thường kể cả người đang được offer (phải accept qua waitlist ở P9). Expired offer không chặn. GET không sửa trạng thái/hết hạn offer. Waitlist count chỉ active WAITING hoặc OFFERED còn hạn, không trả danh tính.
- ConflictService nạp snapshot theo batch rồi kiểm trong Java, không query từng slot. Cùng logic phải được P7 gọi lại sau user/slot lock; kết quả GET chỉ là snapshot, không phải reservation.
- Query date range có giới hạn; tối đa 20.000 candidate mỗi lần lọc, vượt trả 422 chứ không cắt ngầm làm sai total. Phân trang sau lọc để tổng/trang khớp eligibility. Directory q/sort/filter vẫn chạy DB; availability-filter thu tập lecturer đủ điều kiện trước khi phân trang.
- Dùng entity graph/bulk profile lookup để tránh N+1. Chưa thêm cache/Redis khi chưa đo; không lưu cache cá nhân vào key dùng chung. Đo p95 endpoint lecturer/week trên fixture pilot, mục tiêu <300 ms.

## UI

- Nối directory/filter/pagination, lecturer header/week picker/slot detail, suggestions/today và public listing; thêm admin slot search bên cạnh busy blocks.
- Dùng UUID string, không Number(UUID). Không fallback sang dữ liệu mock khi API lỗi. P7 chưa có booking mutation nên P6 chỉ xem slot; không hiện toast request thành công hay tự đổi slot thành booked ở client.
- Frontend theo CODEX.md: chỉ review source/diff, không tự build/typecheck/test/browser/cài dependency.

## Checklist

- [x] DTO/repository/period validation và ConflictService.
- [x] Directory, slot/detail/admin search, suggestions/today/public API.
- [x] Kiểm thử privacy/bounds/timezone/ownership/group/offer/conflict/filter/pagination và p95 pilot.
- [x] Nối BFF/UI đúng phạm vi, bỏ fake success trong luồng discovery.
- [x] Cập nhật API/guide/catalog/checklist/decisions/handoff bằng kết quả thật.

## Kiểm chứng và giới hạn

- 13 DiscoveryIntegrationTest dùng HTTP/JWT thật, fixed Clock 2026-10-26T00:00Z và PostgreSQL test cô lập. Có kiểm personal/group conflicts, publication, status, lịch dạy/học, BLOCK/ADD, canceled booking, expired/active offer, privacy, wildcard escaping, pagination, role, ISO week-year 2026-W53/invalid 2025-W53, range/semester/timezone/source grid và cap 20.001 candidates trả 422.
- Pilot: 14 lecturers, 420 slot/tuần, 5 request warm-up, 20 mẫu HTTP backend. Cùng 11 SQL statements cho một lecturer/week (30 slots) và suggestions across faculty (420 candidates); gồm cả kiểm JWT/current user. Lần focused p95 25,02 ms, lần package đầy đủ p95 khoảng 21–25 ms; đây là số đo local, không phải SLA production hoặc số đo BFF/browser. Chưa thêm Redis vì chưa có bằng chứng cần cache.
- Không thêm migration P6; tiếp tục validate V1–V11. Nullable enum filter dùng cast sang string để PostgreSQL suy được kiểu khi bind null; enum non-null vẫn bind parameter.
- Frontend chỉ review source/diff theo CODEX.md. Chưa chạy build/typecheck/test/browser. Booking/analytics cũ, reschedule/recurring và waitlist workflow chưa nối API; P6 chỉ bỏ mock trong phạm vi discovery.
- ConflictService là snapshot cho GET. P7 phải đọc lại sau khi giữ khóa; không dùng kết quả GET để bảo đảm quyền đặt lịch. P9 cần xử lý expiry/accept dưới cùng cơ chế khóa.

Package đầy đủ: 56 tests (13 P6 +43 regression), 0 failures/errors/skipped; 157 main +8 test files, executable JAR thành công. Log backend/target/p6-check.log. PostgreSQL test cô lập đã dừng.
