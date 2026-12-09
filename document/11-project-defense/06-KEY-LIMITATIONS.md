# Hạn chế và cách trả lời phản biện

Tài liệu nội bộ, đối chiếu ngày 20/11/2026. Không sửa lỗi, source hoặc DOCX trong nhiệm vụ này. “Đã xác nhận” có thể là hành vi code hay kết quả lịch sử, không mặc định là lỗi runtime vừa tái hiện. “Rủi ro” là kịch bản suy ra cần kiểm; “chưa kiểm chứng” nghĩa là chưa đủ bằng chứng kết luận.

[Hướng dẫn](README.md) · [Câu nâng cao](03-ADVANCED-DEFENSE-QUESTIONS.md)

## L01. Full backend test chưa có baseline xanh

**Phân loại:** Lỗi đã ghi nhận trong đợt kiểm chứng trước.

**Vấn đề và bằng chứng:** VERIFICATION ngày 19/11 ghi full V2 mvn package có 231 tests, 201 errors; nguyên nhân môi trường được ghi là Windows App Control chặn citext.dll của PostgreSQL 18. Tập 20 test chọn lọc PASS không thay thế full suite.

**Vị trí code/tài liệu:**

- [document/06-testing/VERIFICATION.md](<../../document/06-testing/VERIFICATION.md#L25-L25>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Kết quả bàn giao 19/11`; layer: Historical verification; dòng 25–25.

  Đây là kết quả lịch sử ngày 19/11; không được trình bày như test vừa chạy trong nhiệm vụ tài liệu.

- [backend/version2/web/src/test/java/eiu/officehours/BookingDatabaseSafetyIntegrationTest.java](<../../backend/version2/web/src/test/java/eiu/officehours/BookingDatabaseSafetyIntegrationTest.java#L31-L38>)

  Lớp/tên khai báo: `BookingDatabaseSafetyIntegrationTest`; method hoặc vị trí khai báo: `integration test class`; layer: Web tests; dòng 31–38.

  Class chứa kiểm thử tính toàn vẹn; sự tồn tại test không chứng minh lần chạy gần nhất PASS.

**Nguyên nhân:** PostgreSQL extension không được môi trường kiểm chứng nạp thành công. Không được quy mọi lỗi thành lỗi nghiệp vụ hoặc coi lỗi môi trường là bằng chứng code đúng.

**Tác động:** Chưa thể khẳng định toàn bộ integration tests đạt trên snapshot bàn giao.

**Câu hỏi liên quan:** [Q010](01-COMMON-DEFENSE-QUESTIONS.md#q010), [Q038](01-COMMON-DEFENSE-QUESTIONS.md#q038), [Q099](03-ADVANCED-DEFENSE-QUESTIONS.md#q099)

**Cách trả lời:** Dạ, báo cáo hiện còn 201 errors ở lần full test trước. Em phân biệt với 20 test chọn lọc đã đạt và chưa chạy lại trong nhiệm vụ tài liệu này.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Chuẩn bị DB test cô lập có extensions hợp lệ, chạy full suite và lưu log/artifact mới; không tắt constraint hay sửa test để làm xanh.

## L02. Frontend lint và dependency audit còn phát hiện

**Phân loại:** Kết quả lịch sử đã ghi nhận.

**Vấn đề và bằng chứng:** Báo cáo kiểm chứng ghi lint 18 errors và 4 warnings; npm audit ghi 15 vulnerabilities. Build/typecheck PASS không xóa những phát hiện này.

**Vị trí code/tài liệu:**

- [document/06-testing/VERIFICATION.md](<../../document/06-testing/VERIFICATION.md#L25-L25>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Kết quả bàn giao 19/11`; layer: Historical verification; dòng 25–25.

  Đây là kết quả lịch sử ngày 19/11; không được trình bày như test vừa chạy trong nhiệm vụ tài liệu.

- [frontend/package.json](<../../frontend/package.json#L20-L23>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `dependencies`; layer: Frontend configuration; dòng 20–23.

  Manifest xác định dependency frontend, không chứng minh hiệu năng runtime.

**Nguyên nhân:** Các công cụ kiểm những thuộc tính khác nhau. Audit là ảnh chụp ở thời điểm chạy, chưa phải xác nhận khai thác được trên ứng dụng.

**Tác động:** Cần xử lý riêng chất lượng mã và đánh giá ảnh hưởng dependency trước phát hành.

**Câu hỏi liên quan:** [Q010](01-COMMON-DEFENSE-QUESTIONS.md#q010), [Q038](01-COMMON-DEFENSE-QUESTIONS.md#q038), [Q099](03-ADVANCED-DEFENSE-QUESTIONS.md#q099)

**Cách trả lời:** Dạ, frontend đã có build/typecheck đạt trong báo cáo trước, nhưng lint và audit chưa sạch; em không gọi dự án đạt toàn bộ kiểm tra.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Triage từng phát hiện, sửa và chạy lại kiểm tra liên quan; không nâng dependency mù hoặc đưa số audit cũ thành số hiện tại.

## L03. Bản báo cáo chưa đồng bộ với source

**Phân loại:** Sai lệch tài liệu đã xác nhận.

**Vấn đề và bằng chứng:** DOCX mô tả backend ở Future Works, trong khi repository có backend V2 Spring Boot và migration/schema thực tế.

**Vị trí code/tài liệu:**

- [document/09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx](<../../document/09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx>)

  Mục ABSTRACT; Chapter 5 — Future Works (DOCX không có số dòng ổn định).

  Trích nguyên văn abstract để nhận diện claim cần artifact xác minh; không dùng nó như kết quả đã đo.

- [backend/version2/web/src/main/java/eiu/officehours/web/OfficeHoursApplication.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/OfficeHoursApplication.java#L6-L15>)

  Lớp/tên khai báo: `OfficeHoursApplication`; method hoặc vị trí khai báo: `main`; layer: Web; dòng 6–15.

  Entry point và annotation xác định cách khởi động backend.

- [backend/version2/pom.xml](<../../backend/version2/pom.xml#L15-L22>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `properties / modules`; layer: Maven configuration; dòng 15–22.

  POM xác định Java target và cấu trúc build; không đồng nhất target với JDK đang cài.

**Nguyên nhân:** Tài liệu phản ánh thời điểm/phạm vi khác trạng thái repository; chưa xác minh được lịch sử sửa để kết luận trách nhiệm cá nhân.

**Tác động:** Hội đồng có thể thấy mâu thuẫn giữa slide/lời nói và source.

**Câu hỏi liên quan:** [Q006](01-COMMON-DEFENSE-QUESTIONS.md#q006), [Q039](01-COMMON-DEFENSE-QUESTIONS.md#q039), [Q095](03-ADVANCED-DEFENSE-QUESTIONS.md#q095)

**Cách trả lời:** Dạ, phần đó chưa cập nhật theo source hiện tại. Phạm vi em giải thích ở đây là backend V2; tài liệu chính thức cần được đồng bộ trước nộp.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Rà soát báo cáo và hình kiến trúc theo source; ghi phiên bản/ngày và traceability. Không tự coi bộ ôn tập này là bản thay thế báo cáo chính thức.

## L04. Claim Gini giảm 0,25 xuống 0,10 thiếu artifact xác minh

**Phân loại:** Kết luận chưa được kiểm chứng.

**Vấn đề và bằng chứng:** ABSTRACT chứa claim định lượng này; chưa tìm thấy bộ kết quả gốc đủ xác nhận trong lần đối chiếu.

**Vị trí code/tài liệu:**

- [document/09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx](<../../document/09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx>)

  Mục ABSTRACT; Chapter 5 — Future Works (DOCX không có số dòng ổn định).

  Trích nguyên văn abstract để nhận diện claim cần artifact xác minh; không dùng nó như kết quả đã đo.

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java#L131-L144>)

  Lớp/tên khai báo: `ResearchService`; method hoặc vị trí khai báo: `create`; layer: Application; dòng 131–144.

  Create lưu cấu hình và dữ liệu thí nghiệm; có chức năng không đồng nghĩa đã có kết quả xác nhận abstract.

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java#L381-L397>)

  Lớp/tên khai báo: `ResearchService`; method hoặc vị trí khai báo: `export`; layer: Application; dòng 381–397.

  Export tạo artifact để truy vết dataset, cấu hình và kết quả.

**Nguyên nhân:** Thiếu liên kết dataset/seed/policy/engine/metric definition với con số trong báo cáo.

**Tác động:** Không đủ cơ sở dùng claim làm kết luận hiệu quả thực nghiệm.

**Câu hỏi liên quan:** [Q073](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q073), [Q094](03-ADVANCED-DEFENSE-QUESTIONS.md#q094), [Q095](03-ADVANCED-DEFENSE-QUESTIONS.md#q095)

**Cách trả lời:** Dạ, em chưa xác minh được con số bằng artifact nên không trình bày nó như kết quả đã chứng minh.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Bổ sung protocol và artifact tái lập; nếu không có thì sửa/bỏ claim trong bản chính thức. Không tìm seed để hợp thức hóa kết quả định sẵn.

## L05. Synthetic data chưa chứng minh hành vi thực tế

**Phân loại:** Giới hạn phương pháp.

**Vấn đề và bằng chứng:** Generator và simulator tự đặt phân bố nhu cầu, affinity, popularity và phản ứng offer; replay chỉ kiểm nhất quán trên snapshot.

**Vị trí code/tài liệu:**

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchSimulationService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchSimulationService.java#L28-L41>)

  Lớp/tên khai báo: `ResearchSimulationService`; method hoặc vị trí khai báo: `generate`; layer: Application; dòng 28–41.

  Generator dựng dữ liệu synthetic theo giả định và seed.

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchSimulationService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchSimulationService.java#L106-L120>)

  Lớp/tên khai báo: `ResearchSimulationService`; method hoặc vị trí khai báo: `simulate`; layer: Application; dòng 106–120.

  Simulation xử lý offer/response trong mô hình; không phải log người dùng thực.

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java#L327-L342>)

  Lớp/tên khai báo: `ResearchService`; method hoặc vị trí khai báo: `replay`; layer: Application; dòng 327–342.

  Replay so kết quả với snapshot gốc để kiểm tính tái lập.

**Nguyên nhân:** Mô hình cần giả định; chưa có bằng chứng pilot hiệu chỉnh các giả định với người dùng thật.

**Tác động:** Thứ hạng policy trong mô phỏng có thể khác triển khai thực tế.

**Câu hỏi liên quan:** [Q075](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q075), [Q076](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q076), [Q078](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q078), [Q094](03-ADVANCED-DEFENSE-QUESTIONS.md#q094)

**Cách trả lời:** Dạ, kết quả synthetic là bằng chứng trong mô hình đã công bố, chưa phải hiệu quả tại EIU.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Đánh giá nhiều seed/kịch bản, độ nhạy, interval của chênh lệch; sau đó pilot có protocol thu thập dữ liệu phù hợp.

## L06. Chỉ số có thể bị diễn giải quá mức

**Phân loại:** Giới hạn định nghĩa đã xác nhận.

**Vấn đề và bằng chứng:** Gini trả 0 khi tổng bằng 0; positiveRatio chỉ tính các giá trị dương và có default 1. Population và denominator quyết định ý nghĩa metric.

**Vị trí code/tài liệu:**

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchMetricsService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchMetricsService.java#L10-L22>)

  Lớp/tên khai báo: `ResearchMetricsService`; method hoặc vị trí khai báo: `gini`; layer: Application; dòng 10–22.

  Công thức và nhánh tổng bằng 0 xác định cách diễn giải Gini.

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchMetricsService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchMetricsService.java#L36-L45>)

  Lớp/tên khai báo: `ResearchMetricsService`; method hoặc vị trí khai báo: `positiveRatio`; layer: Application; dòng 36–45.

  Chỉ giá trị dương tham gia max/min; người zero-access bị loại khỏi tỷ lệ này.

- [backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/ResearchService.java#L173-L190>)

  Lớp/tên khai báo: `ResearchService`; method hoặc vị trí khai báo: `create`; layer: Application; dòng 173–190.

  Metadata ghi rõ population và định nghĩa metric của experiment.

**Nguyên nhân:** Các quy ước tính toán giúp xử lý edge cases nhưng một scalar không mô tả toàn bộ khả năng tiếp cận.

**Tác động:** Có thể báo cáo “công bằng” dù không ai được phục vụ hoặc bỏ qua người zero-access.

**Câu hỏi liên quan:** [Q073](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q073), [Q074](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q074), [Q092](03-ADVANCED-DEFENSE-QUESTIONS.md#q092), [Q093](03-ADVANCED-DEFENSE-QUESTIONS.md#q093)

**Cách trả lời:** Dạ, em trình bày Gini cùng tổng lượt, utilization và zero-access; không dùng ratio một mình.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Bổ sung zero-access rate và công bố metadata/denominator; version định nghĩa khi thay đổi.

## L07. Chưa có bảo đảm starvation-free hay tối ưu fairness

**Phân loại:** Giới hạn thuật toán.

**Vấn đề và bằng chứng:** NEED/HYBRID dùng proxy lịch sử, waiting và seeded random; chưa có chứng minh bound chờ tối đa trong source/tài liệu đã đối chiếu.

**Vị trí code/tài liệu:**

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java#L49-L60>)

  Lớp/tên khai báo: `AllocationEngine`; method hoặc vị trí khai báo: `evaluate`; layer: Application; dòng 49–60.

  Công thức need/waiting là proxy từ lịch sử, không đo nhu cầu học thuật trực tiếp.

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AllocationEngine.java#L60-L76>)

  Lớp/tên khai báo: `AllocationEngine`; method hoặc vị trí khai báo: `evaluate`; layer: Application; dòng 60–76.

  Điểm HYBRID ghép fairness, waiting và seeded random bằng weights.

- [backend/version2/application/src/main/java/eiu/officehours/application/validation/AllocationPolicyValidator.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/validation/AllocationPolicyValidator.java#L17-L30>)

  Lớp/tên khai báo: `AllocationPolicyValidator`; method hoặc vị trí khai báo: `normalize`; layer: Application; dòng 17–30.

  Validator chuẩn hóa policy, weights và giới hạn đầu vào.

**Nguyên nhân:** Heuristic phụ thuộc weights, cap, eligibility và arrival patterns. Random tái lập không phải chứng minh công bằng.

**Tác động:** Một nhóm có thể tiếp tục chờ dài trong tải lệch; cần đo thay vì khẳng định chắc xảy ra.

**Câu hỏi liên quan:** [Q068](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q068), [Q069](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q069), [Q070](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q070), [Q091](03-ADVANCED-DEFENSE-QUESTIONS.md#q091), [Q092](03-ADVANCED-DEFENSE-QUESTIONS.md#q092)

**Cách trả lời:** Dạ, chính sách có cơ chế ưu tiên nhưng chưa có định lý bảo đảm không bỏ đói hoặc tối ưu toàn cục.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Đánh giá worst-case/sensitivity, phân vị waiting và tỷ lệ không phục vụ; nếu thêm aging/bound phải thiết kế lại và kiểm chứng.

## L08. Refresh coordination chỉ trong một process

**Phân loại:** Rủi ro chưa tái hiện trong nhiệm vụ này.

**Vấn đề và bằng chứng:** BFF coalescing dùng bộ nhớ globalThis và handover ngắn; backend phát hiện token reuse sẽ thu hồi phiên.

**Vị trí code/tài liệu:**

- [frontend/lib/auth/bff.ts](<../../frontend/lib/auth/bff.ts#L16-L27>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `rotateSession`; layer: Frontend BFF; dòng 16–27.

  Hàm refresh chia sẻ kết quả trong process; Map không phải coordination giữa replicas.

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java#L112-L121>)

  Lớp/tên khai báo: `AuthService`; method hoặc vị trí khai báo: `refresh`; layer: Application; dòng 112–121.

  Refresh có lookup/rotation/reuse handling; exception policy nằm ngay trước declaration.

- [backend/version2/application/src/main/java/eiu/officehours/application/service/SessionRevocationService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/SessionRevocationService.java#L21-L30>)

  Lớp/tên khai báo: `SessionRevocationService`; method hoặc vị trí khai báo: `revokeAllSessions`; layer: Application; dòng 21–30.

  authVersion tăng và refresh tokens bị revoke giúp vô hiệu hóa phiên cũ.

**Nguyên nhân:** Nhiều replica có Map độc lập nên có thể cùng refresh một token cũ.

**Tác động:** Rotation trùng có thể bị coi là reuse và khiến người dùng bị đăng xuất.

**Câu hỏi liên quan:** [Q066](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q066), [Q089](03-ADVANCED-DEFENSE-QUESTIONS.md#q089), [Q090](03-ADVANCED-DEFENSE-QUESTIONS.md#q090), [Q096](03-ADVANCED-DEFENSE-QUESTIONS.md#q096)

**Cách trả lời:** Dạ, cơ chế hiện tại xử lý đồng thời trong process, chưa chứng minh đúng cho nhiều replicas.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Thiết kế coordination/protocol có tính idempotent phù hợp security model, kiểm multi-replica; không mô tả Redis như thành phần đã có.

## L09. Chưa có load test xác nhận capacity

**Phân loại:** Giới hạn chưa được đo.

**Vấn đề và bằng chứng:** SSE giới hạn 64 streams mỗi process, có polling và timeout; authentication đọc DB, confirm dùng khóa.

**Vị trí code/tài liệu:**

- [backend/version2/web/src/main/java/eiu/officehours/web/stream/NotificationStreamService.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/stream/NotificationStreamService.java#L47-L57>)

  Lớp/tên khai báo: `NotificationStreamService`; method hoặc vị trí khai báo: `open`; layer: Web; dòng 47–57.

  Open kiểm số stream và tạo emitter; giới hạn này ở process đang chạy.

- [backend/version2/web/src/main/java/eiu/officehours/web/configuration/CurrentAccountAuthorities.java](<../../backend/version2/web/src/main/java/eiu/officehours/web/configuration/CurrentAccountAuthorities.java#L29-L38>)

  Lớp/tên khai báo: `CurrentAccountAuthorities`; method hoặc vị trí khai báo: `convert`; layer: Web; dòng 29–38.

  Converter đối chiếu trạng thái user hiện tại khi tạo authorities.

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/booking/JdbcBookingGateway.java#L94-L103>)

  Lớp/tên khai báo: `JdbcBookingGateway`; method hoặc vị trí khai báo: `lock`; layer: Infrastructure; dòng 94–103.

  Gateway đọc/khóa dữ liệu trước quyết định, là điểm kiểm cơ chế đồng thời tại storage.

**Nguyên nhân:** Tải có nhiều chiều: đọc, ghi tranh chấp, stream, refresh và kích thước dữ liệu.

**Tác động:** Chưa thể đưa số người dùng đồng thời, throughput hay p95/p99 có cơ sở.

**Câu hỏi liên quan:** [Q064](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q064), [Q096](03-ADVANCED-DEFENSE-QUESTIONS.md#q096), [Q097](03-ADVANCED-DEFENSE-QUESTIONS.md#q097)

**Cách trả lời:** Dạ, 64 là giới hạn stream trong implementation, không phải kết quả đo năng lực phục vụ 64 hay 1.000 người.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Định nghĩa workload và mục tiêu, đo nhiều mức tải/kích thước DB, quan sát lock waits/pool và kiểm burst vào cùng slot.

## L10. Outbox không tạo email exactly-once

**Phân loại:** Giới hạn delivery đã xác định từ thiết kế.

**Vấn đề và bằng chứng:** Worker gửi SMTP rồi ghi hoàn tất; lease/token và retry không tạo transaction chung với SMTP.

**Vị trí code/tài liệu:**

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/integration/NotificationDeliveryWorker.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/integration/NotificationDeliveryWorker.java#L19-L36>)

  Lớp/tên khai báo: `NotificationDeliveryWorker`; method hoặc vị trí khai báo: `processBatch`; layer: Infrastructure; dòng 19–36.

  Worker gửi ra bên ngoài rồi ghi kết quả; tồn tại khoảng lỗi giữa hai bước.

- [backend/version2/application/src/main/java/eiu/officehours/application/service/NotificationDeliveryStateService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/NotificationDeliveryStateService.java#L22-L36>)

  Lớp/tên khai báo: `NotificationDeliveryStateService`; method hoặc vị trí khai báo: `claim`; layer: Application; dòng 22–36.

  Claim cấp lease/token cho worker xử lý delivery.

- [backend/version2/application/src/main/java/eiu/officehours/application/service/NotificationDeliveryStateService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/NotificationDeliveryStateService.java#L56-L69>)

  Lớp/tên khai báo: `NotificationDeliveryStateService`; method hoặc vị trí khai báo: `fail`; layer: Application; dòng 56–69.

  Fail chuyển trạng thái và lên lịch thử lại; không bảo đảm gửi đúng một lần.

**Nguyên nhân:** Process có thể dừng sau khi mail đã gửi nhưng trước khi trạng thái finish được lưu.

**Tác động:** Có thể gửi trùng; DEAD cần cơ chế vận hành xử lý.

**Câu hỏi liên quan:** [Q063](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q063), [Q086](03-ADVANCED-DEFENSE-QUESTIONS.md#q086), [Q098](03-ADVANCED-DEFENSE-QUESTIONS.md#q098)

**Cách trả lời:** Dạ, outbox giữ ý định gửi và hỗ trợ retry, nhưng không cam kết email đúng một lần.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Theo dõi queue age/DEAD, quy trình xử lý retry, cân nhắc provider idempotency nếu có; kiểm fault injection trên môi trường demo.

## L11. Coverage chống CSRF và bảo mật tổng thể cần kiểm thêm

**Phân loại:** Rủi ro cần thẩm định, không phải exploit đã chứng minh.

**Vấn đề và bằng chứng:** Origin helper chấp nhận thiếu Origin; login route không dùng helper; httpOnly chỉ ngăn đọc cookie qua JavaScript.

**Vị trí code/tài liệu:**

- [frontend/lib/auth/request-origin.ts](<../../frontend/lib/auth/request-origin.ts#L2-L11>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `isSameOriginRequest`; layer: Frontend BFF; dòng 2–11.

  Helper xác định request cùng origin; trường hợp thiếu Origin cần được đánh giá riêng.

- [frontend/app/api/auth/login/route.ts](<../../frontend/app/api/auth/login/route.ts#L6-L13>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `POST`; layer: Frontend BFF; dòng 6–13.

  Route BFF gọi backend và thiết lập phiên browser; cần đọc cả route để kiểm coverage Origin.

- [frontend/lib/auth/session.ts](<../../frontend/lib/auth/session.ts#L14-L21>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `setSessionCookies`; layer: Frontend BFF; dòng 14–21.

  Cookie options xác nhận httpOnly, secure và SameSite tại BFF.

- [frontend/app/api/auth/office-hours/[...path]/route.ts](<../../frontend/app/api/auth/office-hours/[...path]/route.ts#L40-L52>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `forward`; layer: Frontend BFF; dòng 40–52.

  Catch-all áp allowlist/kiểm request trước forward; không phải proxy tùy ý mọi đường dẫn.

**Nguyên nhân:** Mỗi boundary bearer/cookie có threat model khác nhau; một helper an toàn không chứng minh mọi route được bao phủ.

**Tác động:** Cần kiểm các route ghi, login-CSRF và XSS theo môi trường browser/deployment thực tế.

**Câu hỏi liên quan:** [Q035](01-COMMON-DEFENSE-QUESTIONS.md#q035), [Q087](03-ADVANCED-DEFENSE-QUESTIONS.md#q087), [Q088](03-ADVANCED-DEFENSE-QUESTIONS.md#q088), [Q099](03-ADVANCED-DEFENSE-QUESTIONS.md#q099)

**Cách trả lời:** Dạ, có các lớp bảo vệ trong code nhưng em chưa có pentest đầy đủ và không khẳng định an toàn tuyệt đối.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Lập ma trận route/method/auth/origin, kiểm negative cases và cấu hình deployment; không suy diễn exploit khi chưa tái hiện.

## L12. Đăng ký Lecturer chưa xác minh danh tính giảng viên

**Phân loại:** Hành vi code đã xác nhận; rủi ro phụ thuộc chính sách triển khai.

**Vấn đề và bằng chứng:** RegistrationRole có STUDENT/LECTURER; AuthService gán role theo request và tạo lecturer profile. Không cho chọn ADMIN không đồng nghĩa lecturer đã được nhà trường xác minh.

**Vị trí code/tài liệu:**

- [backend/version2/domain/src/main/java/eiu/officehours/domain/enums/RegistrationRole.java](<../../backend/version2/domain/src/main/java/eiu/officehours/domain/enums/RegistrationRole.java#L4-L7>)

  Lớp/tên khai báo: `RegistrationRole`; method hoặc vị trí khai báo: `enum declaration`; layer: Domain; dòng 4–7.

  Enum chỉ cho STUDENT/LECTURER ở registration, không cho ADMIN.

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java#L61-L65>)

  Lớp/tên khai báo: `AuthService`; method hoặc vị trí khai báo: `register`; layer: Application; dòng 61–65.

  Role được lấy từ request; chưa thể coi đó là xác minh danh tính giảng viên.

- [backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java](<../../backend/version2/application/src/main/java/eiu/officehours/application/service/AuthService.java#L51-L62>)

  Lớp/tên khai báo: `AuthService`; method hoặc vị trí khai báo: `register`; layer: Application; dòng 51–62.

  Đăng ký tạo user và profile theo role request; xem toàn method để kiểm policy.

**Nguyên nhân:** Luồng đăng ký hiện lấy lựa chọn vai trò từ người dùng.

**Tác động:** Cần chốt chính sách tin cậy trước khi mở đăng ký dùng thật.

**Câu hỏi liên quan:** [Q005](01-COMMON-DEFENSE-QUESTIONS.md#q005), [Q033](01-COMMON-DEFENSE-QUESTIONS.md#q033), [Q087](03-ADVANCED-DEFENSE-QUESTIONS.md#q087), [Q099](03-ADVANCED-DEFENSE-QUESTIONS.md#q099)

**Cách trả lời:** Dạ, backend giới hạn enum role, nhưng lựa chọn Lecturer hiện chưa là bằng chứng danh tính giảng viên.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Bổ sung phê duyệt hoặc nguồn danh tính nhà trường, trạng thái chờ và kiểm quyền tương ứng; kiểm lại các API quản trị.

## L13. PostgreSQL và operation strings tạo coupling thực tế

**Phân loại:** Trade-off kiến trúc.

**Vấn đề và bằng chứng:** Exclusion constraints, range types, locks/triggers và SQL catalog có đặc tính PostgreSQL. Application operation keys vẫn mang ý nghĩa truy cập dữ liệu.

**Vị trí code/tài liệu:**

- [backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql#L3-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `DDL exclusion constraint`; layer: Database migration; dòng 3–10.

  Commitments bổ sung mô hình ràng buộc lịch theo từng user; xem cả exclusion và triggers trong file.

- [backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql](<../../backend/version2/infrastructure/src/main/resources/db/migration/V19__booking_commitments_exclusion.sql#L20-L32>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `sync_booking_commitments`; layer: Database migration; dòng 20–32.

  Function đồng bộ commitments khi dữ liệu booking thay đổi trong transaction.

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/persistence/JdbcDataAccess.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/persistence/JdbcDataAccess.java#L44-L49>)

  Lớp/tên khai báo: `JdbcDataAccess`; method hoặc vị trí khai báo: `update`; layer: Infrastructure; dòng 44–49.

  Operation được tra trong catalog rồi bind parameters; phải review thêm các SQL cụ thể.

- [backend/version2/web/src/test/java/eiu/officehours/architecture/ModuleBoundaryTest.java](<../../backend/version2/web/src/test/java/eiu/officehours/architecture/ModuleBoundaryTest.java#L61-L69>)

  Lớp/tên khai báo: `ModuleBoundaryTest`; method hoặc vị trí khai báo: `everyApplicationDataOperationIsResolvedByTheInfrastructureCatalog`; layer: Web tests; dòng 61–69.

  Test đối chiếu operation key với SQL catalog, không tự chứng minh query đúng nghiệp vụ.

- [backend/version2/web/src/test/java/eiu/officehours/architecture/ModuleBoundaryTest.java](<../../backend/version2/web/src/test/java/eiu/officehours/architecture/ModuleBoundaryTest.java#L46-L54>)

  Lớp/tên khai báo: `ModuleBoundaryTest`; method hoặc vị trí khai báo: `domainAndApplicationCannotDependOnFrameworksOrOuterModules`; layer: Web tests; dòng 46–54.

  Test kiểm ranh giới dependency bằng bytecode; chỉ có ý nghĩa trong phạm vi rule đã viết.

**Nguyên nhân:** Clean Architecture tách dependency compile nhưng không tự loại bỏ coupling ngữ nghĩa hay chi phí đổi database.

**Tác động:** Đổi DB hoặc chia microservices cần thiết kế lại invariants và transaction, không chỉ đổi connection string.

**Câu hỏi liên quan:** [Q021](01-COMMON-DEFENSE-QUESTIONS.md#q021), [Q046](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q046), [Q081](03-ADVANCED-DEFENSE-QUESTIONS.md#q081), [Q082](03-ADVANCED-DEFENSE-QUESTIONS.md#q082), [Q084](03-ADVANCED-DEFENSE-QUESTIONS.md#q084)

**Cách trả lời:** Dạ, ranh giới module có giá trị, nhưng em không khẳng định thay database là miễn phí hoặc mọi quy tắc đều chỉ ở Domain.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Giữ traceability operation/SQL, cân nhắc port theo nghiệp vụ khi có nhu cầu; đo contention trước khi thay cơ chế toàn vẹn.

## L14. Cấu hình booking URL có thể làm demo đi sai backend mong muốn

**Phân loại:** Rủi ro cấu hình.

**Vấn đề và bằng chứng:** Frontend api-server có nhánh BOOKING_API_BASE_URL; demo V2 duy nhất cần kiểm nhánh override và dùng đúng Compose override.

**Vị trí code/tài liệu:**

- [frontend/lib/api-server.ts](<../../frontend/lib/api-server.ts#L25-L33>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `apiFetch`; layer: Frontend server; dòng 25–33.

  Helper chọn backend URL; biến override booking cần kiểm khi demo V2 duy nhất.

- [compose.version2.yaml](<../../compose.version2.yaml#L2-L4>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `backend.build`; layer: Deployment; dòng 2–4.

  Override chọn build context của backend V2 khi chạy Compose.

- [backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/configuration/LocalEnvironmentPostProcessor.java](<../../backend/version2/infrastructure/src/main/java/eiu/officehours/infrastructure/configuration/LocalEnvironmentPostProcessor.java#L30-L37>)

  Lớp/tên khai báo: `LocalEnvironmentPostProcessor`; method hoặc vị trí khai báo: `postProcessEnvironment`; layer: Infrastructure; dòng 30–37.

  PostProcessor đọc .env tương đối với working directory khi chạy native.

**Nguyên nhân:** Cấu hình môi trường và working directory ảnh hưởng backend URL hoặc cách nạp .env.

**Tác động:** Có thể quan sát hành vi không khớp source V2 đang trình bày nếu cấu hình ngoài ý muốn.

**Câu hỏi liên quan:** [Q044](01-COMMON-DEFENSE-QUESTIONS.md#q044), [Q050](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q050), [Q051](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q051), [Q080](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q080)

**Cách trả lời:** Dạ, em kiểm URL và cấu hình runtime trước demo, không chỉ nhìn mã controller.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Chuẩn bị checklist demo V2, bỏ giá trị override không cần thiết trong môi trường demo được quản lý; không hiển thị secret.

## L15. Chưa có chứng cứ backup/restore và production readiness đầy đủ

**Phân loại:** Giới hạn kiểm chứng vận hành.

**Vấn đề và bằng chứng:** Compose có volume và báo cáo có kiểm tra môi trường, nhưng chúng không xác nhận phục hồi sau mất host hay RPO/RTO.

**Vị trí code/tài liệu:**

- [compose.yaml](<../../compose.yaml#L3-L10>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `services / volumes`; layer: Deployment; dòng 3–10.

  Cấu hình PostgreSQL/volume là cơ sở đọc môi trường demo; không phải chứng nhận backup.

- [backend/version2/Dockerfile](<../../backend/version2/Dockerfile#L1-L8>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `multi-stage build`; layer: Deployment; dòng 1–8.

  Các stage cho thấy tách build artifact và runtime image.

- [document/06-testing/VERIFICATION.md](<../../document/06-testing/VERIFICATION.md#L25-L25>)

  Lớp/tên khai báo: `—`; method hoặc vị trí khai báo: `Kết quả bàn giao 19/11`; layer: Historical verification; dòng 25–25.

  Đây là kết quả lịch sử ngày 19/11; không được trình bày như test vừa chạy trong nhiệm vụ tài liệu.

**Nguyên nhân:** Persistence container, backup, high availability và disaster recovery là các yêu cầu khác nhau.

**Tác động:** Không có cơ sở cam kết zero data loss, SLA hay thời gian khôi phục.

**Câu hỏi liên quan:** [Q016](01-COMMON-DEFENSE-QUESTIONS.md#q016), [Q080](02-OFFICEHOURS-PROJECT-QUESTIONS.md#q080), [Q098](03-ADVANCED-DEFENSE-QUESTIONS.md#q098), [Q099](03-ADVANCED-DEFENSE-QUESTIONS.md#q099)

**Cách trả lời:** Dạ, chạy được demo là một bước; khả năng vận hành thật còn cần đo và diễn tập.

**Phương án cải tiến — chưa triển khai trong nhiệm vụ này:** Thực hiện backup/restore drill, giám sát, quản lý secret/TLS theo môi trường, tài liệu runbook và kiểm tải/bảo mật trước phát hành.
