# Hoàn thiện các phần còn lại — P11 đến P13

Yêu cầu ngày26/10/2026: tiếp tục tất cả các phần còn lại, không dừng sau từng mốc. Bắt đầu từ P10 đã package170tests. Không commit/push/deploy, không đọc/sửa .env thật hay dùng database thật để kiểm thử; giữ cấu trúc tầng theo example structure và error categories riêng.

## P11 — nhóm, capacity và lịch định kỳ

- [x] V16 capacity1..50 trên rule/ADD, copy vào slot mới hoặc chưa có history; giữ metadata/UUID lịch sử.
- [x] Group create/email resolution/dedup/self/capacity, member add/self leave/Admin remove; quyền, timetable và current source dưới sorted user locks.
- [x] Recurring create/list/detail/cancel-future, snapshot skips, idempotency và occurrence history; tất cả business locks trước notification.
- [x] API/BFF/UI thật cho capacity/group/recurring; integration races/rollback và regression.

## P12 — analytics và nghiên cứu

- [x] Dashboard/advisor-load/no-show/equity/live policy-comparison đọc dữ liệu thật, định nghĩa metric/population/window/override rõ ràng.
- [x] Seeded synthetic demand lưu dataset thật theo cấu hình; bounded limits phản hồi422 thay vì âm thầm giả lập population nhỏ.
- [x] Experiment group +policy/config/input/results snapshots, cùng demand/seed, deterministic replay và export JSON/CSV.
- [x] API/BFF/research/analytics/dashboard bỏ mock trong luồng live, kiểm fixtures/metrics/reproducibility/permissions.

## P13 — tích hợp và bàn giao

- [x] Rà UUID, API matrix, mock imports còn trong các trang live, loading/error/empty/pending/refetch và BFF binary/export.
- [x] Kiểm backend package/regression, frontend TypeScript/build và shared vectors, sửa lỗi tích hợp.
- [x] Kiểm luồng tích hợp bằng môi trường test riêng khi công cụ/môi trường cho phép; không báo browser/SMTP/Docker đạt nếu chưa chạy.
- [x] Cập nhật TASKS/COMPLETED/DECISIONS/HANDOFF, README/runbook/demo và các giới hạn còn lại bằng bằng chứng thật.

Yêu cầu hoàn thiện toàn bộ checklist bao gồm các kiểm tra P13 đã nêu từ các mốc trước. Đây là căn cứ chạy các checks frontend cần thiết cho lần bàn giao này; không nâng dependency hoặc đổi thiết kế ngoài phạm vi.

Kết quả backend: package205 tests, Flyway V1–V18 đạt. Frontend TypeScript, production build và shared vectors đạt. HTTP/BFF, refresh/SSE, SMTP cục bộ và Edge login/Admin smoke đạt. Bằng chứng tích hợp và giới hạn môi trường ghi ở P13-INTEGRATION-HANDOFF.md. Docker chưa chạy vì daemon không hoạt động; không đánh dấu deployment đạt.
