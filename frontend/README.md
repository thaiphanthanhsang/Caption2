# OfficeHours frontend

Next.js 16.2.12, React 19.2.4, TypeScript, Tailwind 4. Một frontend dùng chung hai backend. BFF `/api/auth/*` gọi Spring `/api/v1/*`, tokens được lưu bằng httpOnly cookies.

Xem [README gốc](../README.md) trước. Từ thư mục này, tạo `.env.local` từ `.env.example` nếu chưa có, giữ `API_BASE_URL=http://localhost:8080/api/v1` và `APP_ORIGIN=http://localhost:3000`.

```powershell
npm.cmd ci
npm.cmd run dev
```

Node 24/npm đồng nhất Dockerfile; dùng package-lock.json. Không cần Bun dù giữ bun.lock lịch sử. Linux/macOS dùng `npm`.

Production: `npm.cmd run build` rồi `npm.cmd start` (dừng dev trước). Kiểm chứng: `npm.cmd run lint`, `npx.cmd tsc --noEmit --incremental false`, `npm.cmd run test:allocation`. [Kết quả và lỗi còn lại](../document/06-testing/VERIFICATION.md).

API_BASE_URL chỉ ở server, không thêm NEXT_PUBLIC_. Không dùng BOOKING_API_BASE_URL override cũ khi chạy mô hình một backend. Chuyển V1/V2 chỉ cần dừng backend cũ và chạy backend còn lại, không sửa frontend.

Tài liệu chuyển sang [document](../document/README.md), đặc biệt [design system](../document/05-ui-ux-design/DESIGN.md), [API](../document/04-api-documentation/capstone-api-endpoints.md), [yêu cầu](../document/01-requirements/capstone-officehours-plan.md). Comment cũ nhắc docs/ được tra qua bảng di chuyển trong báo cáo; source UI không refactor.
