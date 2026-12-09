# PostgreSQL và dữ liệu mẫu

PostgreSQL 18 là phiên bản khai báo trong Compose. Ứng dụng cần `citext`, `btree_gist`, UUID, JSONB, enum/range và exclusion constraints. Không thay bằng H2/MySQL/SQLite. ORM dùng `ddl-auto: validate`; Flyway chịu trách nhiệm schema.

## Native

Chạy PostgreSQL trước. Từ root dự án, dùng tài khoản quản trị PostgreSQL:

```powershell
psql -h localhost -p 5432 -U postgres -d postgres -v demo_password=officehours_dev -f database/create-local.sql
pg_isready -h localhost -p 5432
```

`create-local.sql` dùng lệnh riêng của psql, không dán nguyên file vào pgAdmin. Nó tạo role `officehours`, DB `officehours_demo` nếu chưa tồn tại và hai extensions. Không reset password đã có. Nếu không dùng psql, tạo role và database riêng trong pgAdmin, rồi tạo extensions trong database đích với quyền phù hợp.

Đặt DB_URL=`jdbc:postgresql://localhost:5432/officehours_demo`, DB_USERNAME=`officehours`, DB_PASSWORD đúng password của role trong từng backend `.env`. Chạy một backend để Flyway tạo V1–V19, đợi readiness UP, sau đó:

```powershell
psql -h localhost -p 5432 -U officehours -d officehours_demo -v ON_ERROR_STOP=1 -f database/demo-data.sql
node database/seed-research.mjs
```

Research seed dùng API_BASE_URL (mặc định http://localhost:8080/api/v1) và admin demo. Cần Node nếu dùng script này native. SQL seed nằm trong transaction và có guard từ chối trộn vào DB khác; chạy lại giữ dữ liệu đã thao tác. Demo gồm 10 users tổng hợp, lịch/booking/group/waitlist và các trạng thái; ngày theo tuần import. Các số lượng seed là định nghĩa của script, không phải kết quả đo mới nếu chưa chạy được.

## Docker và chuyển phiên bản

Root Compose dùng `postgres:18`, volume `demo_postgres`, host 5434; container backend kết nối `postgres:5432`. `--profile demo` chạy SQL sau backend healthy rồi research seed. Đổi COMPOSE_DB_PASSWORD trong `.env` không tự đổi password trong volume đã khởi tạo. Không dùng `down -v` để xử lý lỗi password.

Cả hai bộ migration **giống nhau từng byte** ở thời điểm bàn giao. Giữ nguyên trong classpath: [V1](../backend/version1/src/main/resources/db/migration) và [V2](../backend/version2/infrastructure/src/main/resources/db/migration). Không gộp/xóa hai bộ này vì từng backend phải độc lập. Không sửa checksum, không bật `ddl-auto=update` và không tự chạy Flyway clean/repair.

## Kiểm tra và sao lưu

Sau startup, kiểm tra `SELECT version, success FROM flyway_schema_history ORDER BY installed_rank;` và readiness. Lỗi extension/quyền: cấp quyền cài extension bằng admin trên database mới; Windows báo Application Control chặn DLL thì cần môi trường PostgreSQL được hệ điều hành cho phép hoặc Docker, không bỏ extension/schema constraint.

Sao lưu native bằng `pg_dump -h localhost -U officehours -d officehours_demo -Fc -f officehours.dump`. Dùng pg_dump cùng major hoặc mới hơn server. Khôi phục **chỉ vào database đích mới/trống** bằng `pg_restore --no-owner --no-privileges --exit-on-error -h localhost -U officehours -d DATABASE_MOI officehours.dump`, trước khi chạy backend/seed. Không redirect binary bằng `>` trong PowerShell 5.1. Dump có thể chứa thông tin cá nhân/token/hash nên giữ riêng, không nộp; bộ seed tổng hợp đủ cho demo.
