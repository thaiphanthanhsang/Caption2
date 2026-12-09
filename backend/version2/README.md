# Backend Version 2

Spring Boot 4.1.1, Java target 17, bốn Maven modules độc lập với V1. [Cài đặt đầy đủ](../../README.md), [chuyển backend](../README.md).

- **Domain**: POJO models, enums, booking confirmation policy, lỗi theo từng entity. Không import Spring/JPA/JDBC.
- **Application**: toàn bộ nghiệp vụ, DTOs, validation và ports. Không import Spring/JPA/JDBC/Web; dùng Java, Lombok, JSON tree, Jakarta validation và MapStruct cho các hợp đồng dữ liệu.
- **Infrastructure**: repository adapters, JPA queries, SQL catalog, metadata ORM, transaction adapter, SMTP/workers và Flyway migrations.
- **Web**: REST, xác thực JWT, HTTP error mapping, SSE và composition/entry point `eiu.officehours.web.OfficeHoursApplication`.

```mermaid
flowchart LR
  Web --> Application
  Application --> Domain
  Infrastructure --> Application
  Infrastructure --> Domain
  Web -. khởi tạo ứng dụng .-> Infrastructure
```

Application gọi repository interfaces và DataAccess bằng tên operation; SQL thực tế chỉ ở Infrastructure. UnitOfWork là annotation thuần Java; UseCaseTransactions chuyển nó thành transaction Spring, giữ readOnly/isolation/MANDATORY/noRollbackFor. Các chi tiết này cần giữ để không mất rollback/outbox/refresh-token reuse bảo vệ.

Domain models không có annotation JPA. Ánh xạ SQL/JSONB/enum/LocalTime/range/relationships nằm ở `infrastructure/src/main/resources/META-INF/officehours-orm.xml`. Khi thêm field lưu database, cập nhật metadata và thêm migration mới tương ứng. Không sửa checksum V1–V19.

## Build và chạy

Từ `backend/version2`, copy `.env.example` thành `.env` nếu chưa có, điền cùng database demo/JWT/origin như V1. Bộ đọc `.env` sẵn có đã được đăng ký trong spring.factories; environment process ưu tiên hơn file. Maven toàn cục 3.9+:

```powershell
mvn -B -ntp package
java -jar web/target/officehours-v2.jar
```

`package` chạy tests, cần PostgreSQL test riêng theo [VERIFICATION](../../document/06-testing/VERIFICATION.md). Dừng V1 trước khi chạy V2: port **8080**, context **/api/v1**, frontend **3000** giữ nguyên. Chạy JAR từ root phiên bản để nạp đúng `.env`. Không cần source V1 để build/chạy V2.

Docker dùng override `compose.version2.yaml` từ root toàn repository. Scripts sandbox 3002/8081 cũ đã chuyển sang [khu vực lịch sử](../../scripts/README.md), không dùng cho bản nộp. [So sánh chi tiết](../../document/10-version-comparison/VERSION_COMPARISON.md).
