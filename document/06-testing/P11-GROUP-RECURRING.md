# P11 — Capacity, group và recurring

Trạng thái: backend package189 tests đạt (19 P11 +170 regression), UI/BFF đã nối; frontend runtime sẽ kiểm P13. V16/V17 đã validate trên PostgreSQL riêng, cluster đã dừng. Log backend/target/p11-check.log.

- Capacity rule/ADD default1,1..50; BLOCK chỉ capacity1. Generator cập nhật capacity ở slot mới/unreferenced; mọi history giữ nguyên metadata theo P5.
- POST /bookings/group body slotId/topic/participantEmails1..49; resolve active STUDENT emails, unknown422 với unresolvedEmails, duplicate/self422, overflow409. Owner đếm một lần; participant rows chỉ additional members. Individual POST /bookings giữ contract cũ.
- POST /bookings/{id}/participants body email: owner/existing member, group PENDING/CONFIRMED future; resolve/recheck email dưới locks, cap/all members current conflicts/source/publication, confirmed own slot được loại khỏi conflict sau proof. Add cùng member retry200 không thêm audit. DELETE /bookings/{id}/participants/{studentId}: self/Admin, owner không thể leave (hãy cancel cả booking), chỉ future active, missing membership retry204. Member cũ mất quyền xem detail sau leave; lịch sử đã diễn ra không sửa.
- Member mutations lấy scalar identity/current members/new member trước sorted users NO KEY UPDATE → catalog → slot → booking/members. Membership đổi giữa discovery và locks trả409 retry. Mutations/events/notifications atomic; actor hiện tại recheck JWT. Không mời/tạo account mới.
- Recurring POST body lecturerId/semesterId/ISO day1..7/startTime/endTime HH:mm; chỉ future dates của semester, max106weeks. Chọn concrete published/requestable exact slots, skip lecturer unavailable/exception/missing/full/offer, lưu skipped dates/reasons. Personal conflict/duplicate active request làm rollback cả create; cần>=1 occurrence. Mỗi occurrence PENDING chờ lecturer, không tự confirm từ Student.
- Parent/list/detail bao gồm occurrences lean UUID/start/end/status, skipped snapshot, status ACTIVE/CANCELLED/ENDED. Create optional Idempotency-Key có snapshot riêng; active identical series409. Không auto tạo thêm khi lecturer đổi availability sau create.
- Cancel future only, parent cancelled flag giữ history; tuân notice P7, toàn bộ future active occurrences atomic, Admin cần reason nếu trong notice qua query reason optional. Past/ongoing untouched; retry204. Reschedule một occurrence giữ parent link và lịch sử gốc.
- Recurring batch khóa toàn bộ users/catalog/slots/bookings trước notification; không gọi nhiều HTTP transition hoặc acquire locks sau publish. LocalTime dùng SqlTypes.LOCAL_TIME/Asia/Ho_Chi_Minh.
- Kiểm PostgreSQL/group capacity/member races/shared-student/series retries/cancel notice/rollback, UI/BFF UUID và checks trong P13.

## Kết quả cuối đợt

P11 focused19 tests đạt; regression P12 nâng tổng package lên205 tests. Frontend production build/typecheck/shared vectors đạt tại P13; HTTP/BFF group/member/recurring được kiểm trong môi trường test riêng. V16–V18 đã áp dụng trên database test, không sửa migration cũ và không chạy trên database thật.
