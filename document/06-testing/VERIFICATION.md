# Kiểm chứng bàn giao — 19/11/2026

PASS = đã chạy và đạt; FAIL = đã chạy và thất bại; NOT VERIFIED = chưa xác minh; NOT APPLICABLE = không áp dụng. Không thay kết quả phiên này bằng báo cáo lịch sử. Không tắt tests hoặc sửa nghiệp vụ để làm PASS.

## Môi trường và baseline

Windows 11, Node 24.21.0, Java 21.0.12.1, Maven 3.10.0, PostgreSQL 18. Git ban đầu sạch. Docker CLI có nhưng Engine chưa chạy (named pipe không tồn tại). Tạo cluster PostgreSQL tạm tại thư mục TEMP riêng, bind 127.0.0.1:25439, database officehours_test và officehours_v2_test riêng; không chạm database local của nhóm. Cluster này chỉ dùng kiểm chứng và đã dừng sau kiểm thử.

Baseline trước sửa: V1 selected unit tests 16/16 PASS; V2 selected unit/boundary/error tests 20/20 PASS. Frontend chưa có dependencies: allocation test ban đầu thiếu TypeScript. Sau npm ci, allocation test FAIL do đường dẫn backend/src/test/resources cũ; đã sửa đường dẫn sang version1 và thêm kiểm tra fixtures V2 bằng nhau.

## Kết quả cuối

| Kiểm tra | Trạng thái | Bằng chứng / giới hạn |
|---|---|---|
| npm ci | PASS | Cài 645 packages từ package-lock, không đổi lockfile; npm báo 15 vulnerabilities: 12 moderate, 2 high, 1 critical |
| npm run build | PASS | Next build và tạo route output thành công |
| npx tsc --noEmit --incremental false | PASS | Exit 0 |
| npm run test:allocation | PASS | Four policies, PRNG, capped/empty, permutation/tiny weights; fixtures hai backend giống nhau |
| npm run lint | FAIL | 18 errors, 4 warnings; hooks set-state-in-effect và CommonJS/no-assign-module trong source hiện có |
| Frontend dev startup | PASS | Ready ở 3000; HTTP /login và /welcome đều 200 |
| Frontend production runtime | NOT VERIFIED | Build đạt; chưa chạy production server |
| V1 compilation và selected baseline tests | PASS | 16 selected tests đạt, main/test sources biên dịch |
| V1 full mvn package | FAIL | 214 tests: 18 thành công, 196 errors, 0 assertion failures, 0 skipped; startup lỗi extension |
| V2 reactor compilation và selected baseline tests | PASS | 20 selected tests đạt; domain/application/infrastructure/web biên dịch |
| V2 full mvn package | FAIL | Tổng 231 tests qua các modules: 30 thành công, 201 errors, 0 assertion failures, 0 skipped; web 221 tests/201 errors |
| PostgreSQL process/connectivity | PASS | Cluster tạm khởi động và tạo database test được |
| Flyway / schema initialization | FAIL | Windows Application Control chặn PostgreSQL citext.dll tại V1__extensions.sql ở cả hai backend |
| Backend application startup / REST / auth | NOT VERIFIED | Test context không khởi động được do extension bị chặn |
| Docker compose config (V1 và override V2) | PASS | config --quiet exit 0, không in resolved secrets |
| Docker image build/run | NOT VERIFIED | Docker Engine chưa chạy |
| Static API method/path comparison | PASS | 105/105 method/path giống nhau; có caveat confirm body/response/security |
| Migrations và allocation fixtures | PASS | V1–V19 và JSON fixtures giống nhau từng byte |
| Full HTTP/API contract compatibility | NOT VERIFIED | Chưa kiểm runtime body/status/error/CORS/auth cho toàn bộ routes |
| Frontend với V1/V2 và chuyển backend | NOT VERIFIED | Chưa có backend healthy; không thể kết luận integration PASS |
| Email / SSE / browser nghiệp vụ | NOT VERIFIED | Chưa kiểm do backend/SMTP không sẵn sàng |
| Clean installation toàn hệ thống | NOT VERIFIED | npm ci đã chạy; Maven dùng cache local, backend/Compose runtime chưa đạt |
| Dependencies upgrades | NOT APPLICABLE | Không nâng/hạ dependencies theo phạm vi yêu cầu |

Lỗi gốc PostgreSQL: `could not load library ... citext.dll: An Application Control policy has blocked this file.` Không bỏ extension/constraint hoặc sửa migration để né lỗi. Chạy lại trên PostgreSQL được hệ điều hành cho phép hoặc Docker Engine hoạt động. Full package chưa đạt nên không đánh dấu backend artifact/build hoàn chỉnh PASS. Npm audit và lint cần nhóm review riêng, không tự đổi UI/business logic/dependencies trong đợt tổ chức này.

## Lệnh tái kiểm thử

### Frontend — từ frontend/

```powershell
npm.cmd ci
npm.cmd run lint
npx.cmd tsc --noEmit --incremental false
npm.cmd run test:allocation
npm.cmd run build
npm.cmd run dev
```

### Version 1 — từ backend/version1/

Khi Docker Engine sẵn sàng, script có sẵn tạo một Compose test project ngẫu nhiên, DB tmpfs riêng và tự dừng project sau tests:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/test-backend.ps1
```

Hoặc dùng PostgreSQL test riêng (role phải tạo được citext/btree_gist), cấu hình URL/credentials trước khi chạy:

```powershell
$env:OFFICEHOURS_TEST_DB_URL='jdbc:postgresql://localhost:25433/officehours_test'
$env:OFFICEHOURS_TEST_DB_USERNAME='officehours_test'
$env:OFFICEHOURS_TEST_DB_PASSWORD='officehours_test'
.\mvnw.cmd -B -ntp package "-Dapp.load-dotenv=false"
```

URL trên là ví dụ database test đã tạo; không tự tạo bằng lệnh Maven. Có thể dùng `docker compose -f compose.test.yaml up -d --wait` để tạo DB test 25433, sau tests `docker compose -f compose.test.yaml down`. DB test tmpfs không dùng để lưu dữ liệu lâu dài.

### Version 2 — từ backend/version2/, sau khi dừng tests V1

```powershell
docker compose -f compose.test.yaml up -d --wait
$env:OFFICEHOURS_TEST_DB_URL='jdbc:postgresql://localhost:25434/officehours_v2_test'
$env:OFFICEHOURS_TEST_DB_USERNAME='officehours_test'
$env:OFFICEHOURS_TEST_DB_PASSWORD='officehours_test'
mvn -B -ntp package "-Dapp.load-dotenv=false"
docker compose -f compose.test.yaml down
```

Lưu exit code/kết quả Maven trước lệnh down. Native thay URL bằng database test đã tạo. Không dùng DB demo/dev/production: tests ghi và dọn dữ liệu. Trên Linux/macOS export các biến tương ứng, dùng ./mvnw hoặc mvn.

## Các bước integration còn phải xác minh

Trên môi trường DB hoạt động: Flyway → seed tổng hợp → V1 healthy 8080 → frontend login 3000 → student booking/lecturer confirm/admin research → email/SSE → dừng V1/kiểm tra 8080 trống → V2 cùng DB/JWT → thử cùng luồng và so response/error/auth → dừng V2 → chạy lại V1. Không đổi API_BASE_URL. Đối chiếu optional reason của confirm V2 và kiểm tra quyền lecturer trên cả hai. Ghi kết quả thật trước khi đánh dấu checklist hoàn tất.

## Kiểm tra tài liệu và đóng gói cuối

- PASS: 53 tài liệu Markdown được quét, không có relative file link bị thiếu. Kiểm tra này kiểm đích file, không xác nhận nội dung URL bên ngoài hoặc mọi anchor trong tài liệu cũ.
- PASS: setup trong thư mục TEMP mới tạo đủ bốn file, DB/JWT hai backend đồng nhất với root, secret đủ độ dài; chạy lại giữ nguyên hash.
- PASS: Maven Wrapper V1 chạy --version, Maven 3.9.16. Build thực tế trong phiên dùng Maven 3.10.0 toàn cục.
- PASS: package script tạo ZIP/manifest, CRC đạt, bộ lọc không để lọt .env thật, dump, node_modules, .next, target, caches. ZIP cuối nằm trong backups/, bị ignore và không tự lồng vào ZIP sau.
- PASS: Java main sources, package.json/package-lock/POM và binary tài liệu học thuật so baseline không đổi; .env và dump local vẫn nguyên hash sau bỏ theo dõi Git.
- PASS: git diff --check; không có lỗi whitespace. Kiểm signature private key/token phổ biến trong source hiện tại không phát hiện ứng viên; không thay thế review mọi secrets hoặc dữ liệu cá nhân trong báo cáo.
- Đã dừng Next dev server và PostgreSQL tạm. Log tests/build/lint giữ trong TEMP của phiên làm việc, không kèm secrets local vào bản nộp.
