# Công việc đã hoàn thành

## 25/10/2026 — Khảo sát và tổ chức tài liệu

- Đối chiếu tài liệu API/database/nghiệp vụ/allocation và các luồng frontend.
- Lập kế hoạch P0–P13, gồm API, dependency, output, acceptance và các khoảng trống contract.
- Chuyển kế hoạch từ `backend/docs/` sang `document/` theo yêu cầu.
- Tạo README, TASKS, DECISIONS, HANDOFF và nhật ký này.

Kiểm chứng: đọc file và trạng thái Git. Code nghiệp vụ chưa hoàn thành ở thời điểm ghi mục này.

## 25/10/2026 — Đợt nền tảng P0–P2

Đã thực hiện:

- Tạo API-MATRIX và ERROR-CATALOG; chốt contract nền tảng trong DECISIONS.
- Giữ Spring Boot 4.1.1, target Java 17; baseline compile thành công trên JDK 21. Bổ sung Flyway/Actuator; dùng Spring Security Nimbus, bỏ dependency JJWT/Google client không dùng.
- Chuyển ErrorCode thành interface, 23 enum category riêng theo entity/domain; AppException có details, gom lỗi nghiệp vụ/validation; handler HTTP/security dùng ProblemDetail thống nhất, đúng status.
- Typed JWT/CORS properties, kiểm secret/TTL, issuer/audience/exp/UUID/role, stateless bearer security, prefix `/api/v1`, Clock UTC và institution zone.
- Sửa cách đọc `.env` để giữ Windows backslash; test không nạp cấu hình/database local. File `.env` thật không bị sửa.
- Di chuyển entity vào modules, dùng Instant, PostgreSQL named enums, nullable effectiveTo, meetingUrl, notificationPrefs; bổ sung RefreshToken/ExperimentGroup và sửa experiment child.
- Viết 9 migration: extensions, baseline tables, indexes/checks/exclusion/denormalize trigger và các guard bổ sung ở V9. Không tạo staging pipeline deferred.
- Thêm 11 repository nền và dev seed opt-in với password do người chạy cấu hình; seed không reset account đã có.
- Thêm Dockerfile, Compose dev/test, env example, hướng dẫn LOCAL-DEVELOPMENT; root README trỏ tới bộ tài liệu.

Kết quả kiểm chứng thực tế:

| Lệnh/kiểm tra | Kết quả |
|---|---|
| `mvn -B -ntp -DskipTests compile` trước thay đổi | Thành công, xác nhận phiên bản hiện có dùng được. |
| `mvn -B -ntp package` với DB test cô lập | Thành công; 11 tests đã qua, không failure/error/skip; tạo executable JAR. |
| Test bổ sung seed dev sau package | 1 test đã qua; tạo ba role/profile/semester, chạy lại không đổi password/nhân bản; transaction test rollback. |
| PostgreSQL native 18.6, cluster mới trong `backend/target/`, port ngẫu nhiên | V1–V9 migrate từ DB trống; chạy lại không reapply; Flyway validate và Hibernate validate thành công. |
| Race hai transaction confirm hai PENDING khác student, cùng slot | Một commit thành công, một bị SQLSTATE 23P01; không có hai CONFIRMED. Đây là constraint DB, chưa phải booking service/auto-decline P7. |
| HTTP server port ngẫu nhiên | 401/403, health, public auth matcher, CORS Idempotency-Key, validation nhiều field, malformed JSON, business 409/details và generic 500 không lộ diagnostic đều đúng. |
| Persistence | UUID/named enum/citext/JSON preferences round-trip; dedup NULL subject; một active semester; booked interval/denormalized identity được bảo vệ. |
| `docker compose --env-file .env.example config --quiet` và test Compose config | Hợp lệ. Chưa build/run image vì Docker daemon không chạy. |
| `git diff --check` | Không có lỗi whitespace trong diff tracked; chỉ có thông báo line-ending LF/CRLF của Git. |

Tổng cộng 12 bài kiểm tra khác nhau đã qua (11 trong package và 1 bài seed chạy bổ sung). Log tạm: `backend/target/foundation-check.log`, `seed-check.log`; không đưa dữ liệu/cluster/log test vào Git. PostgreSQL tạm được dừng sau kiểm chứng, không thay đổi DB cấu hình trong `.env`.

Chưa thực hiện: auth/user controllers/services P3, timetable/availability/booking/notification/waitlist/allocation/research services, nối frontend và chạy Docker end-to-end. Schema của các module tương lai đã có baseline, không có nghĩa nghiệp vụ đã hoạt động.

## 25/10/2026 — P3 auth/user và nối auth/profile frontend

Đã thực hiện:

- Sáu auth endpoints register/login/refresh/logout/forgot/reset; profile GET/PATCH, change-password và admin user list/detail/patch/deactivate. Response theo API baseline, không trả entity hoặc password/hash.
- Password BCrypt, email không phân biệt hoa thường, self-register chỉ Student/Lecturer, tạo lecturer profile có slug duy nhất; password validation giới hạn 72 byte UTF-8 để không truncate bcrypt.
- Refresh/reset lưu SHA-256, raw token chỉ ở response/cookie hoặc link email. Refresh rotate dưới user lock; replay thu hồi mọi session và COMMIT dù trả 401. Reset token dùng một lần, hết hạn và dùng đồng thời được bảo vệ bằng cùng user lock.
- V10 thêm auth_version; JWT mang ver. Protected request kiểm active/current role/version; session bị thu hồi làm access token cũ bị từ chối ngay. Các mutation nhạy cảm kiểm lại sau khi lock.
- Admin list có filter/phân trang/sort allowlist; bảo vệ last active admin bằng advisory transaction lock, chặn role change khi đã có scheduling history. Profile PATCH merge prefs và phân biệt department vắng/null.
- Reset mail gửi async sau commit; response 202 trung lập cho account tồn tại/không tồn tại/inactive. Sender được mock trong test để kiểm nội dung/link và dữ liệu hash; chưa gửi SMTP thật.
- BFF truyền đủ ProblemDetail, bắt malformed JSON, refresh khi thiếu access cookie, coalesce request refresh trong một Node process, thêm cookie hint không chứa credential; token tiếp tục httpOnly. Change/reset password xóa cookie.
- Profile UI lưu identity/preferences qua API và đổi mật khẩu thật; khi backend lỗi hiển thị lỗi. Forgot-password không còn báo gửi thành công khi upstream không hoạt động. Không đổi thiết kế/CSS, avatar vẫn local.
- Cập nhật API/schema/guide, checklist và hướng dẫn chạy. Thêm hai mã UserError; BFF error 2001/2002 được ghi riêng trong catalog.

Kiểm chứng thực tế:

| Kiểm tra | Kết quả |
|---|---|
| `mvn -B -ntp -DskipTests compile` | Thành công sau code P3. |
| `mvn -B -ntp package` với PostgreSQL test cô lập | BUILD SUCCESS, 22 tests, 0 failures/errors/skipped; executable JAR được tạo lại. |
| PostgreSQL migration | V10 nâng cấp DB test từ V9, Flyway validate và Hibernate validate thành công. DB trong `.env` không bị dùng hoặc sửa. |
| Auth integration (10 tests) | Register/duplicate/admin injection/bcrypt byte cap; login/logout; rotation/reuse commit; concurrent refresh; prefs merge/null; change password; forgot/reset/mail/hash; expired token; concurrent reset; admin filter/role/deactivate/last-admin/history guard đều đạt. |
| Regression | 7 foundation integration + 5 unit tests vẫn đạt; foundation test JWT nay đại diện account thật có ver, không bypass guard. |
| Frontend | Chỉ review source/diff, không chạy tests/build/typecheck/browser theo `frontend/CODEX.md`. Node modules chưa được cài trong workspace; đã đối chiếu tài liệu Next chính thức về cookies/route/proxy. |
| `git diff --check` | Không có lỗi whitespace trong tracked diff; còn thông báo line-ending Git như phiên trước. |

Giới hạn còn lại: SMTP thực tế và durable retry/outbox ở P8; BFF multi-process chưa có điều phối chung; admin users UI và phần lớn dashboard vẫn mock. Chưa bắt đầu P4 semester/timetable. Không commit/push/deploy. Cluster PostgreSQL test được dừng sau kiểm chứng.

## 25/10/2026 — Đổi cấu trúc backend theo project mẫu

Theo yêu cầu người dùng sau P3, đã đọc `example structure/savy-snap` và chuyển backend sang cấu trúc theo tầng. Quyết định này thay thế cách chia modules theo domain trước đó.

- Entity/repository/controller/service đặt trực tiếp trong các thư mục `entity`, `repository`, `controller`, `service`.
- Request và response tách riêng dưới `dto/request` và `dto/response`; common response DTO chuyển về response. RegistrationRole chuyển về enums; password validation về validation.
- JWT/Security configuration và CurrentAccountAuthorities chuyển vào configuration. CurrentUser chuyển về service; handler security và RefreshTokenReuseException về exception. Giữ 23 file error categories riêng theo entity/domain.
- Thêm mapper/UserMapper bằng MapStruct; bỏ các static factory chuyển User trong response DTO. AuthService/UserService nhận mapper qua constructor. Response DTO vẫn giữ cùng field và giá trị.
- Cập nhật toàn bộ import, package và đường dẫn test liên quan; xóa các thư mục source trống sau khi di chuyển. Không tạo lại modules/common/security package cũ.
- Viết BACKEND-STRUCTURE.md với sơ đồ và ví dụ theo dõi đăng ký/profile; sửa plan, checklist, decisions và handoff theo cấu trúc mới.

Kiểm chứng: `mvn -B -ntp -DskipTests compile` và `mvn -B -ntp package` đều thành công. 22 tests hiện có (10 auth integration, 7 foundation integration, 5 unit) đều đạt, không skip/failure/error. Hibernate/Flyway validate và các HTTP contract tiếp tục đúng. Package/path audit Java không có mismatch; tìm kiếm source không còn tham chiếu package modules/common/security cũ. `git diff --check` không có lỗi whitespace.

PostgreSQL test được khởi động/dừng có giới hạn trong cluster tạm; không dùng DB của `.env`. Không sửa migration/schema, frontend, project mẫu hoặc thư mục savy-snap người dùng đặt trong backend. Log kiểm chứng: `backend/target/structure-check.log`. Mốc nghiệp vụ tiếp theo vẫn là P4.

## 25/10/2026 — Rà soát và chỉnh cách viết toàn bộ Java

Người dùng yêu cầu backend dễ hiểu theo code mẫu, đồng thời giải thích phần cần nghiên cứu ngay trong code. Đã đọc SavySnap và ghi đánh giá dựa trên bằng chứng trong CODE-REVIEW-AND-LEARNING.md: có nền tảng CRUD/JPA/DTO/Lombok/MapStruct/JWT; cần củng cố ownership, transaction, concurrency và session lifecycle.

Đã xử lý toàn bộ 118 file Java trong backend/src (113 main, 5 test):

- Chuyển record thành class Lombok với getter/setter/constructor/builder, giữ event immutable và che credential trong toString. Cập nhật mọi nơi sử dụng DTO/accessor và MapStruct.
- Đặt tên helper thành CurrentUserService, RandomTokenService, SessionRevocationService, LecturerProfileService, PasswordResetMailService; event PasswordResetEvent. Request PATCH thành UserUpdateRequest/AdminUserUpdateRequest.
- Làm rõ AuthService/UserService/controller, dùng tên dependency đầy đủ, if/for và các helper ngắn. Lọc user bằng JPQL với parameter, phân trang/sort ở DB, giữ escape keyword và sort allowlist.
- Viết lại exception handler bằng vòng lặp và helper; giữ cấu trúc ProblemDetail, status từng lỗi, validation aggregation và che diagnostic nội bộ. Giữ 23 file categories.
- Rà soát configuration, entity, enum, repository, mapper, validation và tests; thống nhất định dạng. Thêm chú thích tại chỗ về user/admin lock, noRollbackFor, JWT ver, SHA-256/SecureRandom, byte cap BCrypt, PATCH null, JSONB/enum/array/SMALLINT/range, MapsId và gửi mail sau commit.
- Viết hướng dẫn đọc theo luồng chức năng, bảng các điểm cần học; cập nhật structure/plan/decisions/handoff/checklist. Không sửa schema/migration, frontend hay hai bản project mẫu.

Kiểm chứng: javac biên dịch mới đủ 113 main + 5 test, target Java 17, sau đó package executable JAR thành công. 22 tests (10 auth, 7 foundation, 5 unit) đều đạt, không skip/failure/error. Bổ sung assertion về lưu preferences JSONB qua request đọc mới; filter q/role/department/active và ký tự %/_. Kiểm thử rotation/reuse/refresh/reset đồng thời tiếp tục đạt. Flyway validate đủ V1–V10 và Hibernate validate thành công.

Lần chạy đầu bắt được ba accessor size() bị đổi nhầm trong mã test; đã sửa và chạy lại bằng javac với kiểm tra thời gian buộc compile mới (`-DlastModGranularityMs=-2000000000`) để không dựa vào class do IDE biên dịch trước đó. Đây là tùy chọn của lần kiểm chứng, không sửa pom hoặc yêu cầu dùng thường xuyên.

Log cuối: backend/target/readability-check.log. PostgreSQL test cô lập đã dừng sau kiểm chứng; không dùng .env/DB thật. Các công cụ/script định dạng tạm nằm trong target/ (ignored), không thêm dependency formatter vào pom. Các giới hạn SMTP/durable retry/BFF multi-process đã ghi ở P3 vẫn còn; P4–P13 chưa triển khai. Không commit/push/deploy.

## 25/10/2026 — P4 semester/timetable và tích hợp UI

- Semester list/active/create/PATCH/activate/delete. Kiểm quyền admin, ngày và dependency; unique one-active được bảo vệ bằng transaction/advisory lock, hai admin activate đồng thời vẫn chỉ một active.
- Busy block self/admin create/list/PATCH/delete; clear imported giữ manual và history; aggregate admin theo semester/user/role/department/phân trang. Self/admin batch và import history dùng UUID, DTO field khớp UI.
- Validator kiểm toàn bộ rows/schema trước ghi; trả tất cả lỗi kèm rowIndex, kiểm day/date/HH:mm/order/string caps, 1–2000 rows/20 filenames. Body filter cap 1 MiB byte thực, kể cả chunked, chạy sau authentication.
- REPLACE/MERGE dedup đúng key DB, normalize subject rỗng về NULL; flush delete trước insert, audit thành công cùng transaction. Hai REPLACE cùng owner không trộn dữ liệu. Không tạo history giả khi reject/rollback; clear ghi log riêng.
- Chặn schedule mới/sửa giao booking CONFIRMED của student, lecturer hoặc participant; xét giờ trường và biên [start,end). Sửa mapping LocalTime trên cả bốn entity để DB giữ nguyên giờ địa phương dù Windows/JDBC timezone khác UTC; không đổi schema.
- Nối BFF allowlist /api/auth/office-hours/[...path] và client/hook dùng token httpOnly/refresh/ProblemDetail. Self timetable/import/clear/manual edit/delete, admin owner UUID picker/import/history/manual CRUD/aggregate, admin users list/update/deactivate và semester CRUD/activate gọi API thật. Tải đủ trang cho danh sách owner/aggregate; không tự dựng counts/history/ID.
- Mở rộng role dependency guard P3 sang schedule_entries và import history của owner; kiểm thử đổi role sau import trả 409. Actor admin upload hộ không bị nhầm thành schedule owner.
- Các frontend type ID liên quan P4 chuyển sang string, điều chỉnh callback timetable và mock fixtures để các phần demo còn lại tương thích. Admin tab tìm busy blocks thay kết quả slot mock; slot search thật thuộc P6.
- Cập nhật contract P4, API nguồn, guide, catalog, matrix, checklist, decisions và handoff; giữ phong cách class Lombok/if/for/comment cần thiết theo yêu cầu người dùng.

Kiểm chứng cuối: `mvn -B -ntp -DlastModGranularityMs=-2000000000 package`, BUILD SUCCESS; javac biên dịch mới 133 main + 6 test. 31 tests (9 P4 integration + 22 regression) đạt, 0 failures/errors/skipped. P4 có kiểm quyền/active, JSONB/times wire/SQL, UTC-local booking boundary, participant conflict, schema atomicity, fixed/chunked byte cap, merge/replace/manual preserve/counts, race activation/replace, admin history/aggregate filters và trigger gây lỗi để xác nhận rollback cả xóa/insert/history. Flyway V1–V10 và Hibernate validate đạt. Log: backend/target/p4-check.log.

Trong quá trình chạy test đã sửa enum JPQL literal sinh sai cast PostgreSQL, constructor DTO PATCH xử lý thiếu field thành null, và dịch LocalTime khi bind java.sql.Time với timezone UTC. Các test mới bắt được những lỗi này trước khi bàn giao.

Frontend chỉ đọc/review mã và diff; không chạy build/typecheck/tests/browser, không cài dependency theo frontend/CODEX.md. Do đó chưa khẳng định runtime UI đã đạt. PostgreSQL cô lập được dừng sau kiểm chứng; không chạy migration/ghi lên DB .env. Không sửa project mẫu, commit, push hoặc deploy. Mốc chức năng tiếp theo: P5 availability/rule/exception/slot generation.

## 26/10/2026 — P5 availability/rule/exception/slot generation

- Thêm AvailabilityController/Service/Mapper/Validator, DTO class Lombok, query repository và mở rộng lỗi trong categories hiện có. Rule create/list/PATCH/delete; exception create/list/delete; POST regenerate. Validate semester/date/ISO day/HH:mm/duration/HTTPS/owner/active; PATCH phân biệt field vắng và null.
- Thêm V11 slots.exception_id/published/source constraint/indexes, không đổi V1–V10 hoặc nới exclusion. Generator tính trước candidate, rồi reconcile với slot hiện hữu: giữ UUID nếu cùng khoảng, trừ BLOCK/teaching, ADD một slot/capacity 1, đúng Asia/Ho_Chi_Minh → Instant UTC. Ongoing/past slot được giữ làm anchor, không gây insert overlap.
- Bảo toàn slot có booking bất kỳ status, waitlist và allocation audit. Khi nguồn availability bị rút, published=false; không đổi link/status/capacity/interval lịch sử. Xóa rule/exception dùng SET NULL. Republish đúng khoảng tái dùng UUID và giữ meeting link cũ cho lịch sử. Candidate chồng anchor bị bỏ; candidate chồng nhau rollback 409.
- BLOCK không được đè booking PENDING/CONFIRMED còn hiệu lực; BLOCK băng qua now không bị từ chối vì booking đã kết thúc. Timetable lecturer mới/sửa/import chặn PENDING/CONFIRMED, mọi create/PATCH/delete/clear/import gọi generator cùng transaction, gỡ teaching sẽ phục hồi slot phù hợp.
- Nối BFF và UI availability: lecturer self, admin chọn lecturer UUID, chọn semester, rule CRUD, BLOCK/ADD, link họp và regenerate; giữ form/lỗi/pending state. Đổi ID type availability sang string và mock fixtures tương thích. Thêm admin nav availability; trang không còn hiển thị waitlist/số sinh viên giả, P9 chưa có.
- Cập nhật P5 contract, API/schema/guide, error catalog, matrix, checklist/decisions/handoff. Giữ cách viết theo mẫu, chú thích tiếng Việt tại những phần transaction/lock/history không thể bỏ.

Kiểm chứng: javac biên dịch mới 144 main + 7 test Java, target 17; `mvn -B -ntp -DlastModGranularityMs=-2000000000 package` BUILD SUCCESS. 43 tests (12 P5 + 31 regression) đạt, 0 failures/errors/skipped. Migration V11 nâng DB test từ V10, Flyway validate 11 migrations/idempotence và Hibernate validate đạt. Log backend/target/p5-check.log.

P5 integration kiểm timezone/SQL giờ địa phương, UTC slot, null PATCH/privacy, authorization/inactive/bounds/URL/range cap, overlap rollback, BLOCK/ADD precedence/whole-slot subtraction, canceled/confirmed booking, waitlist/allocation audit, past/ongoing anchors, withdrawal/republish UUID/link, timetable CRUD/import/clear, pending conflicts, hai mutation đồng thời và BLOCK đi qua now. Clock cố định chỉ trong context test P5, JWT test vẫn có exp theo thời gian thực.

Frontend chỉ review source/diff; không chạy build/typecheck/tests/browser hoặc cài dependencies theo frontend/CODEX.md. PostgreSQL cô lập đã dừng; không dùng .env/DB thật, không sửa project mẫu, không commit/push/deploy. P6 directory/discovery/conflict/public/suggestions là mốc tiếp theo; group capacity và waitlist thật vẫn P11/P9.

## 26/10/2026 — P6 lecturer directory/discovery/conflict

- Thêm DiscoveryController/Service, ConflictService, DiscoveryQuery và bảy response DTO Lombok, SuggestionCategory. Lỗi 8003/8004 ở exception/categories/SlotError.java; giữ cấu trúc theo mẫu, không thêm modules/Criteria/service interface.
- Tám GET endpoints: lecturer list/detail, lecturer weekly slots, slot detail, admin slot search, student suggested/today, public office hours. Validation ISO week/year, paired inclusive dates max31days, semester bounds, stable sort/page/size; lookup profile theo batch, không bịa hoặc tạo profile khi GET.
- Eligibility kiểm publication/status/future/active role/source/semester, lecturer teaching/BLOCK/ADD và confirmed commitments; personal schedule, confirmed owner/group participant và duplicate active request. Unexpired OFFERED giữ slot cho mọi request thường, expired không chặn; đọc không mutate expiry, counts không lộ danh tính. Public chỉ tên/khoa/start/end; không email/ID/photo/link/student.
- Batch snapshot tránh query từng slot; phân trang sau conflict, cap20.000 candidates trả422 thay vì partial page. Cải chính JPQL optional named-enum NULL bằng cast string, dùng LEFT JOIN để giữ source-null slots. Không thêm migration/cache/Redis hoặc thay constraint cũ.
- Nối UI directory/filter/pagination, week picker/detail, suggestions/today trên student dashboard, public bỏ mock fallback, admin tab Office-hour slots bên cạnh busy blocks. BFF allowlist GET thật, UUID string, scoped fetch/abort/loading/error/retry, giờ trường đủ7days. Bỏ fake booking success/held/booked local state trong discovery; request booking thật vẫn P7.
- 13 P6 HTTP integration tests bắt privacy, account/role, own/group/pending/confirmed/cancelled conflicts, timetable, BLOCK/ADD/source grid, withdrawn/full/inactive/past, reservations/expiry read-only, search/wildcards/page/sort, local midnight, ISO week-year và date limits, candidate cap và query growth.

Kiểm chứng: `mvn -B -ntp -DlastModGranularityMs=-2000000000 package`, BUILD SUCCESS; javac biên dịch 157 main +8 test files. 56 tests đạt (13 P6 +43 regression), 0 failures/errors/skipped; Flyway V1–V11 và Hibernate validate. Log backend/target/p6-check.log. Pilot 14 lecturers/420 slots, weekly30slots và suggestions420candidates cùng11 SQL; 20 HTTP samples sau5 warm-ups, p95 local khoảng21–25ms. Chưa cần cache; số đo không đại diện production/BFF/browser.

Frontend chỉ review source/diff, không chạy build/typecheck/tests/browser/cài dependencies theo frontend/CODEX.md. Native PostgreSQL test cô lập đã dừng trong finally; không dùng .env/DB thật. Không sửa project mẫu, không commit/push/deploy. P7 booking là mốc tiếp theo; booking/analytics widgets và recurring/reschedule/waitlist cũ còn demo theo checklist, không tuyên bố đã nối toàn bộ frontend.

## 26/10/2026 — P7 booking lifecycle, audit và idempotency

- BookingController/Service, DTO Lombok, query/lock repositories và BookingProperties. Request PENDING, list/detail scope student/participant/lecturer/admin, admin identity filters, range/sort/page validation; participant lookup theo batch. Group create vẫn chưa mở.
- Confirm revalidates owner và mọi participant, timetable/confirmed commitments/offers; withdrawal không tự hủy request cũ. First confirm thắng, slot FULL, đối thủ auto-DECLINED và ghi audit/notifications atomic; loser không được hồi sinh sau winner cancel. Timeline không lộ ID booking thắng cho loser.
- Cancel PENDING/CONFIRMED, mặc định24h notice cấu hình BOOKING_NOTICE_PERIOD, admin trong notice cần reason; không cancel sau start. Reschedule owner/same lecturer bằng cancel+new PENDING, giữ identity/interval/link lịch cũ, topic và group members, kiểm capacity; failure rollback toàn bộ. Mở lại FULL slot nếu không còn confirmed, không republish hoặc mở CLOSED.
- Complete/no-show chỉ sau endAt; meeting-record attended khớp terminal status, update lặp không thêm event; HTTPS link override có explicit-null semantics, link chỉ lộ khi committed và đúng viewer.
- V12 tạo booking_events và booking_idempotency. Events có sequence_no để giữ thứ tự thật khi timestamp bằng nhau, không dựng history cho booking legacy. Key actor/operation/payload hash và JSONB response snapshot commit cùng booking, replay không ghi lại side effects.
- Sorted UUID user NO KEY UPDATE locks, recheck JWT sau lock, shared semester catalog, slots startAt/id rồi booking. Serialize với P3/P4/P5; FK notification KEY SHARE không gây khóa chéo với pending student. Không bắt SQL exception rồi tiếp tục transaction lỗi.
- Notifications booking.pending/confirmed/declined/cancelled được ghi nội bộ cùng transaction; không gửi SMTP/SSE trong P7. Delivery/preferences/reminder API thuộc P8; allocation/expiry thuộc P9/P10.
- UI/BFF request/list/detail/filter/page/bulk confirm/decline/cancel/reschedule/link/record/timeline gọi API thật và refetch, truyền Idempotency-Key qua refresh; UUID LiveBooking. Student/lecturer dashboard và recent bookings admin dùng API thật; bỏ fake status/history/held state. Bulk gọi từng operation, báo partial failure thật. Group/recurring/waitlist và aggregate còn mốc riêng; admin aggregate demo có nhãn.

Kiểm chứng cuối: `mvn -B -ntp -DlastModGranularityMs=-2000000000 package`, BUILD SUCCESS; 177 main +9 test files. **77 tests đạt** (21 P7 +56 regression), 0 failures/errors/skipped. Flyway V1–V12/Hibernate validate, HTTP/JWT thật trên PostgreSQL riêng. Có race confirm same slot, shared student khác lecturer, cancel/confirm, idempotent double-submit và timetable/confirm; forced database failure sau cancel chứng minh rollback old booking/slot/replacement/events/key. Log backend/target/p7-check.log. P6 pilot regression vẫn dưới300ms (p95 23,51ms).

Frontend chỉ review source/diff; không chạy build/typecheck/tests/browser/cài dependency theo CODEX.md. PostgreSQL cô lập đã dừng, không dùng .env/DB thật, không sửa project mẫu, không commit/push/deploy. Chức năng tiếp theo P8 — notification REST/read/preferences, durable mail/delivery/reminder và SSE/polling/reconnect.


## 26/10/2026 — P8 notification, SSE và durable mail

- NotificationController/Service/Renderer/Query và DTO Page+cursor, NotificationError14002/14003; own list/unread/read/read-all, vi/en Accept-Language, privacy và idempotent mark-read. User/recipient chỉ từ JWT; payload và email không ra DTO. Sequence snapshot/cursor và publish advisory giữ thứ tự commit, tránh mất event do transaction commit chéo.
- V13 thêm sequence_no/dedup_key và notification_deliveries. P7 publish notification và enqueue job cùng transaction, không push/send trước commit; duplicate reminder không nhân row/job. Catalog giới hạn7 loại; email tuân preferences hiện tại, in-app lịch sử vẫn giữ.
- Worker claim từng job bằng SKIP LOCKED, commit lease/attempt/token, prepare bằng transaction đọc riêng rồi SMTP ngoài transaction. Retry exponential, SENT/SKIPPED/DEAD và expired-lease reclaim; token ngăn stale worker ghi đè. Recheck active/recipient/current state/offer expiry/preference trước gửi.
- Reminder CONFIRMED trong24h cho owner/participants/lecturer, user NO KEY UPDATE theo UUID → catalog → slot → booking → publish. Dedup per booking/user/window, candidate query đi tiếp qua batch đã gửi, canceled/rescheduled/expired bị skip trước SMTP.
- Reset email chuyển sang durable job; bỏ PasswordResetEvent/PasswordResetMailService/AsyncConfiguration cũ. HMAC-SHA256 domain riêng dùng reset UUID+JWT secret tái tạo cùng raw token sau restart, DB chỉ hash và references; kiểm expiry/used/active/hash/key rotation. Không lưu raw token/mail body hoặc diagnostic SMTP. Forgot vẫn trả202 trung lập, reset vẫn one-time.
- SSE thật45s, poll/heartbeat2s, recheck JWT/user mỗi batch, Last-Event-ID/replay, bounded64 connections và executor. Next BFF fixed endpoint proxy cookie→bearer/refresh/no buffering/cancel propagation, client EventSource reconnect +poll15s đọc trạng thái từ tab khác.
- UI notification page/list/page/unread/read/all và badge shell dùng API thật, scoped user/role/locale, không fake live state; profile nêu rõ preference dành cho email. UUID DTO mới ở notifications.ts; timestamp theo giờ trường và locale. Frontend chỉ review source/diff theo CODEX.md, chưa chạy build/typecheck/tests/browser.

Kiểm chứng cuối: package executable JAR thành công, javac193 main +10 test files. **101 tests đạt** (24 P8 +77 regression), 0 failures/errors/skipped; Flyway V1–V13/Hibernate validate trên PostgreSQL test riêng. P8 gồm HTTP/JWT privacy/locale/read/cursor, atomic enqueue/rollback/no-before-commit, fake SMTP failure/retry/new-worker/lease/fencing/DEAD, preference/active/stale/offer guards, reminder group/dedup/batch, reset hash-only/one-time/key rotation, HTTP SSE replay/revoke/exp và publish commit-order. P6 pilot regression p95 19,69ms. Log backend/target/p8-check.log.

SMTP chưa kiểm với server thật; recovery kiểm bằng worker instance mới và lease, chưa restart cả process. SMTP có thể duplicate khi mất acknowledgment, không hứa exactly-once. Không tự mail lại lịch sử P7; không có retention/manual retry UI/keyring rotation. Native PostgreSQL đã dừng, không dùng .env/DB thật, không sửa mẫu, không commit/push/deploy. P9 — waitlist/reservation/expiry/accept là mốc tiếp theo.

## 26/10/2026 — P9 waitlist, reservation và expiry

- WaitlistController/Service/Jobs/Properties và DTO Lombok theo cấu trúc tầng hiện tại; lỗi12004–12010 trong exception/categories/WaitlistEntryError.java, không nhét vào ErrorCode.java.
- Join FULL/reserved/queued slot với publication/source/future/semester/current timetable/own/group commitment guards, cap200/slot. Own list không lộ identity khác; lecturer owner/Admin queue/aggregate có quyền rõ ràng và range/row cap.
- V14 thêm offer_version, fulfilled_booking_id, waitlist_events có sequence và slots.waitlist_checked_at. Trigger giữ slot/student identity bất biến, unique(slot,student)/one offer/exclusion cũ được giữ; không sửa V1–V13. Rejoin cùng UUID, reset requestedAt nhưng không reset version, lịch sử còn nguyên.
- FIFO pilot issuer + DB scheduler5s, batch expiry trước offer, TTL15m không quá slot start, skip candidate không đủ điều kiện và xoay checkedAt tránh batch starvation. Manual extension owner lecturer/Admin cấp người kế tiếp, không chọn arbitrary student; retry không gia hạn offer.
- Accept version/owner/deadline dưới lock và revalidate nguồn/lịch hiện tại, tạo CONFIRMED+FULFILLED+booking event/auto-decline/outbox atomic. Same-version retry trả booking cũ. Expired accept/decline409 commit expiry nhờ exception riêng noRollbackFor; stale version không đụng offer mới. P8 worker bỏ stale mail theo version.
- User NO KEY UPDATE UUID order → shared catalog → slot → queue/booking; recheck auth sau lock. Candidate IDs scalar trước locks; membership thay đổi trả409 retry. Notification publish sau toàn bộ business locks. ConflictService batch timetable + owner/group commitments cho candidates.
- BFF/UI own waitlist/queue/leave/offer actions và instructor/Admin Availability queue gọi API thật. Weekly opt-in thấy full slots đủ điều kiện, detail/409 có join CTA. Không fake status/success, countdown chỉ hiển thị; refetch notification/poll15s. Frontend source/diff only theo CODEX.md.

Kiểm chứng cuối: executable JAR package thành công, **135 tests đạt** (34 P9 +101 regression), 0 failures/errors/skipped; javac204 main +11 test files, Flyway V1–V14/Hibernate validate trên PostgreSQL18 test riêng. Có HTTP/JWT concurrency double accept, accept/decline, expiry/accept, two issuers, confirm/offer, timetable/accept; trigger-forced rollback sau booking/outbox writes; privacy/FIFO/rejoin/group/source/version/expiry/mail guards/batch progress. Log backend/target/p9-check.log. Cluster đã dừng; không dùng .env/DB thật, không sửa project mẫu, không commit/push/deploy.

Frontend build/runtime/browser/BFF end-to-end, SMTP network/process restart và Docker chưa kiểm chứng. P9 chỉ FCFS_PILOT, không có research allocation events/config/run snapshots hay admin override. Mốc tiếp theo P10 — allocation policies/audit/override; P11 group/recurring, P12 research/analytics, P13 tích hợp/bàn giao còn pending.

## 26/10/2026 — P10 allocation policies, snapshots và Admin override

- AllocationController/PolicyService/Engine/AuditService/PolicyValidator, DTO Lombok và repository theo cấu trúc tầng hiện tại. FCFS/NEED/ROUND_ROBIN/HYBRID, strict config/defaults/global activation/version, unique fixed names; lỗi mới13004–13009 trong exception/categories/AllocationPolicyError.java. RefreshTokenError.java được bổ sung đúng dòng khai báo enum đang thiếu, giữ codes3101/3102.
- Port seededHash/mulberry32 đúng overflow/unsigned32 và UUID string tie; chọn raw score rồi round4digits. Shared JSON vectors +Java engine tests, timestamp millisecond normalization và strict int32 seed. TS generic hỗ trợ UUID/numeric; chưa chạy TS vectors.
- Batch owner/group COMPLETED history cho need, confirmedAt rolling-window access (legacy createdAt fallback) và active offers cho RR. UNION tránh đếm đôi owner/participant; không dùng random/mock inputs. Policy eligibility cap tách business conflicts, mọi active candidate có audit event/reason.
- V15 allocation_runs, config/version/seed/time/slot/input/result snapshots và per-event input/run/version/reason. UPDATE triggers bảo vệ snapshots, giữ migration V1–V14. Admin event query/page/filter/detail, run detail/replay không mutation; historical config/name/timetable không đổi kết quả replay.
- P9 coordinator gọi engine duy nhất cho jobs/instructor/Admin; expiry defer publish đến cuối writes, locks users→policy-shared→catalog→slot→queue/booking→publish. Existing offer trả cùng run không gia hạn; no-eligible cooldown60s, join mới đánh thức, success/leave/expiry tiếp tục scan5s.
- Admin override slot OPEN/published/future không confirmed; recheck current source/student/group/timetable/capacity, invalidate old offer version, create/reuse entry và CONFIRMED +OVERRIDDEN audit/outbox atomic. Không tự thay booking CONFIRMED. Retry cùng actor/reason/fulfilled link không duplicate; own pending individual replaced atomically, group lifecycle giữ P11. Explicit administrator-reassignment notifications cho old offer owner/student/lecturer.
- Admin UI/BFF policies/config/activate/slot and student UUID pickers/run/override/receipt/events/detail/snapshot/replay thật, bỏ mock/delete/fake success trong phạm vi allocation. Instructor/own queue giải thích registration position và active-policy selection. Frontend review source/diff only.

Kiểm chứng cuối: **170 tests đạt** (27 AllocationIntegrationTest +8 AllocationEngineTest +135 regression), 0 failures/errors/skipped; executable JAR package thành công, 222main/13test Java, Flyway V1–V15/Hibernate validate trên PostgreSQL18 cô lập. Có global activation/two issuers/shared-student RR, accept/override/expiry và P9 confirm/offer/timetable concurrency; forced snapshot/override audit failures rollback offer/booking/events/notification/outbox; strict config/seed/privacy/history/FIFO/score/replay/clock/cooldown. Log backend/target/p10-check.log; native cluster dừng trong finally.

Frontend TS vectors/build/typecheck/browser/BFF end-to-end chưa chạy theo CODEX.md; SMTP network/Docker/process restart chưa kiểm. WAITING không reserve và window trước scheduler còn cho regular confirmation thắng; không claim strict policy fairness hay P12 experiments đã xong. Không dùng .env/DB thật, không sửa project mẫu/savy-snap, không commit/push/deploy. Tiếp theo P11 — group/capacity/recurring.

## 26/10/2026 — Hoàn thiện toàn bộ P11–P13

- P11: group capacity1..50 từ nguồn availability, group create/member add/self leave/Admin remove; validate/dedup/resolve emails, sorted locks/recheck conflicts/capacity, member audit/notifications/privacy. Recurring parent/actual pending occurrences/skipped snapshot/list/detail/idempotency/cancel future/notice và reschedule giữ parent; UI/BFF thật. V16–V17 và19tests mới.
- P12: role-scoped dashboard, advisor load/no-show/equity/live policy observed cohorts; no-show denominator và zero-access population rõ ràng, group dedup/override exclusion. Synthetic dataset đầy đủ configured population, deterministic model/seed, actual four-policy history/response/offer trace, saved config/version/engine/hash/metrics/result snapshots, group/detail/list/replay/JSON+CSV export. V18 và16tests mới.
- P13: bỏ mock trong trang live, UUID string cho API, export streaming BFF, real dashboard/research/analytics UI. Cài dependencies theo manifest và lưu npm lock, không nâng phiên bản có chủ ý. Tạo shared TypeScript allocation verifier và local HTTP/SMTP/Edge smoke harness; cập nhật API/schema/error catalog/checklist/runbook/handoff.
- Backend: Maven package **205tests**,0failures/errors/skipped; Flyway V1–V18 và Hibernate validate trên PostgreSQL18 test riêng. Sửa pool test max3/minIdle0 để full cached contexts không vượt connections; không sửa cấu hình production.
- Frontend: `npm run build`, `npx tsc --noEmit --incremental false`, `npm run test:allocation` đều đạt. Next build sinh next-env declarations cho image imports có sẵn.
- Demo xuyên suốt qua production Next+BFF+executable JAR+database mới *_test: group retry/confirm/member leave/privacy404, cancel→queue→allocation/replay→accept, recurring cancel, Admin analytics permissions, research4policies/replay/JSONCSV,3parallel refresh requests, SSE data. Local SMTP nhận3messages. Edge headless login/dashboard và analytics/research/allocation/users tải API200, render main, không pageerror.
- Tất cả demo processes, Edge/SMTP và test PG đã dừng. Không đọc/sửa backend/.env hoặc DB thật; không commit/push/deploy. Docker daemon không chạy nên container build/run vẫn unchecked, chưa kiểm inbox SMTP ngoài và toàn bộ forms trên mọi browser/device.

Hướng dẫn tái lập, demo, bằng chứng và giới hạn: [P13-INTEGRATION-HANDOFF.md](../08-user-guide/P13-INTEGRATION-HANDOFF.md). Logs/result chỉ trong backend/target; không coi logs là deliverable phải commit.

## 13/11/2026 — Database mẫu và hướng dẫn chạy trên máy mới

- Rà TASKS/source: nghiệp vụ P0–P12 đã có, bổ sung chỗ thiếu của bàn giao thay vì đánh dấu mọi môi trường đã kiểm. Không sửa migration cũ.
- Root Compose đầy đủ postgres18/mailpit/backend/frontend, healthchecks, thứ tự Flyway→SQL seed→research API, profile demo opt-in và persistent volume. Root/frontend env examples, setup PowerShell tạo secrets và giữ file cũ; Docker context loại env/target/node_modules.
- Frontend output standalone, Dockerfile multistage Node24, npm start wrapper copy public/static và chạy standalone server đúng cách.
- Database scripts: create-local.sql tạo role/DB/extensions idempotent; demo-data.sql transactional/guard database mới/version marker/dates tương đối/BCrypt.10users,373slots,10bookings,groups/members/recurring/waitlist/audit/records/inbox. seed-research.mjs dùng authenticated engine/API thật,4policies/saved snapshots/replay; chạy lại không nhân experiment hoặc reset password.
- Root README345+dòng: terminal/source/tool prerequisites, Docker hoặc native, từng file cấu hình, Flyway/seed, tài khoản/luồng demo, stop/restart, chuyển máy/backup/restore và troubleshooting. scripts/verify-demo.cjs tái lập kiểm seed/permissions/API/BFF/standalone/browser trên local *_test database.
- Kết quả: backend package205tests đạt, frontend build/typecheck/vectors đạt;10demo passwords/API, expected counts, repeat/edit preservation, failed-seed rollback, regeneration UUID preservation, research4policy replay/repeat, standalone assets/BFF và Edge3roles đạt. Native bootstrap2lần +pg_dump/pg_restore giữ10bookings trên DB khác. Setup fixture2lần giữ config đạt.
- Lượt full suite đầu gặp lỗi môi trường Windows Application Control chặn btree_gist.dll ở1test; chạy lại cùng source đạt205/205. Không thay đổi security policy/constraints. Docker Desktop start không thành công do thiếu WSL; Compose config validate đạt nhưng chưa container build/run, mục này vẫn unchecked.
- Logs/evidence tại target, không truy cập .env thật hoặc DB thật, test processes/PG đã dừng. Không commit/push/deploy. Chi tiết [PORTABLE-DEMO-CHECKLIST.md](../06-testing/PORTABLE-DEMO-CHECKLIST.md).

## 13/11/2026 — Hoàn tất Docker sau user restart Windows

- Root Docker engine29.7.2, fresh Linux builds Maven/Temurin17 và Node24/Next16.2.12/standalone. Migrations V1–V18 và SQL/research seed đạt;4services healthy,2seed jobs exit0. Setup root/frontend config đã chạy, backend config cũ giữ nguyên.
- Phát hiện và sửa2lỗi portability: BFF so Origin với URL nội bộ standalone khiến POST hợp lệ403; nay kiểm APP_ORIGIN/Host thật, foreign/null/different port vẫn403. Host Java Asia/Saigon khiến PostgreSQL Linux từ chối startup connection; nay UtcTimeZoneInitializer đặt default JVM UTC trước JDBC/Flyway, timezone trường giữ nguyên.
- Maven package205tests đạt trên PostgreSQL container test riêng. Frontend Linux build/typecheck đạt sau sửa Origin.10demo logins qua production BFF, group privacy404/permissions403, recurring/waitlist, Admin reports,4policies/saved research replay/export,parallel refresh,SSE,Mailpit SMTP và Edge3roles đạt.
- Repeat SQL/research jobs không nhân business fixtures;18migrations/10users/373slots/10bookings/4results giữ nguyên. Docker pg_dump/copy/restore vào DB test giữ10bookings; DB test vừa tạo được cleanup. Full stop/up giữ dữ liệu, final smoke browser/BFF/mail đạt.
- Đã đánh dấu mục Docker và toàn checklist hiện tại hoàn thành, cập nhật README/TASKS/HANDOFF/PORTABLE. Giữ stack demo chạy healthy cho user mở localhost:3000/login; test project riêng đã down, root volume không xóa. Không commit/push/deploy public, không đọc/sửa backend/.env thật. Giới hạn pilot vẫn nêu rõ, không claim đã kiểm mọi production topology.

## V2 — Clean Architecture cho xác nhận booking và bảo vệ trùng lịch

- Chốt phạm vi với user qua lựa chọn: booking/chống trùng trước, các phần khác chuyển dần. V1 giữ cấu trúc cũ; backend-v24Maven modules có core Domain/Application độc lập framework, gateway/transaction ports và Web composition root; jdeps kiểm dependency rule bằng bytecode.
- V19 mới: booking_commitments projection với exclusion(user,time_range), lecturer/owner/member dedup, triggers/immutable participant identity/backfill; giữ `[)` và constraints cũ. Database chặn double-booking dù SQL ghi trực tiếp, cancel/remove giải phóng đúng người. Existing-conflict data phải giải quyết trước upgrade, không tự xóa booking.
- V1/V2 đọc SQLSTATE23P01 và structured constraint name (cause/nextException),409/9012 cho person overlap, không parse localized messages hay leak SQL. Xử lý wrapper transaction commit. Domain lỗi categories riêng, không phụ thuộc HTTP/vendor.
- Frontend BFF chỉ route confirm sang V2 qua biến server BOOKING_API_BASE_URL; create/read/cancel/otherfeatures dùng compatibility cùng sandbox DB. AUTH_COOKIE_PREFIX=oh_v2 tránh2port dùng chung cookies. APP_ORIGIN localhost3002; Docker volumes/networks/ports riêng, root3000 giữ nguyên.
-213legacy+DBtests đạt (205regression+8mới). Một fixture P9 trước đây cho cùng winner có2confirmed đồng thời đã đổi thành group owner khác, không nới constraint.15V2tests đạt:6domain,3translator,6realHTTP/JDBC (actual raw SQL race→409, concurrency/auth/group/outbox rollback).
- Docker Linux builds/typecheck/health đạt. Edge thực tế: V1create→cleanV2confirm200, request khác cùng student/time409/code9012 và alert, vẫn PENDING. Tắt sidecar→502, không unsafe fallback. V1cancel vẫn chạy và releasecommitments. Browser fixtures đã cleanup, sample vẫn10users/373slots/10bookings/6commitments.
- Cả bản3000 và sandbox3002 được giữ chạy; test projects đã down. Không mutate/root migrate DB cũ; không commit/push/deploy. Phạm vi/nguồn tham khảo/backup/preflight/lộ trình: V2-CLEAN-ARCHITECTURE.md. Không gán Clean Architecture cho các domain chưa chuyển.

## Sắp xếp thư mục phiên bản —14/11/2026

Đã chuyển sang layout version1; backend hiện tại: version1/backend. Giữ code nghiệp vụ, checksum migrations, Docker project/volumes/ports và credentials. Copy frontend/database/config templates có chủ đích để hai bản tự build; cache/node_modules/target/private backend env không nhân bản. Primary README và HANDOFF mới thay hướng dẫn đường dẫn cũ. Docker/browser/runtime đã kiểm đạt sau di chuyển, dữ liệu mẫu giữ10users/373slots/10bookings. Chi tiết và giới hạn kiểm chứng: REORGANIZATION.md.
