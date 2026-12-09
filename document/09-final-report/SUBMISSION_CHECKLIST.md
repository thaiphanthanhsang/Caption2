# Checklist trước khi nộp

Ngày kiểm tra: 19/11/2026. [Kết quả](../06-testing/VERIFICATION.md), [báo cáo thay đổi](CHANGE_REPORT.md).

- [x] Kiến trúc frontend, V1, V2 được giữ nguyên.
- [x] Java business source, UI, endpoint/contract implementation không bị sửa trong đợt này.
- [x] Cả hai backend mặc định port 8080, /api/v1, frontend origin 3000.
- [x] Frontend mẫu giữ cùng API_BASE_URL, không thêm selector/version prefix.
- [ ] Hai backend build/chạy độc lập thành công trên môi trường bàn giao (full package đang FAIL do DB extension).
- [ ] Một frontend đã được thử với cả hai backend.
- [ ] Chuyển V1→V2→V1 thực tế không đổi URL đã được xác minh.
- [x] Cấu trúc repository và tài liệu đã phân nhóm, có mục lục.
- [x] Python bytecode tracked được xóa; source, migrations, lockfiles, wrappers, binary học thuật giữ nguyên.
- [x] Environment examples và hướng dẫn nạp biến hoàn chỉnh; setup thử fresh/idempotent.
- [x] Database setup/seed/migration và cách chuyển phiên bản được mô tả.
- [x] Root README, backend README và tài liệu so sánh đã hoàn thiện.
- [x] Frontend npm ci, build, typecheck, allocation vectors, dev HTTP đạt.
- [ ] Frontend lint đạt (18 errors, 4 warnings).
- [ ] Backend V1 full package/tests đạt.
- [ ] Backend V2 full package/tests đạt.
- [x] Static API 105 method/path và 19 migrations đã đối chiếu.
- [ ] Full API body/status/error/security compatibility được xác minh.
- [ ] SMTP/SSE và luồng demo chính đã kiểm trên bản nộp.
- [ ] Clean install toàn hệ thống trên máy khác đã kiểm.
- [ ] Vulnerabilities npm đã được nhóm đánh giá/xử lý.
- [x] Root .env và dump bỏ khỏi index, giữ local; ignore và bộ lọc ZIP loại env/dump/output/cache.
- [ ] Credentials từng commit được thay mới, quyền truy cập Git history được review.
- [ ] Nội dung PDF/DOCX/timetable/HTML được nhóm duyệt về dữ liệu cá nhân và phiên bản chính thức.
- [x] Relative file links đã kiểm: 53 Markdown, không có đích file thiếu.
- [x] ZIP/manifest được kiểm CRC và loại trừ env/dump/output/cache bằng công cụ.
- [ ] Giảng viên/nhóm đã review bản ZIP cuối và manifest.

Không đánh dấu các mục integration chỉ vì source có đủ chức năng. Chỉ gửi khi các mục bắt buộc còn trống đã được xử lý hoặc giới hạn được giảng viên chấp nhận.
