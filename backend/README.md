# Hai phiên bản backend

| Phiên bản | Tổ chức | Build từ thư mục phiên bản | Chạy từ thư mục phiên bản |
|---|---|---|---|
| [Version 1](version1/README.md) | Một Maven module, controller/service/repository/entity | `.\mvnw.cmd package` | `java -jar target/OfficeHours-0.0.1-SNAPSHOT.jar` |
| [Version 2](version2/README.md) | domain/application/infrastructure/web | `mvn package` | `java -jar web/target/officehours-v2.jar` |

Build `package` có chạy tests: chuẩn bị database test riêng theo [kiểm chứng](../document/06-testing/VERIFICATION.md), không dùng database demo. Java target 17, Spring Boot 4.1.1. V1 có Wrapper; V2 cần Maven 3.9+ toàn cục.

Từng bản có `.env.example`; copy thành `.env` trong root phiên bản và điền DB_URL/DB_USERNAME/DB_PASSWORD/JWT_SECRET_KEY. Bộ đọc `.env` được đăng ký trong `META-INF/spring.factories`; process environment ưu tiên hơn file. Chạy đúng working directory để file được nạp. Profile test không dùng cấu hình local.

Cả hai dùng port **8080**, context path **/api/v1**, origin **http://localhost:3000**, frontend chung. Dừng backend hiện tại bằng Ctrl+C, kiểm tra port trống rồi chạy bản còn lại. Cùng 19 migrations V1–V19, dùng chung database demo khi lịch sử Flyway hợp lệ; giữ cùng JWT issuer/audience/secret và đăng nhập lại nếu cần.

Docker từ root toàn repository: Compose mặc định V1; sau `docker compose stop backend`, dùng `docker compose -f compose.yaml -f compose.version2.yaml up -d --build --no-deps backend` để thay service hiện tại bằng V2. Không chạy đồng thời hai bản, không đổi frontend URL.

[Hướng dẫn đầy đủ](../README.md) · [So sánh triển khai](../document/10-version-comparison/VERSION_COMPARISON.md).
