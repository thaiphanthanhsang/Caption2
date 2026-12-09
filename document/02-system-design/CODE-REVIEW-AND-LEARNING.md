# Nhận xét code mẫu và hướng đọc backend OfficeHours

Cập nhật: 25/10/2026. Mẫu đã đọc: `example structure/savy-snap`. Phạm vi chỉnh sửa: toàn bộ 118 file Java dưới `backend/src` (113 main, 5 test). Không tính project mẫu và bản sao `backend/savy-snap` vào source OfficeHours.

## Đánh giá từ code mẫu

Bạn đã làm được CRUD Spring Boot theo tầng controller → service → repository, dùng DTO request/response, JPA, Lombok, MapStruct, BCrypt và cấu hình JWT cơ bản. Bạn cũng đã biết tích hợp upload và email. Đây là nền tảng để tự triển khai các chức năng CRUD của OfficeHours.

Phần cần củng cố là **kiểm tra quyền trên từng bản ghi, transaction, xử lý request đồng thời và vòng đời phiên đăng nhập**. OfficeHours có đặt lịch, tài khoản và nhiều request cùng sửa một dữ liệu nên những phần này cần được giữ ngay cả khi code dài hơn CRUD thông thường. Nhận xét này dựa trên project mẫu, không đủ để kết luận tổng thể năng lực hoặc số năm kinh nghiệm của bạn.

Một số điểm cụ thể trong mẫu cần nghiên cứu:

| Vị trí trong mẫu | Điều quan sát được | Cách áp dụng ở OfficeHours |
|---|---|---|
| `service/SavingNoteService.java`, `getSavingNoteById`, `updateSavingNote`, `deleteSavingNote` | Lấy theo ID nhưng chưa kiểm owner ngay trong các method này. Đăng nhập thành công chưa chứng minh được quyền trên bản ghi đó. | Profile lấy ID từ JWT; admin mutation kiểm quyền và khóa user. P7 phải kiểm owner/participant của booking. |
| `service/SavingNoteService.java`, tạo/sửa/xóa note | Sửa tổng tiền và note bằng nhiều lần save nhưng chưa có transaction bao quanh. Hai request cũng có thể cùng đọc tổng cũ rồi ghi đè nhau. | Dùng `@Transactional` cho thay đổi liên quan; khóa DB ở luồng refresh/reset/admin. Transaction và khóa giải quyết hai vấn đề khác nhau. |
| `service/SavingNoteService.java:65` và `configuration/SecurityConfig.java:97` | Service tìm `SCOPE_ROLE_ADMIN`, trong khi converter cấu hình prefix `ROLE_`. | OfficeHours thống nhất `ROLE_ADMIN` và `hasRole('ADMIN')`. |
| `service/ForgotPasswordService.java:36` | OTP dùng `java.util.Random`, chưa phù hợp để sinh bí mật xác thực. | Token ngẫu nhiên dùng `SecureRandom`; DB chỉ lưu SHA-256 của token. |
| `service/ForgotPasswordService.java:66` | Reset token được lưu trực tiếp. | Lưu hash, có thời hạn, dùng một lần, vô hiệu sau đổi mật khẩu. |
| `exception/GlobalExceptionHandler.java` | Mọi AppException đều trả 400; exception bất ngờ trả trực tiếp `getMessage()`. | Mỗi category mang HTTP status riêng; lỗi nội bộ trả thông báo chung và không lộ SQL/token. |

Các dòng tham chiếu trên thuộc project mẫu tại thời điểm review. Đợt này chỉnh ứng dụng OfficeHours; giữ mẫu để bạn đối chiếu.

## Cách viết được áp dụng

| Phần | Cách viết hiện tại |
|---|---|
| DTO và properties | Class với Lombok, getter/setter, constructor và builder tương tự mẫu; thay các `record` trước đây. |
| Controller | Nhận request, `@Valid`, gọi service, trả response DTO. Không đưa nghiệp vụ vào controller. |
| Service | Dependency injection bằng `@RequiredArgsConstructor`; tên biến đầy đủ như `userRepository`, `passwordEncoder`; chia helper theo thao tác rõ ràng. |
| Điều kiện/lặp | Ưu tiên `if`, `for`, kiểu dữ liệu rõ ràng cho nghiệp vụ; bỏ chuỗi stream lồng nhau và Criteria/Specification ở bộ lọc user. |
| Repository | CRUD bằng JpaRepository, bộ lọc user bằng JPQL có tham số và phân trang trong DB. SQL riêng PostgreSQL chỉ dùng ở nơi thật sự cần. |
| Entity | Giữ Lombok và annotation JPA quen thuộc; thêm giải thích cho khóa ghép, JSONB, PostgreSQL enum/range và trường do trigger quản lý. |
| Lỗi | Giữ `AppException`, `ErrorCode` interface và 23 enum trong `exception/categories`; không gom về một enum trung tâm. |
| Test | Giữ kiểm thử HTTP/PostgreSQL và request đồng thời; đổi DTO phụ trợ sang class, cập nhật getter và định dạng cùng source chính. |

Không thay tất cả lambda bằng class dài: callback của Spring Security và `orElseThrow` là cách dùng thư viện thông thường, mẫu của bạn cũng đã dùng. Constructor cần xử lý cấu hình như kiểm tra frontend URL vẫn viết tay.

## Các phần cần giữ và cách học

Bạn có thể tìm `CẦN GIỮ` trong source để đọc chú thích ngay tại vị trí sử dụng.

| Chủ đề | File nên đọc | Vì sao cần |
|---|---|---|
| Transaction | `service/AuthService.java` | User và lecturer profile cùng thành công hoặc cùng rollback. `save()` riêng lẻ không bao quát toàn bộ nghiệp vụ. |
| Khóa user | `repository/UserRepository.java`, `service/CurrentUserService.java` | Hai request refresh/reset phải đợi nhau; khóa phải nằm trong transaction. |
| Token bị dùng lại | `AuthService.refresh`, `exception/RefreshTokenReuseException.java` | Trả 401 nhưng thao tác thu hồi phiên vẫn phải commit, nên có `noRollbackFor` riêng. |
| Thu hồi JWT | `SessionRevocationService.java`, `configuration/CurrentAccountAuthorities.java` | JWT cũ còn hạn nhưng phải bị từ chối sau logout/đổi mật khẩu/đổi role; claim `ver` được đối chiếu với DB. |
| Admin cuối cùng | `UserService.lockAdminChanges` | Khóa advisory trong DB giúp hai admin không đồng thời hạ quyền/xóa nhau. `synchronized` không bao quát nhiều instance backend. |
| PATCH thiếu/null | `dto/request/UserUpdateRequest.java`, `AdminUserUpdateRequest.java` | Thiếu department là giữ nguyên; gửi department:null là xóa. Vì vậy không thay setter tùy chỉnh bằng `@Setter` chung. |
| Mật khẩu | `validation/NewPasswordValidator.java` | BCrypt giới hạn 72 byte, tiếng Việt và emoji có thể chiếm nhiều byte mỗi ký tự. |
| Email sau commit | `service/PasswordResetMailService.java`, `configuration/AsyncConfiguration.java` | Tránh gửi link khi transaction chưa thành công; không bắt request chờ SMTP. Queue hiện nằm trong RAM. |
| Kiểu dữ liệu PostgreSQL | `entity/User.java`, `Booking.java`, `ScheduleImport.java` | Annotation JSON/ARRAY/NAMED_ENUM/Formula phục vụ schema đã có, không phải abstraction tùy ý. |
| Lỗi trước controller | `exception/SecurityProblemHandler.java` | Request bị chặn ở security filter chưa đi qua controller, cần handler 401/403 riêng. |
| Cấu hình local Windows | `configuration/LocalEnvironmentPostProcessor.java` | Không đọc .env bằng Java Properties vì có thể làm hỏng dấu backslash trong đường dẫn. |

`NotificationPreferences` dùng `@Data` vì là value object JSON và cần equals/hashCode để theo dõi thay đổi. Entity có quan hệ dùng `@Getter/@Setter`; tự động equals/toString toàn bộ quan hệ có thể gây tải dữ liệu không mong muốn hoặc vòng lặp. `PasswordResetEvent` chỉ có getter vì dữ liệu được chuyển sang luồng khác.

## Thứ tự đọc đề xuất

1. `dto/request/RegisterRequest.java` → `controller/AuthController.java` → `AuthService.register` → `UserRepository` → `UserMapper` → `AuthUserResponse`.
2. `UserUpdateRequest` → `UserController.updateMe` → `UserService.updateMyProfile`; thử phân biệt thiếu department và department:null.
3. `AuthService.login` → `createSession` → `JwtConfiguration` → `CurrentAccountAuthorities`.
4. `AuthService.refresh` → khóa user → rotate token → reuse/revoke; đọc test `concurrentRefreshOfOneTokenHasOnlyOneRotationAndThenRevokesOnReuse`.
5. Đọc lại `UserService.updateUser/deactivateUser` rồi mới triển khai các mutation semester/timetable ở P4.

## Đổi tên để dễ tìm

| Tên trước | Tên hiện tại |
|---|---|
| CurrentUser | CurrentUserService |
| OpaqueTokens | RandomTokenService |
| SessionRevocation | SessionRevocationService |
| LecturerProfiles | LecturerProfileService |
| PasswordResetMail / PasswordResetRequested | PasswordResetMailService / PasswordResetEvent |
| ProfilePatch / AdminUserPatch | UserUpdateRequest / AdminUserUpdateRequest |

Tên method UserService cũng mô tả hành động: `getMyProfile`, `updateMyProfile`, `getUsers`, `getUserById`, `updateUser`, `deactivateUser`.

## Phạm vi hoàn thành

Đây là đợt chỉnh cách viết của phần backend đã có P0–P3, không đánh dấu hoàn thành các chức năng P4–P13. Entity/repository sẵn có của các mốc sau được rà soát và chú thích nhưng chưa có nghĩa API nghiệp vụ tương ứng đã được triển khai. Checklist và kết quả kiểm chứng cuối đợt nằm trong TASKS.md, COMPLETED.md và HANDOFF.md.
