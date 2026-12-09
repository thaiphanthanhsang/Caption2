# P13 — Tích hợp và bàn giao

Cập nhật13/11/2026 (các bằng chứng mốc26/10 được giữ bên dưới). Đã triển khai hết chức năng P0–P12, nối frontend/BFF và kiểm chứng P13 trong môi trường local cô lập. Không commit/push/deploy, không đọc/sửa backend/.env, không áp dụng migration vào database thật. Docker build/run đã đạt sau restart Windows13/11; xem PORTABLE-DEMO-CHECKLIST.md cho final evidence.

## Bằng chứng thực tế

| Kiểm tra | Kết quả |
|---|---|
| Backend Maven package | **205 tests**,0 failures/errors/skipped, executable JAR tạo thành công |
| PostgreSQL migration và mapping | Flyway V1–V18, Hibernate validate; cả database test đã có và database demo mới |
| P11 integration |19 tests: capacity/group/member/recurring/idempotency/privacy/races/rollback |
| P12 integration +metrics |11+5 tests: analytics cohort/group/override/offer versions, deterministic research/snapshots/replay/export/rollback, metric fixtures |
| Frontend TypeScript | `npx tsc --noEmit --incremental false` exit0 |
| Frontend production build | `npm run build` thành công, gồm các route group/recurring/research export |
| Java/TypeScript allocation | `npm run test:allocation` đạt cùng fixture backend;4policies,PRNG,UUID order,empty/capped queue,permutation,tiny weights |
| HTTP/BFF live | Cookie httpOnly; group retry không nhân booking; confirm/leave/privacy404; cancel→waitlist→allocation/replay→accept; recurring cancel; analytics permissions;4policy research/replay/JSON+CSV attachments |
| Refresh/SSE |3requests song song sau khi bỏ access cookie cùng refresh rotation; streaming BFF trả text/event-stream và nhận data |
| SMTP qua socket thật | Local fake SMTP receiver nhận3messages trong lần chạy đạt; không gửi ra hộp thư ngoài |
| Edge headless | Login qua form thật, vào dashboard; analytics/research/allocation/users nhận API200 và render main, không pageerror |
| Docker | Đã bổ sung13/11: Linux images build/run, seeds,4healthy services, full stop/up persistence và final browser/BFF smoke đạt |

Logs tạo ở backend/target: p12-check.log,frontend-build.log,frontend-typecheck.log,p13-smoke.log,p13-smoke-result.json,p13-backend.log,p13-frontend.log. Target là artifact local bị ignore; không đưa log chứa dữ liệu test vào Git. Các process demo/SMTP/Edge và PostgreSQL test đã dừng sau checks.

Lần full suite đầu vượt PostgreSQL max_connections do nhiều Spring contexts cache pool10connections. application-test.yaml đã đặt Hikari max3/minIdle0; chạy lại toàn bộ205tests đạt. Không thay pool production. Lần typecheck đầu chưa có generated next-env.d.ts nên thiếu Next image declarations; Next build sinh file đúng và typecheck sau build đạt, không đổi asset.

## Chạy ứng dụng local

1. Cấu hình PostgreSQL dev và SMTP (Mailpit hoặc nhà cung cấp thực tế) bằng backend/.env.example. Dùng database trống có quyền tạo citext/btree_gist cho lần đầu; Flyway tự migrate khi backend start, Hibernate chỉ validate.
2. JWT_SECRET_KEY tối thiểu32bytes và secret ổn định giữa restart. Cấu hình DB_URL/DB_USERNAME/DB_PASSWORD, FRONTEND_URL=http://localhost:3000, CORS_ALLOWED_ORIGINS cùng origin. Không dùng test secret/password cho deployment.
3. Trong backend chạy `mvn spring-boot:run "-Dspring-boot.run.profiles=dev"`. Seed dev là opt-in: DEV_SEED_ENABLED=true, DEV_SEED_PASSWORD>=12characters. Tạo admin@officehours.test,lecturer@officehours.test,student@officehours.test và Fall2026 nếu chưa có; không reset password tài khoản cũ. Nếu thời điểm demo ngoài semester này, Admin tạo/activate semester mới.
4. Frontend dùng API_BASE_URL=http://localhost:8080/api/v1 (biến server, không NEXT_PUBLIC). Trong frontend chạy `npm ci`, rồi `npm run dev`; browser vào http://localhost:3000/login. Production dùng `npm run build` rồi `npm start`, HTTPS để gửi secure cookies.
5. Backend health tại /api/v1/actuator/health; readiness thêm /readiness. Swagger chỉ dev: /api/v1/swagger; OpenAPI /api/v1/v3/api-docs. Xem LOCAL-DEVELOPMENT.md cho Compose và biến cấu hình chi tiết.

## Demo từng role

1. **Admin:** tạo/activate semester; quản lý users, lịch bận và nguồn availability; kiểm dashboard thật. Giữ ít nhất1Admin active. Tạo thêm Student qua register để thử group/waitlist; không nhập UUID demo dạng số.
2. **Lecturer:** import lịch dạy hoặc nhập manual; tạo rule trong semester, HH:mm giờ trường, slot length và capacity1..50; ADD/BLOCK theo ngày. Khi đổi lịch, slot generation bảo toàn lịch sử và chặn conflict. Đặt rule đủ xa (>24h) để thuận tiện thử cancel theo notice.
3. **Student:** import lịch học; directory→weekly slots→request individual hoặc thêm email Student khác cho group. Member thêm người trong capacity hoặc tự leave; owner muốn rời phải cancel cả booking. Lecturer confirm/decline, meeting link chỉ hiện khi đủ quyền/trạng thái.
4. **Recurring:** chọn lecturer/semester/weekday/exact interval có slots thật; API trả occurrence PENDING và skipped dates/reasons. Lecturer xác nhận từng occurrence. Cancel series chỉ future active và áp dụng notice toàn batch; reschedule giữ liên kết parent.
5. **Waitlist:** StudentB join slot đang tranh chấp; A/lecturer cancel booking theo notice. Jobs bật mặc định sẽ phân bổ; Admin có thể run-allocation thủ công. B nhận notification/SSE/mail, accept theo offerVersion trước expiry. Run detail/replay lưu config/input/seed; override Admin cần reason và không đẩy booking đã confirmed ra ngoài.
6. **Analytics/research:** Admin chọn range/filter; no-show denominator chỉ completed+no-show; equity gồm Student zero grants và loại override mặc định. Tạo saved synthetic dataset nhỏ (ví dụ20students,2lecturers,seed1337), chạy cả4policies cùng dataset/seed, xem metrics/config, verify replay và tải JSON/CSV. JSON gồm full inputs/trace; CSV là per-offer outcomes.

## Chạy lại checks có chủ đích

Backend từ backend/:

```powershell
docker compose -f compose.test.yaml up -d --wait
$env:OFFICEHOURS_TEST_DB_URL='jdbc:postgresql://127.0.0.1:25433/officehours_test'
$env:OFFICEHOURS_TEST_DB_USERNAME='officehours_test'
$env:OFFICEHOURS_TEST_DB_PASSWORD='officehours_test'
mvn -B -ntp package
```

Nếu IDE biên dịch nền cùng target, thêm `-DlastModGranularityMs=-2000000000` để buộc javac compile mới. Phiên này dùng PostgreSQL native18 do Docker không sẵn, metadata cluster tại target/foundation-pg-state.json; script test có guard resolved path và stop trong finally. Không mvn clean khi cluster nằm dưới target. Integration tests reset dữ liệu test; không bao giờ trỏ chúng vào DB dev/production.

Frontend từ frontend/ (API_BASE_URL trỏ backend local):

```powershell
$env:API_BASE_URL='http://localhost:8080/api/v1'
npm ci
npm run build
npx tsc --noEmit --incremental false
npm run test:allocation
```

Smoke harness từ backend/: `scripts/integration-smoke.cjs`. Cần PostgreSQL local đang chạy, role officehours_test/password officehours_test có CREATEDB, JAR package và frontend đã build. Harness tạo database mới officehours_e2e_<timestamp>_test; không dùng database có sẵn, không xóa fixture DB khi xong. Cần các cổng8089,3009,10259 trống:

```powershell
$env:OFFICEHOURS_SMOKE_PG_PORT='25433'
# Optional: override đường dẫn PostgreSQL bin nếu khác máy này.
$env:OFFICEHOURS_SMOKE_PG_BIN='C:/Program Files/PostgreSQL/18/bin'
node scripts/integration-smoke.cjs
```

Mặc định harness kiểm HTTP/BFF/SMTP. Để chạy browser phần Admin đã kiểm trong phiên này, cài Playwright riêng ở target (không đổi dependency app), đặt OFFICEHOURS_SMOKE_BROWSER_MODULE thành absolute path target/p13-browser/node_modules/playwright. Harness dùng Microsoft Edge headless ở đường dẫn Windows chuẩn; nếu máy không có Edge, bỏ biến để chạy HTTP-only. Các cookie/token/mail body chỉ ở RAM, không ghi vào result JSON. Process được dừng trong finally; người chạy quản lý lifecycle PostgreSQL riêng.

## Theo dõi và giới hạn đã biết

- Phạm vi browser là login/dashboard và4Admin pages đại diện; chưa tự động thao tác mọi form trên mọi browser/device. Backend integration và HTTP/BFF đã kiểm lifecycle nhóm/recurring/waitlist; không gọi đây là full browser coverage.
- SMTP accepted không chứng minh thư tới inbox thật. Chưa kiểm SMTP provider ngoài, TLS domain/cert và Docker runtime/deployment. Cần cấu hình thực tế trước pilot.
- BFF refresh coalescing chỉ trong1Node process. Nhiều worker cần shared coordination trước triển khai nhiều instance. WAITING chưa giữ chỗ; ordinary confirmation có thể thắng trước khi OFFERED được commit.
- Synchronous research có guard dataset<=100000edges, experiment<=200000potential candidate-policy evaluations. Mô hình có8weekly events/lecturer, bounded arrivals và response assumptions đã ghi ở P12; kết quả không phải causal evidence về môi trường thật. Analytics cap10000students/1000lecturers trả422 khi vượt.
- Notification outbox có lease/retry/DEAD; SMTP có thể duplicate khi mất acknowledgment, chưa có UI retry DEAD hoặc retention job. Theo dõi notification_deliveries status/attempts/next_attempt_at/lease_until/last_failure và health/readiness; không log reset tokens/mail body/JWT.
- Migrations V1–V18 đã áp dụng trong test và immutable. Thay schema sau này bằng migration mới; không sửa migration cũ hay bật ddl-auto update để bỏ qua checksum/schema errors. Không có code nghiệp vụ chưa triển khai trong checklist hiện tại; kiểm Docker vẫn được giữ unchecked trong TASKS.

## Cập nhật13/11/2026 — bản chạy trên máy mới

Root README đã thay hướng dẫn rời rạc bằng từng bước Docker/native, env/seed/accounts/demo/backup/restore. Root compose.yaml/SQL seed/research sample/setup/standalone frontend đã bổ sung; không dùng seed Java tối thiểu khi nạp SQL full demo. Native checks205tests và portable sample/standalone/BFF/browser3roles/backup restore đã đạt. Docker Desktop không khởi động được do WSL chưa cài; container build/run vẫn chưa xác nhận. Chi tiết mới nhất ở PORTABLE-DEMO-CHECKLIST.md; không dùng snapshot kiểm chứng26/10 để mô tả những checks13/11 chưa chạy (ví dụ SMTP ngoài).

## Docker final13/11/2026

Docker engine đã hoạt động, toàn bộ root stack build và healthy. Sửa Origin guard cho standalone/public APP_ORIGIN và UTC JVM trước PG JDBC.205tests đạt trên PostgreSQL Docker. Repeat seed/research, backup→restore, full stop/up,10accounts/BFF/privacy/reports/replay/export/refresh/SSE/Mailpit/Edge3roles đều đạt. Stack demo giữ chạy tại localhost:3000, test containers riêng đã down. Các ghi chú “Docker chưa kiểm” ở mốc cũ không còn là trạng thái hiện tại; chi tiết final trong PORTABLE-DEMO-CHECKLIST.md.
