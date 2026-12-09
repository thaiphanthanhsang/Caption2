# Scripts bàn giao

Chạy từ root của repository bằng PowerShell 5.1+:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/setup.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/package-submission.ps1
```

- `setup.ps1`: tạo root `.env`, `backend/version1/.env`, `backend/version2/.env`, `frontend/.env.local` nếu chưa có. Hai backend mới dùng cùng secrets và DB Docker localhost:5434. Không ghi đè file local đã tồn tại; kiểm tra thủ công nếu cấu hình cũ khác nhau.
- `package-submission.ps1`: cần Git; đóng gói source tracked và untracked không bị ignore, dùng nội dung working tree hiện tại. Không commit/stage. ZIP và danh sách chính xác từng file nằm trong `backups/` (ignored). Có thể truyền `-Destination` với tên ZIP mới, không ghi đè archive cũ.

ZIP gồm source frontend/hai backend, lockfiles, wrapper, cấu hình mẫu, Dockerfiles/Compose, migrations, seed tổng hợp, scripts và document. Bộ lọc loại `.git`, `.env`/`.env.*` trừ `.env.example`, `node_modules`, `.next`, mọi `target`, `dist`, `build`, `coverage`, logs, caches, IDE cá nhân, private key, dump và `backups`. Manifest cạnh ZIP là danh sách chính xác để duyệt. `.gitignore` **không** tự loại file khi nén bằng Explorer: dùng script này hoặc kiểm tra các mục loại trừ thủ công.

Không tự động xác nhận mọi PDF/DOCX/HTML hoặc nội dung source đều không có dữ liệu cá nhân. Nhóm cần duyệt báo cáo học thuật và mẫu timetable trước khi gửi. Bản dump local không được đưa vào ZIP.

Script test V1 vẫn ở `backend/version1/scripts/test-backend.ps1` vì nó đi cùng Compose test và Wrapper của V1. Script tạo research demo ở `database/seed-research.mjs` đi cùng seed SQL.

## Script sandbox cũ

`legacy-version2/` giữ sáu scripts lịch sử, không dùng để cài đặt/chạy/kiểm chứng bản nộp. Chúng giả định database `officehours_v2`, cổng 3002/8081, dữ liệu showcase 514+ users, browser đường dẫn Windows và Compose layout cũ; một số ghi/xóa fixture hoặc tạo/xóa database thử. Không chạy trên dữ liệu đang dùng. Giữ để nhóm review, không tự chuyển hành vi của chúng sang database demo chung. Hướng dẫn kiểm thử hiện tại ở [VERIFICATION](../document/06-testing/VERIFICATION.md).
