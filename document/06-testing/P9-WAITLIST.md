# P9 — Waitlist, reservation và expiry

Trạng thái: backend đã kiểm chứng, giao diện/BFF đã nối API (chưa chạy frontend runtime). Giữ cấu trúc theo tầng và DTO Lombok, thêm chú thích phần khóa/expiry/phiên bản offer.

## Hợp đồng

- POST /slots/{id}/waitlist Student →201 entry WAITING, body rỗng. Chỉ published/future/active/source/semester hợp lệ, không trùng lịch học/CONFIRMED/group hoặc có active request cùng slot. Slot phải FULL/có confirmed/có offer hoặc đã có queue; slot tự do khuyên request booking. Tối đa200 active entries/slot.
- GET /waitlist/me Student →array mọi trạng thái của mình. DTO UUID: id/slotId/lecturerId/lecturerName/department/desiredSlotLabel/position/status/startAt/endAt/requestedAt/offeredStartAt/offeredExpiresAt/offerVersion/bookingId/offerExpired. Position chỉ WAITING active, FIFO requestedAt/id; không có email/identity sinh viên khác. Offer hết hạn trong GET vẫn giữ persisted status, offerExpired=true; GET không mutate.
- GET /slots/{id}/waitlist Lecturer owner/Admin →array queue active với studentId/name/email/requestedAt/position/status/offerVersion/offerExpiresAt. Không cho student xem queue người khác. GET /lecturers/me/slot-waitlist Lecturer →groups slotId/start/end/queue, default14days/max31days; extension /lecturers/{id}/slot-waitlist cho owner/Admin và optional semesterId/date bounds.
- DELETE /waitlist/{id} owner →204, WAITING/OFFERED→CANCELLED; terminal leave idempotent. POST decline owner cần offerVersion, OFFERED còn hạn→CANCELLED. POST accept owner cần offerVersion, còn hạn và eligibility →200 Booking CONFIRMED +FULFILLED entry; retry cùng version trả cùng booking hiện tại, không tạo lặp.
- Unique(slot,student) được giữ: CANCELLED/EXPIRED có thể rejoin cùng UUID, requestedAt mới, reset score/offer times/link; không reset offerVersion. FULFILLED không rejoin. Mỗi offer tăng version để old-tab accept/decline không tác động offer sau. Boundary now>=expires là hết hạn.
- Expired accept/decline trả409 OFFER_EXPIRED nhưng COMMIT EXPIRED/audit/notification trước response; exception riêng noRollbackFor. Stale version409 không làm đổi offer mới.

## Offer và booking

- P9 có FIFO pilot thật: background scan slot vừa trống, recheck current eligibility, offer người đăng ký sớm nhất đủ điều kiện, giữ slot tối đa15m và không quá startAt. Publish waitlist.offered qua P8. Không ghi allocation research events giả; P10 thay selector bằng policy/run snapshots.
- Extension POST /slots/{id}/waitlist/offer-next Lecturer owner/Admin cho hỗ trợ vận hành; không chọn tùy ý student. Có offer còn hạn thì trả offer hiện tại, không kéo dài deadline. Không candidate đủ điều kiện trả204. Scheduler chạy sau khi transaction hủy/decline booking đã commit, DB queue là nguồn scan bền vững; request/confirm và offer cạnh tranh dưới cùng lecturer/slot lock.
- Expiry job chuyển OFFERED quá hạn→EXPIRED, release trước offer tiếp theo (unique index hiện áp mọi OFFERED, kể cả timestamp đã hết). Callback SMTP/SSE chỉ qua atomic P8 outbox. Slot scan lưu checkedAt để batch không bị các slot chưa có candidate hợp lệ chặn mãi.
- Accept chỉ bỏ guard của đúng reservation sau proof owner/version/deadline; giữ publication/source/time/conflict/active/capacity. Tạo confirmed booking/event/auto-decline pending competitors/notifications và FULFILLED cùng transaction. Không gọi HTTP confirm lecturer từ student, không bypass source bằng assessExistingBooking.

## Khóa và giới hạn

- Scalar IDs trước entity load; admin advisory704002026 nếu có → toàn bộ affected users NO KEY UPDATE UUID string order → shared catalog → slot → queue/booking. Issuer khóa tối đa200 queued users trước slot; nếu join thay membership giữa discovery/lock trả409 để retry, không lấy thêm user lock ngược thứ tự.
- Publish advisory704002030 chỉ sau business locks; không acquire business locks sau notification. Dùng batch conflict cho candidates, không query từng sinh viên/slot. Không SMTP trong business transaction.
- V14 thêm offer_version/fulfilled_booking_id, waitlist_events immutable order và slots.waitlist_checked_at; giữ V1–V13/exclusion/unique offer, giữ lịch sử qua regenerate.
- UI own queue/leave/accept/decline và instructor transparency, join từ slot detail/409, UUID/refetch/error/countdown. Countdown chỉ hiển thị, server quyết định expiry. Frontend source/diff theo CODEX.md, chưa build/typecheck/tests/browser.

## Checklist

- [x] V14/DTO/errors/repositories/batch conflict và booking accept helper.
- [x] Join/list/queue/aggregate/leave/accept/decline, FIFO offer/expiry jobs và audit/notification.
- [x] Kiểm PostgreSQL: quyền/privacy, source/publication/time/conflict, retry/version, races accept/expiry/request/confirm, rollback và queue ordering/progress.
- [x] BFF/UI thật, bỏ mock/placeholder trong phạm vi waitlist.
- [x] Package/regression và cập nhật docs/checklist/handoff/API/schema.

## Kết quả kiểm chứng và giới hạn

Package executable JAR thành công; **135 tests đạt**, 0 failures/errors/skipped (34 P9 +101 regression), javac204 main +11 test files. Flyway V1–V14/Hibernate validate trên PostgreSQL18 cô lập, không dùng .env hay DB thật. Log: backend/target/p9-check.log. Native cluster được dừng trong finally.

34 ca P9 bao gồm quyền/privacy/queue scope, slot FULL/free/withdrawn/past/closed, duplicate/group/timetable/active booking, join/rejoin/audit, FIFO và UUID tie-break, cap với hai request song song, aggregate bounds, reservation/expiry/version/idempotent replay, deadline tại startAt, batch skip candidate bận/inactive, offer/expiry jobs, slot scan rotation, stale mail version, source/publication/current timetable khi accept. Race double accept, accept/decline, accept/expiry worker, two issuers, confirm/offer và accept/timetable đều kiểm trên HTTP/PostgreSQL thật. Trigger ép lỗi ACCEPTED sau khi tạo booking/publish xác nhận rollback booking, auto-decline, waitlist history và notifications; outbox không còn bản ghi mồ côi.

Weekly includeWaitlist=true cho student có thể hiện slot đầy chỗ nhưng đủ điều kiện join; mặc định discovery vẫn chỉ slot requestable. DTO weekly thêm waitlistAvailable. Queue aggregate giới hạn1000slots và5000rows; quá giới hạn trả422 để thu hẹp range. Mail payload có offerVersion; worker bỏ email của version cũ sau rejoin, payload legacy không có version chỉ dùng với entry version0.

Frontend own queue và lecturer/Admin availability queue đã bỏ mock/placeholder, dùng UUID, refetch theo notification revision/poll15s, loading/error/retry, pending submit và gửi version của entry đang hiển thị. Không tự gán FULFILLED/EXPIRED theo đồng hồ trình duyệt. Giao diện được review source/diff; **chưa build/typecheck/tests/browser/BFF end-to-end** theo frontend/CODEX.md. SMTP network/process restart và Docker vẫn chưa kiểm chứng.

FCFS_PILOT chỉ là cơ chế vận hành P9; không phải bằng chứng so sánh policy, không tạo allocation_events giả. WAITING không khóa chỗ: trong khoảng trước khi scheduler commit OFFERED, request/confirm bình thường vẫn có thể thắng dưới lock chung. P10 phải quyết định bảo đảm fairness/trigger tại business release và bổ sung policy/config/run/candidate snapshots cùng override audit. Những mục này chưa hoàn thành.
