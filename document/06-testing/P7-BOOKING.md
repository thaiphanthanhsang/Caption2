# P7 — Booking lifecycle

Trạng thái: backend đã kiểm chứng, UI đã nối API; frontend runtime chưa kiểm chứng. Đọc cùng P5/P6 và HANDOFF; giữ cấu trúc theo tầng, DTO Lombok và giải thích phần transaction/lock bằng chú thích tiếng Việt.

## Hợp đồng thực hiện

- POST /bookings Student nhận slotId UUID, topic optional <=255, participantEmails chỉ chấp nhận rỗng ở P7 (tạo nhóm thuộc P11). Trả 201 Booking PENDING; pending không giữ slot. Published/OPEN/future/source/semester/lecturer/student/conflicts/offers phải hợp lệ. Unavailable trả409 cùng waitlistAvailable; personal conflict trả422.
- GET /bookings phân trang own/student participant, lecturer sở hữu slot, admin mọi booking. Filter status, semesterId, from/to ISO date inclusive tối đa366 ngày, q, lecturerId/studentId (hai filter identity chỉ Admin). Size<=100, sort startAt/endAt/createdAt/id, ổn định id. Detail chỉ owner/student participant/lecturer/Admin, người ngoài trả404.
- Booking DTO UUID: id/slotId/lecturerId/studentId/lecturerName/studentName/department/topic/startAt/endAt/status/meetingUrl/participants/declineReason/createdAt/confirmedAt/cancelledAt/group/semesterId. Link hiệu lực booking override hoặc slot link, chỉ trả cho CONFIRMED/COMPLETED/NO_SHOW và người được xem booking. Participants chỉ trong booking scope.
- Confirm/decline chỉ lecturer sở hữu. PENDING→CONFIRMED sau recheck, slot FULL, auto-DECLINED các PENDING khác cùng slot và ghi events/notification cùng transaction; loser confirm trả409 SLOT_ALREADY_CONFIRMED. Confirm booking có source bị rút vẫn được nếu không có conflict hiện tại; không tự conflict với chính request. Không bypass offer reservation.
- Cancel PENDING/CONFIRMED bởi owner student hoặc lecturer; group participant không được hủy cả nhóm. Admin có thể override notice với reason bắt buộc; vẫn chỉ cancel trạng thái hợp lệ và trước start. Notice mặc định PT24H, cấu hình app.booking.notice-period; đúng biên 24h được phép. Reschedule chỉ owner student, cùng lecturer, khác slot, notice áp dụng lịch cũ và target; cancel+new PENDING cùng transaction, rollback nếu target lỗi, giữ participants của nhóm đã tồn tại. Không đổi slot_id/time_range booking cũ.
- Complete/no-show chỉ lecturer sở hữu, CONFIRMED và now>=endAt; terminal state immutable. PATCH link HTTPS<=500, explicit null xóa override, không áp dụng khi booking DECLINED/CANCELLED. PATCH meeting-record nhận attended bắt buộc, notes<=10000; chỉ COMPLETED/NO_SHOW đã kết thúc và attended khớp status. GET meeting-record trả object hoặc404, cùng quyền xem booking.
- GET timeline trả events thực tế id/label/at/status/fromStatus/actorId/reason/relatedBookingId; dữ liệu trước P7 không được bịa lịch sử. REQUESTED/CONFIRMED/AUTO_DECLINED/DECLINED/CANCELLED/RESCHEDULED/COMPLETED/NO_SHOW/LINK_UPDATED/RECORD_UPDATED append cùng transaction. V12 thêm booking_events và booking_idempotency.
- Idempotency-Key optional non-space printable ASCII1–128 cho create và reschedule. Cùng actor/key/operation/body replay nguyên DTO snapshot; khác payload/operation409. Persist snapshot cùng transaction; lỗi không giữ key. Replay kiểm active/current JWT và không tạo audit/notification lặp.

## Khóa và giao dịch

- P7 khám phá UUID bằng scalar query trước khi load entity; khóa toàn bộ actor/lecturer/student/participants theo UUID string tăng dần, rồi recheck actor JWT, shared catalog, slot theo startAt/id, cuối cùng booking. Admin advisory704002026 luôn lấy trước user locks khi actor ADMIN. Không khóa actor trước rồi quay lại lấy user có thứ tự nhỏ hơn.
- P4/P5 non-admin chỉ khóa một owner, admin cùng advisory; không cần thay bằng global scheduling mutex. Mọi P7 mutation đều khóa lecturer, nên request/confirm/cancel/reschedule cùng lecturer tuần tự với timetable/regenerate. P11 participant mutation phải khóa cùng lecturer trước khi đổi membership để danh sách dùng khám phá không đổi ngoài coordinator này.
- Hai P7 operations nhiều users dùng cùng thứ tự; không load User/Slot/Booking entity trước lock để tránh persistence context stale. DB exclusion vẫn là lớp bảo vệ cuối. Không catch rồi tiếp tục ghi trong transaction PostgreSQL đã lỗi.
- ConflictService dùng chung; existing booking/reschedule bỏ commitment của booking cũ, không bỏ xung đột với booking khác. Check group participant hiện có dù create group thuộc P11. Khi hủy mở lại FULL slot nhưng giữ CLOSED/published; expiry/allocation chưa được giả lập, P9/P10 sẽ nối vào sự kiện slot released.
- P7 ghi notifications nội bộ trong transaction, không gửi SMTP/SSE. REST/durable delivery/preferences/reminders thuộc P8; không gọi dịch vụ nhắn tin bên ngoài.

## Checklist

- [x] V12/entities/repositories/DTO/category errors/configuration.
- [x] Request/query/detail/transition/reschedule/idempotency/timeline/record.
- [x] Kiểm PostgreSQL: ownership/active/privacy/state/notice, revalidation, participants, atomic rollback, duplicate retry và concurrency.
- [x] BFF/UI request/list/detail/confirm/decline/cancel/reschedule/record/timeline, UUID; bỏ mock trong các màn đã nối.
- [x] Package/regression và cập nhật checklist/decisions/handoff/API/schema bằng kết quả thực tế.

Frontend theo CODEX.md: chỉ source/diff, không build/typecheck/tests/browser khi chưa được yêu cầu. Các aggregate analytics/recurring/waitlist còn theo mốc riêng.

## Kết quả kiểm chứng

- Package executable JAR thành công, javac 177 main +9 test files. 77 tests đạt (21 BookingIntegrationTest +56 regression), 0 failures/errors/skipped. Flyway validate V1–V12 và Hibernate validate trên PostgreSQL test cô lập; log backend/target/p7-check.log. Cluster đã dừng, không dùng .env/DB thật.
- HTTP/JWT thật, fixed Clock 2026-10-26T00:00Z: scope list/detail/timeline/record, pending không giữ chỗ, auto-decline/winner privacy, duplicate request, student timetable đổi sau request, inactive student, publication/offer/past guards, withdrawal vẫn confirm được, teaching recheck, notice 24h boundary/admin reason, cancel/reopen, reschedule same lecturer/immutable old identity, retry snapshot và group participant preservation.
- Test trigger cố ý gây lỗi INSERT replacement sau cancel xác nhận rollback booking cũ/slot/events/idempotency; không chỉ kiểm validation trước ghi. Meeting URL explicit-null/HTTPS/credential và hidden-before-confirm; complete/no-show/time/record mismatch, duplicate record không nhân audit.
- Race: hai confirm cùng slot; hai lecturer confirm lịch trùng của cùng student; retry cùng key; cancel vs confirm; student timetable write vs confirm. Kết quả chỉ state hợp lệ, không double-confirm hoặc vừa lưu class vừa confirmed bị trùng.
- Khóa users P7 là PostgreSQL FOR NO KEY UPDATE theo UUID string. Nó vẫn serialize với FOR UPDATE của auth/timetable/availability, cho phép FK KEY SHARE của notification gửi cho pending loser trong lúc student đó chờ lecturer. Không đổi P4/P5 sang một mutex toàn hệ thống. Có kiểm membership sau lock; thêm member trong P11 phải tuân theo cùng thứ tự.
- Frontend chỉ source/diff: request modal, list/filter/page/bulk thật, detail/transitions/reschedule/meeting URL/record/timeline, BFF giữ Idempotency-Key qua refresh và trạng thái201 create/200 transitions. Retry giữ key theo payload; UI không khẳng định booking được giữ hoặc trạng thái đã lưu trước API success.
- Student/lecturer dashboard booking preview và recent bookings admin dùng API thật. Aggregate admin/analytics vẫn có nhãn sample data đến P12; recurring/create group và waitlist/offer delivery chưa triển khai. Numeric demo types còn dùng ở những domain đó, LiveBooking UUID của P7 ở lib/office-hours/bookings.ts.

Giới hạn: notifications P7 mới là dữ liệu nội bộ atomic, chưa có REST/SSE/email delivery. Cancel/decline chưa tự chạy allocation (P9/P10). Không có cron auto-complete, lecturer dùng action thủ công. Idempotency snapshots hiện lưu bền theo actor, chưa có retention job; không tự xóa bản ghi để cho phép request lặp. Frontend chưa chạy build/typecheck/tests/browser theo CODEX.md.

Rà soát cuối đã kiểm liên kết chi tiết và slot đúng lecturer; cờ PATCH meetingUrlPresent có @JsonIgnore, client không thể giả cờ để xóa link. Package cuối gồm 77 tests, có kiểm COUNT khi đủ trang, bộ lọc admin/identity/status/date và giả cờ presence. Log backend/target/p7-check.log: BUILD SUCCESS, 0 failures/errors/skips. Frontend vẫn chỉ kiểm qua source/diff.
