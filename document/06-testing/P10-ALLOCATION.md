# P10 — Allocation policies, audit và Admin override

Trạng thái: backend đã kiểm chứng; UI/BFF đã nối API thật, frontend runtime chưa kiểm chứng. Tiếp nối P9.

## Hợp đồng và phạm vi

- Bốn tên cố định FCFS/NEED/ROUND_ROBIN/HYBRID, một policy active toàn hệ thống. Seed mặc định FCFS để giữ hành vi P9; không xóa policy qua API. POST chỉ tạo tên còn thiếu, PATCH thay toàn bộ config, activate atomic. Chỉ Admin quản trị/đọc policy và allocation audit.
- Công thức theo frontend/docs/allocate-engine.md và engine.ts: need=clamp(days/90), wait=clamp(hours/168), FCFS score theo rank; NEED mặc định1/0, HYBRID0.5/0.3/0.2, RR cap1. So sánh score chưa làm tròn, tie UUID string tăng dần; lưu score4digits. HYBRID port đúng seededHash/mulberry32 32bit, cùng vector UUID Java/TS.
- Config strict theo policy, số hữu hạn0..100, tổng trọng số>0, maxPerWindow1..100; extension windowDays1..365 mặc định30 (RR). Không dùng số ngẫu nhiên giả làm lịch sử hoặc client tự khai lịch sử.
- Need lấy ngày thực từ booking COMPLETED đã kết thúc, owner và group participant, ưu tiên lecturer hiện tại rồi any lecturer. Access RR tính booking CONFIRMED/COMPLETED/NO_SHOW có confirmedAt trong rolling window (fallback createdAt cho legacy), cộng OFFERED còn hạn của sinh viên trong window, toàn hệ thống; bỏ cancelled/declined. Input và cutoff được snapshot, không truy lại lịch hiện tại khi replay.
- V15 thêm allocation_runs và snapshots per event; giữ V1–V14. Snapshot gồm engine version, trigger/actor, policy name/config/version, now/seed, slot metadata, candidate IDs/requestedAt/need/access/eligibility/reason/raw score. Mọi active WAITING candidate (kể cả bị conflict hoặc policy cap) có SELECTED/SKIPPED event; queue inactive nằm ngoài active candidate pool. Override event có policy/score/seed NULL, actor/reason bắt buộc.
- P9 issuer là coordinator duy nhất, được scheduler, instructor offer-next và Admin run-allocation dùng chung. Candidate users locks → shared policy config lock → shared semester catalog → slot → queue → snapshot/event/offer → notification cuối. Policy writes dùng Admin advisory → actor → exclusive policy lock; không lấy locks ngược. Không có selector FCFS_PILOT chạy song song engine mới.
- TTL/version/expiry/accept của P9 được giữ. Offer đang còn hạn trả cùng offer và run cũ, không rescore/gia hạn. Full/closed/withdrawn/past không chạy allocation mới. Expire queue rows trước selection nhưng defer publish hết hạn đến sau toàn bộ locks/writes cần thiết. Empty/capped/conflicting pool lưu NO_ELIGIBLE run khi slot hợp lệ; background vẫn xoay checkedAt.
- WAITING tiếp tục không reserve. Business release commit → scheduler DB scan5s, ordinary confirm có thể thắng trước offer. P10 ghi đúng giới hạn này, không hứa strict fairness cho mọi lượt đặt thường.
- Admin override chỉ slot OPEN/published/future với không có CONFIRMED. Có thể thay outstanding offer, tăng version và audit cancellation trước tạo/reuse entry của target. Kiểm active/student/current source/semester/timetable/group, capacity; không bypass nguồn. Target có pending riêng được DECLINED rồi tạo confirmed trong cùng TX; không chuyển identity booking cũ. Confirmed đang có không bị đá ra. Retry khi target đã fulfilled cùng slot/reason trả booking hiện tại, không nhân event.
- API baseline policy CRUD/activate, run-allocation, override, events/list/detail; extensions GET allocation-runs/{id} và POST /allocation-runs/{id}/replay đọc snapshot, không mutation. List page/size/slot/policy/decision/from-to, sort cố định allocatedAt/id; max366days. Override body studentId/reason, run body seed optional.
- Frontend Admin policies/config/activate/run/override/event detail/replay dùng UUID và API thật, bỏ fake CRUD/log. Thư viện engine hỗ trợ cả UUID và numeric demo IDs để không phá research UI chưa đến P12. Chỉ review source/diff theo frontend/CODEX.md; chưa chạy frontend checks.

## Checklist

- [x] Plan, V15, DTO/error categories/config validation và bốn thuật toán.
- [x] Policy management, DB history batch, immutable run/candidate snapshots, query/replay.
- [x] Dùng engine chung cho jobs/manual; override atomic/version/notification/booking guards.
- [x] PostgreSQL tests: vectors/replay/permissions/activation/races/rollback/cap/history.
- [x] BFF/Admin UI thật, source review; package/regression và cập nhật tài liệu bàn giao.

## Kết quả và giới hạn

Package executable JAR thành công; **170 tests đạt** (27 P10 integration +8 P10 engine +135 regression), 0 failures/errors/skipped; 222 main +13 test Java. Flyway V1–V15/Hibernate validate trên native PostgreSQL18 test cô lập; log backend/target/p10-check.log. Cluster được dừng trong finally; không dùng .env hoặc DB thật. Đã sửa dòng khai báo enum bị thiếu ở RefreshTokenError.java, giữ nguyên error codes.

Kiểm chứng policy seed/duplicate/strict config/global activation race; FCFS/NEED/HYBRID/RR inputs thật; group UNION dedup/access confirmation time/active offers; mọi active candidate có event; no-eligible run; snapshot immutability/replay sau đổi config/tên/lịch; millisecond timestamp boundary; strict int32 seed; concurrent allocators/shared-student RR; admin privacy/filter/page; override receipt/idempotent retry/withdraw old offer/255-char reason/own pending replacement; accept vs override và expiry vs override; database trigger forced rollback run và OVERRIDDEN event sau booking/outbox writes. P9 regressions gồm confirm-vs-offer, double accept, expiry và timetable races vẫn đạt qua engine mới.

Background scan5s; NO_ELIGIBLE/invalid-source attempts chờ60s trước tự thử lại để hạn chế audit noise. Successful/existing offer giữ checkedAt=null; decline/expiry/cancel sau đó được scan ngay kỳ kế tiếp. Join mới reset checkedAt để queue có candidate mới được thử ngay; manual run bỏ cooldown. Kiểm queue rotation/cooldown bằng PostgreSQL.

Engine time chuẩn hóa milliseconds trước tính/lưu để DB round microseconds không làm replay lệch. FCFS so requestedAt ở millisecond precision rồi UUID; vị trí hàng chờ vẫn là thứ tự đăng ký, không bảo đảm winner khi policy khác FCFS. Config snapshot lưu cả defaults hiệu lực, policy version và engine version; thay công thức/defaults phải tăng engine version và giữ support version cũ nếu muốn replay lịch sử.

Override giữ nguyên nguồn/publication/time/conflict/capacity, không đẩy CONFIRMED ra khỏi slot. Own individual PENDING được DECLINED rồi tạo replacement CONFIRMED atomically; own pending group bị từ chối để giữ group lifecycle P11. Override of a fulfilled entry chỉ replay nếu cùng actor/reason và booking link; trường hợp khác409. Outstanding offer cũ tăng version và CANCELLED; notification dùng dotted waitlist.expired hiện có với administratorReassignment=true nhưng title/body nói rõ offer bị thu hồi, không báo sai là tự hết hạn. Worker kiểm đúng CANCELLED/flag/version; email cũ bị skip. Booking confirmation ghi rõ administrator assignment cho student/lecturer. Reason đầy đủ ở allocation event/booking audit; lifecycle waitlist ghi lý do ngắn để giữ limit255.

UI Admin policy config/activate, slot picker thật theo semester, student picker UUID, manual run, override confirmation, events filters/page/detail/snapshot/replay đã nối BFF; bỏ fake CRUD/delete/events/success trong trang allocation. Type engine generic giữ numeric demo và UUID live. Source/diff review đã thực hiện; **chưa chạy frontend build/typecheck/tests/browser hoặc TS vectors** theo CODEX.md. Shared fixture và cách đọc code: P10-ALLOCATION-VECTORS.md.

WAITING không reserve; regular confirm có thể thắng trong cửa sổ trước OFFERED commit. Không claim policy fairness cho toàn bộ booking thường. P12 còn metrics/experiments/synthetic demand; nghiên cứu phải dùng snapshots/outcomes thật và loại OVERRIDDEN theo định nghĩa. P13 còn retention/audit size/SMTP network/Docker/process restart/BFF/browser end-to-end. Mốc kế tiếp P11 — group/capacity/recurring.
