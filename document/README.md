# Mục lục tài liệu OfficeHours

Đọc theo thứ tự: [README chạy dự án](../README.md) → [môi trường](08-user-guide/ENVIRONMENT.md) → [database](../database/README.md) → [so sánh backend](10-version-comparison/VERSION_COMPARISON.md) → [kiểm chứng hiện tại](06-testing/VERIFICATION.md) → [checklist nộp](09-final-report/SUBMISSION_CHECKLIST.md).

Các tài liệu gốc được giữ nội dung học thuật; chỉ chỉnh đường dẫn liên kết cần thiết. Kế hoạch/prototype/nhật ký mốc cũ (P0–P13, HANDOFF, COMPLETED, TASKS, LOCAL-DEVELOPMENT, REORGANIZATION và HTML hướng dẫn cũ) có thể mô tả layout/cổng hoặc kết quả kiểm thử trước đây. **Không dùng lệnh hay số PASS lịch sử để chứng minh bản hiện tại**; README gốc và VERIFICATION là nguồn vận hành/kiểm chứng của đợt bàn giao này.

Tài liệu API/schema/yêu cầu/UI dùng chung. Các tài liệu BACKEND-STRUCTURE và kế hoạch ban đầu chủ yếu nói V1; so sánh mới chỉ rõ V2. Báo cáo PDF và DOCX được giữ cả bản nguồn/bản xuất; chưa xác nhận bản nào đã được giảng viên duyệt. Mẫu TimeTable.pdf cần nhóm rà soát thông tin cá nhân trước khi gửi. Không tự tạo MSSV/phân công/benchmark. Yêu cầu bổ sung chi tiết của giảng viên, slide cuối cùng và xác nhận báo cáo chính thức chưa được xác minh.

## 01-requirements

Yêu cầu và phạm vi gốc.

- [capstone-officehours-plan.md](<01-requirements/capstone-officehours-plan.md>)

## 02-system-design

Thiết kế, quyết định và giải thích kiến trúc.

- [allocate-engine.md](<02-system-design/allocate-engine.md>)
- [BACKEND-STRUCTURE.md](<02-system-design/BACKEND-STRUCTURE.md>)
- [CODE-REVIEW-AND-LEARNING.md](<02-system-design/CODE-REVIEW-AND-LEARNING.md>)
- [DECISIONS.md](<02-system-design/DECISIONS.md>)

## 03-database-design

Schema/ERD, tài liệu và công cụ sinh tài liệu; không phải migration runtime.

- [capstone-db-schema.md](<03-database-design/capstone-db-schema.md>)
- [DB-SCHEMA-PROTOTYPE.md](<03-database-design/DB-SCHEMA-PROTOTYPE.md>)
- [DB-Schema-Tables.docx](<03-database-design/DB-Schema-Tables.docx>)
- [db-schema.drawio](<03-database-design/db-schema.drawio>)
- [tools/build_schema_docs.py](<03-database-design/tools/build_schema_docs.py>)
- [tools/schema_data.py](<03-database-design/tools/schema_data.py>)

## 04-api-documentation

API gốc, error catalog và kết quả so sánh static.

- [API-MATRIX.md](<04-api-documentation/API-MATRIX.md>)
- [API_COMPATIBILITY.md](<04-api-documentation/API_COMPATIBILITY.md>)
- [BACKEND-API-GUIDE-VI.md](<04-api-documentation/BACKEND-API-GUIDE-VI.md>)
- [capstone-api-endpoints.md](<04-api-documentation/capstone-api-endpoints.md>)
- [ERROR-CATALOG.md](<04-api-documentation/ERROR-CATALOG.md>)
- [Đối chiếu API web với backend main](04-api-documentation/WEB-API-CONTRACT-COMPARISON.md)

## 05-ui-ux-design

Design system, roadmap, audit, ảnh và mẫu timetable.

- [audits/dashboard/01-student-dashboard.png](<05-ui-ux-design/audits/dashboard/01-student-dashboard.png>)
- [DESIGN.md](<05-ui-ux-design/DESIGN.md>)
- [landing].png](<05-ui-ux-design/landing].png>)
- [Pages.txt](<05-ui-ux-design/Pages.txt>)
- [SHADCN-REFACTOR-PLAN.md](<05-ui-ux-design/SHADCN-REFACTOR-PLAN.md>)
- [TimeTable.pdf](<05-ui-ux-design/TimeTable.pdf>)
- [UI-UX-ROUTE-AUDIT.md](<05-ui-ux-design/UI-UX-ROUTE-AUDIT.md>)
- [UI-UX-UPGRADE-ROADMAP.md](<05-ui-ux-design/UI-UX-UPGRADE-ROADMAP.md>)

## 06-testing

Kết quả bàn giao hiện tại và các nhật ký mốc cũ.

- [P10-ALLOCATION-VECTORS.md](<06-testing/P10-ALLOCATION-VECTORS.md>)
- [P10-ALLOCATION.md](<06-testing/P10-ALLOCATION.md>)
- [P11-GROUP-RECURRING.md](<06-testing/P11-GROUP-RECURRING.md>)
- [P12-ANALYTICS-RESEARCH.md](<06-testing/P12-ANALYTICS-RESEARCH.md>)
- [P4-SEMESTER-TIMETABLE.md](<06-testing/P4-SEMESTER-TIMETABLE.md>)
- [P5-AVAILABILITY.md](<06-testing/P5-AVAILABILITY.md>)
- [P6-DISCOVERY-CONFLICT.md](<06-testing/P6-DISCOVERY-CONFLICT.md>)
- [P7-BOOKING.md](<06-testing/P7-BOOKING.md>)
- [P8-NOTIFICATIONS.md](<06-testing/P8-NOTIFICATIONS.md>)
- [P9-WAITLIST.md](<06-testing/P9-WAITLIST.md>)
- [PORTABLE-DEMO-CHECKLIST.md](<06-testing/PORTABLE-DEMO-CHECKLIST.md>)
- [VERIFICATION.md](<06-testing/VERIFICATION.md>)

## 07-project-management

Phân công, kế hoạch, tiến độ gốc.

- [BACKEND-IMPLEMENTATION-PLAN-VI.md](<07-project-management/BACKEND-IMPLEMENTATION-PLAN-VI.md>)
- [COMPLETED.md](<07-project-management/COMPLETED.md>)
- [Phân task OfficeHours.html](<07-project-management/Phân task OfficeHours.html>)
- [REMAINING-IMPLEMENTATION.md](<07-project-management/REMAINING-IMPLEMENTATION.md>)
- [REORGANIZATION.md](<07-project-management/REORGANIZATION.md>)
- [TASKS.md](<07-project-management/TASKS.md>)

## 08-user-guide

Cấu hình hiện tại và các runbook lịch sử.

- [docker-flow-guide.html](<08-user-guide/docker-flow-guide.html>)
- [ENVIRONMENT.md](<08-user-guide/ENVIRONMENT.md>)
- [HANDOFF.md](<08-user-guide/HANDOFF.md>)
- [LOCAL-DEVELOPMENT.md](<08-user-guide/LOCAL-DEVELOPMENT.md>)
- [P13-INTEGRATION-HANDOFF.md](<08-user-guide/P13-INTEGRATION-HANDOFF.md>)

## 09-final-report

Báo cáo học thuật gốc, báo cáo thay đổi và checklist nộp.

- [CAPSTONE-REPORT-GUIDE.md](<09-final-report/CAPSTONE-REPORT-GUIDE.md>)
- [CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx](<09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).docx>)
- [CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).pdf](<09-final-report/CSE491_OfficeHours_NguyenDinhThien_TranBinhTrong_ChauNhatTang_ThaiPhanThanhSang_NguyenTienTuanKhiem (1).pdf>)

- [CHANGE_REPORT.md](09-final-report/CHANGE_REPORT.md)
- [SUBMISSION_CHECKLIST.md](09-final-report/SUBMISSION_CHECKLIST.md)

## 10-version-comparison

So sánh implementation V1/V2 hiện tại.

- [VERSION_COMPARISON.md](<10-version-comparison/VERSION_COMPARISON.md>)

Báo cáo bàn giao: [CHANGE_REPORT](09-final-report/CHANGE_REPORT.md), [SUBMISSION_CHECKLIST](09-final-report/SUBMISSION_CHECKLIST.md). Công cụ đóng gói: [scripts](../scripts/README.md).
