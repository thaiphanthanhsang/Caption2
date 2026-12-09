# Sắp xếp version1/version2 — 14/11/2026

Yêu cầu: đưa mỗi phiên bản vào một thư mục độc lập; có thể nhân bản frontend/database để tránh tham chiếu chéo và dễ hiểu.

- [x] Chuyển bản hiện tại vào version1, giữ tất cả source và thay đổi chưa commit.
- [x] Chuyển clean backend vào version2/backend; copy compatibility-backend/frontend/database/config để version2 tự build.
- [x] Mỗi bản có document, README, scripts và Compose riêng; gốc chỉ giữ mục lục và Git metadata.
- [x] Sửa Dockerfile/Maven resources/scripts/fixtures/docs/config theo vị trí mới, giữ checksum SQL.
- [x] Giữ Docker project/volume/ports và secrets hiện có; không đọc/in/sửa backend .env thật.
- [x] Kiểm build/run sau đổi cấu trúc, browser/BFF cần thiết và dependencies V2; không xóa dữ liệu.
- [x] Cập nhật hướng dẫn và ngữ cảnh tiếp tục của từng bản.

## Kết quả kiểm chứng sau di chuyển

- Đã kiểm lại job seed V2: giữ tên bảng đánh dấu `officehours_demo_seed` để nhận đúng dữ liệu mẫu đã có. Chạy lại job kết thúc `Exited (0)`, bỏ qua seed và giữ nguyên dữ liệu.
- Root chỉ còn version1/,version2/,README.md và Git metadata. Mỗi phiên bản có Compose/env/scripts/database/frontend/document riêng; version2 có backend clean và compatibility-backend riêng.
- Source Java, frontend app/components/lib/i18n được đối chiếu byte giữa bản gốc được chuyển và bản sao; không mất thay đổi chưa commit.19SQL migrations có checksum giống nhau giữa hai bản sao. Không sửa nội dung migrations.
- Version2 Maven infrastructure/Dockerfile dùng migrations từ compatibility-backend của chính version2; Docker build Linux thành công từ context version2, không cần thư mục version1.
- Compose configs hợp lệ và Docker Desktop hiển thị ConfigFiles tại version1/compose.yaml và version2/compose.yaml. Các containers đã recreate theo đường dẫn mới, giữ tên project/volumes/ports/secrets.
- Đã backup cả hai databases trước recreate vào backups/before-directory-move.dump riêng mỗi bản (ignored). Sau khi chạy lại: version1 vẫn18migrations và10users/373slots/10bookings; version2 vẫn19migrations và10users/373slots/10bookings. Không tự nâng schema DB cũ trong tác vụ sắp xếp.
- Version1 HTTP/BFF/Edge3roles/refresh/SSE/Mailpit/research replay/export đạt. Version2 Edge create→clean confirm200, conflict409/code9012 hiển thị đúng, offline502/no fallback và cancel compatibility đạt. Fixtures tạm đã cleanup.
- Đã kiểm các đường dẫn tài liệu chính; đã đổi script fixtures/native helpers cho đúng từng bản. Version2 frontend allocation vectors đọc fixture ở compatibility-backend, không tham chiếu version1. PG test state của version1 đã cập nhật data directory sau move.
- Test Docker project compatibility ở version2 tách tên/cổng25435, core test25434; version1 test25433. Không dùng database demo cho tests.
- Không chạy lại toàn bộ213/15unit/integration suites chỉ để di chuyển file: source nghiệp vụ không đổi. Lần này kiểm bản build, tài nguyên migrations và browser/runtime cần thiết cho layout mới. Các kết quả213/15trước đó là bằng chứng trước đổi thư mục.

Cả hai bộ demo được giữ chạy healthy. Root README là mục lục; mở README.md và document/HANDOFF.md bên trong bản đang làm. Các đoạn lịch sử giữ tên cũ là log, không phải lệnh chạy hiện tại. Không copy env/backend thật từ version1 sang compatibility-backend; chỉ copy source/templates. Root secrets được copy nguyên file để giữ credentials hiện có, không in nội dung; backend .env gốc chỉ được move nguyên vẹn.
