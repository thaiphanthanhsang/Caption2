# OfficeHours — 100 câu hỏi và trả lời bảo vệ đồ án

Tài liệu ôn tập nội bộ bằng tiếng Việt, đối chiếu repository ngày **20/11/2026**. Phạm vi giải thích là **Backend V2** (`backend/version2/`), frontend hiện tại và các tài nguyên dùng chung liên quan. Đây không phải báo cáo chính thức bắt buộc nộp hội đồng.

## Bộ tài liệu

| File | Nội dung |
|---|---|
| [01 — Câu hỏi phổ biến](01-COMMON-DEFENSE-QUESTIONS.md) | 45 câu Q001–Q045: đề tài, công nghệ, kiến trúc, dữ liệu, bảo mật, kiểm thử, triển khai và demo. |
| [02 — Câu hỏi OfficeHours](02-OFFICEHOURS-PROJECT-QUESTIONS.md) | 35 câu Q046–Q080: luồng source thực tế, lịch, booking, waitlist, allocation, metrics và research. |
| [03 — Câu hỏi nâng cao](03-ADVANCED-DEFENSE-QUESTIONS.md) | 20 câu Q081–Q100: kiến trúc, race condition, bảo mật, fairness, thực nghiệm và giới hạn vận hành. |
| [04 — 30 câu phải nắm](04-TOP-30-MUST-KNOW-QUESTIONS.md) | 30 tham chiếu có tóm tắt; không tăng tổng số câu hỏi chính. |
| [05 — Tra cứu source](05-SOURCE-CODE-QUICK-REFERENCE.md) | Path, class/symbol, method/vị trí khai báo, số dòng và câu hỏi tương ứng; kèm các trace để demo. |
| [06 — Hạn chế](06-KEY-LIMITATIONS.md) | 15 vấn đề, phân biệt hành vi đã xác nhận, lỗi lịch sử, rủi ro và giới hạn chưa đo; có cách trả lời và hướng cải tiến. |

Mỗi câu có độ khó, mức ưu tiên, câu trả lời nói miệng, giải thích, trích source/tài liệu, câu hỏi nối tiếp **kèm đáp án**, điều cần tránh và gợi ý demo khi phù hợp. `Easy/Medium/Hard/Very Hard` lần lượt là dễ/trung bình/khó/rất khó; “Rất cao/Cao/Trung bình” là độ ưu tiên ôn, không phải mức chắc chắn của bằng chứng.

## Cách học

1. Đọc 30 câu ưu tiên để nắm câu chuyện từ vấn đề đến giải pháp và giới hạn.
2. Luyện nói lại bằng lời của mình; không học thuộc đoạn code hay những thành tích chưa xác minh.
3. Mở bảng tra source để lần theo login, tạo booking, confirm, waitlist và research. Với mỗi method, giải thích input, kiểm quyền, invariant, transaction và output.
4. Đọc câu nâng cao cùng hạn chế; tập nói “chưa kiểm chứng” và chỉ ra bước cần làm để kiểm chứng.
5. Khi demo, dùng dữ liệu tổng hợp và kiểm môi trường trước. Chỉ gọi kết quả là PASS sau khi thực sự quan sát trong lần chạy tương ứng.

Nếu phụ trách frontend, ưu tiên Q011, Q015, Q032, Q035–Q037, Q050, Q057, Q065–Q067, Q088 và Q090. Nếu phụ trách backend, ưu tiên Q017–Q034, Q046–Q064 và Q081–Q089. Nếu phụ trách nghiên cứu, ưu tiên Q068–Q078 và Q091–Q095. Mọi thành viên vẫn cần hiểu tổng quan, trace confirm và giới hạn kết luận. Những gợi ý này không xác định đóng góp cá nhân của bất kỳ thành viên nào.

## Đọc bằng chứng đúng cách

- **Source/config:** chứng minh cấu trúc hoặc hành vi được triển khai; chưa đủ chứng minh runtime đã đạt trên môi trường đang demo.
- **Tài liệu:** chứng minh mục tiêu hoặc claim được viết. Khi khác source, phải nêu sai lệch và không tự chọn claim có lợi.
- **Kiểm chứng lịch sử:** [VERIFICATION ngày 19/11/2026](../06-testing/VERIFICATION.md) là nguồn cho kết quả kiểm thử đã ghi nhận. Nhiệm vụ soạn bộ câu hỏi này không chạy lại ứng dụng, build, test nghiệp vụ hay benchmark.
- **Ví dụ tính tay/lý thuyết:** giúp giải thích công thức hoặc trade-off; không phải số liệu thí nghiệm thực tế.
- **Rủi ro/đề xuất:** suy luận từ thiết kế hoặc phương án bổ sung, chưa mặc định là lỗi đã tái hiện hay tính năng đã triển khai.

Các đoạn code trích nguyên văn từ file và có số dòng tại ngày đối chiếu. Chúng thường chỉ là đầu method hoặc một khối tiêu biểu; đọc toàn method/file trước khi giải thích điều kiện phía sau. Fragment `#Lx-Ly` phụ thuộc trình xem; nếu không cuộn đúng, tìm symbol và số dòng trong editor. Tên cấu hình/khai báo trong cột Method không được hiểu thành method Java. DOCX tra theo section, không có số dòng ổn định.

Trong source V2, `officehours-v1` và `officehours-research-v1` là version tag của engine. Các tên `V1__...` đến `V19__...` là thứ tự Flyway migrations. Chúng không đổi phạm vi backend đang giải thích.

## Kết quả đối chiếu cần nhớ trước khi bảo vệ

- **Luồng confirm:** endpoint ở `web/BookingController.java` gọi `ConfirmBooking`, `BookingConfirmation` và `JdbcBookingGateway`; không lấy một nhánh service không được endpoint đó gọi để mô tả luồng chính.
- **Allocation:** RR hiện dùng lịch sử/cap; NEED dùng proxy tiếp cận và waiting; HYBRID ghép thêm seeded random. Không có căn cứ gọi random là bảo đảm fairness hay nói đã chứng minh tối ưu toàn cục.
- **Metrics:** population, zero-access và denominator rất quan trọng. Gini bằng 0 không tự chứng minh đã phục vụ tốt. Replay không chứng minh mô hình phản ánh đúng người dùng thật.
- **Báo cáo:** claim Gini 0,25 → 0,10 trong ABSTRACT chưa có artifact đủ xác minh trong lần rà soát này. Phần backend trong hướng phát triển của DOCX chưa đồng bộ với source. Xem Q095 và hạn chế L03–L04.
- **Kiểm thử:** lịch sử V2 full package ghi 231 tests, 30 thành công, 201 errors; tập 20 test chọn lọc đạt. Frontend build/typecheck đạt nhưng lint còn 18 errors/4 warnings và audit ghi 15 vulnerabilities tại thời điểm đó. Không biến các số này thành kết quả mới.
- **Production:** chưa có bằng chứng đủ cho load capacity, pilot thực tế, bảo mật toàn diện hoặc backup/restore SLA. Đăng ký Lecturer còn cần chính sách xác minh danh tính khi dùng thật.

## Tài liệu gốc đã đối chiếu

- [Đề cương/phạm vi](../01-requirements/capstone-officehours-plan.md): động cơ, mục tiêu và chức năng dự kiến; không thay kiểm implementation.
- [Tài liệu trong repository](../README.md): các nhóm yêu cầu, thiết kế, database, API, kiểm thử và vận hành. Không giả định một file SRS/SDD riêng tồn tại chỉ vì có nội dung tương ứng ở nhiều nơi.
- [Thư mục báo cáo cuối](../09-final-report/): DOCX có use cases, activity diagrams và ERD; bảng tra source có link trực tiếp tới DOCX được đọc. Chưa tìm thấy file trình chiếu `.ppt`/`.pptx` dưới `document/` trong lần rà soát.
- [Báo cáo kiểm chứng](../06-testing/VERIFICATION.md): giữ nguyên kết quả và giới hạn lịch sử.

## Kiểm tra bộ tài liệu

Bộ này có đúng 7 file, 100 câu chính chia 45/35/20, tiêu đề không trùng, không thiếu phần trả lời hoặc đáp án câu nối tiếp. Danh sách ưu tiên chứa đúng 30 ID khác nhau thuộc bộ 100. Các file đích, anchor nội bộ, symbol được nêu, đoạn trích và số dòng được đối chiếu với snapshot source. Liên kết thư mục dùng để mở tài liệu gốc; không cam kết mọi editor hỗ trợ line fragments giống nhau.

Chỉ tạo các file trong `document/11-project-defense/`; không sửa source, cấu hình, dependency hoặc báo cáo gốc. Hash các file Git theo dõi được so với baseline trước nhiệm vụ. Không đưa nội dung `.env`, token, mật khẩu thật hoặc dữ liệu người dùng vào tài liệu. Không bổ sung kết quả chạy, benchmark hay khảo sát chưa thực hiện.
