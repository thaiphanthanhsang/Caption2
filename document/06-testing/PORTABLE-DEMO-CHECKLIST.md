# Hoàn thiện bản chạy trên máy mới — 13/11/2026

Yêu cầu: rà toàn bộ checklist, hoàn thiện chỗ thiếu, kết nối frontend, dữ liệu mẫu database và README gốc cho người mới.

- [x] Đối chiếu TASKS và source: chức năng P0–P12 đã có, còn thiếu bộ bàn giao chạy trọn ứng dụng và dữ liệu mẫu đầy đủ.
- [x] Thêm Compose gốc cho PostgreSQL/Mailpit/backend/frontend và seed demo sau Flyway.
- [x] Thêm env examples và setup PowerShell sinh secrets, không ghi đè cấu hình đã tồn tại.
- [x] Seed SQL atomic, guard database trống, BCrypt, ngày tương đối, chạy lại giữ dữ liệu; research sample bằng engine/API thật.
- [x] Kiểm seed trên database cô lập: counts, mật khẩu, idempotency, guard rollback, regeneration và HTTP/BFF.
- [x] Kiểm backend suite, frontend build/typecheck/vectors và smoke test cần thiết.
- [x] Docker build/run đã xác nhận sau user restart: engine29.7.2, Linux images build đạt,4dịch vụ healthy và2seed jobs exit0. BFF/browser/Mailpit/SSE/205tests/backup restore/restart persistence đạt; chi tiết cập nhật bên dưới.
- [x] README gốc: cài công cụ, cấu hình, chạy database/backend/frontend, seed, tài khoản, demo, stop/restart, backup/restore và xử lý lỗi.
- [x] Đồng bộ TASKS/HANDOFF/COMPLETED với kết quả cuối, không cam kết100% chất lượng bằng việc đánh dấu checklist.

## Bằng chứng13/11/2026

| Check | Kết quả |
|---|---|
| Maven package |205tests,0failures/errors/skipped, executable JAR thành công |
| Frontend | Production build (standalone), TypeScript và shared allocation vectors đạt |
| SQL sample | Atomic import +10users/373slots/10bookings/2members/2waitlist; tất cả10passwords login qua API |
| Seed safety | Nonempty database bị từ chối và rollback marker; repeated import giữ user edit/counts/UUIDs |
| Slot regeneration |3lecturers regenerate bằng API, tất cả373UUIDs ban đầu còn và không bị unpublished |
| Research |Dataset40students/3lecturers,4saved policy results, replay matches; chạy2lần không nhân experiment |
| Frontend/BFF | Real demo login+booking response200; standalone login JS bundle200 |
| Browser |Edge headless login +API200/render main/no pageerror: Admin research, Lecturer availability, Student recurring |
| Bootstrap/backup | create-local.sql chạy2lần đạt; pg_dump custom archive→pg_restore DB mới giữ10bookings |
| Config setup |Fixture riêng: root/backend/frontend files và secrets sinh đúng; chạy2lần giữ nội dung đã sửa; không truy cập .env thật |
| Production start | npm start wrapper standalone phục vụ login; không dùng next start với output standalone |
| Compose | Config validate, Linux images build/run và full stop/up đều đạt sau restart Windows |

Log/result local (ignored): backend/target/p12-check.log,portable-frontend-build.log,portable-demo-check.log,portable-demo-result.json,portable-bootstrap.log và portable-backup.dump. Test cluster PostgreSQL18 native, tất cả processes demo/Edge/PG đã dừng. Dữ liệu test lưu trong cluster riêng, không đụng database thật.

Lần full suite đầu có204pass và1error do Windows Application Control chặn btree_gist.dll; chạy lại cùng code/constraints đạt205/205. Không thay đổi chính sách bảo mật hay bỏ extension/constraints. Hai lượt kiểm seed: lượt đầu HTTP/native; lượt cuối thêm standalone assets, browser3roles, native bootstrap và backup/restore. Không tự coi một lượt kiểm HTTP là full browser coverage.

## Các file bàn giao

Lịch sử trước restart Windows (đã được giải quyết ở lần kiểm Docker cuối): Docker Desktop start không đưa engine lên hoạt động, desktop status quay về stopped. Kiểm optional features yêu cầu quyền Administrator; phiên hiện tại không có quyền đó. Không bật/tắt feature hệ điều hành, thay BIOS hoặc restart máy tự động. User cần lưu công việc và Restart Windows để hoàn tất thay đổi đang pending; nếu vẫn lỗi, kiểm Virtual Machine Platform theo README. Chưa build/run containers trong lần thử này và không chạy lại các checks nghiệp vụ đã đạt.

README.md gốc gồm hai cách cài/chạy, từng file cấu hình, migrations/seed, tài khoản/luồng demo, stop/restart, sao lưu/chuyển máy/restore, checks và troubleshooting. Root compose.yaml không dùng Redis vì hiện không có feature phụ thuộc Redis. backend/compose.yaml cũ vẫn giữ nguyên cho dev cũ; hai bộ không nên chạy đồng thời do shared host ports.

Dữ liệu mẫu không là Flyway migration: không tự nạp vào database thật. Root --profile demo là opt-in; migrations V1–V18 giữ nguyên. Seed SQL guard users/semesters trống, marker versioned, transaction/advisory lock và dates tương đối. Research lưu kết quả engine thật bằng authenticated API, không ghi kết quả/hash giả qua SQL. Các seeds dùng demo credentials công khai, không dùng cho production.

## Kiểm Docker cuối —13/11/2026 sau restart Windows

Không còn mục chưa hoàn thành trong phạm vi checklist hiện tại. User đã restart và mở Docker Desktop; engine29.7.2 chạy được. Root setup tạo .env với random secrets và frontend/.env.local; backend/.env có sẵn được giữ nguyên, không đọc/sửa. Không dùng database thật hoặc project mẫu.

| Check trên Docker thật | Kết quả |
|---|---|
| Fresh Linux image builds | Backend Maven/Temurin17 compile+package; frontend Node24 Next16.2.12 compile/typecheck/standalone build thành công |
| Migrations và health |18migrations V1–V18, Hibernate validate; PostgreSQL/backend/frontend/Mailpit healthy; demo-data và demo-research exit0 |
| Sample seed |10users/373slots/10bookings/2members/2waitlist;1experiment group/4results; repeated SQL/research jobs giữ counts |
| BFF/HTTP |10logins/httpOnly/no JWT response, group membership/privacy404, recurring3occurrences, waitlist, actual Admin reports/403 ProblemDetail,4policies |
| Research |Saved4policy replay matches; JSON+CSV streamed attachments đúng header/content |
| Refresh và SSE |3parallel requests sau xóa access cookie rotate refresh; SSE nhận data qua production Next container |
| Mailpit |Forgot-password202; durable job gửi SMTP tới Mailpit container và mailbox API có message mới; không in token/mail body |
| Browser |Edge headless: login forms thật, Admin research/Lecturer availability/Student recurring API200+render main, không pageerror |
| Origin guard |Public localhost origin POST thành công; foreign origin/different port/null đều403; helper kiểm HTTPS config và fallback Host |
| Regression |Maven package205tests,0failures/errors/skipped, PostgreSQL18 trong test Docker project riêng |
| Backup/restore |pg_dump custom archive trong container, copy về target, restore vào DB test khác giữ10bookings; chỉ DB test vừa tạo được drop sau kiểm |
| Restart persistence |Stop toàn stack, up lại;18migrations/10users/373slots/10bookings/4results giữ nguyên; chạy lại HTTP/browser/SSE/SMTP smoke đạt |

Hai lỗi portability đã sửa bằng code: Next standalone bind0.0.0.0 làm request.url origin khác browser, nay BFF kiểm APP_ORIGIN public hoặc Host thật (không tin forwarded-host); JVM Windows gửi alias Asia/Saigon bị PostgreSQL Linux từ chối, nay UtcTimeZoneInitializer chạy trước Flyway/JDBC. Không bỏ CSRF checks, timezone trường hoặc DB constraints.

Script tái lập: backend/scripts/verify-containers.cjs (Node24, stack demo đang chạy, sample password chưa đổi); OFFICEHOURS_SMOKE_BROWSER_MODULE trỏ Playwright đã cài nếu muốn Edge smoke. Script chỉ đọc business fixtures, tạo auth sessions và yêu cầu reset mail, không thay password/booking. Logs ignored trong backend/target: docker-up.log,docker-frontend-rebuild.log,docker-backend-rebuild.log,docker-tests.log,docker-smoke-final.log,docker-smoke-result.json,docker-persistence.log,docker-restart.log,docker-backup.dump.

Stack demo được **giữ chạy** để user vào http://localhost:3000/login, Mailpit8025, Swagger8080/api/v1/swagger. Test project officehours-test đã được down; root PostgreSQL volume được giữ. Không commit/push/deploy public. Việc hoàn thành checklist local không khẳng định0bugs ở mọi môi trường, SMTP inbox ngoài hay multi-instance production đã kiểm.
