# OfficeHours — bàn giao dự án CSE491

OfficeHours hỗ trợ sinh viên EIU tìm giờ tư vấn, đặt lịch cá nhân/nhóm/định kỳ và tham gia hàng chờ. Giảng viên quản lý lịch rảnh, lịch bận và buổi hẹn; quản trị viên quản lý tài khoản, học kỳ, phân bổ, analytics và nghiên cứu chính sách công bằng.

Repository có **một frontend, hai backend độc lập**, dùng cùng **port 8080**, API **http://localhost:8080/api/v1**, frontend **http://localhost:3000**. Chỉ chạy một backend tại một thời điểm. V1 là ứng dụng phân tầng một Maven module; V2 có Domain/Application/Infrastructure/Web. Theo thông tin nhóm cung cấp, V2 bổ sung theo yêu cầu giảng viên; tiêu chí chi tiết chưa có tài liệu xác nhận.

## Quick Start

Các lệnh PowerShell chạy từ thư mục chứa README này. Cách Docker cần Docker Desktop/Engine đang chạy, Linux containers; không cần Java/Node/PostgreSQL trên host.

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/setup.ps1
docker compose --profile demo up -d --build
docker compose --profile demo ps -a
```

Mở http://localhost:3000/login sau khi backend/frontend healthy. SQL seed tạo `admin@officehours.test`, `lecturer@officehours.test`, `student@officehours.test`, password demo **OfficeHours@2026**. Job `demo-data`/`demo-research` kết thúc `Exited (0)` là thành công. Mailpit: http://localhost:8025.

Chuyển từ V1 sang V2, giữ frontend và database:

```powershell
docker compose stop backend
docker compose -f compose.yaml -f compose.version2.yaml up -d --build --no-deps backend
```

Về V1:

```powershell
docker compose -f compose.yaml -f compose.version2.yaml stop backend
docker compose up -d --build --no-deps backend
```

Không đổi API URL frontend. Refresh trình duyệt; nếu JWT secret khác nhau hoặc phiên hết hạn, đăng nhập lại. **Docker runtime chưa được xác minh trong đợt này vì Engine chưa chạy**; xem [kết quả kiểm chứng](document/06-testing/VERIFICATION.md), không coi hướng dẫn là bằng chứng PASS.

## Mục lục

- [Kiến trúc và chức năng](#kiến-trúc-và-chức-năng)
- [Cấu trúc và công nghệ](#cấu-trúc-và-công-nghệ)
- [Cài đặt trực tiếp](#cài-đặt-trực-tiếp)
- [Chuyển backend và dừng dự án](#chuyển-backend-và-dừng-dự-án)
- [Cấu hình và địa chỉ](#cấu-hình-và-địa-chỉ)
- [Demo và kiểm thử](#demo-và-kiểm-thử)
- [Khắc phục lỗi](#khắc-phục-lỗi)
- [Tài liệu và bản nộp](#tài-liệu-và-bản-nộp)

## Kiến trúc và chức năng

| Vai trò | Chức năng có trong source |
|---|---|
| Student | Tìm giảng viên/slot, lịch học, booking cá nhân/nhóm/định kỳ, waitlist, thông báo, hồ sơ |
| Lecturer | Availability, ngoại lệ, timetable, xác nhận/từ chối booking, attendance/meeting record |
| Admin | Users, học kỳ, allocation policies/runs, analytics, research experiments/replay/export |

Authentication gồm đăng ký, đăng nhập, refresh, logout, đổi/quên/reset mật khẩu. Next.js BFF nhận request `/api/auth/*`, gọi Spring `/api/v1/*`, giữ JWT trong httpOnly cookies. Email qua SMTP/outbox; Mailpit là hộp thư local.

```mermaid
flowchart LR
  Browser[Trình duyệt :3000] --> FE[Next.js + BFF]
  FE --> Active[Backend đang chạy :8080 /api/v1]
  Choice[Chọn V1 hoặc V2; dừng bản cũ trước] -.-> Active
  Active --> DB[(PostgreSQL)]
  Active --> SMTP[SMTP / Mailpit]
```

[So sánh backend](document/10-version-comparison/VERSION_COMPARISON.md) giải thích khác biệt triển khai và giới hạn kiểm chứng API.

## Cấu trúc và công nghệ

```text
office-hours/
├── frontend/                 Next.js, cấu trúc app/components/lib giữ nguyên
├── backend/
│   ├── version1/             Spring Boot đơn module, Maven Wrapper
│   ├── version2/             domain/application/infrastructure/web
│   └── README.md
├── document/                 Tài liệu phân nhóm và mục lục
├── database/                 PostgreSQL bootstrap và seed tổng hợp
├── scripts/                  Setup, đóng gói, script lịch sử có ghi chú
├── compose.yaml              PostgreSQL, Mailpit, V1, frontend, seed
├── compose.version2.yaml      Override cùng service backend sang V2
└── .env.example              Mẫu cấu hình Compose
```

| Thành phần | Phiên bản từ repository | Công dụng |
|---|---|---|
| Next.js / React | 16.2.12 / 19.2.4 | UI và BFF |
| TypeScript / Tailwind | 5 / 4; chi tiết trong package-lock.json | Kiểu dữ liệu, giao diện |
| Spring Boot | 4.1.1 cả hai bản | REST, Security, JPA, Mail, Actuator |
| Java | Target 17; kiểm với JDK 21.0.12.1 | Backend |
| Maven | Wrapper V1; Maven 3.9+ cho V2 | Build độc lập |
| PostgreSQL | 18 trong Compose | JSONB, enum, citext, btree_gist |
| Flyway / Hibernate | Theo Spring Boot POM | Migration V1–V19, validate schema |
| springdoc | 3.1.1 | Swagger/OpenAPI profile dev |
| Node.js / npm | Node 24 trong Dockerfile | Frontend, seed research |
| Mailpit | v1.27 | SMTP 1025, inbox 8025 |

Next khai báo Node >=20.9.0; dùng Node 24 để đồng nhất Docker và dependencies khác. Đã kiểm Node 24.21.0. Hướng dẫn dùng **npm ci + package-lock.json**; giữ bun.lock lịch sử để nhóm xem xét, không trộn package managers. Không nâng/hạ dependencies trong đợt này.

## Cài đặt trực tiếp

### 1. Nhận source và chuẩn bị công cụ

Giải nén toàn bộ ZIP hoặc clone repository do nhóm cung cấp. Mở terminal tại thư mục chứa README này. Cài JDK 17+ (đã kiểm JDK 21), Maven 3.9+, Node 24/npm, PostgreSQL 18. Mailpit tùy chọn khi cần thử email. V1 có Wrapper nên không bắt buộc Maven toàn cục; V2 cần Maven.

```powershell
java -version
mvn --version
node --version
npm.cmd --version
psql --version
```

Linux/macOS thay npm.cmd/npx.cmd bằng npm/npx, Copy-Item bằng cp; V1 dùng `./mvnw` thay `.\mvnw.cmd`. Khi nhận ZIP có thể cần `chmod +x mvnw`.

### 2. Chuẩn bị PostgreSQL

Khởi động PostgreSQL. Từ root dự án, dùng superuser postgres:

```powershell
psql -h localhost -p 5432 -U postgres -d postgres -v demo_password=officehours_dev -f database/create-local.sql
```

Script tạo role officehours, DB officehours_demo và extensions; không đổi password role đã có. Chọn database mới nếu có dữ liệu không thuộc bộ demo. [Chi tiết, thứ tự migration/seed và sao lưu](database/README.md).

### 3. Tạo cấu hình local

Chỉ copy nếu file chưa tồn tại:

```powershell
if (!(Test-Path backend/version1/.env)) { Copy-Item backend/version1/.env.example backend/version1/.env }
if (!(Test-Path backend/version2/.env)) { Copy-Item backend/version2/.env.example backend/version2/.env }
if (!(Test-Path frontend/.env.local)) { Copy-Item frontend/.env.example frontend/.env.local }
```

Trong **cả hai** backend `.env`, đặt:

```dotenv
SPRING_PROFILES_ACTIVE=dev
DB_URL=jdbc:postgresql://localhost:5432/officehours_demo
DB_USERNAME=officehours
DB_PASSWORD=officehours_dev
JWT_SECRET_KEY=REPLACE_WITH_RANDOM_SECRET_AT_LEAST_32_BYTES
CORS_ALLOWED_ORIGINS=http://localhost:3000
FRONTEND_URL=http://localhost:3000
DEV_SEED_ENABLED=false
```

Sinh secret bằng `[Guid]::NewGuid().ToString('N') + [Guid]::NewGuid().ToString('N')`; dùng cùng giá trị cho hai backend, không dùng placeholder. Giữ DEV_SEED_ENABLED=false khi dùng SQL demo. Hai backend có bộ đọc `.env` riêng đăng ký qua spring.factories; **chạy từ thư mục phiên bản tương ứng**. Environment/IDE có ưu tiên cao hơn `.env`.

Frontend `.env.local`:

```dotenv
API_BASE_URL=http://localhost:8080/api/v1
APP_ORIGIN=http://localhost:3000
```

Không dùng `NEXT_PUBLIC_API_BASE_URL`. Nếu máy từng dùng sandbox cũ, bỏ `BOOKING_API_BASE_URL` khỏi environment/IDE: override này chỉ dành cho confirm cũ, không dùng trong mô hình một backend.

### 4. Chạy Version 1 — terminal A

Từ root:

```powershell
cd backend/version1
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Đợi `Started OfficeHoursApplication`. Terminal B tại root:

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/actuator/health/readiness
psql -h localhost -p 5432 -U officehours -d officehours_demo -v ON_ERROR_STOP=1 -f database/demo-data.sql
node database/seed-research.mjs
```

Readiness phải UP. Flyway tự chạy trước seed, không import từng migration bằng tay. Research seed tùy chọn, gọi API với tài khoản admin demo. SQL seed có guard, chạy lại giữ thao tác cũ.

Để build JAR V1: chuẩn bị database test riêng theo [kiểm thử](document/06-testing/VERIFICATION.md), từ backend/version1 chạy `.\mvnw.cmd -B -ntp package`, rồi `java -jar target/OfficeHours-0.0.1-SNAPSHOT.jar`. `package` chạy tests; không coi việc chỉ biên dịch là đã đạt toàn bộ kiểm thử.

### 5. Chạy frontend — terminal C

Từ root:

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Mở http://localhost:3000/login khi Next báo Ready. Production: dừng dev bằng Ctrl+C, `npm.cmd run build`, `npm.cmd start`. Sửa `.env.local` cần restart frontend; chuyển backend không cần sửa file này.

## Chuyển backend và dừng dự án

1. Ctrl+C terminal backend cũ. Kiểm tra `Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue` không còn listener (Linux/macOS dùng `lsof -i :8080` nếu có).
2. Build V2 với database **test riêng** như [hướng dẫn](document/06-testing/VERIFICATION.md), rồi chạy từ root phiên bản:

```powershell
cd backend/version2
mvn -B -ntp package
java -jar web/target/officehours-v2.jar
```

3. Dùng cùng DB demo và JWT trong `.env`, kiểm tra readiness URL cũ, refresh frontend, đăng nhập lại khi cần. Không đổi API URL.
4. Về V1: Ctrl+C V2, kiểm tra port, chạy JAR V1 từ backend/version1.

Hai bộ 19 migrations giống nhau từng byte; Flyway validate lịch sử trước khi dùng database chung. Kiểm chứng chuyển phiên bản thực tế còn giới hạn môi trường, xem báo cáo.

Dừng native: Ctrl+C frontend/backend, dừng database/Mailpit riêng nếu muốn. Khởi động lại: database → một backend → frontend, không cần seed lại. Docker: `docker compose --profile demo stop` giữ volume; **không dùng down -v** nếu cần dữ liệu. Khởi động V2 lại dùng cả `-f compose.yaml -f compose.version2.yaml`.

## Cấu hình và địa chỉ

[Bảng toàn bộ biến môi trường](document/08-user-guide/ENVIRONMENT.md). Setup tạo root `.env` với secrets ngẫu nhiên, hai backend `.env` trỏ Docker **5434**, frontend `.env.local`; giữ nguyên file đã có. Native dùng **5432** nên cần chỉnh URL/password tương ứng. Root `.env` chỉ dành cho Compose, Spring không tìm từ thư mục cha.

| URL/port | Công dụng |
|---|---|
| http://localhost:3000 | Frontend chung |
| http://localhost:8080/api/v1 | Backend V1 hoặc V2 đang chạy |
| http://localhost:8080/api/v1/swagger | Swagger profile dev |
| http://localhost:8080/api/v1/v3/api-docs | OpenAPI profile dev |
| http://localhost:8080/api/v1/actuator/health/readiness | Readiness và DB |
| localhost:5434 | DB root Compose; nội bộ container 5432 |
| localhost:5432 | PostgreSQL native mặc định |
| localhost:1025 / http://localhost:8025 | Mailpit SMTP / inbox |

## Demo và kiểm thử

SQL tạo 10 users tổng hợp: admin, lecturer/lecturer2/lecturer3, student/student2…student6 @officehours.test, password demo ở Quick Start. Ngày tính theo tuần import Asia/Ho_Chi_Minh; xem tuần kế tiếp để thấy appointments. Không dùng tài khoản demo cho triển khai thật.

Luồng thử: admin xem học kỳ/policies → lecturer xem availability → student yêu cầu slot → lecturer confirm/decline → student xem trạng thái/thông báo. Group ở lecturer2; recurring ở student6; admin chạy research/replay/export. Forgot password cần SMTP; thiếu SMTP thì mail retry trong outbox, login vẫn hoạt động.

Frontend: `npm.cmd run lint`, `npx.cmd tsc --noEmit --incremental false`, `npm.cmd run test:allocation`, `npm.cmd run build`. Backend: Maven package với database test riêng. [Kết quả thực chạy](document/06-testing/VERIFICATION.md) phân biệt PASS/FAIL/NOT VERIFIED. Các nhật ký cũ không thay thế kết quả hiện tại.

## Khắc phục lỗi

| Triệu chứng | Kiểm tra và xử lý |
|---|---|
| Port 8080 occupied | Dừng backend/container cũ, kiểm tra listener; không đổi port V2. |
| DB connection/password lỗi | Kiểm tra PostgreSQL, DB_URL 5432 native/5434 Docker, credentials và environment/IDE override. |
| Flyway checksum/schema lỗi | Xác nhận đúng DB và đủ V1–V19; không sửa migration đã chạy hoặc clean/repair tùy tiện. |
| DB_URL/JWT không resolve | Đúng working directory, tên .env, secret >=32 bytes; kiểm tra biến process. |
| BFF 502 | Backend readiness, API_BASE_URL có /api/v1; Docker dùng backend hostname thay localhost. |
| CORS/Origin 403 | APP_ORIGIN/CORS_ALLOWED_ORIGINS/FRONTEND_URL cùng localhost:3000. |
| 401 khi chuyển backend | Đồng nhất JWT issuer/audience/secret và DB, thử đăng nhập lại. |
| Không có mail reset | SMTP_HOST/PORT, Mailpit, outbox; readiness UP không chứng minh SMTP hoạt động. |
| Build cần tải font | Kiểm tra Internet/proxy, không xóa lockfile hoặc nâng dependency để bỏ lỗi. |
| Docker pipe/Engine lỗi | Mở Docker Desktop Linux containers, đợi Engine; hoặc chạy native. |
| Windows chặn citext.dll | Dùng PostgreSQL được hệ điều hành cho phép hoặc Docker; không bỏ extension/constraint. |
| PowerShell chặn npm.ps1 | Dùng npm.cmd/npx.cmd. |

## Tài liệu và bản nộp

[Mục lục đầy đủ](document/README.md) · [Backend](backend/README.md) · [API](document/04-api-documentation/API-MATRIX.md) · [So sánh](document/10-version-comparison/VERSION_COMPARISON.md) · [Báo cáo thay đổi](document/09-final-report/CHANGE_REPORT.md) · [Checklist](document/09-final-report/SUBMISSION_CHECKLIST.md) · [Đóng gói ZIP](scripts/README.md).

Báo cáo học thuật và bảng phân công gốc được giữ nội dung. Thông tin thành viên xem tài liệu gốc; không suy diễn MSSV/đóng góp từ tên file. Kế hoạch/prototype/nhật ký cũ là tài liệu lịch sử; README này là hướng dẫn vận hành hiện tại.

Root .env và backup dump từng được Git theo dõi; đã bỏ khỏi index, giữ local. Nhóm cần thay credentials từng commit và kiểm tra quyền truy cập lịch sử; không rewrite lịch sử trong đợt này. npm ci báo vulnerabilities, dependencies chưa được nâng. Lint và môi trường PostgreSQL còn lỗi trong báo cáo; **chưa xác nhận sẵn sàng nộp hoàn toàn**.
