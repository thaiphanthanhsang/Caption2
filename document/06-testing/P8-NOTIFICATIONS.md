# P8 — Notification, SSE và durable delivery

Trạng thái: backend đã kiểm chứng, UI/BFF đã nối; frontend runtime chưa kiểm chứng. Giữ cấu trúc theo tầng và code Lombok/if/for; phần khóa, lease, HMAC và SSE có chú thích cần giữ.

## Hợp đồng

- GET /notifications: page mặc định0/size20<=100, unreadOnly=false, since ISO Instant inclusive (tránh mất timestamp bằng nhau), after là cursor sequence không âm. Page có content/totalElements/totalPages/page/size/cursor (chuỗi). Chỉ thông báo của caller; cursor và rows cùng snapshot. DTO id UUID/type uppercase/title/body/createdAt/read/bookingId nullable, không trả payload/user/email/token.
- POST /notifications/{id}/read và /notifications/read-all trả204, idempotent. Người khác kể cả admin không đọc/đánh dấu thông báo hộ; foreign id404. Đếm unread bằng totalElements của unreadOnly=true&size=1.
- Accept-Language en/vi (có locale region và q-values), mặc định en; title/body sinh lúc đọc, payload nội bộ giữ nguyên. Preferences hiện có điều khiển email; in-app/SSE luôn giữ lịch sử. Pending/cancelled/security mail không có toggle riêng; confirmed/declined/waitlist/reminders theo bốn preference hiện có.
- GET /notifications/stream: SSE thật, bounded45s rồi reconnect, Last-Event-ID hoặc after cursor. ready event để đồng bộ snapshot, dotted lifecycle events cùng Notification DTO, heartbeat. Kiểm exp/active/role/ver trong mỗi poll; disconnect cleanup, tối đa64 connections/process và executor có giới hạn. Browser qua BFF cookie→bearer; polling15s luôn đồng bộ read changes/fallback, không giả kết nối live.

## Lưu bền và gửi

- V13 thêm notification sequence/dedup key và notification_deliveries. Notification và delivery commit cùng booking; không SMTP trước commit. Không tự gửi lại email lịch sử P7 chưa được enqueue; rows cũ vẫn đọc được trong app.
- Notification publish advisory704002030 chỉ sau user/slot locks của business caller. Nó giữ sequence theo thứ tự commit cho SSE reconnect, không giữ trong SMTP. Reminder cũng dùng user NO KEY UPDATE theo UUID → shared catalog → slot → booking trước publish.
- Worker claim theo FOR UPDATE SKIP LOCKED, commit claim/lease/attempt trước khi gửi. Claim token chặn worker cũ ghi đè kết quả sau reclaim; retry exponential/backoff, max attempts, dead/sent/skipped. SMTP không giữ transaction. Recheck active/preferences/booking or waitlist status trước gửi; expired/superseded reminder/offer không gửi. SMTP có thể gửi lặp nếu mất acknowledgment; không hứa exactly-once.
- Reminder upcoming trong cửa sổ24h trước CONFIRMED slot, một notification per booking/recipient/window bằng dedup DB; group members/lecturer active, cancel/reschedule invalidate trước SMTP. Scheduler disabled trong test profile; integration gọi worker qua fake SMTP.
- Password reset chuyển sang durable job cùng token hash. Token là HMAC-SHA256 domain riêng từ reset UUID và JWT secret (không lưu raw token/mail body trong DB/log); worker tái tạo cùng token để retry qua restart, kiểm hash/expiry/used/active trước gửi. Giữ JWT secret ổn định; rotate key làm job reset cũ bị skip. Security email bỏ qua notification preferences. Không còn queue RAM/AFTER_COMMIT cũ.
- Email mặc định en, cấu hình email-locale en/vi; in-app/SSE theo locale yêu cầu. Delivery chỉ lưu references/status/attempt/schedule/lease/failure class, không lưu SMTP diagnostics hay raw credentials.

## UI và kiểm chứng

- Nối notification page, phân trang/unread/mark read/all, badge thật trong shell; profile preferences đã có API, thêm mô tả phạm vi email. Provider scope theo user/role/locale, close SSE/abort fetch khi đổi user, giữ polling/reconnect và trạng thái lỗi thật.
- Không đổi group/recurring/waitlist/allocation workflows của mốc sau. Không gọi email thật ngoài test.
- Frontend theo CODEX.md: chỉ source/diff, không build/typecheck/tests/browser/cài dependency.

## Checklist

- [x] V13, DTO/errors/repository, render locale, API/read/cursor/ownership.
- [x] Atomic enqueue booking/reset, durable claims/retry/lease/stale guard, reminders.
- [x] SSE backend, BFF streaming/refresh/cancellation, polling/read/badge/preferences UI.
- [x] Integration PostgreSQL/fake SMTP: commit/rollback, locale/privacy, prefs, retry/restart/reclaim, reminder/expiry, SSE/reconnect/auth.
- [x] Package/regression và cập nhật TASKS/COMPLETED/DECISIONS/HANDOFF/API/schema.

## Kết quả và giới hạn thực tế

- `mvn -B -ntp -DlastModGranularityMs=-2000000000 package`: BUILD SUCCESS; javac193 main +10 test files. **101 tests đạt** (24 NotificationIntegrationTest +77 regression), 0 failures/errors/skips. Flyway V1–V13 và Hibernate validate trên PostgreSQL riêng; log backend/target/p8-check.log. P6 pilot regression p95 19,69ms. Test cluster đã dừng; không dùng .env/DB thật.
- P8 kiểm qua HTTP/JWT và fake JavaMailSender: own/admin privacy, DTO không payload/email/link riêng, vi/en, page/count/unread/read-all/idempotent read, since timestamp bằng nhau/cursor; enqueue cùng booking/rollback; thay preference trước delivery, inactive recipient, stale booking; SMTP retry từ DB qua instance worker mới, backoff/max-attempt DEAD, lease reclaim và fencing token; SMTP không giữ user lock; expired/reset-superseded/hash-only/key rotation/one-time reset; group reminders/dedup/batch progress/cancel; expired waitlist offer; SSE live/reconnect/Last-Event-ID, locale, authVersion revoke và exp; commit-order cursor không bỏ transaction trước chưa commit.
- Không khởi động lại cả process trong test: phục hồi đã kiểm bằng DB lease và worker instance mới. SMTP dùng mock có lỗi có kiểm soát, chưa kiểm Mailpit/SMTP server thật. SMTP có thể duplicate khi đã gửi nhưng chưa ghi SENT; lease/token bảo vệ state, không cung cấp exactly-once email.
- P7 lịch sử chưa có outbox không tự gửi email hàng loạt sau nâng cấp. Reminder sau khi đã gửi không thể thu hồi email; worker kiểm trạng thái ngay trước gửi, không khóa DB xuyên SMTP. DEAD/SKIPPED là trạng thái cuối, chưa có REST retry thủ công/retention job.
- SSE backend được kiểm HTTP thật; Next BFF/browser chỉ source/diff theo CODEX.md, chưa build/typecheck/tests/browser. Stream per-process64 connections, executor4..8/queue64, timeout45s, heartbeat/poll2s; BFF timeout55s, automatic reconnect và polling15s. Recheck active/role/ver/exp mỗi batch, không chỉ lúc connect. Publish advisory704002030 bảo đảm sequence theo commit cho mọi producer dùng NotificationService.
- Reset raw token chỉ tái tạo trong RAM từ HMAC domain riêng và stable JWT secret; không lưu encrypted/plain body hoặc raw token vào outbox. Thay secret làm pending reset jobs SKIPPED RESET_KEY_CHANGED; người dùng yêu cầu link mới. Chưa có key-version/keyring rotation workflow.
- Preferences đã có trong profile, giờ có hiệu lực khi gửi mail; in-app/SSE không bị tắt theo preference. Email locale là cấu hình server en/vi, không phải trường locale theo user. Notification page/shell dùng UUID, dữ liệu thật, hiển thị kết nối/polling và lỗi thật.
