# Đối chiếu API web OfficeHours với backend main

Tăng, bản đối chiếu này ghi các điểm cần xử lý nếu nhóm muốn web ở `thien-0408/office-hours` dùng backend `main`. Hai bản cùng có prefix `/api/v1`, nhưng khác hợp đồng ở cả endpoint, response, quy tắc nghiệp vụ và migration.

| Nguồn | Mốc review | Dùng để đối chiếu |
| --- | --- | --- |
| Backend bàn giao | [`chaunhattang/office-hours@cb4c64f`](https://github.com/chaunhattang/office-hours/commit/cb4c64f022dd1aa1b72df216c325abc188e94b0c) | V1, V2 và Next.js BFF đi kèm |
| Backend theo contract web | [`feature/realtime-hybrid@e07a53c`](https://github.com/chaunhattang/office-hours/tree/e07a53c3f568c21f6f150493a2ba041fc5809a05/OfficeHours) | Xác minh endpoint, schema và hành vi của nhánh hybrid |
| Web riêng | [`origin/main@8e77057`](https://github.com/thien-0408/office-hours/blob/8e77057/docs/capstone-api-endpoints.md), `feature/mochy-auth@d6c8134`, tài liệu local `b95917f` | `b95917f` bổ sung mã khoa và `online`. Mốc này chưa có trên remote web tại thời điểm review |

## Những gì đã vào main

| Commit | Nội dung |
| --- | --- |
| `b0fdf3c`, `c6e3edd` | Mở rộng backend V1 với lịch rảnh và đặt lịch, waitlist/allocation, đặt nhóm/định kỳ, analytics/research và thông báo. Format code. |
| `0690212` | Thêm frontend Next.js, BFF, tài liệu và setup vào repo bàn giao. |
| `67c0fc4`, `0d0061d` | Thêm V2 với bốn module `domain`, `application`, `infrastructure`, `web`. Gom hai backend, frontend, database, script và tài liệu vào một repo. Compose mặc định chạy V1, có override chạy V2. |
| `f71ac8a` qua merge `cb4c64f` | Thêm bảy tài liệu hỏi đáp bảo vệ. Diff giữa `origin/develop@711278c` và `origin/main@cb4c64f` chỉ có các file trong `document/11-project-defense/`. |

## Hạng mục còn thiếu trên main so với contract web

| Ưu tiên khi tích hợp | Hạng mục | Contract web / hybrid | Main V1 và V2 | Điều kiện nghiệm thu nếu đưa lên main |
| --- | --- | --- | --- | --- |
| Cao | Khoa và hồ sơ | `GET /departments` public, trả mảng `{code,labelVi,labelEn}`. `department` là mã hoặc null. Mã lạ trả `422 VALIDATION_FAILED` khi ghi. | Department là chuỗi tự do tối đa 100 ký tự. Thiếu catalog và mapping sang mã. | Đăng ký, cập nhật hồ sơ, lọc danh sách và dữ liệu cũ dùng cùng mã. Dropdown lấy danh sách từ API. |
| Cao | Nhận biết hình thức slot | `online: boolean` trong weekly và suggested slots, tính từ meeting link. | Hai DTO thiếu `online`. | Có cả slot online và trực tiếp trong ca kiểm thử. Client biết hình thức mà không nhận URL từ danh sách slot. |
| Cao | Chat booking | `GET /bookings/{id}/messages`, `POST /bookings/{id}/messages/read` và STOMP `/ws`. Participant được chat khi `CONFIRMED`. Admin có quyền đọc lịch sử theo contract nhưng không tham gia stream. | Thiếu REST chat và WebSocket/STOMP. | Kiểm tra history, cursor, read receipt, reconnect, gửi lại cùng `clientMessageId` và quyền của từng vai trò. |
| Theo phạm vi mobile | Phòng và hồ sơ giảng viên | `GET /campus/rooms`, ghi `officeRoomId` từ hồ sơ lecturer/admin và trả `officeRoom` từ lecturer detail. | Thiếu API phòng và các field tương ứng. | Mobile tra phòng theo building. Lecturer chỉ sửa phòng của mình. Client nhận `404` khi ID phòng không tồn tại. |
| Theo phạm vi mobile | Firebase | `POST /realtime/firebase-token`, Firestore/FCM và RTDB `/activeBookings/{bookingId}`. | Có email, REST và SSE. Thiếu Firebase token API và projection/push của hybrid. | Confirm tạo projection với cả thời gian ISO UTC lẫn epoch millis. Hủy, kết thúc hoặc dời lịch dọn node theo lifecycle. |
| Theo phạm vi triển khai | Auth rate limit và request ID | Redis rate limit cho auth, `429 AUTH_RATE_LIMITED` và `Retry-After`. Có `X-Request-Id` và CORS expose tương ứng. | Chưa có triển khai tương ứng trong source V1/V2. | Kiểm tra response trên quota, client đọc được các header và log tra được request ID. |
| Theo phạm vi booking | Booking quá hạn | Job hybrid tự decline request quá hạn hoặc complete booking đã kết thúc, theo state machine. | Có thao tác lecturer complete/no-show và job thông báo/queue. Không thấy scheduler đổi trạng thái booking tương ứng. | Chốt quy tắc auto-transition trước khi port. Kiểm tra cả booking chưa confirm và đã confirm, timeline, thông báo và thao tác lặp. |

Nguồn đối chiếu gồm [inventory main](API_COMPATIBILITY.md), [DTO slot main](../../backend/version1/src/main/java/eiu/officehours/dto/response/BookableSlotResponse.java), [register DTO main](../../backend/version1/src/main/java/eiu/officehours/dto/request/RegisterRequest.java), [controller khoa hybrid](https://github.com/chaunhattang/office-hours/blob/e07a53c/OfficeHours/src/main/java/eiu/officehours/user/api/DepartmentController.java), [chat hybrid](https://github.com/chaunhattang/office-hours/tree/e07a53c/OfficeHours/src/main/java/eiu/officehours/chat), [realtime hybrid](https://github.com/chaunhattang/office-hours/tree/e07a53c/OfficeHours/src/main/java/eiu/officehours/realtime) và [job overdue hybrid](https://github.com/chaunhattang/office-hours/blob/e07a53c/OfficeHours/src/main/java/eiu/officehours/booking/schedule/OverdueBookingJob.java).

## Cùng endpoint nhưng khác hành vi

| API hoặc lớp tích hợp | Web / hybrid | Main V1 và V2 | Ảnh hưởng khi đổi backend |
| --- | --- | --- | --- |
| Auth frontend | Browser gọi trực tiếp bằng `NEXT_PUBLIC_API_BASE_URL`, gửi bearer và giữ tokens trong `localStorage`. | Browser bundled frontend gọi Next.js BFF. BFF dùng `API_BASE_URL` và JWT từ cookie `httpOnly` khi gọi Spring. | Cùng endpoint Spring login/refresh. Cấu hình client, quản lý phiên và cách mở SSE phụ thuộc frontend đang dùng. |
| Error JSON | Có `error` dạng chuỗi, không có numeric `code`. | Bổ sung numeric `code` bên cạnh `error`. | Dùng `status` và `error` cho logic chung. Client chỉ nên đòi `code` nếu nhắm riêng main. |
| `GET /users/me/suggested-slots` | Mảng, `limit=1…50` mặc định 6, `online`. `SOON` là hôm nay hoặc ngày mai theo giờ trường. `CS` là `CIT`, `MATH` gồm `SCI` và `BUS`. | `PageResponse`, `page`/`size` (tối đa 20), không có `online`. `SOON` dùng cửa sổ 48 giờ. `CS`/`MATH` dựa vào chuỗi tên khoa. | Client chờ mảng cần đọc `content` nếu dùng main. Kết quả theo danh mục có thể khác kể cả khi đổi được shape. |
| `GET /lecturers/{id}/slots` | Mảng có `available`, `conflict`, `online`. Có thể giữ slot đã được confirm cho người khác với `available:false` để hiện đường vào waitlist. | Mảng có `waitlistAvailable`. Mặc định chỉ trả slot requestable. Student bật `includeWaitlist=true` để nhận slot đủ điều kiện vào hàng chờ. | Web phải gửi đúng query và không suy ra khả năng vào waitlist chỉ từ `available:false`. |
| `GET /slots/{id}` | Contract hybrid cho lecturer sở hữu và Admin đọc meeting URL theo quyền. | DTO detail có `waitlistAvailable` nhưng không có meeting URL. Booking DTO có thể trả link theo trạng thái và quyền. | Kiểm lại nơi UI đọc link. |
| `GET /notifications`, `POST /notifications/{id}/read` | List có pagination, không có cursor replay của main. Mark-read trả DTO. | List có `cursor` và hỗ trợ `after`. Mark-read trả `204` không có body. | Client chờ JSON khi mark-read cần xử lý `204`. |
| SSE `GET /notifications/stream` | Bearer, không replay `Last-Event-ID`, kết nối lại và đối soát `since`. | Stream có sequence ID, hỗ trợ `Last-Event-ID` hoặc `after`. Bundled frontend dùng BFF proxy. | Giữ chiến lược reconnect phù hợp với backend. |
| `Idempotency-Key` | Header được CORS cho phép, booking chưa xử lý idempotency theo contract. | Được đọc ở create/reschedule booking và create group/recurring. Allocation có quy tắc nghiệp vụ riêng. | Có thể gửi lại cùng key ở các endpoint main hỗ trợ. Đừng dựa vào header để dedup khi chạy hybrid. |

Nguồn đối chiếu gồm [web contract](https://github.com/thien-0408/office-hours/blob/8e77057/docs/capstone-api-endpoints.md), [discovery main](../../backend/version1/src/main/java/eiu/officehours/service/DiscoveryService.java), [discovery hybrid](https://github.com/chaunhattang/office-hours/blob/e07a53c/OfficeHours/src/main/java/eiu/officehours/booking/api/OfficeHourReadController.java), [notification main](../../backend/version1/src/main/java/eiu/officehours/controller/NotificationController.java) và [notification hybrid](https://github.com/chaunhattang/office-hours/blob/e07a53c/OfficeHours/src/main/java/eiu/officehours/notification/api/NotificationController.java).

Main đã có group/recurring, analytics/research, dashboard-summary và allocation run/replay. Khi cập nhật contract để dùng main, giữ các API này trong inventory. Các trạng thái còn thiếu trong tài liệu hybrid chỉ áp dụng cho hybrid. [Ma trận main](API-MATRIX.md)

## Logic cần sửa hoặc thống nhất trên main

### 1. Cao khi cần đổi V1/V2 mà giữ nguyên client — lỗi confirm không đồng nhất

Nếu sinh viên đã có một booking `CONFIRMED` với giảng viên A, rồi giảng viên B confirm một request chồng giờ của cùng sinh viên, V1 gom lịch hẹn đã confirm vào kết quả conflict của sinh viên và ném `422 SCHEDULE_CONFLICT` (`6002`). V2 đọc `booking_commitments` và ném `409 BOOKING_TIME_CONFLICT` (`9012`). Hai luồng đều chặn confirm. Khác biệt nằm ở contract lỗi mà client dùng để hiển thị và quyết định refetch. Khi xung đột thuộc giảng viên, V1 đi vào `SLOT_UNAVAILABLE`, còn kiểm tra commitment của V2 vẫn dẫn đến `BOOKING_TIME_CONFLICT` nếu các điều kiện khác đều hợp lệ.

Chốt một cặp HTTP status/error và thống nhất schema `details` nếu frontend cần dùng chung. Ca kiểm thử HTTP nên tạo hai request PENDING cho hai slot khác ID, chồng giờ, khác giảng viên và không có timetable conflict. Confirm request đầu trước, sau đó confirm request còn lại và kiểm status, error, trạng thái request vẫn `PENDING` và không phát sinh event/notification thành công. Thêm đối chứng với cùng slot đã có người thắng để giữ riêng `409 SLOT_ALREADY_CONFIRMED`.

Nguồn gồm [conflict V1](../../backend/version1/src/main/java/eiu/officehours/service/ConflictService.java#L208), [validation V1](../../backend/version1/src/main/java/eiu/officehours/service/BookingService.java#L854), [rule V2](../../backend/version2/domain/src/main/java/eiu/officehours/domain/booking/BookingConfirmation.java#L19) và [ca kiểm tra conflict V2](../../backend/version2/web/src/test/java/eiu/officehours/web/ConfirmationIntegrationTest.java#L271).

### 2. Trung bình — confirm V2 bỏ qua locale của email

Luồng confirm V2 ghi trực tiếp vào `notification_deliveries` với `locale='en'` cho booking được confirm và các request bị tự động decline. Luồng notification chung lấy locale từ cấu hình `NOTIFICATION_EMAIL_LOCALE`. Khi đặt `vi`, các email từ confirm V2 vẫn render tiếng Anh.

Đưa locale cấu hình vào đường ghi outbox của confirm. Kiểm tra booking được confirm và request bị auto-decline đều dùng locale `vi`, event và delivery vẫn commit cùng transaction, và thay đổi này giữ nguyên các quy tắc opt-out email. [Gateway V2](../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java#L274) · [Notification queue](../../backend/version2/application/src/main/java/eiu/officehours/application/service/NotificationQueueService.java#L23) · [Cấu hình V2](../../backend/version2/web/src/main/resources/application.yaml#L57)

### 3. Trung bình — semantics của request confirm theo version

V1 và hybrid không khai báo body. V2 nhận `{reason?}`, validate tối đa 255 ký tự và ghi reason vào event. Client gửi body có thể bị từ chối khi dùng V2, trong khi client dựa vào audit reason sẽ không có field tương ứng khi chạy V1. V1 trả DTO `BookingResponse`; V2 dựng JSON bằng map và kiểm role/quyền trong use case/domain/gateway.

Client cần gửi request không có body khi phải chạy qua cả hai version. Nếu nhóm muốn hỗ trợ reason, cần chốt validation/audit cho cả V1 lẫn V2 và kiểm serialization của response. [Controller V1](../../backend/version1/src/main/java/eiu/officehours/controller/BookingController.java#L63) · [Controller V2](../../backend/version2/web/src/main/java/eiu/officehours/web/BookingController.java#L22) · [Use case V2](../../backend/version2/application/src/main/java/eiu/officehours/application/booking/ConfirmBooking.java#L19)

## Điều kiện chuyển backend và việc cần chốt

1. **Chọn backend đích theo chức năng web/mobile cần giữ.** Nếu dùng main, cập nhật client theo response main và chốt các hạng mục còn thiếu ở trên. Nếu tiếp tục dùng nhánh hybrid, đổi ô nhập khoa tự do của web Mochy thành picker lấy `GET /departments`. Web `d6c8134` hiện vẫn gửi text, nên tên khoa tự do có thể nhận `422` trên hybrid mới.
2. **Tách database theo dòng migration trước khi thử chuyển nhánh.** Main V1/V2 chia sẻ bộ migration V1–V19. Hybrid có lịch sử khác từ trước V16. Ví dụ, main dùng V15 cho allocation snapshots và V16 cho group capacity/recurring history, còn hybrid dùng V15 cho metadata phòng và V16 cho department codes. Flyway có thể từ chối database đã migrate nhánh kia. Muốn chuyển dữ liệu hiện hữu cần xác định schema/history gốc và thiết kế migration tiến riêng, chạy trên bản sao trước. [V16 main](../../backend/version1/src/main/resources/db/migration/V16__group_capacity_and_recurring_history.sql) · [V16 hybrid](https://github.com/chaunhattang/office-hours/blob/e07a53c/OfficeHours/src/main/resources/db/migration/V16__department_codes.sql)
3. **Giữ projection Firebase đúng theo source hybrid.** Tài liệu web local `b95917f` thiếu `startAtMs` và `endAtMs` trong đoạn RTDB. Code `e07a53c` và tài liệu web `origin/main` đều có hai field này cùng `startAt` và `endAt`. [Projection hybrid](https://github.com/chaunhattang/office-hours/blob/e07a53c/OfficeHours/src/main/java/eiu/officehours/realtime/service/ActiveBookingProjection.java) · [Contract RTDB web](https://github.com/thien-0408/office-hours/blob/8e77057/docs/capstone-api-endpoints.md#81-realtime-for-the-mobile-app-firebase)
4. **Kiểm tra trên HTTP trước khi công bố tương thích.** Dùng PostgreSQL test riêng, quan sát Flyway và readiness, rồi đối chiếu status/body/header và side effects của auth, discovery, confirm, notification/SSE và các nhánh lỗi ở cả V1/V2. Inventory 105 cặp method/path là kết quả tĩnh. Báo cáo bàn giao ghi full integration bị chặn khi PostgreSQL nạp `citext` trên máy Windows dùng để kiểm chứng. Đợt review này đọc source và Git diff, chưa chạy các ca HTTP. [Báo cáo kiểm chứng](../06-testing/VERIFICATION.md)
