# P12 — Analytics và nghiên cứu

Trạng thái: đã triển khai backend/API/BFF/UI. Package205 tests đạt (16 P12 +189 regression); TypeScript, production build và shared allocation vectors đạt. Bằng chứng tích hợp ở P13-INTEGRATION-HANDOFF.md.

## Analytics live

- Admin advisor-load/no-show/equity/policy-comparison, date range inclusive tối đa366days, mặc định active semester hoặc30days gần nhất. Lecturer department filter optional; all queries dùng dữ liệu thật, zero/empty có ý nghĩa rõ ràng.
- Advisor load: số bookings theo status, giờ các booking CONFIRMED/COMPLETED/NO_SHOW, student access owner+group dedup. No-show denominator COMPLETED+NO_SHOW, không tính PENDING/CANCELLED/CONFIRMED chưa kết thúc; overall/byLecturer/byDepartment.
- Equity: cohort tất cả STUDENT accounts đã tạo trước report-end, kể cả inactive, gồm cả zero access. Grants là CONFIRMED/COMPLETED/NO_SHOW theo slot start trong range. Loại Admin override mặc định, includeOverrides optional; Gini slots/student và distinct lecturers/student, pctStudentsWithSlot, max/min trên người có grant, Lorenz. Không có grants: Gini0, curve rỗng và grantCount0.
- Live policy comparison là observed cohorts của allocation_runs và transitions waitlist, không phải causal counterfactual. Snapshot/requestedAt/offerVersion xác định đúng offer cũ khi entry rejoin. So sánh theo allocatedAt, chỉ policy runs không OVERRIDDEN; unique slot opportunity và accepted/current committed fills, rejected/expired/withdrawn và pending counts; có no-data metadata.
- GET /users/me/dashboard-summary role-scoped trong tuần hiện tại; actual users/bookings/waitlist/unread/utilization. Bỏ Admin sample aggregate và các task có số liệu giả.

## Research có thể lặp lại

- Dataset thật theo numStudents1..1000/numLecturers1..100,8weekly freed-slot events/lecturer; potential candidate edges N*L*8<=100000. Quá giới hạn trả422, không âm thầm thu nhỏ population. Mọi student kể cả không tham gia đều ở population/metrics.
- UUID synthetic được sinh deterministically, namespace tách dữ liệu thật. Popularity skew0.1..5 điều chỉnh xác suất quan tâm lecturer; UNIFORM/BURST_BEFORE_DEADLINE/POISSON ảnh hưởng waits. POISSON dùng exponential waiting sample với horizon7days (censored), không tuyên bố full infinite point process. Dataset chứa arrival, desired slot, response delay và ACCEPT/DECLINE/TIMEOUT potential outcomes cho từng candidate, cùng seed/version/hash.
- Policy replay cùng demand/experiment seed và current configs đã freeze. Per-candidate response outcomes chung giữa policies, không random theo policy name. Need chỉ dựa simulated completed meetings đã đến thời gian, RR grant window đúng config; student commitments kiểm overlap. Offers max15m, nhận tại deadline là expired; decline/expiry chạy candidate kế tiếp trước slot start. Lưu per-event offer attempts/outcomes/candidate score decisions và tính metrics từ trace.
- avgTimeToFill đo từ freedAt đến accepted response, không nhân hệ số từ wait time; rejection=(declined+expired)/offers; waitTimeVariance population seconds². Gini gồm zero-access toàn bộ configured population, maxMinRatio positive counts default1 khi không grant. Research không tạo User/Booking/Notification thật.
- Giới hạn workload experiment để xử lý đồng bộ có giới hạn; vượt trả422 và không lưu partial group. Snapshot engine/model/metrics definitions/config/datasetHash; UPDATE triggers immutable. V18 widen variance và add snapshots/raw trace/definition columns.
- POST demand/experiment; extensions GET paginated lists và demand detail; GET experiment/{id}, JSON/CSV export và POST experiment/{id}/replay đối chiếu saved configs/dataset/version. Experiment.id là group UUID, không nhóm theo seed/time; không Delete giả.
- UI research/analytics/dashboard/BFF dùng API thật; P13 kiểm Java metrics/reproducibility/rollback/permissions, frontend shared vectors/typecheck/build và end-to-end trong môi trường riêng.

## Kiểm chứng và giới hạn

AnalyticsResearchIntegrationTest11 +ResearchMetricsTest5: phân quyền, cohort zero/inactive, group dedup, override exclusion, versioned offer transitions, deterministic dataset/counts/hash, strict integer validation, four-policy comparison, saved-config replay sau policy/clock change, export, immutable triggers và forced partial-write rollback. Gini đối chiếu pairwise trên500 samples; variance fixture vượt numeric14,4 cũ. PostgreSQL JSONB reorder keys/normalize numeric types nên replay so sánh cấu trúc và numeric value (không so raw JSON text).

Report population giới hạn10000 students,1000 lecturers; experiment potential candidate-policy work<=200000, dataset<=100000 edges. Vượt giới hạn trả422. Synchronous pilot model, không phải production job queue hay bằng chứng causal về fairness. Live observed policy rows có thể gộp nhiều config versions; controlled research lưu version/config riêng. JSON export có full dataset/attempts/events, CSV có per-offer selected score/outcome/seed/timestamps; policy list/detail dùng batch summary projections.
