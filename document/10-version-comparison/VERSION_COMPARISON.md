# So sánh Backend Version 1 và Version 2

Phân tích source ngày 19/11/2026, không phải benchmark. Hai bản phục vụ cùng frontend và nghiệp vụ. Theo thông tin nhóm cung cấp, V2 đáp ứng yêu cầu bổ sung của giảng viên; không suy diễn yêu cầu chấm điểm chưa được cung cấp. Không khẳng định V2 tốt hơn mọi mặt.

## So sánh trực tiếp

| Tiêu chí | Version 1 | Version 2 | Tác động |
|---|---|---|---|
| Build | Một pom, artifact OfficeHours | Parent pom + 4 modules, web artifact officehours-v2 | V1 ít cấu hình; V2 có ranh giới compile rõ hơn |
| Cấu trúc | controller/service/repository/entity/dto/configuration/exception | domain/application/infrastructure/web | Giữ nguyên nội bộ cả hai |
| Model | JPA annotations trên entity | Domain POJO, ORM XML ở infrastructure | V2 tách persistence nhưng cần đồng bộ metadata |
| Use case | Service dùng Spring/JDBC/JPA | Application gọi ports; infrastructure adapters thực thi | V2 tăng số abstraction/wiring; chưa đo hiệu năng |
| SQL | Có trong service/repository | DataAccess operation và SQL phía infrastructure | Thay đổi vị trí phụ thuộc, không chứng minh nhanh hơn |
| Transaction | Spring @Transactional trên service | @UnitOfWork được UseCaseTransactions chuyển sang transaction; confirm dùng Transactions port | Cần giữ propagation/isolation/noRollbackFor |
| Confirm booking | BookingService.transition | ConfirmBooking + BookingConfirmation + gateway | Có khác biệt chi tiết contract phía dưới |
| Security | Jwt trực tiếp trong controller/service | Phần lớn controller chuyển Jwt sang AccessIdentity; confirm dùng Identity riêng | Cần kiểm lại quyền và lỗi trên HTTP |
| Error | AppException/ErrorCode gắn HttpStatus | Domain FailureKind và HTTP mapping ở web | Tách transport; error contract có tests riêng |
| Schema | Flyway V1–V19 | Flyway V1–V19 | Cả 19 file giống nhau từng byte |
| Stack | Spring Boot 4.1.1, Java target 17 | Cùng phiên bản | Không nâng/hạ dependencies |
| Runtime | 8080, /api/v1, origin 3000 | Đã chuẩn hóa cùng 8080, /api/v1, origin 3000 | Dừng bản cũ trước, frontend giữ nguyên |
| Tests | Bộ test một module | Domain/infrastructure/web, thêm boundary và confirmation tests | Kết quả thực chạy xem báo cáo |

## Source để giảng viên đối chiếu

- [V1 controller](../../backend/version1/src/main/java/eiu/officehours/controller/BookingController.java), [V1 service](../../backend/version1/src/main/java/eiu/officehours/service/BookingService.java).
- [V2 controller chung](../../backend/version2/web/src/main/java/eiu/officehours/web/controller/BookingController.java), [V2 confirm controller](../../backend/version2/web/src/main/java/eiu/officehours/web/BookingController.java).
- [ConfirmBooking](../../backend/version2/application/src/main/java/eiu/officehours/application/booking/ConfirmBooking.java), [BookingConfirmation](../../backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java), [UseCaseTransactions](../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/configuration/UseCaseTransactions.java).
- [ORM XML](../../backend/version2/infrastructure/src/main/resources/META-INF/officehours-orm.xml), [composition root](../../backend/version2/web/src/main/java/eiu/officehours/web/Wiring.java), [boundary tests](../../backend/version2/web/src/test/java/eiu/officehours/architecture/ModuleBoundaryTest.java).

## API compatibility — kết quả và giới hạn

Đã trích static annotations: **105 cặp HTTP method/path ở mỗi bản, tập hợp giống nhau**; bao gồm controller confirm riêng của V2. Không thêm prefix phiên bản mới: `/api/v1` là context path có sẵn dùng chung, không phải cách phân biệt hai implementation. [Danh sách method/path và source](../04-api-documentation/API_COMPATIBILITY.md).

Có 38 request DTO và 60 response DTO tương ứng trong mỗi bản. Đối chiếu sau loại package/import/whitespace phát hiện 8 request và 1 response khác cách viết; review cho thấy annotation đặt trước/sau private, fully qualified enum/JsonProperty và xuống dòng khác nhau. Đây là bằng chứng static, chưa thay thế serialization/validation trên HTTP.

**Khác biệt cần nhóm review:** `POST /bookings/{id}/confirm` ở V1 không khai báo request body, trả BookingResponse, có `@PreAuthorize(hasRole('LECTURER'))`. V2 nhận body Reason tùy chọn (reason tối đa 255), trả `Map<String,Object>` từ gateway và không có annotation PreAuthorize tại controller này; xác thực identity/role và quyền nghiệp vụ nằm trong use case/domain/gateway. Do đó chưa được kết luận request validation, toàn bộ response fields hoặc HTTP status/error giống nhau cho mọi input. Không sửa contract hoặc ép hai triển khai giống nhau trong đợt bàn giao.

CORS defaults đã đồng nhất 3000; issuer/audience/TTL mặc định trùng. Migrations giống nhau không tự chứng minh hành vi transaction/error/security hoàn toàn tương đương. Chưa chạy được full HTTP compatibility, auth, SSE, group/recurring, allocation và email trên cả hai bản vì PostgreSQL bị chặn extension. Các bộ tests đang lỗi startup được ghi là FAIL, không dùng nhật ký cũ làm PASS.

## Chuyển phiên bản

Đọc [backend README](../../backend/README.md): một backend chạy ở 8080, một frontend ở 3000. Dùng cùng database có lịch sử Flyway hợp lệ và cùng JWT settings, dừng backend đang chạy rồi khởi động bản còn lại. Không cần đổi frontend URL. Refresh/login lại nếu phiên không còn hợp lệ. Không dùng BOOKING_API_BASE_URL override của sandbox cũ.

## Đánh giá có giới hạn

V1 đơn giản hơn về build và lần theo service; V2 tách framework khỏi domain/application và có test ranh giới, đổi lại nhiều ports/adapters/ORM metadata cần bảo trì. Chưa có benchmark throughput/latency/memory/scalability trong đợt này; không suy ra cải thiện hiệu năng. [Kiểm chứng](../06-testing/VERIFICATION.md) ghi số tests và những bước còn cần thực hiện.
