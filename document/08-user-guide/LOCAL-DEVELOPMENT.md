# Chạy backend OfficeHours tại local

Đã triển khai toàn bộ chức năng P0–P12 và tích hợp P13. Hướng dẫn demo đầy đủ, checks và giới hạn môi trường: [P13-INTEGRATION-HANDOFF.md](P13-INTEGRATION-HANDOFF.md). Các ghi chú P3–P10 bên dưới là lịch sử của từng mốc; trạng thái mới nhất ở HANDOFF/TASKS.

Cấu trúc backend đã đổi theo project mẫu người dùng: xem BACKEND-STRUCTURE.md. Controller/service/repository/entity/mapper nằm trực tiếp dưới package `eiu.officehours`; request và response tách riêng dưới dto.

## Cấu hình

Yêu cầu Java 17+, Maven và PostgreSQL 15+ có quyền tạo `citext`, `btree_gist`. Docker Compose là lựa chọn dựng môi trường dev. Code hiện giữ Spring Boot 4.1.1, target Java 17.

- Tham khảo `backend/.env.example`, điền biến vào `.env` local hoặc environment thật. Environment thật có ưu tiên cao hơn `.env`; loader giữ nguyên backslash trong đường dẫn Windows, không parse `.env` thành Java properties.
- JWT_SECRET_KEY tối thiểu 32 byte UTF-8. Thay bằng secret riêng, không dùng chuỗi ví dụ cho pilot.
- `DB_URL` phải trỏ database mới/trống cho lần đầu. Flyway không tự baseline database có sẵn; Hibernate chỉ validate. Không đổi sang ddl-auto update để bỏ qua lỗi migration.
- JWT cũ dùng `JWT_EXPIRATION_IN_MS` nay thay bằng `JWT_ACCESS_TTL=15m`; refresh `30d`, reset `30m`.
- `app.load-dotenv=false` tắt đọc file local, dùng cho test/container được cấu hình bằng environment.

## Chạy với Compose

Từ `backend/`, sau khi cấu hình `.env`:

```powershell
# Chỉ PostgreSQL/Redis/SMTP; chạy Java từ IDE hoặc Maven.
docker compose up -d postgres redis mailpit
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"

# Hoặc dựng cả backend trong Docker.
docker compose --profile app up --build
```

DB dev: localhost:5433/officehours; Redis: localhost:6380; SMTP: localhost:1025; Mailpit UI: localhost:8025.

Base API: http://localhost:8080/api/v1. Health: `/api/v1/actuator/health`, liveness/readiness dưới `/actuator/health/`. OpenAPI dev: `/api/v1/v3/api-docs`, Swagger `/api/v1/swagger`. OpenAPI mặc định tắt ngoài profile dev; actuator khác cần Admin.

## Seed dev tùy chọn

Chỉ profile dev, chỉ khi `DEV_SEED_ENABLED=true` và `DEV_SEED_PASSWORD` có ít nhất 12 ký tự. Tạo các account `student@officehours.test`, `lecturer@officehours.test`, `admin@officehours.test`, một lecturer profile và Fall 2026 khi chưa có semester. Không sửa password/role tài khoản đã tồn tại khi chạy lại; UUID giữ ổn định trong DB sau lần seed đầu. Các account này dùng được với API login P3.

## Chạy auth/profile qua frontend

- Cấu hình frontend `API_BASE_URL=http://localhost:8080/api/v1`; chạy frontend theo README hiện có sau khi dependencies đã được cài.
- Browser đăng nhập qua `/api/auth/login`, GET/PATCH `/api/auth/me` và POST `/api/auth/change-password`; JWT không trả về client JS. Đổi/reset mật khẩu sẽ yêu cầu đăng nhập lại.
- Reset email cần SMTP_HOST/SMTP_PORT/SMTP_FROM hợp lệ (dev Mailpit ở cổng 1025, inbox UI 8025). Integration test mock mail sender và kiểm link/token; chưa chạy gửi SMTP thực tế trong phiên P3.
- BFF refresh coalesce hiện giả định một Node process. Nếu triển khai nhiều worker/instance cần điều phối chung, không dựa vào global map riêng từng worker.
- P3 chưa chạy frontend build/typecheck/browser theo CODEX.md; phần backend đã được kiểm chứng riêng. Admin users UI và dashboard nghiệp vụ còn mock.

## Kiểm chứng

Unit tests không cần database và không đọc `.env`:

```powershell
mvn test
```

Integration tests chỉ bật khi khai báo `OFFICEHOURS_TEST_DB_URL`; phải là database cô lập có tên kết thúc `_test`. Không trỏ biến này vào database người dùng; bài kiểm tra chạy migration và tạo/xóa fixture của chính nó.

```powershell
docker compose -f compose.test.yaml up -d --wait
$env:OFFICEHOURS_TEST_DB_URL = 'jdbc:postgresql://localhost:25433/officehours_test'
$env:OFFICEHOURS_TEST_DB_USERNAME = 'officehours_test'
$env:OFFICEHOURS_TEST_DB_PASSWORD = 'officehours_test'
mvn test
docker compose -f compose.test.yaml down
```

Khi không dùng Docker, có thể cung cấp PostgreSQL test riêng với cùng ba biến. Test profile bỏ qua `.env`; startup test kiểm tra URL trước khi Flyway chạy. Không cần Postgres service production hoặc SMTP thật để kiểm tra nền tảng.

## Nguồn kỹ thuật đã đối chiếu

- [Spring Boot database initialization](https://docs.spring.io/spring-boot/how-to/data-initialization.html): Flyway starter và migration.
- [Spring Boot JSON](https://docs.spring.io/spring-boot/4.0/reference/features/json.html): Jackson 3; code dùng `tools.jackson.databind`.
- [Spring Security JWT](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html): Nimbus decoder và validator issuer/audience.
- [Next.js cookies](https://nextjs.org/docs/app/api-reference/functions/cookies), [Route Handlers](https://nextjs.org/docs/app/api-reference/file-conventions/route), [Proxy](https://nextjs.org/docs/app/api-reference/file-conventions/proxy): async cookies, ghi cookie trong route handler và optimistic navigation.

Kết quả chạy thực tế được ghi trong COMPLETED.md; Docker daemon không chạy trong phiên đầu nên chưa xác nhận build/run container end-to-end.

## P6: thử luồng discovery

1. Admin tạo/activate semester; lecturer tạo rule/ADD trong học kỳ (P5 tự sinh slot).
2. Student import lịch học thật; mở /dashboard/lecturers, lọc tên/khoa/ngày/availability, mở lịch tuần và chọn slot xem detail.
3. Dashboard student có suggestions/today; public /public/office-hours chỉ hiện tên/khoa/giờ. Admin /dashboard/admin/schedule có tab Office-hour slots theo semester/range/status.
4. API qua /api/v1; browser gọi /api/auth/office-hours allowlist bằng cookie httpOnly. Weekly from/to ISO date inclusive, tối đa 31 ngày; không dùng Number(UUID).
5. P7 đã nối POST /bookings và lifecycle thật (phần dưới); recurring/create group/analytics/waitlist vẫn theo mốc riêng.

Kiểm chứng backend P6 dùng PostgreSQL native riêng (metadata trong backend/target/foundation-pg-state.json), dotenv=false; script tạm target/run-p6-check.ps1 (-Focused chạy P6) dừng cluster trong finally. Không chạy mvn clean vì target chứa cluster test; không dùng DB trong .env. Frontend verification theo CODEX.md, hiện chưa chạy.

## P7: luồng booking thật

1. Student mở directory → slot detail → Request booking. Sau201 mới hiện Request sent; request PENDING chưa giữ chỗ. Mở booking qua UUID link.
2. Lecturer vào /dashboard/bookings lọc PENDING, mở detail hoặc bulk confirm/decline. First confirm thắng; đối thủ cùng slot auto-decline. Bulk là từng transaction, giao diện báo partial failures thật.
3. Student owner hoặc lecturer cancel trước start với notice cấu hình; Admin override trong notice cần reason. Env BOOKING_NOTICE_PERIOD=PT24H mặc định (Duration0..30days). Đổi lịch owner/same lecturer, notice cả old và target, tạo replacement pending, link timeline giữa hai booking.
4. Lecturer complete/no-show sau endAt, lưu meeting record khớp attendance và HTTPS meeting override. Timeline chỉ event thực tế. Pending/declined/cancelled không lộ meeting link; group participant chỉ xem, không tự hủy cả nhóm.
5. V12 tạo booking_events/idempotency, giữ V1–V11. Không sửa hoặc chạy lại SQL DDL thủ công; Flyway chạy trên DB được cấu hình khi backend start. Snapshot key trả nguyên kết quả create/reschedule khi retry, không tạo dữ liệu lặp.
6. P8 đã nối notifications/SSE và durable SMTP jobs (phần dưới). Allocation sau cancel/decline vẫn P9/P10; API booking200 chưa phải bằng chứng mail đã tới inbox.

Backend verification: target/run-p7-check.ps1 (-Focused chỉ BookingIntegrationTest), package77tests đạt, cluster riêng dừng finally. Không mvn clean, không dùng .env/DB thật cho tests. Frontend runtime vẫn chưa chạy theo CODEX.md.

## P8: notifications và mail

- /dashboard/notifications đọc dữ liệu thật, mark read/all sau204, badge đếm unread thật; /dashboard/profile preference chỉ điều khiển email. Tiếng Việt/Anh từ locale đang chọn; thời gian giờ trường. SSE nối /api/auth/office-hours/notifications/stream qua cookie, refresh/reconnect tự động; fallback và đối chiếu read state mỗi15s. Frontend runtime chưa chạy.
- Cấu hình SMTP hiện có cho dev/Mailpit. NOTIFICATION_JOBS_ENABLED=true mặc định bật worker5s/reminder60s, NOTIFICATION_EMAIL_LOCALE=en hoặcvi. App properties: batch-size20, max-attempts5, lease PT2M, retry-delay PT30S (exponential cap1h), reminder-lead PT24H. Không thay .env thật trong phiên này.
- V13 thêm notifications.sequence_no/dedup_key và notification_deliveries. Inspect status PENDING/PROCESSING/RETRY/SENT/SKIPPED/DEAD, attempts/next_attempt_at/lease_until/last_failure; không in/reset-token hoặc mail body. SENT là SMTP accepted, không chứng minh inbox delivery.
- Notification và job commit cùng booking; không tự gửi lịch sử P7 chưa có job. SMTP không giữ DB transaction, retry có thể duplicate nếu mất acknowledgment. DEAD/SKIPPED chưa có nút retry tay/retention job.
- Forgot password vẫn202 trung lập và one-time hash-only. Token tái tạo bằng HMAC từ reset UUID và JWT secret ổn định; outbox không chứa raw token. Rotate JWT secret làm pending reset jobs skip, phải yêu cầu link mới. Không lưu raw token vào log.
- Test profile tắt jobs, dùng fake JavaMailSender; target/run-p8-check.ps1 (-Focused chạy NotificationIntegrationTest) package101tests đạt trên PG riêng, rồi dừng cluster. Không mvn clean, không dùng DB .env. SMTP server thật/Docker/Next browser/process restart chưa kiểm chứng.
- Đã đối chiếu [Next.js Route Handlers/streaming](https://nextjs.org/docs/app/api-reference/file-conventions/route) vì node_modules/next/dist/docs không có.

## P9: hàng chờ và offer

1. Tạo semester/slot future từ P4/P5, studentA request và lecturer confirm. StudentB mở lịch tuần lecturer, chọn slot có nhãn Waitlist → Join waitlist; /dashboard/waitlist hiện vị trí thật. Join chỉ khi slot có tranh chấp; slot tự do dùng Request booking.
2. StudentA/lecturer cancel trước notice hợp lệ. Sau commit, scheduler5s sẽ offer người chờ sớm nhất còn đủ điều kiện. Instructor có thể mở Availability → Waitlist, chọn date range/semester và Offer next eligible student; Admin chọn lecturer trước. Không tự chọn người để bỏ qua queue.
3. StudentB nhận notification, mở own waitlist, accept → booking CONFIRMED hoặc decline/rời queue; offer tự hết hạn và chuyển người tiếp theo. Countdown là hiển thị, backend quyết định deadline. Offer stale409 cần reload, không bấm lại version cũ.
4. Env mẫu mới: WAITLIST_JOBS_ENABLED=true, WAITLIST_OFFER_TTL=PT15M (1m..24h), WAITLIST_BATCH_SIZE=20 (1..100), WAITLIST_MAX_ACTIVE_PER_SLOT=200 (1..200). Giữ NOTIFICATION_JOBS_ENABLED=true và SMTP dev để nhận mail; in-app notification không phụ thuộc SMTP. Không sửa .env thật trong phiên này.
5. Flyway V14 tự áp khi start backend trên DB được cấu hình: waitlist version/link/events/checkedAt/identity trigger. Không copy DDL docs để chạy lại migration. FIFO pilot chưa có4 policy/override/research events (P10).
6. Kiểm chứng: target/run-p9-check.ps1 (-Focused chỉ WaitlistIntegrationTest); package135tests đạt trên PG riêng, jobs test tắt, cluster dừng finally. Không mvn clean, không dùng DB .env. Frontend runtime/browser/BFF/SMTP network/Docker/process restart còn P13.

## P10: policy và audit

1. Backend start áp Flyway V15, seed4 fixed names nếu thiếu và chọn FCFS nếu chưa có active. Không copy DDL chạy lại. Không DELETE policy qua API; Admin sửa config/activate từ /dashboard/admin/allocation.
2. NEED {needWeight:1,waitTimeWeight:0}; HYBRID {needWeight:0.5,waitTimeWeight:0.3,fairnessWeight:0.2}; RR {maxPerWindow:1,windowDays:30}; FCFS {}. Config đúng keys/numeric0..100/total>0; RR integral cap1..100, window1..365. PATCH thay full config và điền defaults; missing field không có nghĩa giữ giá trị cũ.
3. Chọn semester, tìm slot thật và Select; Run active policy body seedoptional int32. Slot có OFFERED còn hạn trả lại run cũ, không extend; no-eligible có snapshot/reasons. Nhấn View trong history và Replay saved decision để kiểm snapshot, không sinh booking/offer mới.
4. Assign directly chọn student active từ API và reason, xác nhận trong UI. Chỉ free OPEN/published/future/no confirmed, current timetable/source/capacity vẫn kiểm. Outstanding offer bị CANCELLED/tăng version; target nhận confirmed booking với receipt link, lịch sử OVERRIDDEN ghi actor/reason. Retry cùng target/actor/reason replay booking; không dùng override để đẩy confirmed owner.
5. Jobs vẫn WAITLIST_JOBS_ENABLED và scan5s; no-eligible cooldown60s, new join đánh thức, manual run immediate. WAITING chưa giữ chỗ nên regular confirm có thể thắng trước offer commit. P12 research comparison/synthetic/metrics chưa có backend.
6. Verification target/run-p10-check.ps1 (-Focused: AllocationIntegrationTest,AllocationEngineTest), package170tests đạt. PostgreSQL18 riêng/jobs test tắt/dotenv=false/cluster dừng finally; không mvn clean hoặc dùng DB thật. Frontend TS vectors/build/typecheck/browser/BFF/SMTPnetwork/Docker/process restart chưa kiểm.
