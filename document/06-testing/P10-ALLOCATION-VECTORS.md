# P10 — Vectors Java/TypeScript và cách đọc code

Fixture dùng chung: `backend/src/test/resources/allocation-vectors.json`. Java kiểm bằng `AllocationEngineTest.sharedUuidVectorsMatchAllFourPoliciesAndPerCandidateRandomDraws`. Thư viện TS `frontend/lib/allocation/engine.ts` hỗ trợ UUID string cho live data và giữ generic mặc định numeric cho demo research cũ.

Thời điểm tính: 2026-10-26T00:00:00Z; seed1337. UUID A/B/C lần lượt kết thúc000001/000002/000003. A chờ2h, last meeting5days, access0; B chờ5h, last meeting80days, access1; C chờ1h, last meeting20days, access0. Config mặc định.

| Policy | Winner | Score A | Score B | Score C |
|---|---|---|---|---|
| FCFS | B | 0.5 | 1 | 0 |
| NEED | B | 0.0556 | 0.8889 | 0.2222 |
| ROUND_ROBIN | A | 0.5 | 1 (capped, SKIPPED) | 0 |
| HYBRID | B | 0.1432 | 0.5374 | 0.1637 |

Per-candidate random draws: A0.5592985162511468; B0.42025395040400326; C0.2538233438972384. Mulberry32 seed1 với salt rỗng cho draw0.6270739405881613. Chọn bằng raw score, tie UUID string, làm tròn bằng Math.round(x*10000)/10000. Java dùng int overflow/unsigned shift, không dùng java.util.Random thay cho mulberry32. NEED/HYBRID dùng denominator max(sum,1e-9) theo code TS hiện hành, kể cả trọng số rất nhỏ.

Java đã chạy fixture, kiểm cả raw random draw; TS mới review source, **chưa chạy vectors/typecheck/build/browser** theo frontend/CODEX.md. Không coi các kết quả Java là bằng chứng TS đã chạy. Khi có yêu cầu kiểm frontend, nạp fixture vào allocate<string>(candidates, policy, {}, seed, new Date(now)), so winner/score với bảng; kiểm thêm array permutation, UUID tie và RR all-capped. Các candidate business-ineligible của backend phải loại khỏi pool TS khi đối chiếu: TS chỉ tính policy, backend còn ghi SKIPPED score0/reason CURRENT_ELIGIBILITY cho những người này.

## Thứ tự đọc code để nghiên cứu

1. `AllocationPolicyValidator`: cấu hình nào được nhận, defaults và giới hạn. DTO dùng Lombok, không record/interface policy hierarchy.
2. `AllocationEngine`: hàm thuần, chỉ if/for/sort; không DB hoặc Clock, không tự sinh seed. Xem comment `CẦN GIỮ` ở PRNG, precision và raw-score tie.
3. `AllocationPolicyService`: CRUD/config version/global activate. Shared/exclusive advisory bảo vệ snapshot khỏi cấu hình đổi giữa chừng.
4. `AllocationAuditService`: hai batch queries lấy booking/group/offer history, đóng băng inputs/config/results rồi ghi events. UNION tránh đếm owner hai lần khi cũng có participant row. SQL ở đây phục vụ batch/range/JSON snapshot; không cần tạo một lớp repository interface mới cho mỗi query.
5. `WaitlistService.issue`: coordinator chung, giữ lock order của P9, gọi engine rồi lưu offer cùng snapshot. `override` kiểm quyền/eligibility/version và dùng booking bridge. `BookingService.confirmWaitlistOffer` luôn chạy trong transaction của caller.

Không bỏ transaction/locking hoặc thay PRNG bằng Random để rút ngắn code. Đây là các phần bảo đảm tính đúng đắn và khả năng lặp lại kết quả.
