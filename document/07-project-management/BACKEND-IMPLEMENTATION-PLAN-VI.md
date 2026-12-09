# Kế hoạch triển khai backend OfficeHours

Ngày lập: 25/10/2026. Trạng thái triển khai được theo dõi tại `TASKS.md`; quyết định áp dụng tại `DECISIONS.md`, kết quả kiểm chứng tại `COMPLETED.md`. Thư mục `document/` là nơi lưu kế hoạch và ngữ cảnh bàn giao của dự án.

## 1. Mục tiêu và nguồn yêu cầu

Xây dựng backend trong `backend/`, phục vụ giao diện hiện có trong `frontend/`, theo từng phần có thể chạy và nối API thật. Giữ Spring Boot + PostgreSQL trong một ứng dụng; tổ chức theo tầng giống mẫu `example structure/savy-snap` người dùng cung cấp.

Thứ tự ưu tiên khi đối chiếu:

1. `frontend/docs/capstone-api-endpoints.md`: hợp đồng HTTP/JSON, quyền và workflow.
2. `frontend/docs/capstone-db-schema.md`: lưu trữ, quan hệ, index, constraint.
3. `frontend/docs/capstone-officehours-plan.md`: phạm vi, FR/UC/NFR và nghiên cứu.
4. `frontend/docs/allocate-engine.md`, `frontend/lib/allocation/*`, `frontend/lib/prng.ts`: công thức và thuật toán tham chiếu.
5. `frontend/docs/BACKEND-API-GUIDE-VI.md`: hướng dẫn tổng hợp; kiểm tra lại với tài liệu gốc và code thực tế.
6. Các page, form, DTO và mock của frontend: xác định dữ liệu và thao tác cần phục vụ.

`DB-SCHEMA-PROTOTYPE.md`, Word/draw.io là bản dẫn xuất. Các tài liệu thiết kế giao diện không thay đổi quy tắc nghiệp vụ. Những chỗ bổ sung bên dưới được đánh dấu là **đề xuất**, chưa phải hợp đồng đã tồn tại.

Phân kỳ giao hàng:

- **MVP vận hành:** tài khoản, user, semester, timetable, availability, slot, booking, thông báo, dashboard cơ bản.
- **Phần nghiên cứu cần ưu tiên tiếp theo:** waitlist, bốn allocation policy, audit, synthetic demand và experiments. Tài liệu gọi đây là stretch nhưng đây là phần quan trọng để hoàn thiện capstone.
- **Hoàn thiện toàn bộ giao diện:** group, recurring, analytics, public listing và các khoảng trống API. Kế hoạch này bao phủ cả các phần đó, không dừng ở MVP.

## 2. Hiện trạng và những việc phải sửa trước

Mục này ghi nhận trạng thái lúc khảo sát trước khi triển khai P1–P2. Để biết lỗi nào đã được sửa, đọc TASKS.md và COMPLETED.md.

### 2.1 Backend

Đã có Maven, Spring Boot, JPA, Security, JWT, PostgreSQL, Lombok, MapStruct, OpenAPI và khoảng 20 entity. Chưa có controller/service/repository nghiệp vụ hay Flyway migration.

| Hiện trạng | Hướng xử lý |
|---|---|
| `pom.xml` khai báo Spring Boot `4.1.1`, Java 17 và các dependency cụ thể | Kiểm tra khả năng resolve/build và tính tương thích khi bắt đầu triển khai; giữ phiên bản nếu chạy được, không nâng/hạ phiên bản theo suy đoán. |
| `JwtConfig` đọc `jwt.secret-key`, YAML khai báo `application.security.jwt.secret-key` | Hợp nhất một nhóm cấu hình JWT có validation. |
| Security whitelist còn Google/OTP, thiếu refresh/reset và chưa khớp `/api/v1` | Viết lại matcher theo API baseline và cách đặt prefix thực tế. Google login/OTP không thuộc phạm vi hiện tại. |
| CORS hardcode, không đọc `app.cors.allowed-origins` | Đọc cấu hình; hỗ trợ các header thực dùng như `Idempotency-Key`, `Accept-Language`. |
| Handler luôn trả 400 cho `AppException`; lỗi khác bị gắn `UNAUTHENTICATED` | Trả đúng HTTP status và cấu trúc ProblemDetail, kể cả lỗi từ security filter. |
| `APIResponse<T>` có envelope `{ code, message, result }` | Không dùng envelope này cho success API baseline; trả thẳng DTO. |
| Nhiều timestamp dùng `LocalDateTime` | Đổi mốc thời gian tuyệt đối sang `Instant` hoặc `OffsetDateTime`, DB `timestamptz`; giữ `LocalDate`/`LocalTime` cho ngày/giờ địa phương. |
| Thiếu `RefreshToken`, `ExperimentGroup`, `User.notificationPrefs`, `meetingUrl` | Bổ sung và map đúng baseline. `meetingUrl` có ở rule, ADD exception, slot, booking. |
| `AvailabilityRule.effectiveTo` đang NOT NULL | Cho phép NULL, resolve đến ngày kết thúc semester khi sinh slot. |
| `Experiment` chưa theo parent/child; `avgTimeToFileSeconds` sai tên | Dùng `experiment_group_id`, `policy_order`, `avgTimeToFillSeconds`; metadata chung nằm ở parent. |
| Hibernate `ddl-auto: update`; annotation chưa tạo được đầy đủ constraint/trigger | Dùng Flyway quản lý DDL, JPA `validate`. Kiểm tra mapping PostgreSQL enum, range, `citext`, JSON và array. |
| `ScheduleImport` mặc định QUEUED | Luồng JSON đồng bộ dùng COMPLETED/FAILED; QUEUED/PROCESSING chỉ là giá trị dự phòng. |
| Entity dùng rộng rãi Lombok `@Data` và quan hệ LAZY | Tránh equals/hashCode/toString đi xuyên association; DTO mapping trong transaction, không serialize entity ra HTTP. |

### 2.2 Frontend

- Auth đã gọi backend qua `app/api/auth/*`; token nằm trong cookie httpOnly. Các file auth đọc được hiện không có fallback đăng nhập mock, dù guide còn mô tả như vậy.
- Trang public đã thử gọi `/public/office-hours` bằng server fetch rồi fallback mock khi lỗi.
- Phần lớn dashboard và các thao tác CRUD đang dùng `getMock...`, `useState`, tự sinh ID, chưa lưu xuống backend.
- `lib/auth/types.ts` dùng UUID string nhưng `lib/office-hours/types.ts` và nhiều component còn dùng ID số, `Number(params.id)`, `Math.max(...ids) + 1`.
- `Booking` phía frontend chưa có `meetingUrl`, dù API baseline đã có. Directory/SuggestedSlot và một số kiểu thống kê còn nằm trong file mock, cần chuyển sang DTO dùng thật.
- Admin schedule/override hiện chọn bằng tên hoặc nhập nhãn slot; khi nối API phải chọn UUID từ dữ liệu server, không tra danh tính bằng tên hiển thị.
- TimetableImport đang tự dedup và tạo history tại client. Backend phải là nơi quyết định kết quả import và các count; client chỉ parse/preview/gửi payload.
- TaskList, avatar memoji lưu ở client, mini calendar, nội dung landing/demo không tự động trở thành module backend. Không thêm LMS/tasks/avatar upload chỉ vì giao diện đang có widget minh họa.

## 3. Kiến trúc và cấu trúc thư mục hiện hành

Giữ root package `eiu.officehours`. Theo yêu cầu mới của người dùng, áp dụng cấu trúc theo tầng như `example structure/savy-snap`, thay cho cách chia `modules/<domain>` trước đây. Hướng dẫn và ví dụ luồng code tại BACKEND-STRUCTURE.md. Không tạo interface service + implementation nếu chỉ có một implementation; interface chủ yếu cần cho mapper, allocation strategy và adapter thực sự có nhiều cách triển khai.

```text
document/
  BACKEND-IMPLEMENTATION-PLAN-VI.md
  README.md
  TASKS.md
  COMPLETED.md
  DECISIONS.md
  HANDOFF.md
  BACKEND-STRUCTURE.md
backend/
  src/main/java/eiu/officehours/
    OfficeHoursApplication.java
    configuration/             # Spring, JWT/Security, CORS, clock và properties
    controller/                # AuthController, UserController, ...
    dto/
      request/                 # RegisterRequest, UserUpdateRequest, ...
      response/                # UserProfileResponse, PageResponse, ApiProblem, ...
    entity/                    # User, Semester, Booking, ...
    enums/                     # UserRole, BookingStatus, RegistrationRole, ...
    exception/
      ErrorCode.java           # interface chung, không chứa danh sách lỗi entity
      AppException.java
      BusinessValidationException.java
      GlobalExceptionHandler.java
      SecurityProblemHandler.java
      categories/              # mỗi nhóm/entity một file lỗi
    mapper/                    # UserMapper và các mapper thực sự cần thêm
    repository/                # UserRepository, BookingRepository, ...
    service/                   # AuthService, UserService, CurrentUserService và nghiệp vụ
    validation/                # NewPassword và validation tùy chỉnh
  src/main/resources/
    application.yaml
    application-dev.yaml
    application-test.yaml
    db/migration/              # versioned SQL
    META-INF/spring.factories
  src/test/java/eiu/officehours/
  compose.yaml
  Dockerfile
  .env.example
```

Các class cùng tầng nằm chung một thư mục. Ví dụ khi làm booking: thêm BookingController vào controller, BookingService vào service, request/response vào dto, BookingRepository vào repository. Không tạo lại thư mục modules/booking hay các controller/service rỗng. Mỗi bảng chỉ có một bộ entity.

Luồng gọi: Controller → Service có transaction → Repository; Mapper chuyển Entity → Response. Controller không gọi controller. Dùng event nội bộ cho tác vụ sau commit. PostgreSQL là nguồn quyết định trạng thái; Redis phục vụ cache/rate limit, không thay thế DB transaction và constraint.

## 4. Thiết kế lỗi theo `categories`

Chuyển `ErrorCode.java` từ enum sang interface mô tả `getCode()`, `getError()`, `getMessage()`, `getHttpStatus()`. `AppException` nhận interface này cùng optional details/cause. Mỗi file dưới `exception/categories` là một enum triển khai interface đó.

| File/nhóm | Dải mã đề xuất | Ví dụ |
|---|---:|---|
| `CommonError`, `ValidationError` | 1000–1999 | VALIDATION_FAILED, MULTIPLE_ERRORS, FIELD_REQUIRED |
| `AuthError`, `RefreshTokenError`, `PasswordResetError` | 3000–3999 | UNAUTHENTICATED, INVALID_CREDENTIALS, INVALID_REFRESH_TOKEN |
| `UserError`, `LecturerProfileError` | 4000–4999 | USER_NOT_FOUND, EMAIL_ALREADY_EXISTS, USER_INACTIVE |
| `SemesterError` | 5000–5999 | SEMESTER_NOT_FOUND, INVALID_SEMESTER_RANGE |
| `ScheduleEntryError`, `ScheduleImportError` | 6000–6999 | INVALID_TIMETABLE_ROW, IMPORT_TOO_LARGE |
| `AvailabilityRuleError`, `AvailabilityExceptionError` | 7000–7999 | RULE_OUTSIDE_SEMESTER, AVAILABILITY_OVERLAP |
| `SlotError` | 8000–8999 | SLOT_NOT_FOUND, SLOT_UNAVAILABLE |
| `BookingError`, `MeetingRecordError` | 9000–9999 | SLOT_ALREADY_CONFIRMED, INVALID_BOOKING_TRANSITION |
| `BookingParticipantError` | 10000–10999 | UNRESOLVED_PARTICIPANTS, GROUP_CAPACITY_EXCEEDED |
| `RecurringBookingError` | 11000–11999 | RECURRING_SERIES_NOT_FOUND |
| `WaitlistEntryError` | 12000–12999 | OFFER_EXPIRED, ALREADY_WAITLISTED |
| `AllocationPolicyError`, `AllocationEventError` | 13000–13999 | INVALID_POLICY_CONFIG, SLOT_NOT_FREE |
| `NotificationError` | 14000–14999 | NOTIFICATION_NOT_FOUND |
| `SyntheticDemandError`, `ExperimentError` | 15000–15999 | INVALID_DEMAND_CONFIG, EXPERIMENT_NOT_FOUND |

Các file dùng chung một dải phải được cấp các subrange không trùng nhau. Giữ mã 3001 cho UNAUTHENTICATED hiện có nếu không có lý do đổi. Dải còn lại là đề xuất, cần được cố định khi lập error catalog ở P0; không đặt cùng một key ở nhiều enum. Entity không có lỗi độc lập thì không cần tạo file rỗng.

Wire error thống nhất:

```json
{
  "status": 409,
  "code": 9001,
  "error": "SLOT_ALREADY_CONFIRMED",
  "message": "This slot has already been confirmed.",
  "path": "/api/v1/bookings/<uuid>/confirm",
  "timestamp": "2026-10-25T14:00:00Z",
  "details": { "waitlistAvailable": true }
}
```

Ví dụ trên minh họa shape và mã đề xuất. Success trả thẳng DTO, danh sách phân trang trả `{ content, totalElements, totalPages, page, size }`, 204 không có body.

Validation thông thường: 400, gom mọi field thiếu/sai vào `details.errors`. Batch timetable có quy ước riêng: schema/row-count sai trả 422 với `rowIndex` bắt đầu từ 0; body quá 1 MiB trả 413. Chỉ gom các kiểm tra nghiệp vụ độc lập sau khi xác thực và kiểm quyền: một lỗi giữ status riêng; từ hai lỗi dùng MULTIPLE_ERRORS/400. Không tiếp tục ghi sau khi transaction đã thất bại, không đưa stacktrace hoặc thông tin DB vào response.

Security entry point/access denied phải trả cùng ProblemDetail cho 401/403. Validation UUID, JSON sai, constraint violation, optimistic/pessimistic locking và lỗi hệ thống cũng có mapping nhất quán.

## 5. Quy tắc kỹ thuật và nghiệp vụ xuyên suốt

1. Base URL `/api/v1`; mọi ID và FK trên JSON là UUID string. Các ví dụ `semesterId: 12` và mô tả integer/numeric còn sót trong API doc phải sửa theo §0.1, không dùng làm hợp đồng mới.
2. `dayOfWeek` ISO 1–7. Time rule/busy block theo `Asia/Ho_Chi_Minh`; slot/timestamp lưu UTC. Khoảng thời gian dùng `[start, end)` để hai lịch nối tiếp không bị coi là trùng.
3. `schedule_entries.date_label` chỉ là nhãn từ PDF; busy block được lặp theo thứ trong semester, không biến thành lịch một ngày duy nhất.
4. `PENDING` không giữ độc quyền slot. Nhiều sinh viên được gửi request cho cùng slot; confirm mới chiếm slot. UI cần thể hiện request đang chờ của chính mình và chống gửi trùng, không coi slot đã FULL cho tất cả chỉ vì có PENDING.
5. Slot capacity là số người của **một booking nhóm**; không phải nhiều booking CONFIRMED độc lập cùng slot. Requester được tính một lần; participant table chứa các thành viên bổ sung.
6. DB bắt buộc có exclusion constraint chống slot overlap và chống lecturer double-booking; trigger chép lecturer/time range vào booking. Kiểm tra xung đột student và tất cả participant ở cả request lẫn confirm/accept/override.
7. Khóa những user liên quan theo thứ tự UUID ổn định rồi khóa slot theo thứ tự ổn định trong mọi luồng ghi lịch/booking. Revalidate sau khóa để chống một student được confirm đồng thời ở hai lecturer khác nhau và import chạy đồng thời với confirm. Constraint baseline bảo vệ lecturer; phần student/group cần giao thức khóa thống nhất ở service, không được tuyên bố constraint lecturer đã bảo vệ mọi người.
8. Reschedule là cancel + create cho cùng lecturer trong một transaction, giữ lịch cũ nếu bước tạo mới thất bại. Slot của booking đã tồn tại không được đổi giờ/lecturer; không sửa trực tiếp slotId của booking cũ.
9. Sửa rule/exception/import phải kiểm tra booking đang tồn tại. Không âm thầm hủy, dịch giờ hoặc xóa slot có booking; slot có waitlist/audit cần giữ định danh, ưu tiên CLOSED thay vì xóa cascade mất lịch sử.
10. Notification row được ghi cùng transaction nghiệp vụ; email/SSE phát sau commit. SMTP lỗi không rollback booking. Job phải chạy lặp an toàn và dùng DB claim/lock để không gửi offer hoặc reminder hai lần.
11. RBAC phải kèm ownership và account active. Không chỉ dựa trên JWT role cũ sau khi admin đổi role/disable user; kiểm trạng thái hiện hành cho request được bảo vệ. SYSTEM chỉ là lời gọi/job nội bộ.
12. `meetingUrl` là HTTPS tuyệt đối, tối đa 500 ký tự. Link hiệu lực là booking override hoặc slot link; chỉ cung cấp cho người có quyền theo booking, không đưa vào public/directory/slot feed. Làm rõ thời điểm hiển thị CONFIRMED tại P0.
13. Cache chỉ dữ liệu slot nền chung; lọc xung đột theo user mỗi lần đọc, hoặc key phải có user và version lịch. Không dùng chung kết quả cá nhân hóa cho sinh viên khác. Mutation vẫn đọc DB và kiểm lại.
14. Idempotency-Key cho create booking/allocation: scope theo actor + method + path + key, lưu request hash và kết quả; cùng key/body trả kết quả cũ, đổi body trả conflict. Unique/transaction phải chặn double-submit đồng thời, không chỉ cache sau khi tạo xong.

## 6. Các điểm còn thiếu hoặc mâu thuẫn và phương án đề xuất

Các thay đổi hợp đồng trong bảng này cần được ghi vào API/schema/FE types ở P0 hoặc trước mốc phụ thuộc. Không mặc định tài liệu gốc đã quy định chúng.

| Vấn đề | Phương án triển khai đề xuất |
|---|---|
| UI hủy/reschedule cả PENDING, state diagram chỉ có cancel từ CONFIRMED | Bổ sung PENDING → CANCELLED và cho reschedule PENDING theo nguyên tắc atomic. Notice period áp dụng theo cùng cấu hình; cập nhật state machine và API. |
| Notice period, offer TTL và window ROUND_ROBIN chưa có giá trị cụ thể | Cấu hình riêng, mặc định đề xuất lần lượt 24 giờ, 15 phút, rolling 30 ngày theo lecturer. Định nghĩa recentAccessCount là các lần tiếp cận đã CONFIRMED/COMPLETED/NO_SHOW còn hiệu lực trong window, không tính CANCELLED/DECLINED/PENDING. NEED tính lịch sử gặp có attendance, không tính NO_SHOW. |
| ADD exception không có slot length; slot không có trường liên kết exception | MVP: một ADD tạo một slot bằng toàn bộ khoảng giờ, capacity 1. P5 đã bổ sung `slots.exception_id` và `slots.published` bằng V11 để tính lại đúng nguồn và rút slot mà giữ booking/waitlist history; xem P5-AVAILABILITY.md. Nếu muốn chia ADD thành nhiều slot, cần thêm slotLengthMinutes vào hợp đồng. |
| Chưa có cách cấu hình capacity > 1 trên rule/ADD | Khi triển khai group, thêm `capacity` mặc định 1 cho request/DTO/storage rule và ADD, copy xuống slot; không chỉ tạo group endpoint rồi không có cách sinh group slot. |
| Clear imported ở client nhưng batch không nhận rows rỗng | Thêm DELETE `/users/me/schedule-entries/imported?semesterId=` và bản admin `/users/{userId}/schedule-entries/imported?semesterId=`; chỉ xóa AAO_IMPORT, giữ MANUAL. Response đề xuất `{ deletedCount }`, ghi audit/log hành động. |
| FR-5a nói có edit busy block nhưng API chỉ liệt kê create/delete | Thêm PATCH `/schedule-entries/{id}` cho owner/admin, validate conflict và quyền tương tự create. |
| Dashboard có today slots, activity, overview chưa có endpoint đủ quyền | Dùng API sẵn có nếu đủ; bổ sung GET `/users/me/available-slots/today`, GET `/dashboard/summary`, GET `/dashboard/activity?from=&to=` với response theo role, giới hạn phạm vi dữ liệu. Không cho student gọi `/slots` vốn Admin-only. |
| Admin cần aggregate schedule nhiều owner | Bổ sung GET `/schedule-entries?userId=&role=&department=&semesterId=&page=&size=` Admin-only; DTO có ownerId, ownerName, ownerRole. View một owner vẫn dùng endpoint hiện có. |
| Timeline hiện dựng từ status/startAt, không phải lịch sử thật | Bổ sung internal `booking_events` và GET `/bookings/{id}/timeline` theo quyền booking; log actor/from/to/time/reason trong cùng transaction. Không bịa timestamp lịch sử. |
| Booking detail có form meeting record nhưng chưa định nghĩa đọc record | Bổ sung GET `/bookings/{id}/meeting-record`, lecturer owner/admin; notes không mặc định đưa cho toàn bộ participant. |
| UI có delete policy/demand run nhưng API baseline không có DELETE | Fixed policy dùng PATCH/activate, bỏ thao tác xóa policy. Research cần GET `/research/synthetic-demand`, GET `/research/experiments` để khôi phục màn hình sau reload; xóa demand run chỉ thêm DELETE nếu chưa có experiment phụ thuộc, trả 409 nếu đã được dùng. |
| API nói lọc slot conflict-free nhưng DTO vẫn có conflict/available | Query student trả các slot hợp lệ theo baseline; UI empty state giải thích khi hết slot. Slot full xem bằng detail/waitlist; không dựa vào lịch sử mock để đưa slot bị chặn vào danh sách đặt được. |
| Offer được gửi nhưng baseline chưa nói có chặn request/confirm thường không | Một OFFERED còn hạn là reservation độc quyền của slot. Request/confirm thường bị chặn; accept/decline/expiry/override dùng cùng slot lock. Slot chưa thành CONFIRMED nhưng hết khả dụng với người khác; API có thể trả 409 cùng offer-held detail. |
| UNIQUE(slot, student) trên waitlist khiến join lại đụng row cũ | P9 hiện hành: WAITING/OFFERED join lặp trả409 ALREADY_WAITLISTED; CANCELLED/EXPIRED mở lại cùng UUID, reset requestedAt/offer fields, giữ offerVersion tăng dần; FULFILLED không rejoin. Expiry job không tự tái chọn entry vừa EXPIRED. Xem P9-WAITLIST.md. |
| Recurring chưa nói xử lý tuần không có slot hoặc xung đột student | Tạo occurrence PENDING trên slot cụ thể; bỏ tuần lecturer BLOCK theo baseline. Đề xuất lỗi conflict student/capacity hoặc thiếu slot không do exception thì trả lỗi theo ngày và rollback cả series, tránh tạo nửa series mà UI tưởng đủ. |
| Hoàn thành tự động có thể che mất thao tác no-show | MVP dùng lecturer complete/no-show sau endAt. Auto-complete chỉ bật khi quy tắc grace period và sửa attendance đã được định nghĩa. |
| Audit allocation hiện thiếu snapshot config/input và định danh một lần chạy | Bổ sung `allocation_runs` và FK run_id trên events: slot, seed, evaluatedAt, algorithmVersion, policy/config snapshot, candidate input snapshot. Seed + policyId đơn lẻ không đủ replay sau khi config/lịch sử thay đổi. |
| TS allocation đang so sánh/trừ ID số; baseline chuyển UUID | Chốt thứ tự UUID dạng canonical string lowercase, cùng comparator Java/TS; cập nhật bản tham chiếu và vector. Hash salt dùng cùng chuỗi UUID, giữ nguyên phép toán 32-bit. |
| Guide gọi kết quả mô phỏng hiện tại là tham chiếu cho metric | Engine một lần allocate phải khớp vector; simulator client chỉ dùng 60 student/12 lecturer/240 event cố định và time-to-fill ước lượng. Backend research phải dùng cấu hình thật và timestamp thật; không ép metric nghiên cứu bằng mock. |
| BFF auth đang chỉ giữ `{ message }` khi chuyển lỗi | Giữ nguyên status/code/error/details cho client khi tích hợp; không làm mất rowIndex hay waitlistAvailable. |
| `/api/auth/me` trả user=null ngay khi access cookie hết hạn, dù refresh cookie còn | Thử refresh cả khi access token vắng mặt; không chỉ refresh sau backend 401. Middleware hiện chỉ nhìn access cookie nên cũng cần điều phối refresh trước khi redirect login; không mở đường truy cập dữ liệu khi chưa verify session. |
| `apiFetch` chỉ chấp nhận body rỗng ở 204; forgot/reset chưa chốt body thành công | Đề xuất forgot trả 202 với JSON message trung lập, reset/change-password trả 204; hoặc cập nhật fetch wrapper xử lý body rỗng có chủ đích. Không trả 202 rỗng rồi vô tình nuốt lỗi JSON trong BFF. |

## 7. Kế hoạch triển khai theo từng phần

### P0 — Chốt hợp đồng và lập bản đồ tích hợp

**Công việc:** tạo ma trận endpoint → role/ownership → request/response → page/component → module; ghi các phương án ở mục 6 thành quyết định rõ ràng; sửa ví dụ ID số còn sót, thống nhất error catalog, state transitions, query filters, list shape, status code, khoảng thời gian analytics và quyền meeting notes/link. Chốt schema bổ sung nội bộ trước khi viết migration tương ứng.

**Đầu ra:** hợp đồng có ví dụ JSON cho từng nhóm; DTO source tách khỏi mock; danh sách tính năng baseline và extension rõ ràng. Việc đổi UI/code thực hiện ở mốc tích hợp, không cần sửa toàn bộ frontend ngay ở P0.

**Hoàn thành khi:** mọi nút nghiệp vụ đã có endpoint hoặc được ghi rõ là local/demo; không còn trường hợp phải suy diễn ID, quyền, capacity hay trạng thái khi code service.

### P1 — Nền tảng chạy được, cấu hình và lỗi

**Phụ thuộc:** P0.

**Công việc:** chuẩn hóa cấu trúc package, typed config, API prefix, JWT properties, Clock/timezone; thay error mechanism theo mục 4; chuẩn hóa validation/pagination; thêm Flyway, health/metrics và môi trường dev/test. Compose có PostgreSQL, Redis và SMTP dev; Dockerfile backend, `.env.example` không chứa secret thật. Giữ dependency hiện có khi phù hợp, bỏ adapter ngoài scope như Google client nếu không dùng.

**Đầu ra:** app khởi động với config đầy đủ, health endpoint, OpenAPI, ProblemDetail chung; README chạy local, profiles và biến môi trường. Không seed admin bằng mật khẩu mặc định ở môi trường pilot.

**Hoàn thành khi:** lỗi config dễ xác định, error 400/401/403/404/500 đúng shape; có migration history trên DB trống và quy trình upgrade DB có sẵn. Không reset DB hiện hữu nếu chưa xác định dữ liệu cần giữ.

### P2 — Schema, entity và repository nền

**Phụ thuộc:** P1.

**Migration theo phụ thuộc:** extensions/types → users/profile/session/reset/semester → schedule_imports rồi schedule_entries → availability/slots → recurring_bookings rồi bookings → participants/meeting_records/booking_events → notifications/delivery → policies/waitlist/allocation_runs/events → synthetic demand/experiment_groups/experiments. Có thể thêm bảng của phần sau bằng migration khi đến đúng mốc, nhưng thứ tự FK phải giữ đúng.

**Công việc:** chuyển entity về storage baseline; PostgreSQL enums phải map đúng named enum, không chỉ `EnumType.STRING` rồi kỳ vọng Hibernate tự tương thích. Map JSON thành kiểu có cấu trúc thích hợp, `text[]` sourceFiles, timestamp UTC; range/trigger-owned column có thể read-only. Viết index, check, unique partial cho one-active, dedup `NULLS NOT DISTINCT`, exclusion và trigger bằng SQL. Unique chống request trùng của cùng student/slot còn hiệu lực là bổ sung đề xuất, không cấm nhiều student cùng PENDING.

**Đầu ra:** JPA validate thành công, repository/query nền, seed dev có UUID ổn định cho ba role, semester và dữ liệu nhỏ dùng chung các luồng.

**Hoàn thành khi:** constraints thực sự tồn tại trong PostgreSQL; không phụ thuộc Hibernate update tự sửa schema. Các bảng research phải dùng parent group, không nhóm bằng seed hoặc timestamp giống nhau.

### P3 — Auth, user và lecturer profile

**Phụ thuộc:** P2 cho bảng liên quan.

**API:** toàn bộ Auth & Accounts §1: register/login/refresh/logout/forgot/reset; `/users/me`, change-password; admin list/detail/patch/deactivate user.

**Công việc:** BCrypt; email không phân biệt hoa thường; self-register chỉ STUDENT/LECTURER; profile lecturer và slug duy nhất. Access JWT có subject UUID, role, issuer/audience/expiry được kiểm tra. Refresh token ngẫu nhiên lưu SHA-256, rotation atomic và phát hiện reuse thu hồi toàn bộ session; reset token 30 phút, một lần dùng. Logout/password change/reset/deactivate thu hồi refresh sessions; kiểm account active khi truy cập. Quy tắc đổi role cần bảo vệ lecturer đang có slot/booking, không để dữ liệu thành role sai.

**Tích hợp:** giữ cookie httpOnly của BFF, `expiresIn` giây, refresh response đủ ba trường. BFF phải điều phối refresh để nhiều request không cùng dùng lại refresh token đã rotate; không retry mù token cũ. Profile PATCH merge notificationPrefs, phân biệt field vắng mặt với department=null.

**Hoàn thành khi:** đăng nhập ba role bằng DB thật; register không cấp token; forgot luôn 202; token reset/refresh không dùng lại được; sửa profile và disable user tồn tại sau reload.

### P4 — Semester và timetable/import

**Phụ thuộc:** P3.

**API:** Semester §2; Schedule Import §4, CRUD block, batch self/admin, own/admin import history; các extension clear/imported, edit/aggregate nếu theo quyết định P0.

**Công việc:** semester bounds và activate transactional với một active duy nhất. Parse PDF tiếp tục ở browser. Backend nhận JSON, kiểm toàn batch trước ghi; 1–2000 rows, 1 MiB, tối đa 20 filename; map tên thứ tiếng Việt, chuẩn HH:mm, string cap, subject rỗng → NULL, derive title/locationType. REPLACE chỉ xóa AAO_IMPORT của owner/semester; MERGE và REPLACE đều dedup trong input và với key được giữ. Serialize import cùng owner/semester để hai REPLACE không xen kẽ.

Ghi history thành công cùng transaction. Auth/schema/size sai không tạo record; persistence failure rollback rồi có thể ghi FAILED bằng transaction riêng, mutation counts bằng 0. Không ghi FAILED vào transaction đang abort. Nếu lịch mới đè lên confirmed booking, phương án mặc định đề xuất là 422 trả conflict và giữ nguyên dữ liệu; không tự hủy booking.

**Tích hợp:** TimetableImport gửi semesterId UUID thật và nhận count/history từ server; Admin chọn owner UUID. Grid/Agenda nhận cùng ScheduleBlock[]; date label vẫn là nhãn.

**Hoàn thành khi:** import/clear/manual edit tồn tại sau reload; REPLACE giữ MANUAL; MERGE chạy lại không tăng dữ liệu; một dòng sai không làm thay đổi cả batch; student không import hộ người khác.

### P5 — Availability và sinh slot

**Phụ thuộc:** P4.

**API:** Availability §3; GET lecturer detail/directory có thể triển khai bước đầu ở đây.

**Công việc:** CRUD rule, BLOCK/ADD exception; validate lecturer role/owner, ngày trong semester, effectiveTo nullable, slot duration, meeting URL. Sinh concrete slots trong timezone trường, loại lịch dạy/BLOCK, thêm ADD. Sinh lại idempotent, chống overlap bằng exclusion. PATCH/DELETE chỉ ảnh hưởng tương lai chưa có booking, giữ historical IDs và dữ liệu waitlist/audit; xóa rule dùng FK SET NULL theo schema khi cần giữ slot.

BLOCK hoặc timetable mới chạm booking đã tồn tại cần báo conflict, không ghi dở dang. Xóa exception phải tính lại slot tương lai theo rule và lịch dạy. Thiết kế source exception và capacity theo mục 6.

**Hoàn thành khi:** rule 09:00–10:00 local, slot 30 phút sinh đúng hai slot UTC; hỗ trợ ngày 1–7; chạy lại không nhân đôi; rule/exception update không đổi giờ slot đã có booking.

### P6 — Slot discovery, conflict engine và public listing

**Phụ thuộc:** P4, P5.

**API:** `/lecturers`, `/lecturers/{id}`, `/lecturers/{id}/slots`, `/slots/{id}`, admin `/slots`, `/users/me/suggested-slots`, `/public/office-hours`; today widget extension.

**Công việc:** ConflictService dùng chung cho query và mutation: semester bounds, user active, lịch học của student, lịch dạy lecturer, confirmed booking và group membership, exception, trạng thái slot/offer. Chốt week ISO/from-to, giới hạn range và sort allowlist. Directory filter q/department/dayOfWeek/availableOnly; suggestions category đúng baseline. Public trả đúng bốn field, tuần địa phương, không có email/student/link meeting.

**Hiệu năng:** query batch/index/projection tránh N+1; đo trước khi cache. Invalidate theo availability/import/booking/waitlist khi thêm Redis; không cache kết quả cá nhân hóa dưới key chung.

**Hoàn thành khi:** student khác nhau nhận dữ liệu đúng lịch riêng; không hiện slot đã qua/ngoài semester theo quy tắc; list shape đúng; query lecturer/week đạt mục tiêu p95 < 300 ms ở dữ liệu pilot sau khi đo, không chỉ suy đoán.

### P7 — Booking lõi, meeting record và lịch sử

**Phụ thuộc:** P6; notification persistence tối thiểu được nối trong mốc này, delivery hoàn thiện ở P8.

**API:** Booking §5: create/list/detail/confirm/decline/cancel/reschedule/complete/no-show/PATCH meeting URL/meeting-record; timeline và read record extension.

**Công việc:** một state transition service, ownership rõ; list student gồm booking mình tham gia, lecturer chỉ slot mình, admin có filter. Request PENDING không chiếm slot. Confirm khóa user/slot, revalidate toàn bộ, confirm người thắng rồi auto-DECLINE đối thủ và ghi notification/timeline trong cùng transaction. Confirm đối thủ đã auto-decline trả 409 SLOT_ALREADY_CONFIRMED. Exclusion violation rollback trước khi xử lý tiếp.

Cancel áp notice period và audit actor; reschedule cùng lecturer bằng một transaction với lock order ổn định, target failure giữ nguyên booking cũ. Complete/no-show chỉ booking CONFIRMED đã qua endAt; meeting record không cho phép state/attended mâu thuẫn. Implement Idempotency-Key cho create; dedup record/history khi client retry.

**Hoàn thành khi:** không có double-confirm dưới concurrency; student không thể có hai confirmed booking trùng giờ qua hai lecturer; việc confirm/import đồng thời không làm lọt conflict; toàn bộ vòng đời tồn tại sau reload và không bypass quyền qua ID.

### P8 — Notifications, SSE, email và reminder

**Phụ thuộc:** P7.

**API:** Notifications §8, read/read-all, stream và polling `since`.

**Công việc:** map dotted DB/SSE type sang uppercase REST enum; render title/body theo Accept-Language en/vi, default en. Prefs chỉ điều khiển email, luôn giữ notification in-app. BFF proxy SSE dùng bearer phía server; forward stream trực tiếp, đóng connection khi client rời đi, heartbeat và reconnect. `since`/cursor đọc notification đã lưu bù phần bị lỡ.

Email gửi sau commit và có retry bền vững. **Đề xuất internal** `notification_deliveries` lưu channel, status, attempt count, nextAttemptAt, dedup key; scheduler claim từ DB để restart không mất mail hoặc gửi lặp vô hạn. Reminder có key duy nhất theo booking/recipient/reminder window, không nhắc booking đã hủy/reschedule. Việc truy cập stream vẫn kiểm quyền, không nhận userId bất kỳ từ client.

**Hoàn thành khi:** booking event tới đúng người, không lộ qua stream người khác; SMTP lỗi không hỏng booking và retry được; read state và prefs tồn tại sau reload.

**Mốc MVP:** sau P8 có thể vận hành luồng tài khoản → import → availability → request → confirm → họp/cancel/reschedule với thông báo thật. Dashboard cơ bản lấy từ các API đã có; aggregate riêng hoàn thiện ở P12.

### P9 — Waitlist và vòng đời offer

**Phụ thuộc:** P7, P8; dùng FCFS ban đầu và thay coordinator bằng P10.

**API:** Waitlist §6: join/list own/slot queue/lecturer aggregate/leave/accept/decline.

**Công việc:** WAITING/OFFERED/FULFILLED/EXPIRED/CANCELLED, position suy ra khi đọc. Join kiểm slot và user; khi slot được giải phóng, tạo một offer còn hạn duy nhất dưới slot lock. Accept kiểm lại TTL/conflict/capacity rồi tạo CONFIRMED và FULFILLED atomic, xử lý các PENDING cạnh tranh như confirm thường. Decline hoặc expiry giải phóng reservation và chọn người tiếp theo. Job nhiều instance không claim cùng entry; accept và expiry chạy đồng thời chỉ một kết quả thắng.

**Hoàn thành khi:** không ai nhận hai offer đồng thời cho cùng slot, accept lặp không tạo thêm booking, offer hết hạn không được nhận, người khác không confirm xuyên qua reservation.

### P10 — Allocation policy, audit và admin override

**Phụ thuộc:** P9.

**API:** Allocation §7: policies create/patch/activate; run-allocation Admin-only, override, event list/detail.

**Công việc:** pure `AllocationStrategy` cho FCFS/NEED/ROUND_ROBIN/HYBRID, tách scoring khỏi transaction/DB/notification. Input gồm seed và evaluatedAt cố định. NEED normalize 90 ngày, wait 168 giờ; weights đúng tên, không âm, tổng > 0; RR cap nguyên dương. Chọn winner bằng điểm chưa làm tròn, persisted score 4 chữ số như TS; port mulberry32/seededHash đúng 32-bit và comparator UUID đã chốt.

Một policy global active, activate transactional + unique partial. Coordinator lấy eligible candidates và lịch sử ở snapshot nhất quán, ghi run snapshot + mọi SELECTED/SKIPPED event + priorityScore + offer trong một transaction. RR hết người đủ điều kiện thì winner=null. Không tự dùng policy khác khi policy đang active không chọn được ai.

Override chỉ slot được giải phóng: kiểm conflict/capacity như thường, hủy outstanding offer, tạo/reuse waitlist entry, tạo CONFIRMED, ghi OVERRIDDEN có actor/reason; policy/score/seed NULL. Không âm thầm đẩy một booking CONFIRMED đang tồn tại khỏi slot. Dùng event booking sẵn có với nội dung admin reassignment theo baseline.

**Hoàn thành khi:** Java/TS khớp vector với cùng input/config/seed/now; đổi thứ tự input không đổi winner; replay còn đúng sau khi admin chỉnh config; đủ audit cho từng ứng viên; override bị loại khỏi metric policy mặc định.

### P11 — Group và recurring booking

**Phụ thuộc:** P7, P9, P10; capacity generation extension phải hoàn tất trước group.

**API:** Group §5.1 và Recurring §5.2.

**Công việc group:** email → existing STUDENT; báo unresolvedEmails toàn bộ, cấm duplicate/requester email, không auto tạo user. Requester + additional participants không vượt capacity; khóa slot và các user liên quan, kiểm lịch tất cả. Participant add/remove kiểm booking state/quyền, không cho group còn nhãn CONFIRMED nhưng danh sách người tham gia sai. Đề xuất requester hủy booking; participant khác dùng leave, tránh một người tham gia tự hủy lịch cả nhóm.

**Công việc recurring:** ngày/giờ địa phương, semester UUID; map từng tuần tới concrete slot, tạo parent + occurrences PENDING theo quy tắc ở P0. Trả series và occurrences từ DB; status ACTIVE/ENDED/CANCELLED được suy ra nhất quán. Cancel series chỉ hủy occurrence tương lai; không xóa lịch sử và vẫn chạy notification/allocation khi thực sự giải phóng slot. Recurring không tự bypass lecturer confirmation hoặc policy.

**Hoàn thành khi:** add participant đồng thời không vượt capacity; người tham gia cũng được bảo vệ khỏi booking chồng; hủy một occurrence không hủy parent; hủy series giữ occurrence quá khứ.

### P12 — Dashboard, analytics và research hoàn chỉnh

**Phụ thuộc:** P8, P10; P11 cần trước khi tính participant-level metric toàn hệ thống.

**API:** Admin Analytics §9, Research §7.1, dashboard/GET list extensions đã chốt ở P0.

**Dashboard/analytics:** overview theo role, today/upcoming/pending, weekly activity, advisor load, no-show, equity/Lorenz và policy comparison. Chốt status được tính, population gồm cả student không có slot, date range, group counting unit và timezone bucket. No-show rate đề xuất NO_SHOW/(COMPLETED+NO_SHOW); load theo số meeting/giờ, equity theo student access có tính membership, không trộn hai đơn vị.

Policy comparison phải ghi rõ là kết quả experiment/simulation trên cùng demand, không hiển thị kết quả các policy chưa chạy như thể là dữ liệu production. Trạng thái chưa có dữ liệu trả empty/null theo DTO đã chốt, không trả số mock.

**Research:** generator thực sự dùng numStudents/numLecturers/popularitySkew/arrivalPattern/seed; không giữ giới hạn cố định 60/12 của mock. Lưu dataset có version và cấu hình. Replay cùng demand cho 1–4 policy khác nhau theo request order; tạo experiment_groups và toàn bộ child results atomic. Snapshot config và algorithm version cho experiment để còn tái lập sau khi policy thay đổi; không chạy chung bảng booking production.

**Metrics:** Gini slots/student, distinct lecturer access/student, max/min trên population có access theo định nghĩa tham chiếu, % có ≥1 slot, utilization, time-to-fill, offer rejection/expiry, average wait, population wait variance. Ghi rõ zero-denominator behavior và đơn vị seconds/seconds²/%; time-to-fill phải tính từ timestamp giải phóng đến fill, không lấy một hằng số nhân wait time của mock. Export CSV/JSON có seed, dataset/config/version và sample size; giới hạn workload đồng bộ, chuyển job khi vượt ngưỡng đã định, không giữ HTTP transaction dài vô hạn.

**Hoàn thành khi:** aggregate khớp fixture nhỏ tính tay; experiment GET/reload/export giữ đúng group/policy order; cùng dataset/config/seed/version cho cùng kết quả; không khẳng định HYBRID luôn tốt hơn trước khi chạy nghiên cứu.

### P13 — Nối frontend toàn bộ và bàn giao chạy thử

**Phụ thuộc:** tiến hành từng phần từ P3; đóng mốc sau P12.

**Công việc:** chuyển toàn bộ business ID sang UUID string, bỏ numeric coercion/local ID generation; thêm BFF cho module mới hoặc server fetch phù hợp. Giữ JWT ở server, chuyển đủ ProblemDetail, forward Accept-Language/Idempotency-Key và response 204. Refresh qua `/api/auth/refresh` khi cần, vì refresh cookie hiện chỉ có path `/api/auth`.

Mọi submit hiển thị dữ liệu server, có pending/error/empty state; refetch/invalidate booking/slot/waitlist/summary sau mutation. Không hiển thị toast success trước khi API thành công. Bỏ hardcoded lecturer identity, chọn owner/slot/student bằng UUID, hỗ trợ 7 ngày trên availability/recurring. Avatar/local task/demo giữ đúng tính chất local và không giả làm dữ liệu server.

Public listing lỗi thật phải có trạng thái lỗi hoặc chế độ demo được bật rõ ràng; không âm thầm fallback mock trong pilot. README có biến môi trường, compose, migration/seed, tài khoản dev, ví dụ request, OpenAPI, backup/restore và cách chạy checks. Health/structured logs/metrics cho booking, allocation, delivery; không log secret/token hoặc meeting notes.

**Hoàn thành khi:** reload không mất thay đổi; các tài khoản nhìn đúng dữ liệu và quyền; không còn mock nghiệp vụ trong đường chạy thật; có thể dựng DB trống và chạy demo xuyên suốt theo hướng dẫn.

## 8. Ma trận frontend → backend cần phục vụ

| Route/component | API/module chính | Điểm cần tích hợp |
|---|---|---|
| login/register/forgot/reset, AuthProvider | Auth, `/users/me` | Cookie/BFF sẵn có; giữ response contract và xử lý refresh. |
| `/dashboard/profile` | GET/PATCH `/users/me`, change-password | Prefs từ DB; save thật; avatar hiện là lựa chọn local. |
| `/dashboard`, các widget | bookings, suggestions, slots today, summary/activity | Không dùng lecturer hardcode hoặc thống kê mock. |
| `/dashboard/lecturers`, `[id]/slots` | directory, slot query, POST bookings | UUID, filter/pagination, topic/participants, trạng thái request PENDING. |
| `/dashboard/bookings`, `[id]` | booking lifecycle, timeline, meeting record | Ownership, notice period, lỗi 409/422, data tồn tại sau reload. |
| `/dashboard/schedule`, TimetableImport/Grid/Agenda | timetable CRUD/batch/history | Client parse PDF; backend tính dedup/count; semester UUID. |
| `/dashboard/availability` | rules/exceptions/lecturer slot waitlist | Ngày 1–7, effectiveTo NULL, meeting URL, capacity khi bật group. |
| `/dashboard/notifications`, shell badge | notifications REST/SSE | Unread/read state, localization, reconnect. |
| `/dashboard/waitlist` | own waitlist, accept/decline/leave | Countdown từ server expiry; refetch khi hết hạn. |
| `/dashboard/bookings/recurring` | recurring CRUD, semesters, lecturers | Tạo từ slot thật, không tự dựng occurrence ở browser. |
| `/dashboard/admin/users` | user + semester CRUD/activate | UUID, inactive, backend ownership/role guard. |
| `/dashboard/admin/schedule` | import hộ user, aggregate busy blocks, slot search | Owner UUID, imported history phân trang, không nhầm instructor với owner. |
| `/dashboard/admin/allocation` | policies, events, override | Chọn slot/student thật; patch policy, không xóa fixed policy. |
| `/dashboard/admin/analytics` | advisor-load/no-show/equity/comparison | Thống nhất date range, population, đơn vị và nguồn metric. |
| `/dashboard/admin/research` | demand/list, experiments/list/detail/export | Không chạy simulator frontend thay backend khi bật dữ liệu thật. |
| `/public/office-hours` | public paginated listing | Không đưa dữ liệu private/link meeting; tuần theo timezone trường. |

## 9. Kiểm chứng dự kiến khi triển khai

Đây là tiêu chí cho các mốc code, chưa phải kết quả test đã chạy. Chọn kiểm chứng có giá trị cho nghiệp vụ; không viết test lặp lại getter/setter hay chỉ phản ánh implementation.

| Nhóm | Tình huống cần chứng minh |
|---|---|
| Migration/PostgreSQL | Migrate DB trống; upgrade; enum/JSON/array/range; trigger và exclusion thực sự hoạt động. Dùng PostgreSQL thật/Testcontainers cho constraint, không thay bằng H2. |
| Auth | Case-insensitive email, role injection, refresh rotation/reuse và concurrency, reset expired/reused, disable user, BFF contract. |
| Quyền | Student A không đọc/đổi booking/notification/schedule B; lecturer A không sửa rule/booking của B; SYSTEM không phải role đăng ký. |
| Batch | 1 và 2000 rows, >2000, >1 MiB kể cả transfer chunked; bad rowIndex; NULL subject dedup; REPLACE giữ MANUAL; concurrent imports; rollback không mất lịch cũ. |
| Slot/time | ISO week qua năm, CN, boundary semester, effectiveTo=NULL, UTC ↔ UTC+7, lịch liền kề không overlap, regenerate không phá booking. |
| Booking concurrency | Nhiều PENDING hợp lệ rồi confirm đồng thời: đúng một CONFIRMED, còn lại DECLINED/409 khi confirm; cùng student ở hai lecturer; group participant overlap; confirm đồng thời import. |
| Atomicity/state | Reschedule target lỗi giữ booking cũ; invalid transition; notice period; idempotent double-submit; complete/no-show trước giờ bị chặn. |
| Waitlist | Accept/expiry/decline/override tranh chấp; một offer/slot; không chọn lại entry hết hạn; accept không tạo booking trùng. |
| Allocation | Vector TS/Java, empty candidate, tied scores, UUID ordering, RR all capped, invalid weight, same seed/config/now, reorder invariance, replay snapshot. |
| Notification | Đúng recipient, no delivery before commit, retry sau restart, không gửi lặp reminder, prefs chỉ chặn email, reconnect đọc bù. |
| Research/analytics | Fixture tính tay; có student zero access; denominator=0; policy order/group identity; cùng seed/dataset/version; export; override exclusion. |
| Tích hợp | Đăng nhập → import → sinh slot → request/confirm → cancel/reschedule → offer/accept; reload; public không lộ dữ liệu; client nhận đủ chi tiết lỗi. |
| Hiệu năng | Đo p95 lecturer/week ở pilot, kiểm query plan/N+1; workload synthetic lớn là benchmark riêng, không tuyên bố đạt 10k lecturer/100k student khi chưa đo. |

## 10. Thứ tự làm và phạm vi mỗi đợt

```text
P0 → P1 → P2 → P3 → P4 → P5 → P6 → P7 → P8
                                      P7 + P8 → P9 → P10
                                      P7 + P9 + P10 → P11
                                      P8 + P10 (+ P11) → P12
P13 tích hợp theo từng mốc; đóng bàn giao sau khi các phần cần thiết hoàn tất.
```

| Đợt | Phạm vi | Kết quả có thể kiểm tra |
|---|---|---|
| 1 | P0–P2 | Contract, cấu trúc, error categories, migration/config/security skeleton. |
| 2 | P3 | Auth/profile/admin user dùng DB thật qua BFF. |
| 3 | P4–P5 | Semester, timetable và availability sinh slot từ dữ liệu thật. |
| 4 | P6–P7 | Discovery và booking an toàn đồng thời, meeting record/history. |
| 5 | P8 + phần dashboard cơ bản | MVP hoạt động với thông báo thật. |
| 6 | P9–P10 | Waitlist, bốn policy, offer/audit/override. |
| 7 | P11 | Group/recurring phục vụ đầy đủ màn hình tương ứng. |
| 8 | P12–P13 | Dashboard/analytics/research, tích hợp toàn bộ, bàn giao chạy thử. |

Mỗi đợt gồm migration/entity cần thiết → repository/query → DTO/validation/error categories → service/transaction/authorization → controller/OpenAPI → nối frontend liên quan → kiểm chứng theo rủi ro → cập nhật hướng dẫn. Không viết toàn bộ controller trước rồi mới bổ sung logic đúng đắn sau.

**Bước triển khai đầu tiên sau kế hoạch:** P0–P2, tập trung vào hợp đồng, sửa khung lỗi/security/config và migration nền. Sau đó P3 nối auth thật để các phần tiếp theo có danh tính và phân quyền đáng tin cậy.

Không đưa vào phạm vi: backend PDF/OCR pipeline hoặc staging queue, Google/OTP login, LMS/task management, video hosting, upload avatar, payment, room booking, SIS live sync, multi-university, department-scoped allocation policy. Các tính năng này cần yêu cầu riêng nếu muốn bổ sung.
