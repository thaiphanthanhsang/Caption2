# Báo cáo thay đổi và đánh giá bản nộp

Ngày: 19/11/2026. Phạm vi: tổ chức, cấu hình, tài liệu, kiểm chứng; không thiết kế lại hệ thống.

## 1. Executive summary

Đã giữ hai backend độc lập và frontend chung, chuẩn hóa V2 về port/origin chung, sửa Compose/setup/test fixture paths, tập trung tài liệu và bổ sung hướng dẫn tiếng Việt, so sánh source, bảng environment, kiểm chứng, checklist và script ZIP. Chưa xác nhận sẵn sàng nộp hoàn toàn: lint còn lỗi; full backend package bị Windows Application Control chặn citext.dll; Docker Engine chưa chạy nên HTTP integration/chuyển bản chưa được chứng minh.

## 2. Cấu trúc ban đầu

Root đã có frontend/, backend/version1/, backend/version2/, database/, document/, scripts/, compose.yaml, backups/. Tuy nhiên README vẫn mô tả root là version1 và backend/src; Compose build ./backend không có pom/Dockerfile; V2 mặc định 8081/3002; tài liệu nằm lẫn document và frontend/docs, báo cáo PDF/DOCX/TimeTable nằm ở frontend root. Root .env, backup dump và Python bytecode được Git theo dõi. Git status ban đầu sạch.

## 3. Cấu trúc cuối

Source frontend và package/modules của hai backend giữ nguyên. document chia 01-requirements đến 10-version-comparison theo tài liệu thực có. Database runtime migrations giữ trong classpath từng backend. Scripts sandbox cũ chuyển scripts/legacy-version2 và ghi rõ không dùng cho demo chung. [Cây thư mục và cách chạy](../../README.md).

## 4. Files created

- `backend/README.md`
- `backend/version2/.dockerignore`
- `backend/version2/.env.example`
- `compose.version2.yaml`
- `database/README.md`
- `document/04-api-documentation/API_COMPATIBILITY.md`
- `document/06-testing/VERIFICATION.md`
- `document/08-user-guide/ENVIRONMENT.md`
- `document/10-version-comparison/VERSION_COMPARISON.md`
- `scripts/README.md`
- `scripts/package-submission.ps1`
- `document/09-final-report/CHANGE_REPORT.md` (báo cáo này).
- `document/09-final-report/SUBMISSION_CHECKLIST.md`.

## 5. Files modified

- `.gitignore`
- `README.md`
- `backend/version1/README.md`
- `backend/version2/Dockerfile`
- `backend/version2/README.md`
- `backend/version2/web/src/main/resources/META-INF/spring.factories`
- `backend/version2/web/src/main/resources/application.yaml`
- `backend/version2/web/src/test/java/eiu/officehours/FoundationIntegrationTest.java`
- `compose.yaml`
- `document/README.md`
- `frontend/AGENTS.md`
- `frontend/CODEX.md`
- `frontend/README.md`
- `frontend/scripts/verify-allocation-vectors.cjs`
- `scripts/setup.ps1`

Lý do cấu hình/source hỗ trợ được sửa:

- compose.yaml: build context V1 đúng thư mục; compose.version2.yaml thay build context cùng service, không thêm service backend chạy đồng thời.
- V2 Dockerfile: COPY từ root phiên bản, sửa đường dẫn artifact và EXPOSE 8080; .dockerignore loại local/generated khỏi context.
- V2 application.yaml: 8081 → 8080; CORS/frontend origin 3002 → 3000 theo yêu cầu dùng chung frontend. FoundationIntegrationTest đổi expected origin tương ứng, không xóa assertion.
- V2 spring.factories: đăng ký LocalEnvironmentPostProcessor đã tồn tại để .env local thực sự được nạp; giữ initializer UTC.
- scripts/setup.ps1: tạo cấu hình cho cả backend/version1 và backend/version2 từ examples; giữ file đã có.
- frontend/scripts/verify-allocation-vectors.cjs: sửa đường dẫn fixture cũ, so sánh thêm fixture V2, giữ test allocation thực tế.
- frontend/AGENTS.md và CODEX.md: đổi tham chiếu design document sau di chuyển; các doc generator chỉ sửa comment đường dẫn.
- README/index/liên kết tài liệu: sửa tham chiếu theo vị trí mới; giữ nội dung báo cáo học thuật gốc. Không thay Java business source, API implementations hoặc UI.

## 6–7. Files moved / renamed

Không đổi tên class/package/module. Bảng đầy đủ đường dẫn cũ → mới:

| Cũ | Mới |
|---|---|
| `backend/version2/scripts/export-showcase-accounts.cjs` | `scripts/legacy-version2/export-showcase-accounts.cjs` |
| `backend/version2/scripts/verify-booking-v2.cjs` | `scripts/legacy-version2/verify-booking-v2.cjs` |
| `backend/version2/scripts/verify-containers.cjs` | `scripts/legacy-version2/verify-containers.cjs` |
| `backend/version2/scripts/verify-portability.cjs` | `scripts/legacy-version2/verify-portability.cjs` |
| `backend/version2/scripts/verify-showcase-ui.cjs` | `scripts/legacy-version2/verify-showcase-ui.cjs` |
| `backend/version2/scripts/verify-showcase.cjs` | `scripts/legacy-version2/verify-showcase.cjs` |
| `document/API-MATRIX.md` | `document/04-api-documentation/API-MATRIX.md` |
| `document/BACKEND-IMPLEMENTATION-PLAN-VI.md` | `document/07-project-management/BACKEND-IMPLEMENTATION-PLAN-VI.md` |
| `document/BACKEND-STRUCTURE.md` | `document/02-system-design/BACKEND-STRUCTURE.md` |
| `document/CODE-REVIEW-AND-LEARNING.md` | `document/02-system-design/CODE-REVIEW-AND-LEARNING.md` |
| `document/COMPLETED.md` | `document/07-project-management/COMPLETED.md` |
| `document/DECISIONS.md` | `document/02-system-design/DECISIONS.md` |
| `document/ERROR-CATALOG.md` | `document/04-api-documentation/ERROR-CATALOG.md` |
| `document/HANDOFF.md` | `document/08-user-guide/HANDOFF.md` |
| `document/LOCAL-DEVELOPMENT.md` | `document/08-user-guide/LOCAL-DEVELOPMENT.md` |
| `document/P10-ALLOCATION-VECTORS.md` | `document/06-testing/P10-ALLOCATION-VECTORS.md` |
| `document/P10-ALLOCATION.md` | `document/06-testing/P10-ALLOCATION.md` |
| `document/P11-GROUP-RECURRING.md` | `document/06-testing/P11-GROUP-RECURRING.md` |
| `document/P12-ANALYTICS-RESEARCH.md` | `document/06-testing/P12-ANALYTICS-RESEARCH.md` |
| `document/P13-INTEGRATION-HANDOFF.md` | `document/08-user-guide/P13-INTEGRATION-HANDOFF.md` |
| `document/P4-SEMESTER-TIMETABLE.md` | `document/06-testing/P4-SEMESTER-TIMETABLE.md` |
| `document/P5-AVAILABILITY.md` | `document/06-testing/P5-AVAILABILITY.md` |
| `document/P6-DISCOVERY-CONFLICT.md` | `document/06-testing/P6-DISCOVERY-CONFLICT.md` |
| `document/P7-BOOKING.md` | `document/06-testing/P7-BOOKING.md` |
| `document/P8-NOTIFICATIONS.md` | `document/06-testing/P8-NOTIFICATIONS.md` |
| `document/P9-WAITLIST.md` | `document/06-testing/P9-WAITLIST.md` |
| `document/PORTABLE-DEMO-CHECKLIST.md` | `document/06-testing/PORTABLE-DEMO-CHECKLIST.md` |
| `document/Phân task OfficeHours.html` | `document/07-project-management/Phân task OfficeHours.html` |
| `document/REMAINING-IMPLEMENTATION.md` | `document/07-project-management/REMAINING-IMPLEMENTATION.md` |
| `document/REORGANIZATION.md` | `document/07-project-management/REORGANIZATION.md` |
| `document/TASKS.md` | `document/07-project-management/TASKS.md` |
| `frontend/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx` | `document/09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx` |
| `frontend/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).pdf` | `document/09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).pdf` |
| `frontend/Pages.txt` | `document/05-ui-ux-design/Pages.txt` |
| `frontend/TimeTable.pdf` | `document/05-ui-ux-design/TimeTable.pdf` |
| `frontend/docker-flow-guide.html` | `document/08-user-guide/docker-flow-guide.html` |
| `frontend/docs/BACKEND-API-GUIDE-VI.md` | `document/04-api-documentation/BACKEND-API-GUIDE-VI.md` |
| `frontend/docs/CAPSTONE-REPORT-GUIDE.md` | `document/09-final-report/CAPSTONE-REPORT-GUIDE.md` |
| `frontend/docs/DB-SCHEMA-PROTOTYPE.md` | `document/03-database-design/DB-SCHEMA-PROTOTYPE.md` |
| `frontend/docs/DB-Schema-Tables.docx` | `document/03-database-design/DB-Schema-Tables.docx` |
| `frontend/docs/DESIGN.md` | `document/05-ui-ux-design/DESIGN.md` |
| `frontend/docs/SHADCN-REFACTOR-PLAN.md` | `document/05-ui-ux-design/SHADCN-REFACTOR-PLAN.md` |
| `frontend/docs/UI-UX-ROUTE-AUDIT.md` | `document/05-ui-ux-design/UI-UX-ROUTE-AUDIT.md` |
| `frontend/docs/UI-UX-UPGRADE-ROADMAP.md` | `document/05-ui-ux-design/UI-UX-UPGRADE-ROADMAP.md` |
| `frontend/docs/allocate-engine.md` | `document/02-system-design/allocate-engine.md` |
| `frontend/docs/audits/dashboard/01-student-dashboard.png` | `document/05-ui-ux-design/audits/dashboard/01-student-dashboard.png` |
| `frontend/docs/capstone-api-endpoints.md` | `document/04-api-documentation/capstone-api-endpoints.md` |
| `frontend/docs/capstone-db-schema.md` | `document/03-database-design/capstone-db-schema.md` |
| `frontend/docs/capstone-officehours-plan.md` | `document/01-requirements/capstone-officehours-plan.md` |
| `frontend/docs/db-schema.drawio` | `document/03-database-design/db-schema.drawio` |
| `frontend/docs/tools/build_schema_docs.py` | `document/03-database-design/tools/build_schema_docs.py` |
| `frontend/docs/tools/schema_data.py` | `document/03-database-design/tools/schema_data.py` |
| `frontend/landing].png` | `document/05-ui-ux-design/landing].png` |

Các file PDF/DOCX/PNG/drawio đã di chuyển được so SHA-256 với baseline và giống từng byte. File Markdown được cập nhật relative links khi cần, không viết lại yêu cầu/báo cáo của nhóm.

## 8. Files deleted and reasons

- `frontend/docs/tools/__pycache__/schema_data.cpython-314.pyc`: bytecode Python có thể tái tạo, không phải source, đã xóa khỏi Git/disk.
- `.env` và `backups/before-directory-move.dump`: **chỉ bỏ theo dõi Git (`git rm --cached`)**, không xóa local; kiểm SHA-256 xác nhận giữ nguyên. Đây là thay đổi staged có chủ đích, chưa commit.
- Dọn thư mục rỗng còn lại sau di chuyển tại frontend/docs và backend/version2/scripts. Không xóa database, build outputs local hay dependencies chỉ để nộp; loại chúng khỏi ZIP.

## 9. Giữ lại để nhóm review

- bun.lock: giữ vì lịch sử package manager chưa rõ; tài liệu dùng npm/package-lock.
- frontend/public preview HTML và template SVG, mock-data, HELP.md, IDE/local env: không đủ bằng chứng để xóa; local generated/IDE được loại khỏi bản nộp.
- scripts/legacy-version2: giữ nguyên sáu script sandbox; đường dẫn/cổng/database assumptions cũ, không được chạy vào demo/data hiện tại.
- Báo cáo PDF/DOCX, TimeTable.pdf, phân công HTML: giữ nguyên; nhóm xác nhận phiên bản chính thức, thông tin cá nhân và quyền chia sẻ trước khi gửi.

## 10–15. Tài liệu, environment, database, scripts, Git và dependencies

Root README tiếng Việt có Quick Start, native/Docker, build/test, URLs, demo accounts, chuyển V1↔V2, troubleshooting. Có backend README, database README, index document, bảng đầy đủ biến môi trường. Hai backend examples dùng cùng cấu trúc; setup tạo random secrets, không ghi đè local. Không sửa 19 migrations; không dump dữ liệu thật cho bản nộp. ZIP dùng inventory Git + bộ lọc độc lập để loại cả local file nếu vô tình tracked. Có manifest chính xác cạnh ZIP. .gitignore bổ sung outputs/cache/env/IDE/dump và giữ examples/wrapper.

Không nâng/hạ/thêm/bỏ dependencies; package-lock/pom giữ nguyên. npm ci báo 15 vulnerabilities (12 moderate, 2 high, 1 critical), cần review riêng. Root .env/dump đã từng commit: bỏ index không xóa lịch sử. Nhóm cần thay credentials từng lộ và kiểm quyền chia sẻ lịch sử. Không in secret, không commit/push/tạo branch/rewrite history.

## 16. So sánh backend

[So sánh chi tiết](../10-version-comparison/VERSION_COMPARISON.md): V1 một module phân tầng; V2 ports/adapters, domain POJO, ORM XML, transaction adapter, confirm use case riêng. 105 method/path trùng, 19 migrations và allocation fixtures trùng byte. Confirm V2 nhận reason tùy chọn/trả Map/kiểm quyền khác vị trí; chưa khẳng định full runtime contract giống nhau. Không có benchmark.

## 17–23. Kết quả kiểm chứng

[VERIFICATION](../06-testing/VERIFICATION.md) chứa lệnh, trạng thái và số tests. Frontend npm ci/build/typecheck/allocation/dev HTTP PASS; lint FAIL 18 errors/4 warnings. V1 full package FAIL 214 tests/196 errors; V2 FAIL tổng 231 tests/201 errors vì citext.dll bị policy hệ điều hành chặn. Selected baseline units PASS (V1 16, V2 20). Compile thành công không đồng nghĩa full package PASS. Compose config V1/V2 PASS; Docker runtime NOT VERIFIED. API HTTP/integration/chuyển bản/email/SSE NOT VERIFIED.

Setup được thử trong thư mục TEMP sạch: tạo đủ bốn config, chạy lại không đổi file (hash comparison). ZIP thử đã kiểm CRC, không có env thật/dump/dependencies/build outputs, đủ báo cáo học thuật. Đã kiểm Java main sources và binary học thuật không thay đổi. Link verification và ZIP cuối được ghi bổ sung sau khi hoàn tất báo cáo.

## 24–26. Remaining issues, limitations, manual actions

1. Khởi động Docker Engine hoặc dùng PostgreSQL cho phép citext/btree_gist; chạy lại toàn bộ package tests rồi integration/switching theo runbook. Không tắt Application Control hoặc sửa migration để né lỗi trong đợt này.
2. Nhóm review lỗi lint hiện có và vulnerability warnings; đây là công việc sửa code/dependencies riêng, không thuộc tổ chức repository.
3. Đối chiếu confirm contract V1/V2 trên HTTP (validation/body/status/error/quyền), không tự ép implementation giống nhau.
4. Xác nhận tài liệu học thuật chính thức, thông tin cá nhân trong timetable/report, thành viên/MSSV/phân công và secret rotation trước khi phát hành.
5. Script sandbox lịch sử không portable sang layout mới; đã cách ly và không nằm trong Quick Start. Không dùng kết quả cũ như kết quả kiểm chứng mới.

## 27. Cách chạy cuối cùng

Làm theo [README](../../README.md): cấu hình → DB → một backend → seed → frontend. Dừng backend trước, chạy bản còn lại ở 8080, không đổi frontend API. Dùng package-submission.ps1 để tạo ZIP và manifest, không nén toàn workspace bằng Explorer.

## 28. Submission readiness

**Đã tổ chức và tài liệu hóa, chưa đạt xác nhận sẵn sàng nộp toàn bộ.** Các lỗi/giới hạn được công khai; chỉ đánh dấu hoàn thành những phần đã kiểm thực tế trong [checklist](SUBMISSION_CHECKLIST.md). Dữ liệu cá nhân/local giữ nguyên và được loại khỏi gói tự động theo các loại file đã biết; nội dung tài liệu cần nhóm duyệt.

## Hoàn tất kiểm tra tài liệu và gói nộp

Đã quét 53 tài liệu Markdown: không có relative file link tới file thiếu. Setup thử fresh/idempotent và đồng nhất DB/JWT đạt; Wrapper V1 --version đạt (Maven 3.9.16). Package script/ZIP/manifest đã kiểm CRC và các loại file loại trừ; bản cuối tại `backups/officehours-submission-20261119-final.zip`, manifest cùng tên thêm `.manifest.txt`. Các archive thử trung gian được xóa sau khi xác nhận là file do phiên này tạo, không đụng dump cá nhân. Next dev và PostgreSQL tạm đã dừng. Không có commit/push.
