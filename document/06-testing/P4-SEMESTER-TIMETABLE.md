# P4 — Semester và timetable

Trạng thái: backend đã kiểm chứng, frontend đã nối API và review source; runtime frontend chưa chạy, 25/10/2026. Giữ cấu trúc theo tầng, DTO class Lombok và chú thích tiếng Việt theo CODE-REVIEW-AND-LEARNING.md.

## Hợp đồng áp dụng

- ID là UUID string. GET /semesters trả Semester[], sắp startDate giảm dần; GET /semesters/active trả một semester hoặc 404 ACTIVE_SEMESTER_NOT_FOUND. Semester gồm id/name/startDate/endDate/active.
- Admin tạo/sửa/activate/xóa semester. Không nhận active trong request create/PATCH. Chỉ activate endpoint thay học kỳ active. Không xóa semester còn dữ liệu phụ thuộc; không đổi biên ngày khi đã có phụ thuộc. Đổi tên vẫn cho phép. Xóa semester active rỗng cho phép và khi đó có thể chưa có active semester.
- Schedule GET và history nhận semesterId tùy chọn, mặc định active. Self là Student/Lecturer; GET theo owner cho owner hoặc Admin. Admin ghi hộ chỉ Student/Lecturer đang active, phải gửi semesterId cho create/batch.
- Role change guard P3 được mở rộng để tính cả schedule_entries và import history của owner: trả 409 ROLE_HAS_DEPENDENCIES nếu đã có dữ liệu này. Một admin upload hộ user khác không bị coi là owner của lịch đó.
- Thêm PATCH /schedule-entries/{id} cho owner/Admin, chỉ sửa nội dung/giờ, không chuyển owner/semester/source/importBatch. Hỗ trợ xóa room/notes/lecturerName/colorHue bằng explicit null.
- Thêm DELETE /users/me/schedule-entries/imported?semesterId= và bản /users/{userId}/... cho Admin: chỉ xóa AAO_IMPORT, trả {deletedCount}; ghi log actor/owner/semester/count, không tạo import batch giả.
- Thêm GET /schedule-entries cho Admin, có userId/role/department/semesterId/page/size, trả PageResponse<AdminScheduleEntryResponse> có ownerId/ownerName/ownerRole. GET /schedule-imports cho Admin phân trang, có userId/semesterId; DTO batch có uploadedBy/targetUserId là UUID.
- Batch theo API §4.2: JSON ≤1 MiB, 1–2000 rows, ≤20 filename; kiểm schema toàn batch, ngày tiếng Việt, HH:mm, ngày nhãn hợp lệ và chiều dài chuỗi. Payload sai schema trả 422 INVALID_TIMETABLE_ROW kèm details.errors, rowIndex bắt đầu từ 0. JSON không parse được trả 400; quá byte cap trả 413; không tạo history cho các trường hợp này.
- Đọc PDF ở browser. Backend dựng title/locationType, subjectCode rỗng thành NULL; dedup đúng key DB, không dùng title để đoán bản ghi trùng. Các busy block có thể giao giờ (lịch trường thực tế có thể giao); không được đè lên booking CONFIRMED của owner hoặc booking có owner là participant, xét đúng timezone và [start,end).
- Thành công lưu entries + một history cùng transaction. REPLACE chỉ xóa AAO_IMPORT của owner/semester, MERGE giữ mọi entry. Đếm added/skipped/replaced từ DB. Không giả tạo FAILED cho lỗi validation; audit persistence failure riêng là tùy chọn, chưa cần thêm transaction phụ.

## Khóa giao dịch

- Mutation kiểm lại JWT dưới user lock như P3. Admin thao tác hộ khóa thêm owner và kiểm role/active sau khóa; không cho dùng admin khác làm schedule owner.
- Khóa user tuần tự hóa hai import cùng owner. Semester mutation dùng advisory transaction lock độc quyền, schedule mutation dùng khóa chia sẻ cùng key để không đồng thời bị đổi/xóa semester. Khóa chia sẻ vẫn cho phép các owner khác nhau import đồng thời.
- Thứ tự giữ ổn định: admin advisory lock (nếu actor ADMIN) → actor → owner (nếu khác) → catalog semester. Admin dùng cùng advisory key P3 để không khóa chéo khi owner vừa được nâng lên ADMIN. P5/P7 cần giữ cùng quy tắc user trước slot; kiểm booking của P4 chưa thay việc khóa/validate ở booking service tương lai.

## Công việc

- [x] Backend DTO/repository/service/controller và lỗi theo category.
- [x] Body cap trước deserialize, batch validation/dedup/transaction/conflict.
- [x] Kiểm thử PostgreSQL/HTTP: quyền, semester activate, deps, CRUD, batch atomicity/caps, hai import đồng thời, booking conflict.
- [x] BFF giữ httpOnly token/ProblemDetail, UUID và refresh.
- [x] Nối giao diện schedule/import, admin semester/user/schedule vào API.
- [x] Cập nhật API guide/catalog/checklist/handoff và ghi kết quả thật.

Frontend không tự chạy build/test/browser theo frontend/CODEX.md. Tài liệu Next local chưa có vì node_modules chưa được cài; đã đối chiếu Route Handlers và cookies trong tài liệu Next chính thức trước khi thêm BFF.

## Kết quả kiểm chứng

`mvn package` thành công sau javac biên dịch mới 133 main + 6 test; 31 tests đạt (9 P4, 22 regression), không skip/failure/error. Log backend/target/p4-check.log. Kiểm có cả request chunked, payload nhiều byte UTF-8, race activate/import, PostgreSQL trigger cố ý gây lỗi để chứng minh rollback xóa/insert/history đồng thời, và conflict của participant.

Đã sửa hai lỗi phát hiện khi tích hợp: enum literal JPQL sinh cast sai tên PostgreSQL nên chuyển sang bind enum bằng tham số; DTO PATCH dùng constructor rỗng/setter để giữ field vắng. Đã sửa LocalTime bằng SqlTypes.LOCAL_TIME cho ScheduleEntry/AvailabilityRule/AvailabilityException/RecurringBooking vì hibernate.jdbc.time_zone=UTC cộng timezone Windows trước đây có thể dịch time không có timezone. Kiểm trực tiếp SQL giữ nguyên 07:30/09:00; đây là sửa JPA mapping, không sửa migration.

Các UI liên quan đã bỏ lưu giả trong state, refetch sau mutation, hiển thị lỗi và giữ input khi save thất bại. TimetableImport dùng counts/history từ backend, không tự đoán dedup hoặc ID. Owner picker chọn UUID, không dùng tên làm định danh. Admin users và owner/aggregate picker tải đủ trang thay vì âm thầm chỉ lấy 100 dòng đầu. Admin schedule dùng tab All busy blocks cho aggregate thật; slot discovery/search thực tế thuộc P6, không hiển thị kết quả slot mock ở tab này nữa.

- [x] Bổ sung sau mốc này: frontend build/typecheck/shared vectors đã kiểm ở P13 và13/11. Browser coverage/giới hạn cụ thể xem PORTABLE-DEMO-CHECKLIST.md; không coi đây là kiểm mọi form trên mọi device.

Tài liệu framework đã đối chiếu khi local Next docs chưa có: [Route Handlers](https://nextjs.org/docs/app/api-reference/file-conventions/route), [cookies](https://nextjs.org/docs/app/api-reference/functions/cookies).
