# Cấu hình môi trường

Hai backend nạp `.env` từ working directory bằng LocalEnvironmentPostProcessor đăng ký tại spring.factories. Environment process/IDE ưu tiên hơn file. Root `.env` chỉ dùng cho Compose; không tìm `.env` từ thư mục cha. Không commit secrets.

## Hai backend

| Biến | Bắt buộc / mặc định | Ý nghĩa |
|---|---|---|
| `BOOKING_NOTICE_PERIOD` | `PT24H` | Thời gian báo trước đặt/hủy |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000` | Origin được phép |
| `DB_PASSWORD` | Bắt buộc, tự cung cấp | Database password riêng |
| `DB_URL` | Bắt buộc, tự cung cấp | JDBC PostgreSQL URL |
| `DB_USERNAME` | Bắt buộc, tự cung cấp | Database user |
| `DEV_SEED_ENABLED` | `false` | Java dev seed tối thiểu; giữ false khi dùng SQL demo |
| `DEV_SEED_PASSWORD` | Tùy chọn, rỗng | Password nếu bật Java dev seed |
| `FRONTEND_URL` | `http://localhost:3000` | Origin cho link email |
| `JWT_ACCESS_TTL` | `15m` | Thời hạn access token |
| `JWT_AUDIENCE` | `officehours-bff` | JWT audience |
| `JWT_ISSUER` | `officehours` | JWT issuer |
| `JWT_REFRESH_TTL` | `30d` | Thời hạn refresh token |
| `JWT_RESET_TTL` | `30m` | Thời hạn reset link |
| `JWT_SECRET_KEY` | Bắt buộc, tự cung cấp | Secret ký JWT >=32 bytes; cùng giá trị hai bản |
| `NOTIFICATION_EMAIL_LOCALE` | `en` | Ngôn ngữ email |
| `NOTIFICATION_JOBS_ENABLED` | `true` | Bật worker thông báo |
| `SERVER_PORT` | `8080` | Port chung, giữ 8080 |
| `SMTP_AUTH` | `false` | Bật SMTP authentication |
| `SMTP_FROM` | `officehours@eiu.edu.vn` | Địa chỉ người gửi |
| `SMTP_HOST` | `localhost` | SMTP hostname |
| `SMTP_PASSWORD` | Tùy chọn, rỗng | SMTP password riêng |
| `SMTP_PORT` | `1025` | SMTP port |
| `SMTP_STARTTLS` | `false` | Bật SMTP STARTTLS |
| `SMTP_USERNAME` | Tùy chọn, rỗng | SMTP username |
| `WAITLIST_BATCH_SIZE` | `20` | Số phần tử mỗi batch |
| `WAITLIST_JOBS_ENABLED` | `true` | Bật worker waitlist |
| `WAITLIST_MAX_ACTIVE_PER_SLOT` | `200` | Giới hạn hàng chờ mỗi slot |
| `WAITLIST_OFFER_TTL` | `PT15M` | Thời hạn offer ISO duration |

`SPRING_PROFILES_ACTIVE=dev` bật Swagger/dev; `APP_LOAD_DOTENV=false` tắt nạp local (Compose đặt sẵn). Native DB_URL là `jdbc:postgresql://localhost:5432/officehours_demo`; Docker từ host là `jdbc:postgresql://localhost:5434/officehours_demo`. Mẫu backend giữ 5433/officehours của cấu hình dev cũ; setup.ps1 đổi thành 5434/officehours_demo cho root Compose, native cần chỉnh 5432.

## Frontend và Compose

| Biến | Nơi dùng | Bắt buộc / ví dụ |
|---|---|---|
| `API_BASE_URL` | frontend server | Bắt buộc: http://localhost:8080/api/v1; Docker http://backend:8080/api/v1 |
| `APP_ORIGIN` | frontend server | Đặt http://localhost:3000 cho kiểm tra Origin |
| `AUTH_COOKIE_PREFIX` | frontend server | Tùy chọn, mặc định oh; giữ nguyên khi chuyển backend |
| `BOOKING_API_BASE_URL` | frontend server | Override confirm lịch sử; để unset trong mô hình một backend |
| `PORT` / `HOSTNAME` | Next runtime | Compose 3000 / 0.0.0.0; native giữ 3000 |
| `COMPOSE_DB_PASSWORD` | root .env | Bắt buộc cho Compose; setup sinh ngẫu nhiên |
| `JWT_SECRET_KEY` | root .env | Bắt buộc cho Compose; setup sinh ngẫu nhiên |

Không cần NEXT_PUBLIC_ cho các biến trên. `.env.local` đổi cần restart frontend. Đổi root password không thay password volume đã tồn tại. Setup giữ file đã có, nên tự kiểm tra DB/JWT/origin của cả hai backend.

## Test riêng

`OFFICEHOURS_TEST_DB_URL`, `OFFICEHOURS_TEST_DB_USERNAME`, `OFFICEHOURS_TEST_DB_PASSWORD` chỉ trỏ PostgreSQL test riêng. `OFFICEHOURS_TEST_DB_PORT` dùng Compose test V1, mặc định 25433; V2 Compose test dùng 25434. Profile test và `app.load-dotenv=false` ngăn nạp `.env` dev. Không trỏ test vào database demo/production. [Lệnh kiểm thử](../06-testing/VERIFICATION.md).
