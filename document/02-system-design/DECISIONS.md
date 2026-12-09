# Quyết định triển khai

Cập nhật: 25/10/2026. Phân biệt hợp đồng áp dụng với chức năng đã triển khai; tiến độ xem TASKS.

## Nguồn sự thật và phạm vi

- Người dùng yêu cầu backend theo documents/frontend, cho phép tổ chức lại và bắt buộc tách lỗi theo entity trong `categories`.
- Kế hoạch/tiến độ/ngữ cảnh lưu tại `document/` ngang hàng frontend/backend.
- API wire theo `frontend/docs/capstone-api-endpoints.md`, storage theo `frontend/docs/capstone-db-schema.md`; các extension ở plan chưa tự động trở thành tính năng đã code.
- Giữ Spring Boot/Java hiện có nếu resolve/build thành công. Một ứng dụng Spring Boot; tổ chức theo tầng giống mẫu `example structure/savy-snap` mà người dùng yêu cầu. Chi tiết tại BACKEND-STRUCTURE.md; không tạo lại modules/<domain>.

## Hợp đồng nền tảng áp dụng

- Prefix `/api/v1`; tất cả ID/FK là UUID string, bất kể ví dụ ID số còn sót trong docs/mock.
- Success trả thẳng DTO; phân trang `{ content, totalElements, totalPages, page, size }`.
- Error `{ status, code, error, message, path, timestamp, details? }`; response media type `application/problem+json`.
- Field validation trả 400/VALIDATION_FAILED với tất cả lỗi; batch timetable sai row/schema trả 422, quá 1 MiB trả 413.
- ErrorCode là interface; entity-specific enum nằm trong `exception/categories`; 3001 giữ cho UNAUTHENTICATED. Mã mới phải duy nhất, có subrange theo category.
- Timestamps dùng Instant/timestamptz UTC; ngày/giờ recurring dùng LocalDate/LocalTime và Asia/Ho_Chi_Minh. Day ISO 1–7; interval `[start,end)`.
- JWT HS256 dùng cùng secret cho encode/decode, tối thiểu 32 byte UTF-8; verify issuer/audience/exp/nbf và subject UUID. TTL access mặc định 15 phút, refresh 30 ngày, reset 30 phút; không hardcode secret production.
- Chỉ public auth register/login/refresh/forgot/reset, GET public listing, health liveness/readiness và OpenAPI ở dev. Các endpoint khác mặc định cần JWT; SYSTEM là job nội bộ.
- Flyway quản lý schema, Hibernate validate; không baseline/reset một DB hiện hữu tự động. DB integration check dùng DB cô lập, không lấy DB_URL thật từ `.env`.
- Không in secret, mật khẩu, SQL diagnostic hoặc stacktrace trong HTTP response.

## Đã áp dụng trong code nền tảng

- Giữ Spring Boot 4.1.1/Java target 17 sau khi compile baseline thành công; build trên JDK 21 của máy. Dùng Nimbus của Spring Security cho encode/decode, bỏ JJWT và Google client không dùng. Jackson 3 dùng `tools.jackson.databind`.
- Entity hiện ở `entity/`, repository ở `repository/`, service ở `service/`, controller ở `controller/`; request/response tách dưới `dto/`. Đây là cấu trúc mới thay cho `modules/<domain>` của đợt nền tảng.
- `ErrorCode` là interface, enum category mang mã tuyệt đối; không cần enum trung tâm chứa toàn bộ lỗi. Mã/key cố định được liệt kê ở ERROR-CATALOG.
- V1–V8 hiện thực storage baseline, bỏ staging pipeline deferred; V9 bổ sung immutable booking slot/denormalized identity, immutable interval của slot đã có booking, unique active request của cùng student/slot và unique OFFERED/slot. Các bổ sung này không đổi wire DTO.
- Phần chống double-booking đã kiểm chứng ở DB dành cho lecturer; auto-decline, student/group locking và lifecycle service vẫn thuộc P7/P11, chưa được triển khai.
- `.env` không còn được import dưới dạng Java properties. LocalEnvironmentPostProcessor đọc key=value, giữ nguyên backslash Windows, hỗ trợ quoted value/export và ưu tiên thấp hơn environment thật. Test tắt loader trước startup; không sửa `.env` đang có.
- Seed dev mặc định tắt, chỉ bật khi có cấu hình và password do người chạy cung cấp; không có admin password production mặc định.

## P3 đã áp dụng — auth/user

- V10 thêm `users.auth_version` bigint; JWT `ver` phải khớp DB. Converter kiểm account active, role hiện tại và version trên mọi protected request; write service kiểm lại sau user lock.
- Logout/password change/reset/role change/deactivation/reuse tăng version và thu hồi refresh, nên access JWT cũ cũng bị từ chối ngay. Reset/change/role/deactivate đồng thời vô hiệu reset token chưa dùng.
- Refresh và reset tra owner UUID trước rồi lock user, sau đó đọc token. Không load entity user trước khi lock để tránh snapshot stale. Refresh replay dùng riêng RefreshTokenReuseException và `noRollbackFor` để revoke-all vẫn COMMIT trước response 401; lỗi khác rollback bình thường.
- Email case-insensitive, password mới tối thiểu 8 ký tự/tối đa 72 byte UTF-8, không trim. Register role enum chỉ STUDENT/LECTURER, lecturer profile slug có UUID suffix để tránh collision.
- Forgot trả 202 với JSON message trung lập; reset/change trả 204. Reset hash-only, một lần dùng; mail nhận raw token trong event memory và gửi async AFTER_COMMIT, không lưu raw token xuống DB. Retry durable và SMTP thực tế còn ở P8.
- Profile PATCH merge bốn preference keys, phân biệt department bị bỏ qua và explicit null; admin list/detail/patch/deactivate trả DTO không có mật khẩu/token. Giữ ít nhất một active admin; role change bị chặn nếu đã có scheduling history. Admin role/deactivate dùng advisory transaction lock trước user lock để tránh race last-admin.
- BFF auth/profile giữ httpOnly token, truyền đủ ProblemDetail, lỗi backend không bị giả thành success. Cookie hint `oh_session_hint` không chứa credential, chỉ giúp optimistic navigation đến AuthProvider khi access cookie hết hạn; Spring vẫn verify request.
- Coalesce refresh bằng promise server-side và handover 3 giây, có timeout; cookies được ghi trong context từng request, không ghi trong promise chung. Hiện hỗ trợ một Node BFF process; không coi global state là cơ chế đồng bộ giữa Proxy và route handlers hay nhiều instance. Refresh cookie giữ path `/api/auth`.
- Profile UI đã gọi API; avatar vẫn local. Admin user UI và các business dashboard khác vẫn mock đến mốc tích hợp tương ứng. Không chạy frontend tests/build/typecheck theo frontend/CODEX.md; đã review source/diff.

## Các phần quyết định ở mốc tiếp theo

PENDING cancel/reschedule, capacity nhóm, dashboard/timeline/meeting-record GET, allocation snapshots và research lists theo đề xuất mục 6 của plan. Khi hiện thực từng mốc phải ghi request/response cụ thể và cập nhật nguồn contract tương ứng.

## Đổi cấu trúc theo mẫu người dùng

- Người dùng ưu tiên cấu trúc theo tầng vì cách chia package theo nghiệp vụ trước đó khó theo dõi. Áp dụng controller/service/repository/entity/dto/request/dto/response/mapper/configuration/enums/exception và validation.
- JWT/Security configuration và converter ở configuration; CurrentUserService ở service; security error handler và RefreshTokenReuseException ở exception. Common response DTO chuyển về dto/response. RegistrationRole chuyển về enums.
- UserMapper dùng MapStruct để chuyển User → AuthUserResponse/UserProfileResponse/AdminUserResponse; DTO chỉ mô tả dữ liệu. Các luồng nghiệp vụ và response JSON được giữ nguyên.
- Không sửa project mẫu, bản savy-snap người dùng đặt trong backend, frontend, database schema hoặc migration chỉ để đổi cấu trúc.

## 25/10/2026 — Cách viết phù hợp code mẫu

- Theo yêu cầu người dùng, đánh giá dựa trên source SavySnap rồi rà soát toàn bộ 118 file Java của OfficeHours. Đánh giá giới hạn ở bằng chứng trong mẫu, không suy ra thâm niên; chi tiết trong CODE-REVIEW-AND-LEARNING.md.
- Thay record bằng class Lombok, dùng getter/setter và constructor quen thuộc. Không dùng @Data trên entity có quan hệ hoặc DTO chứa credential. PasswordResetEvent giữ field final/getter để chuyển luồng an toàn; NotificationPreferences dùng @Data để hỗ trợ so sánh JSON.
- Đặt tên helper có hậu tố Service và request có hậu tố Request. UserService dùng getMyProfile/updateMyProfile/getUsers/getUserById/updateUser/deactivateUser. Cập nhật controller, test và tài liệu theo tên mới.
- Dùng JPQL có bind parameter cho tìm user thay JpaSpecificationExecutor/Criteria. Giữ lọc, phân trang và sort allowlist ở DB; escape %, _ và backslash trong keyword.
- Dùng if/for và biến có kiểu rõ ràng cho nghiệp vụ; callback ngắn của framework và Optional.orElseThrow vẫn giữ. Không tự tạo base service/repository hay service interface rỗng.
- Giữ nguyên API/schema, 23 category enum, transaction/user lock/admin advisory lock/JWT ver/reuse noRollbackFor. Viết chú thích tiếng Việt tại các chỗ cần học, không bỏ bảo vệ dữ liệu để code ngắn hơn.
- Package sau buộc javac biên dịch mới 113 main + 5 test thành công; 22 tests đạt. Mốc nghiệp vụ tiếp theo vẫn P4, frontend không thay đổi trong đợt này.

## P4 đã áp dụng — semester/timetable

- Semester list trả array, active trả object/404. Chỉ activate endpoint sửa active. CRUD admin; chặn delete và đổi ngày khi có schedule/import/rule/booking/recurring dependency, rename vẫn cho phép. Không chạy cascade xóa lịch sử.
- Triển khai CRUD busy block, batch self/admin, history self/admin, clear imported, PATCH và aggregate. UUID ở wire/FE types liên quan. Hợp đồng đầy đủ trong P4-SEMESTER-TIMETABLE.md và API doc §2/§4.
- Schedule write khóa user, admin dùng chung advisory key P3 trước actor/owner. Catalog semester dùng shared advisory lock cho schedule, exclusive cho semester mutation, cùng key 704002027. P5/P7 phải giữ thứ tự này, không dùng lock catalog rồi quay lại lock user.
- P3 role dependency guard mở rộng sang schedule_entries và import history của owner khi P4 được triển khai. Admin upload hộ không phải owner; coalesce(target_user_id, uploaded_by) xác định đúng người được import lịch. Có lịch/history thì không đổi role, tránh reinterpret dữ liệu theo vai trò mới.
- Batch schema/row validation trả 422 và không ghi history; 1 MiB trước deserialize kể cả chunked, bad JSON trả 400. REPLACE giữ MANUAL; dedup đúng khóa NULLS NOT DISTINCT; flush xóa trước insert để không đụng unique index. Entry/history cùng transaction; failed persistence rollback toàn bộ, không tạo FAILED audit riêng trong P4.
- Busy blocks tuần có thể giao giờ; mọi entry mới/sửa phải không giao booking CONFIRMED của owner hoặc participant. Date label chỉ hiển thị. Semester bounds và timezone Asia/Ho_Chi_Minh quyết định ngày áp dụng.
- LocalTime dùng SqlTypes.LOCAL_TIME (JDBC 4.2) ở cả bốn entity có giờ địa phương. Không để hibernate.jdbc.time_zone=UTC dịch time-only theo timezone máy. Instant/timestamptz vẫn UTC. Enum query nên bind parameter thay literal khi Hibernate sinh tên cast sai.
- BFF /api/auth/office-hours/[...path] dùng allowlist endpoint/method, nhận refresh cookie đúng path /api/auth, giữ ProblemDetail và không lộ token cho browser. Client không tự tạo ID/history/counts; refetch sau mutation. Clear ghi log, giữ import history. Admin schedule hiện dùng aggregate busy-block search thay preview slot mock; slot discovery là P6.
- 31 backend tests đạt và package thành công, PostgreSQL test đã dừng. Frontend chỉ review source/diff theo CODEX.md; runtime/build/browser còn pending. Không thay .env, DB thật, migration hoặc project mẫu.

## 26/10/2026 — P5 availability và generation

- Triển khai Rule CRUD, exception BLOCK/ADD create/list/delete, regenerate, owner/admin/active guard. Exception giữ mô hình lecturer+ngày; semesterId optional ở create chỉ để resolve bounds, list theo semester date range. Semester dependency guard tính cả exception trong khoảng ngày.
- V11 thêm slots.exception_id (SET NULL), published=true và single-source check. Exclusion cũ vẫn áp dụng mọi status. Published là quyền nhận yêu cầu mới, độc lập status của slot/lifecycle booking; P6/P7/P9 phải kiểm nó. Capacity mới luôn 1; cấu hình nhóm ở P11.
- Rule tạo slot nguyên độ dài theo lưới startTime; cuối khoảng dư bị bỏ. Thứ tự baseline: rule trừ BLOCK → thêm ADD (một slot toàn khoảng, có thể mở lại trong BLOCK) → trừ timetable. ADD mới giao lịch dạy trả 422; khi timetable sau đó chặn ADD chưa booked thì rút slot, gỡ lịch dạy sẽ sinh lại.
- Generator đối chiếu theo startAt/endAt, giữ UUID; slot có booking/waitlist mọi status hoặc legacy source-null là anchor. Không xóa/đổi giờ/link/status/capacity của lịch sử. Slot được rút chỉ đổi published=false và detach source khi xóa parent; republish cùng khoảng dùng lại ID/nguồn hiện tại, giữ metadata cuộc hẹn.
- Ongoing/past slots không regenerate. Candidate chồng anchor được bỏ, không chia/dời anchor; hai candidate chồng nhau trả 409 và rollback. Unreferenced managed slot tương lai có thể xóa/đổi metadata; flush DELETE trước INSERT. Một rule tối đa 730 ngày, 20.000 candidate mỗi lần tính, vượt trả 422.
- BLOCK chạm PENDING/CONFIRMED tương lai/đang diễn ra trả 422; chỉ xét từ max(blockStart, now) để không chặn nhầm do cuộc hẹn cũ. Timetable lecturer cũng chặn PENDING/CONFIRMED trước ghi, student giữ CONFIRMED như P4. Mọi mutation timetable lecturer gọi generator cùng transaction.
- Giữ admin advisory → actor/lecturer → shared catalog → slot theo thời gian/id. SlotGenerationService dùng MANDATORY để caller không vô tình chạy ngoài transaction. Lock user đã tuần tự hóa import/rule/exception của cùng lecturer; P7 phải giữ cùng thứ tự user trước slot.
- GET availability authenticated che meetingUrl và reason cho người ngoài owner/admin. UI chọn UUID thật, link HTTPS, đủ 7 ngày; BFF allowlist có endpoints P5 và regenerate trả 200. Admin có navigation tới availability.
- Package + 43 tests đạt, V1–V11/Hibernate validate. Frontend chỉ review source/diff theo CODEX.md; không claim runtime. P6 là mốc tiếp theo. Không dùng DB thật hoặc sửa project mẫu.

## 26/10/2026 — P6 discovery và conflict

- Dùng DiscoveryController/DiscoveryService và ConflictService theo tầng hiện có; DTO Lombok, query JPQL và if/for. DiscoveryQuery gom validation query GET; không thêm service interface/Criteria/cache.
- Phân trang slot sau khi kiểm lịch cá nhân và giữ chỗ; cap 20.000 candidates/range trả 422 thay vì cắt sai tổng. Lecturer directory không filter availability phân trang tại DB; có filter thu lecturer đủ điều kiện trước rồi DB-page.
- `available` là trạng thái slot chung; `conflict` là xung đột của student; chỉ `available && !conflict` được đưa vào list/gợi ý. Pending ở slot khác không giữ lịch; pending/confirmed cùng slot loại request trùng. CONFIRMED group participant cũng chiếm lịch. OFFERED chưa hết hạn loại khỏi discovery thường kể cả người được offer; P9 accept có đường riêng.
- Query tuần ISO và ngày theo Asia/Ho_Chi_Minh; from/to inclusive, tối đa 31 ngày, clip theo semester. Suggestions rolling 14 local days, SOON 48 giờ; today/public rỗng nếu chưa có active semester. Source-less detail chọn semester chứa toàn khoảng theo active rồi startDate/id; không có semester thì available=false.
- Public chỉ bốn field, không có ID/photo/email/link/student. Thiếu lecturer profile không tạo dữ liệu khi GET: slug dự phòng UUID, ảnh/blurb null. UI dùng initials khi không có ảnh.
- Query optional enum `status` cast sang string và bind String vì bind NULL named-enum trong biểu thức IS NULL gây PostgreSQL unknown parameter type; giữ bind enum cho tham số không null. LEFT JOIN rule giữ ADD/legacy slot không có rule.
- Batch snapshot không giữ cache cá nhân dùng chung. Pilot cho thấy 11 SQL/endpoint trên fixture 14 lecturers/420 slots, p95 dưới mục tiêu 300 ms; hoãn Redis đến khi số liệu tải thực yêu cầu.
- UI discovery chỉ xem dữ liệu thật, không toast thành công/giữ chỗ giả. Booking mutation/lifecycle thuộc P7; recurring/group/waitlist thuộc mốc riêng. Các domain frontend chưa nối API vẫn giữ type/demo cũ, type UUID mới của P6 ở lib/office-hours/discovery.ts.


## 26/10/2026 — P7 booking lifecycle

- Contract đầy đủ tại P7-BOOKING.md. PENDING không giữ slot; create recheck source/publication/global/personal conflicts và duplicate active request. Group create nhận participantEmails khác rỗng trả400 ở P7; không giả lập nhóm trước P11.
- PENDING→CANCELLED và reschedule PENDING được phép như plan đã chốt. Notice24h áp cả old/target khi đổi lịch, boundary đúng24h được phép; admin override chỉ cancel trước start, bắt buộc reason trong notice. Env BOOKING_NOTICE_PERIOD (ISO Duration0..30days), không bypass conflict/capacity.
- P7 khóa user theo UUID string tăng dần, không actor-first khi có nhiều người. Scalar discovery không attach entity trước lock. FOR NO KEY UPDATE vẫn chặn mutation của P3/P4/P5 FOR UPDATE và cho FK KEY SHARE insert notifications tới pending loser. Sau users: JWT recheck → shared semester catalog → slot startAt/id → booking. Admin advisory vẫn trước users. Membership đổi giữa discovery/lock trả409; P11 phải giữ cùng coordinator.
- Confirm PENDING hiện có bỏ commitment của đúng slot cũ và bỏ publication/source validity nhưng vẫn kiểm status/future/semester/role/timetable/BLOCK/confirmed/offered. First confirm auto-decline cùng transaction, không tiết lộ winner UUID cho loser; later loser confirm409 SLOT_ALREADY_CONFIRMED kể cả winner đã cancel. Cancel không republish source đã rút.
- Reschedule không update slot_id/time_range booking cũ; tạo replacement PENDING với topic/group members, link lấy theo target mới. Flush old cancel trong cùng transaction, mọi persistence/audit failure rollback old/slot/key/notifications. Group members active/capacity/schedule/commitment phải hợp lệ dù group creation là P11.
- Timeline append booking_events cùng transaction, sequence_no bảo đảm order khi timestamp bằng nhau; không synthesize legacy timeline. Group participant chỉ xem, owner student mới cancel/reschedule cả booking; lecturer owner/Admin có quyền cancel theo rule.
- Chỉ trả effective meetingUrl cho CONFIRMED/COMPLETED/NO_SHOW và viewer đúng booking. PATCH explicit-null clear override, record attended chỉ COMPLETED=true/NO_SHOW=false sau endAt, unchanged link/record không nhân audit.
- Idempotency create/reschedule: non-space ASCII1–128, unique actor/key, SHA256 typed payload+operation, JSONB original response snapshot; replay201 create/200 reschedule theo snapshot, kể cả trạng thái hiện tại đã đổi. Lỗi không lưu key; không TTL tự xóa trong P7. UI giữ key khi retry cùng body, BFF forwarding cả lần refresh.
- P7 notifications mới persisted trong app cùng transaction. REST/SSE/email/preferences/outbox ở P8, allocation release ở P9/P10; không claim đã gửi email hoặc đã offer slot. UI success chỉ sau API success, pending request không mô tả là held.
- 77 tests đạt, package và V1–V12 validate trên DB riêng; frontend source/diff only theo CODEX.md. Booking/dashboard preview mới dùng LiveBooking UUID ở bookings.ts; demo types của các mốc sau giữ riêng. P8 là bước kế tiếp.


## 26/10/2026 — P8 notifications và durable delivery

- Contract đầy đủ P8-NOTIFICATIONS.md. REST page thêm cursor string theo sequence, since inclusive để không mất timestamp bằng nhau; own scope cả admin, read/read-all204 idempotent. Locale header en/vi render lúc đọc, payload nội bộ bất biến; email locale cấu hình server.
- Publish dùng NotificationService duy nhất, advisory704002030 sau business user/slot locks; giữ đến commit để sequence cursor có commit order. Không lấy thêm business locks sau publish. Mọi producer P9+ phải dùng cùng service; SQL ghi ngoài service không có cam kết SSE commit-order. Sequence gap do dedup conflict không phải mất event.
- V13 delivery rows giữ references, không raw mail body/token. Claim1 ngay trước mỗi mail, REQUIRES_NEW/SKIP LOCKED/attempt/lease2m/claim UUID; prepare read-only transaction rồi SMTP ngoài transaction. Fencing finish/fail theo token và lease; exhausted crash thành DEAD. Retry mặc định30s exponential cap1h, tối đa5, scheduler5s; test profile tắt jobs để không email thật.
- Preferences chỉ email, không bỏ in-app/SSE. Pending/cancelled/reset không có toggle riêng; confirmed/declined/waitlist/reminder theo bốn key hiện có. Check current pref/active/recipient membership/booking status/offer expiry ngay trước send; không gửi reminder sau start/cancel hoặc pending email đã superseded.
- Reminder lead24h, dedup per booking/recipient/window; group hiện có được tính. Query candidates tìm missing recipient để batch đầu không lặp mãi. Cùng P7 lock order và user NO KEY UPDATE, không giữ lock xuyên SMTP. Email đã gửi không thể rút lại nếu booking bị cancel sau prepare/send.
- Reset token HMAC-SHA256 với domain officehours:password-reset:v1 và UUID ngẫu nhiên, key là stable JWT secret; hash-only trong password_reset_tokens, outbox chỉ reset_token_id. Retry qua process mới tái tạo token, không lưu plaintext/encrypted email body. Key rotate làm job cũ skip, cần yêu cầu reset mới. Bỏ đường async RAM cũ để không gửi hai lần.
- SSE per-process connection state là ephemeral; dữ liệu/replay ở DB. Timeout45s, poll2s, max64/executor bounded, recheck exp/active/role/ver mỗi batch; ready không gán eventID, lifecycle dotted +DTO/sequence ID. BFF55s, EventSource tự reconnect qua cookie refresh; poll15s luôn đối chiếu read changes/cross-tab. Không thêm Redis hoặc global personal data cache.
- 101 backend tests/package đạt, 24 P8 có HTTP SSE và fake JavaMailSender. Frontend/BFF source-only theo CODEX.md; SMTP network/process-restart/Docker/browser còn P13. SMTP at-least-once trong failure window, không hứa exactly-once. P9/P10/P11/P12 còn theo checklist.

## 26/10/2026 — P9 vòng đời waitlist

- Contract P9-WAITLIST.md là nguồn hiện hành. Join active duplicate409; CANCELLED/EXPIRED rejoin cùng UUID/new requestedAt, offerVersion chỉ tăng, FULFILLED không rejoin. Position FIFO requestedAt/id chỉ active WAITING; OFFERED có position=null. Tối đa200 active/slot, query aggregate1000slots/5000rows.
- P9 cấp offer bằng FCFS_PILOT để hoàn thành vòng đời, tách khỏi P10 research. WAITING không giữ chỗ. Dispatcher scan DB sau commit mỗi5s, clip TTL15m vào startAt; slot checkedAt luân phiên giúp batch tiến tiếp. Còn cửa sổ trước OFFERED mà ordinary confirm có thể thắng; không claim strict policy fairness hay allocation audit nghiên cứu.
- User NO KEY UPDATE UUID order → shared catalog → slot → queue/booking, admin advisory trước users. Issuer discover IDs trước locks và retry409 nếu queue membership đã thay đổi; không lấy user lock bổ sung sau slot. V14 trigger giữ waitlist slot/student identity. Publish advisory cuối business locks; confirm P7 cũng khóa pending competitors trước publish.
- Accept/decline phải có offerVersion>=1; stale version409 không mutation. now>=expiresAt hết hạn. noRollbackFor chỉ exception OFFER_EXPIRED để COMMIT expiry/audit/outbox khi trả409; các lỗi khác rollback. Same-version accept retry dùng fulfilled_booking_id và đọc booking hiện tại.
- Internal BookingService.acceptWaitlistOffer MANDATORY chỉ nhận row đã khóa và đã proof owner/version/deadline; bỏ đúng own-held guard, vẫn kiểm publication/source/time/conflicts, tạo CONFIRMED/decline competitors/outbox cùng transaction. Không tái dùng assessExistingBooking để bypass nguồn.
- Mail waitlist payload thêm offerVersion, worker recheck để không gửi job offer cũ khi cùng entry được cấp version mới; legacy payload chỉ version0. In-app giữ lịch sử, không xóa thông báo cũ.
- GET expiry read-only; frontend countdown không đổi trạng thái. Weekly includeWaitlist opt-in chỉ student, giữ default discovery. BFF đúng201 join/200 accept-decline-offer/204 leave hoặc no candidate, không chuyển UUID thành number.
- 135 tests/package đạt; frontend source-only, kiểm runtime còn P13. P10 policy/run snapshots/override phải đi qua cùng locks/version/outbox và được kiểm race với accept/expiry, không gọi đồng thời selector P9 và selector P10 cho một slot.

## 26/10/2026 — P10 allocation và override

- P10-ALLOCATION.md là contract hiện hành, thay selector FCFS_PILOT của P9 bằng một AllocationEngine. Bốn fixed names, seed mặc định FCFS active, global unique active, config strict theo policy và version tăng khi PATCH. Không DELETE API. NEED weights1/0, HYBRID0.5/0.3/0.2; PRNG/hash/round/tie port theo TS, denominator floor1e-9. Canonical UUID strings, timestamp precision milliseconds.
- Need là elapsed fractional days từ endAt của COMPLETED, cùng lecturer ưu tiên any, chưa từng gặp=90days cap. RR rolling window default30days/maxPerWindow1, confirmedAt (legacy createdAt) của CONFIRMED/COMPLETED/NO_SHOW và active OFFERED, owner/group counted once toàn hệ thống. Window/config/candidate scalars frozen trong run; không requery current history khi replay.
- V15 run/slot/config/defaults/version/engine-version/time/seed/input/result snapshots, per-candidate events/reasons. Business-ineligible event SKIPPED score0 để giữ DB baseline nonnull constraint; RR-capped vẫn có FCFS display score. Immutable UPDATE triggers; parent deletion theo lifecycle retention hiện có, không có public API sửa/xóa snapshots.
- Lock order issuer: admin advisory nếu cần → sorted candidate users NO KEY UPDATE → shared policy704002031 → shared catalog → slot → queue/booking → publish704002030 cuối. Config writes: admin advisory → actor lock → exclusive policy704002031. Đã khóa candidates trước shared policy, không dùng config lock rồi đi lấy user. Snapshot config không thay giữa calculation và commit.
- DB scheduler scan5s sau release commit, NO_ELIGIBLE attempt cooldown60s/checkedAt rotation; new join reset cooldown, manual trigger chạy ngay. Existing offer trả cùng run/version/deadline, không rescore theo policy mới. WAITING không reserve, regular confirm còn cơ hội thắng trước OFFERED; không hứa policy fairness ngoài pool được phân bổ.
- Override explicit actor/reason: chỉ OPEN/published/future/no confirmed; không bypass source/conflict/capacity/active. Hủy outstanding offer và tăng version, tạo/reuse entry và confirmed booking/audit/outbox atomic. Same actor/reason fulfilled replay linked booking; own individual PENDING declined+replacement, pending group rejected. OVERRIDDEN fields policy/score/seed NULL, research phải loại override khỏi policy metrics theo baseline.
- Old-offer withdrawal dùng waitlist.expired existing transport với administratorReassignment flag và text Offer withdrawn; persisted status CANCELLED, version fenced, worker skips stale offer email. New booking.confirmed có text administrator assignment cho student/lecturer. Không gửi booking.cancelled giả cho offer owner không có booking.
- Admin UI/BFF thật, no fake CRUD/events/delete; frontend checks/TS vectors còn P13. Java shared vectors, 170tests/package/V1–V15 đã đạt. P11 groups/capacity/recurring tiếp theo, P12 analytics/research chưa xong.

## P11–P13 — hoàn thiện toàn bộ theo yêu cầu26/10/2026

- V16 thêm capacity trên nguồn availability, skipped_dates và recurring_idempotency; V17 mở CHECK actions cho member audit; V18 freeze demand/config/results và widen wait_time_variance. Không sửa V1–V15 đã áp dụng. Group additional members được recheck dưới sorted user locks; owner chiếm1 seat, group thay đổi không được bypass publication/source/timetable/current commitment.
- Recurring tạo actual matching slots trong semester tối đa106weeks; bỏ qua unavailable lecturer occurrences nhưng student conflict rollback toàn request, lưu skip reasons. Cancel chỉ future active, toàn batch notice/locks trước notification publish. Reschedule giữ recurring link. Không tự xác nhận recurring bookings.
- Research là mô hình synthetic độc lập, không ghi Users/Bookings thật. Cùng saved population/demand/response outcomes/experiment seed/config snapshots cho mọi policy. Need dựa meetings đã hoàn tất trong virtual time, RR dựa grants đúng window; lưu decisions/attempts/outcomes để tính fill/rejection/wait/variance thật. Hash canonical typed dataset; replay numeric JSON values bỏ khác biệt scale/type do JSONB.
- Equity population gồm mọi Student được tạo trước report-end, kể cả inactive/zero; owner+extra group members dedup. Override excluded mặc định. Live policy comparison là observed cohorts, không gán causal conclusion.
- Yêu cầu hoàn thiện toàn bộ P13 là căn cứ chạy các kiểm tra frontend từng được để lại: npm install không nâng dependency có chủ ý, typecheck/build/shared vectors và runtime test cần thiết. Demo dùng local test database mới, tắt dotenv, SMTP receiver cục bộ và Edge headless khi có sẵn; không dùng mail/database thật.
- Test profile Hikari max3/minIdle0 để các Spring contexts cache không vượt PostgreSQL max_connections khi toàn205 tests chạy cùng JVM. Không đổi pool production.

## 13/11/2026 — Portable demo

- Phân biệt migrations tạo schema với seed tạo demo; SQL seed không thêm Flyway version hoặc tự chạy trên DB thật. Chỉ fresh DB users/semesters trống, transaction+marker demo-v1; chạy lại không reset credentials hoặc rebasing lịch sử. Ngày căn theo thứ Hai timezone trường lúc import.
- Root Compose là bộ ứng dụng mới DB officehours_demo/host5434; giữ backend/compose.yaml dev cũ, tránh ghi đè config đang có. Setup tạo random secrets, không thay config cũ. Redis không cần cho tính năng hiện hành nên root Compose không thêm Redis.
- Research sample phải qua real authenticated engine/API và saved replay; không nhúng metric/hash giả vào SQL. Demo passwords công khai chỉ local; mail history fixtures không tạo hàng loạt outbox jobs.
- Frontend standalone phục vụ cả public/static; Docker COPY và npm start wrapper xử lý đúng thư mục, runtime API_BASE_URL là server-only. Docker chưa thể kiểm vì host thiếu WSL; không gọi native standalone checks là container checks.
- Backup dùng pg_dump -Fc -f, không redirect binary qua PowerShell5.1; restore vào database trống trước start backend/seed. Giữ constraints/extensions; lỗi Application Control phải giải quyết ở môi trường hợp lệ, không bỏ constraints.

## Docker final13/11/2026 — Origin và timezone

- Origin browser phải so với public APP_ORIGIN (Compose localhost:3000, HTTPS domain khi deploy). Khi không cấu hình, Host của request +protocol thay URL bind nội bộ standalone; không tin forwarded-host. Giữ reject403 cho foreign/invalid/khác port, không bỏ guard để sửa Docker.
- UtcTimeZoneInitializer qua Spring ApplicationContextInitializer đặt default JVM UTC trước Flyway/JDBC cho cả app và test contexts. PG JDBC gửi JVM timezone ngay lúc connect; alias Windows Asia/Saigon không có trên PG Linux mới. Giờ nghiệp vụ vẫn dùng institutionZone Asia/Ho_Chi_Minh, không đổi Windows timezone, DB constraints hoặc dữ liệu lịch sử.
- Kiểm Docker trên root demo mới và205tests trên test project/database riêng. Sau kiểm giữ root app healthy cho user, chỉ down test project. Không xem “hoàn tất checklist” là xác nhận mọi môi trường production hoặc SMTP inbox ngoài.

## V2 theo lựa chọn user — chuyển từng use case

- Yêu cầu Clean Architecture mới áp dụng cho backend-v2, không tự đổi toàn bộ V1 ngược quy ước flat trước đây. Phase1 là ConfirmBooking clean core +database safety toàn booking, các endpoint khác chạy compatibility. Không chỉ rename package để gọi là Clean Architecture.
- Maven modules và jdeps enforce dependencies; Domain/Application chỉ Java/Domain (Lombok compile-time). Infrastructure implement JDBC/transactions/Postgres diagnostics/migrations; Web owns JWT/HTTP/wiring. Business eligibility nằm Domain, adapter chỉ cung cấp facts.
- V19 ledger confirmed attendance dùng GiST EXCLUDE(user_id,time_range), mỗi lecturer/owner/member một row. Giữ existing teacher/slot guards, half-openintervals và service locks. Trigger/batch backfill atomic; database có xung đột thì fail migration để xử lý có chủ đích, không auto-delete history.
- Dùng structured SQLSTATE/constraint trong Infrastructure (V2) và translator legacy, không regex localized DB messages. 23P01 và unique conflicts→409; connection failure giữ500/502. Web không biết PSQLException.
- Sandbox3002 có compatibility+cleanAPI cùng DB/secret và cookie prefix riêng vì cookies không tách theo port. BFF routing server-side chỉ explicit confirm; không fallback khi V2 down. Root3000/DB18 giữ nguyên để so sánh, không tự migrate data hiện có.

## Sắp xếp thư mục phiên bản —14/11/2026

Đã chuyển sang layout version1; backend hiện tại: version1/backend. Giữ code nghiệp vụ, checksum migrations, Docker project/volumes/ports và credentials. Copy frontend/database/config templates có chủ đích để hai bản tự build; cache/node_modules/target/private backend env không nhân bản. Primary README và HANDOFF mới thay hướng dẫn đường dẫn cũ. Docker/browser/runtime đã kiểm đạt sau di chuyển, dữ liệu mẫu giữ10users/373slots/10bookings. Chi tiết và giới hạn kiểm chứng: REORGANIZATION.md.
