# Checklist triển khai

Cập nhật: 13/11/2026. `[x]` đã hoàn thành; `[ ]` chưa hoàn thành. Ghi rõ phần đang làm, không đánh dấu cả mốc nếu còn điều kiện chưa đạt.

## Cấu trúc theo mẫu người dùng

- [x] Đọc `example structure/savy-snap` và đổi backend sang controller/service/repository/entity/dto/request/dto/response/mapper/configuration/enums/exception.
- [x] Giữ lỗi theo entity trong exception/categories; cập nhật package/import và tách UserMapper.
- [x] Cập nhật plan/decisions/handoff và hướng dẫn BACKEND-STRUCTURE.md để các mốc sau theo cùng cấu trúc.
- [x] Compile/package và chạy lại 22 tests trên PostgreSQL cô lập sau khi đổi package và mapper; tất cả đạt.

## Cách viết phù hợp code mẫu

- [x] Đọc source mẫu, ghi nhận xét có dẫn vị trí cụ thể trong CODE-REVIEW-AND-LEARNING.md.
- [x] Rà soát toàn bộ 118 file Java của OfficeHours, đổi record thành DTO/class Lombok, đặt tên service/request rõ ràng.
- [x] Đơn giản hóa service và exception handler bằng if/for; đổi lọc user sang JPQL, giữ phân trang trong DB.
- [x] Thêm chú thích tiếng Việt cho transaction, khóa, JWT ver, token/hash, PATCH null, async mail và kiểu dữ liệu PostgreSQL.
- [x] Cập nhật controller/test/mapper và tài liệu theo tên class/method mới; giữ riêng các error categories.
- [x] Buộc javac biên dịch mới toàn bộ source, package và chạy 22 tests trên PostgreSQL cô lập: 0 failures/errors/skipped.
- [x] Bổ sung kiểm tra filter q/role/department/active, escape wildcard và đọc lại preferences từ DB.

## P0 — Hợp đồng (đã chốt nền tảng, extension theo từng mốc)

- [x] Đọc và đối chiếu API/schema/plan/allocation với frontend và backend.
- [x] Chuyển plan và tạo bộ nhớ làm việc tại `document/`.
- [x] Ghi contract/decisions dùng cho đợt nền tảng và ma trận endpoint.
- [x] Cập nhật extension P4–P12 vào API/schema/FE live types; chi tiết ở API-MATRIX và các tài liệu mốc.

## P1 — Nền tảng (đã triển khai, còn xác nhận container)

- [x] Xác nhận build của phiên bản hiện có, không nâng cấp ngoài phạm vi.
- [x] Typed JWT/CORS configuration, timezone/Clock, prefix `/api/v1`, profiles và env example.
- [x] ErrorCode interface; categories theo entity; ProblemDetail; validation tổng hợp.
- [x] JWT issuer/audience/expiry/UUID/role, CORS, HTTP security error 401/403.
- [x] Health/OpenAPI, Dockerfile/Compose và hướng dẫn chạy; Compose syntax hợp lệ.
- [x] Kiểm chứng build và các hành vi nền tảng bằng unit/HTTP integration tests.
- [x] Build/run Docker end-to-end13/11: Docker29.7.2/Linux, backend Java17 và frontend Node24 build đạt,4dịch vụ healthy,2seed jobs exit0.205tests đạt trên PostgreSQL Docker; BFF/browser/SMTP/SSE/replay/export/seed repeat/backup restore/stop-up persistence đạt.

## P2 — Database/entity/repository (đã triển khai baseline)

- [x] Flyway baseline đúng thứ tự FK, extensions và PostgreSQL enum: V1–V8; V9 thêm integrity guard.
- [x] Sửa timestamp/nullable/meetingUrl/notificationPrefs; entity hiện tổ chức theo tầng trong entity/ theo mẫu người dùng.
- [x] Bổ sung RefreshToken, ExperimentGroup và sửa experiment child.
- [x] Constraint/index/trigger chống overlap, double-confirm, booked identity và nhiều offer/slot.
- [x] Repository nền, seed dev opt-in và JPA validate trên PostgreSQL cô lập.
- [x] Kiểm chứng migrations/idempotence, JSON/enum/citext, dedup, một semester active, immutable interval và race confirm hai transaction.
- [x] Kiểm chứng seed dev trên PostgreSQL: tạo ba role/profile/semester, chạy lại không nhân bản hoặc đổi password đã có.

V11 thêm exception provenance/publication ở P5; V12 thêm booking_events/idempotency ở P7. V13 đã thêm notification sequence/dedup và delivery outbox. Group capacity và allocation snapshots sẽ thêm bằng migration mới tại P10/P11/P12; không sửa migration cũ.

## P3 — Auth/user (đã triển khai backend và auth/profile BFF)

- [x] Register/login/JWT, refresh rotation/reuse, logout.
- [x] Forgot/reset/change password, gửi mail sau commit và revoke session.
- [x] Profile/preferences, admin user list/detail/patch/deactivate, account-active/current-role/session-version guard.
- [x] Nối BFF auth/profile/change-password, refresh khi access cookie vắng, giữ ProblemDetail; kiểm chứng backend quyền/session/concurrency bằng integration tests.
- [x] Nối admin users list/update/deactivate ở mốc P4; giữ guard role/history/last-admin ở backend.
- [x] Đã kiểm ở P13: frontend typecheck/build/shared vectors và tích hợp BFF; xem P13-INTEGRATION-HANDOFF.md để biết phạm vi trình duyệt/SMTP thực tế.

Mail reset hiện gửi bất đồng bộ sau commit; retry bền vững khi SMTP lỗi/restart thuộc P8. Coalesce refresh BFF hiện chỉ hỗ trợ một Node process ở pilot; nhiều worker cần cơ chế điều phối chung trước triển khai.

## P4 — Semester/timetable (backend đã kiểm chứng; UI đã nối)

- [x] Semester CRUD/activate, một active khi activate; chặn xóa/đổi ngày khi còn dữ liệu phụ thuộc.
- [x] Busy block self/admin CRUD, batch REPLACE/MERGE, owner history và admin history phân trang.
- [x] Batch validation toàn bộ/1 MiB kể cả chunked/1–2000 rows/20 filenames/dedup/atomicity; clear imported và aggregate extension.
- [x] Kiểm ownership/active, khóa chống hai REPLACE xen kẽ, chặn lịch đè booking CONFIRMED của student/lecturer/participant.
- [x] Nối schedule/import, manual edit/delete, admin owner UUID picker, aggregate search, admin users và semester UI qua BFF; giữ token httpOnly.
- [x] Sửa JDBC LocalTime để giờ địa phương không bị dịch khi lưu trên máy Windows; kiểm trực tiếp SQL 07:30 và 09:00.
- [x] Package và 31 backend tests đạt (9 P4 + 22 regression), PostgreSQL cô lập; Flyway/Hibernate validate.
- [x] Đã kiểm ở P13: frontend typecheck/build/shared vectors và tích hợp BFF; xem P13-INTEGRATION-HANDOFF.md để biết phạm vi trình duyệt/SMTP thực tế.

Hợp đồng cụ thể: P4-SEMESTER-TIMETABLE.md. Schema không đổi; clear giữ import history và ghi log actor/owner/count. Backend không tạo audit FAILED giả cho lỗi validation hoặc transaction đã rollback. Admin schedule hiện tìm busy blocks thật; tìm office-hour slots thuộc P6.

## P5 — Availability (backend đã kiểm chứng; UI đã nối)

- [x] Rule CRUD, BLOCK/ADD, HTTPS link/date/time validation, lecturer owner/admin guard và active-account recheck.
- [x] Sinh slot theo timezone trường, trừ BLOCK/lịch dạy, ADD mở một slot toàn khoảng; đủ 7 ngày và effectiveTo=null.
- [x] Regenerate idempotent, giữ UUID cùng khoảng, bảo toàn booking/waitlist/audit/slot quá khứ và đang diễn ra; dùng published để rút slot khỏi yêu cầu mới.
- [x] V11 thêm exception provenance/published và source check; giữ nguyên exclusion constraint, không sửa V1–V10.
- [x] Nối regenerate vào mọi mutation timetable lecturer, gồm CRUD/import/clear, cùng transaction và thứ tự khóa P3/P4.
- [x] Nối BFF, UI availability thật, chọn semester/lecturer UUID, meeting URL, lỗi/pending và admin navigation; bỏ fake waitlist data ở trang này.
- [x] Package và 43 backend tests đạt (12 P5 + 31 regression), Flyway/Hibernate validate trên PostgreSQL cô lập.
- [x] Đã kiểm ở P13: frontend typecheck/build/shared vectors và tích hợp BFF; xem P13-INTEGRATION-HANDOFF.md để biết phạm vi trình duyệt/SMTP thực tế.

Hợp đồng, giới hạn range/candidate và cờ published: P5-AVAILABILITY.md. P6/P7/P9 bắt buộc kiểm published khi nhận yêu cầu mới; không xóa lịch sử để tái sử dụng khoảng giờ.

## P6 — Discovery/conflict (backend đã kiểm chứng; UI đã nối)

- [x] Lecturer directory/list/detail, weekly slots/detail/admin search; query/date/ISO week/sort validation, phân trang sau conflict.
- [x] ConflictService: publication/source/semester, lịch học/dạy, confirmed own/group booking, duplicate request, OFFERED reservation và expiry read-only.
- [x] Student suggestions/today, public listing chỉ bốn field; không lộ student/email/meeting URL/offer owner.
- [x] BFF và UI directory/week/detail/suggestions/today/public/admin slot search dùng API thật, UUID string, loading/error/retry; bỏ mock fallback và fake booking success ở luồng discovery.
- [x] Backend package +56 tests đạt (13 P6 +43 regression), Flyway/Hibernate validate; pilot 14 lecturers/420 slots, batch query không tăng theo số lecturer. Chưa cần Redis/cache cá nhân.
- [x] Đã kiểm ở P13: frontend typecheck/build/shared vectors và tích hợp BFF; xem P13-INTEGRATION-HANDOFF.md để biết phạm vi trình duyệt/SMTP thực tế.

Chi tiết hợp đồng và số đo: P6-DISCOVERY-CONFLICT.md. Xem slot không giữ chỗ; request/confirm/cancel/reschedule thuộc P7. Các widget booking/analytics và trang recurring/reschedule cũ còn demo đến mốc của chúng.

## P7 — Booking (backend đã kiểm chứng; UI đã nối)

- [x] Request/list/detail theo scope, confirm/decline và auto-decline đối thủ, revalidate conflict/offer/publication, state machine.
- [x] Cancel PENDING/CONFIRMED, notice PT24H cấu hình được, admin override có reason; reschedule cancel+create atomic, giữ booking cũ nếu lỗi.
- [x] Idempotency-Key create/reschedule lưu snapshot cùng transaction; duplicate/replay/concurrent retry không nhân booking/audit/notification.
- [x] Complete/no-show sau endAt; HTTPS link override/null, record attendance khớp status, timeline thực tế theo sequence.
- [x] V12 booking_events/booking_idempotency, giữ V1–V11; sorted user locks/recheck JWT/shared catalog/slot/booking và group participant guard.
- [x] BFF + UI request/list/detail/bulk/transitions/reschedule/link/record/timeline, UUID thật; booking preview dashboard thật, bỏ mock booking ở các màn này.
- [x] Package +77 tests đạt (21 P7 +56 regression), Flyway/Hibernate validate, race và trigger-forced rollback trên PostgreSQL riêng.
- [x] Đã kiểm ở P13: frontend typecheck/build/shared vectors và tích hợp BFF; xem P13-INTEGRATION-HANDOFF.md để biết phạm vi trình duyệt/SMTP thực tế.

Chi tiết contract, locking và bằng chứng: P7-BOOKING.md. Group creation/recurring còn P11; P7 đã kiểm và giữ members của group hiện có. Aggregate admin còn sample có nhãn đến P12.

## P8 — Notification (backend đã kiểm chứng; UI đã nối)

- [x] Own REST list/page/unread/since/cursor, read/read-all idempotent, DTO vi/en không lộ payload/email/token; admin không đọc hộ.
- [x] V13 sequence/dedup và delivery outbox; notification/job cùng transaction với booking, claim/lease/fencing/backoff/max-attempt DEAD, không SMTP trong DB transaction.
- [x] Worker recheck active/preferences/current booking/offer, reminders group/lecturer dedup và chống batch starvation; không gửi stale reminder sau cancel.
- [x] Reset mail chuyển từ queue RAM sang durable references +HMAC tái tạo token, DB giữ hash-only; one-time/expiry/invalidation/key rotation guard.
- [x] SSE bounded/auth-recheck/replay/commit-ordered cursor, BFF cookie→bearer/refresh/body streaming, client reconnect+poll15s và scoped user/locale.
- [x] Notification UI/read/unread/page/shell badge thật, email preference có hiệu lực; bỏ mock trong notification page và badge.
- [x] Package +101 tests đạt (24 P8 +77 regression), Flyway/Hibernate validate, HTTP SSE thật và fake SMTP, rollback/retry/reclaim/concurrency.
- [x] Đã kiểm ở P13: frontend typecheck/build/shared vectors và tích hợp BFF; xem P13-INTEGRATION-HANDOFF.md để biết phạm vi trình duyệt/SMTP thực tế.

Chi tiết contract, bằng chứng và giới hạn: P8-NOTIFICATIONS.md. Không hứa exactly-once SMTP; phục hồi kiểm qua instance worker mới/lease, chưa restart cả process. Waitlist/allocate workflow vẫn P9/P10.

## P9 — Waitlist (backend đã kiểm chứng; UI đã nối)

- [x] Join/own list/lecturer/Admin queue/aggregate/leave, permission/privacy/current eligibility và cap.
- [x] FIFO pilot offer/reservation/accept/decline, monotonic offerVersion, same-version retry và lịch sử V14.
- [x] Expiry job, DB scan sau release, boundary/race/rollback, notification/outbox và stale mail version.
- [x] BFF/UI thật: weekly full-slot opt-in, join/detail/409, own queue/leave/accept/decline, instructor queue.
- [x] Package +135 backend tests đạt (34 P9 +101 regression), V1–V14 validate trên PostgreSQL cô lập.
- [x] Đã kiểm ở P13: frontend typecheck/build/shared vectors và tích hợp BFF; xem P13-INTEGRATION-HANDOFF.md để biết phạm vi trình duyệt/SMTP thực tế.

Hợp đồng, locking, giới hạn và bằng chứng: P9-WAITLIST.md. FCFS_PILOT không thay thế research policy/run snapshots; WAITING chưa giữ chỗ.

## P10 — Allocation (backend đã kiểm chứng; UI đã nối)

- [x] Bốn policy, strict config/global activate, shared UUID vectors và Java conformance; NEED/RR lấy history thật theo batch.
- [x] V15 immutable run/config/input/result snapshots, event mọi active candidate, Admin query/detail/replay.
- [x] Coordinator chung jobs/instructor/Admin, giữ TTL/version/expiry/lock order và rollback.
- [x] Override có actor/reason/audit, current conflict/source/capacity guards và stale-offer fencing; BFF/Admin UI thật.
- [x] Package +170 tests đạt (35 P10 +135 regression), V1–V15 validate trên PostgreSQL riêng.
- [x] Đã kiểm ở P13: frontend typecheck/build/shared vectors và tích hợp BFF; xem P13-INTEGRATION-HANDOFF.md để biết phạm vi trình duyệt/SMTP thực tế.

Hợp đồng/bằng chứng: P10-ALLOCATION.md; fixtures/cách đọc code: P10-ALLOCATION-VECTORS.md. WAITING không giữ chỗ; nghiên cứu/metrics đã hoàn thiện ở P12.

## P11 — Group/recurring

- [x] Capacity publishing1..50, giữ metadata lịch sử và group create/member lifecycle.
- [x] Recurring parent/list/detail/occurrences/cancel future, idempotency/skips/notice/parent reschedule link.
- [x] Kiểm chứng participant overlap/capacity/member vs timetable concurrency, batch rollback và nối BFF/UI UUID.
- [x] Package189 tests đạt (19 P11 +170 regression), Flyway V1–V17/Hibernate validate trên DB test riêng.
- [x] Đã kiểm ở P13: frontend typecheck/build/shared vectors và tích hợp BFF; xem P13-INTEGRATION-HANDOFF.md để biết phạm vi trình duyệt/SMTP thực tế.

## P12 — Analytics/research

- [x] Dashboard aggregates, advisor-load/no-show/equity/comparison từ dữ liệu thật.
- [x] Synthetic demand thật, experiment replay/group/detail/export JSON/CSV.
- [x] Metric fixtures/reproducibility/config snapshots, nối UI; package205 tests đạt (16 P12 +189 regression).

## P13 — Tích hợp/bàn giao

- [x] UUID string trong toàn bộ luồng API live, BFF allowlist, cookie refresh và ProblemDetail; numeric ID chỉ còn helpers demo không được trang live import.
- [x] Bỏ mock nghiệp vụ trong trang live, refetch/error/empty/pending states; build/typecheck/vectors đạt.
- [x] Demo HTTP/BFF xuyên suốt và tài liệu chạy/migration/seed/quan sát vận hành; bằng chứng Docker/native/browser được cập nhật ở P13-INTEGRATION-HANDOFF.md và PORTABLE-DEMO-CHECKLIST.md.

## Bàn giao chạy máy mới —13/11/2026

- [x] Rà source/checklist, giữ API live, UUID/category errors và migrations hiện có.
- [x] Root Compose PostgreSQL/Mailpit/backend/frontend, health/dependency order, opt-in SQL/research demo; Docker runtime còn mục P1 ở trên.
- [x] Setup script +env examples, secrets ngẫu nhiên, không ghi đè config có sẵn.
- [x] SQL mẫu10accounts/373slots/10bookings/group/recurring/waitlist, tương đối theo ngày; atomic/idempotent/fresh-database guard đã kiểm.
- [x] Research sample bằng engine thật, replay4policies và repeat không tạo trùng.
- [x] Build205backend tests, frontend build/typecheck/vectors, standalone/BFF và Edge3roles đạt.
- [x] Native bootstrap2lần và pg_dump/pg_restore giữ dữ liệu trên DB khác đã kiểm.
- [x] README gốc hướng dẫn chi tiết cách A Docker và B native, cấu hình/seed/login/demo/stop/backup/restore/troubleshooting.

Chi tiết bằng chứng: [PORTABLE-DEMO-CHECKLIST.md](../06-testing/PORTABLE-DEMO-CHECKLIST.md). Checklist hiện tại đã hoàn thành, gồm Docker runtime. Phạm vi đã kiểm là local demo; không tuyên bố kiểm mọi môi trường production.

## Docker đã hoàn thành sau restart —13/11/2026

- [x] Build/run stack thật từ source và env mới, migrations V1–V18 và seed đúng thứ tự; frontend/backend/PostgreSQL/Mailpit healthy.
- [x] Sửa Origin BFF trong standalone Docker: APP_ORIGIN cấu hình public origin, fallback Host thật khi chạy local; foreign/invalid Origin vẫn403. Linux production build/typecheck đạt.
- [x] Khởi tạo JVM UTC trước JDBC/Flyway để Windows Asia/Saigon không bị PostgreSQL Linux từ chối; giữ institutionZone Asia/Ho_Chi_Minh.205tests đạt trên PostgreSQL container.
- [x]10accounts/group privacy/recurring/waitlist/reports/policy/research replay/export/parallel refresh/SSE/Mailpit/Edge3roles đạt qua container BFF.
- [x] Repeat seeds không nhân dữ liệu; pg_dump/copy/restore giữ10bookings; stop toàn stack rồi up lại giữ18migrations/10users/373slots/10bookings/4results.
- [x] Để stack demo chạy healthy cho user truy cập localhost:3000, không dừng ứng dụng sau bàn giao; test project riêng đã down.

## Sắp xếp thư mục phiên bản —14/11/2026

- [x] Source/config/frontend/database/scripts/document của bản này nằm riêng trong version1.
- [x] Build paths/Maven resources/Docker mounts/test helpers/docs đã cập nhật; không phụ thuộc source của phiên bản còn lại.
- [x] Docker recreate giữ volumes/data/ports; browser và chức năng liên quan đã kiểm đạt.
- [x] Root README và README từng bản hướng dẫn cách chọn/chạy rõ ràng.
