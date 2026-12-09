# Cấu trúc backend OfficeHours

**Bổ sung theo yêu cầu mới:** V1 tiếp tục cấu trúc phẳng bên dưới. User đã chọn thử Clean Architecture cho booking trước và chuyển dần, nên thư mục `backend-v2/` dùng bốn module Domain/Application/Infrastructure/Web. Quy ước mới và phạm vi use case đã chuyển ở [V2-CLEAN-ARCHITECTURE.md](../10-version-comparison/VERSION_COMPARISON.md); không áp dụng quy tắc “không tách module” của V1 để đổi V2 trở lại cấu trúc cũ.

Áp dụng theo mẫu người dùng cung cấp tại `example structure/savy-snap`, thay cho cấu trúc `modules/<domain>` trước đây. Các phần backend tiếp theo tiếp tục dùng cấu trúc này.

```text
backend/src/main/java/eiu/officehours/
  OfficeHoursApplication.java
  configuration/          # Spring, JWT, CORS, cấu hình chạy ứng dụng
  controller/             # HTTP endpoint
  dto/
    request/              # Dữ liệu client gửi lên
    response/             # Dữ liệu API trả về, gồm cả lỗi và phân trang
  entity/                 # Entity JPA và giá trị lưu trong database
  enums/                  # Role, status, loại dữ liệu cố định
  exception/
    categories/           # Mỗi entity/domain một file lỗi
    AppException.java
    ErrorCode.java        # Interface chung
    GlobalExceptionHandler.java
    SecurityProblemHandler.java
    ...
  mapper/                 # Chuyển entity thành DTO, dùng MapStruct
  repository/             # Truy vấn database
  service/                # Nghiệp vụ, transaction và hỗ trợ xác thực
  validation/             # Validation tùy chỉnh như mật khẩu
```

## Theo dõi một chức năng

Ví dụ đăng ký user:

```text
controller/AuthController.java
  → dto/request/RegisterRequest.java
  → service/AuthService.java
  → repository/UserRepository.java
  → entity/User.java
  → mapper/UserMapper.java
  → dto/response/AuthUserResponse.java
```

Ví dụ cập nhật profile:

```text
controller/UserController.java
  → dto/request/UserUpdateRequest.java
  → service/UserService.java
  → repository/UserRepository.java
  → mapper/UserMapper.java
  → dto/response/UserProfileResponse.java
```

Lỗi của user nằm trong `exception/categories/UserError.java`, của booking trong `BookingError.java`. Không gom các lỗi entity trở lại `ErrorCode.java`.

## Quy ước khi thêm chức năng

- Thêm controller/service/repository/entity vào thư mục cùng tên ở cấp package chính; không tạo lại các thư mục modules/auth, modules/booking…
- Request và response tách riêng; enum đặt ở `enums`.
- Mapper xử lý chuyển đổi dữ liệu. Service giữ validation nghiệp vụ, transaction, authorization và merge các field PATCH; không dùng mapper để ghi đè password/role ngoài ý muốn.
- Controller nhận request và gọi service; repository chỉ truy vấn/lưu dữ liệu.
- Cấu hình JWT/Security ở `configuration`. `CurrentUserService` trong `service` kiểm người dùng hiện tại trong transaction. Handler 401/403 nằm trong `exception`.
- Các class hỗ trợ như `RandomTokenService`, `SessionRevocationService`, reset mail/event hiện nằm trong `service`, không tách thêm nhiều thư mục cho từng class.
- Chỉ thêm file khi có chức năng tương ứng; không tạo sẵn service/controller rỗng.

Migration/config giữ ở `backend/src/main/resources`. Test ở `backend/src/test/java/eiu/officehours`, theo tầng được kiểm tra hoặc integration toàn ứng dụng. Kế hoạch, checklist và bàn giao giữ ở `document/`.

Cấu trúc thư mục theo mẫu; HTTP contract OfficeHours tiếp tục theo tài liệu API của dự án. Success vẫn trả DTO trực tiếp, không thêm envelope ApiResponse của project mẫu.

## Cách viết theo project mẫu

Đã rà soát 118 file Java trong backend/src. DTO/properties dùng class với Lombok và getter/setter thay record; service ưu tiên tên biến đầy đủ, if/for và helper mô tả rõ hành động. Bộ lọc user dùng JPQL phân trang ở DB thay Criteria/Specification. Giữ MapStruct theo mẫu.

Các annotation framework/JPA, transaction, khóa DB và xác thực JWT vẫn cần cho OfficeHours. Chú thích tiếng Việt tại chỗ giải thích các phần này; tìm `CẦN GIỮ` để học theo từng trường hợp. Không đổi PATCH DTO sang @Setter chung vì cần phân biệt thiếu field và explicit null. Event gửi mail giữ immutable; NotificationPreferences dùng @Data cho so sánh JSON.

Đánh giá code mẫu, ví dụ cần sửa, bảng đổi tên và thứ tự đọc: [CODE-REVIEW-AND-LEARNING.md](CODE-REVIEW-AND-LEARNING.md). Các mốc tiếp theo áp dụng cùng cách viết, không thêm abstraction/service interface không có nhu cầu thực tế.
