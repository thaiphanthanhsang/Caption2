# Ma trận endpoint baseline

Nguồn đặc tả là [capstone-api-endpoints.md](capstone-api-endpoints.md). Bảng baseline và extension ghi lại quá trình triển khai P0–P12 trên dòng backend bàn giao.

Để tra method/path trên `main` cho V1 và V2, xem [API compatibility inventory](API_COMPATIBILITY.md). Để tích hợp với web ở repo riêng, xem [đối chiếu contract web](WEB-API-CONTRACT-COMPARISON.md). [P13](../08-user-guide/P13-INTEGRATION-HANDOFF.md) là nhật ký mốc cũ. Kết quả bàn giao hiện tại nằm trong [VERIFICATION](../06-testing/VERIFICATION.md).

| Nhóm | Method | Path | Quyền baseline |
|---|---|---|---|
| 1. Auth & Accounts (FR-1) | POST | `/auth/register` | Public |
| 1. Auth & Accounts (FR-1) | POST | `/auth/login` | Public |
| 1. Auth & Accounts (FR-1) | POST | `/auth/refresh` | Public |
| 1. Auth & Accounts (FR-1) | POST | `/auth/logout` | Authenticated |
| 1. Auth & Accounts (FR-1) | POST | `/auth/forgot-password` | Public |
| 1. Auth & Accounts (FR-1) | POST | `/auth/reset-password` | Public |
| 1. Auth & Accounts (FR-1) | GET | `/users/me` | Authenticated |
| 1. Auth & Accounts (FR-1) | PATCH | `/users/me` | Authenticated |
| 1. Auth & Accounts (FR-1) | POST | `/users/me/change-password` | Authenticated |
| 1. Auth & Accounts (FR-1) | GET | `/users` | Admin |
| 1. Auth & Accounts (FR-1) | GET | `/users/{id}` | Admin |
| 1. Auth & Accounts (FR-1) | PATCH | `/users/{id}` | Admin |
| 1. Auth & Accounts (FR-1) | DELETE | `/users/{id}` | Admin |
| 2. Semesters (FR-2) | GET | `/semesters` | Authenticated |
| 2. Semesters (FR-2) | GET | `/semesters/active` | Authenticated |
| 2. Semesters (FR-2) | POST | `/semesters` | Admin |
| 2. Semesters (FR-2) | PATCH | `/semesters/{id}` | Admin |
| 2. Semesters (FR-2) | POST | `/semesters/{id}/activate` | Admin |
| 2. Semesters (FR-2) | DELETE | `/semesters/{id}` | Admin |
| 3. Availability Management (FR-3, FR-4; UC6, UC7) | GET | `/lecturers/{lecturerId}/availability-rules` | Authenticated |
| 3. Availability Management (FR-3, FR-4; UC6, UC7) | POST | `/lecturers/{lecturerId}/availability-rules` | Lecturer (self) / Admin |
| 3. Availability Management (FR-3, FR-4; UC6, UC7) | PATCH | `/availability-rules/{id}` | Lecturer (owner) / Admin |
| 3. Availability Management (FR-3, FR-4; UC6, UC7) | DELETE | `/availability-rules/{id}` | Lecturer (owner) / Admin |
| 3. Availability Management (FR-3, FR-4; UC6, UC7) | GET | `/lecturers/{lecturerId}/availability-exceptions` | Authenticated |
| 3. Availability Management (FR-3, FR-4; UC6, UC7) | POST | `/lecturers/{lecturerId}/availability-exceptions` | Lecturer (self) / Admin |
| 3. Availability Management (FR-3, FR-4; UC6, UC7) | DELETE | `/availability-exceptions/{id}` | Lecturer (owner) / Admin |
| 4.1 Endpoints | POST | `/users/me/schedule-entries/batch` | Student / Lecturer |
| 4.1 Endpoints | POST | `/users/{userId}/schedule-entries/batch` | Admin |
| 4.1 Endpoints | GET | `/users/me/schedule-entries` | Student / Lecturer |
| 4.1 Endpoints | GET | `/users/{userId}/schedule-entries` | Owner / Admin |
| 4.1 Endpoints | POST | `/users/{userId}/schedule-entries` | Admin |
| 4.1 Endpoints | POST | `/users/me/schedule-entries` | Student / Lecturer |
| 4.1 Endpoints | DELETE | `/schedule-entries/{id}` | Owner / Admin |
| 4.1 Endpoints | GET | `/users/me/schedule-imports` | Student / Lecturer |
| 4.1 Endpoints | GET | `/schedule-imports` | Admin |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | GET | `/lecturers` | Authenticated |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | GET | `/lecturers/{id}` | Authenticated |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | GET | `/users/me/suggested-slots` | Student |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | GET | `/lecturers/{lecturerId}/slots` | Authenticated |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | GET | `/slots/{id}` | Authenticated |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | GET | `/slots` | Admin |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | POST | `/bookings` | Student |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | GET | `/bookings` | Authenticated |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | GET | `/bookings/{id}` | Owner (student/lecturer) / Admin |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | POST | `/bookings/{id}/confirm` | Lecturer (owner of slot) |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | POST | `/bookings/{id}/decline` | Lecturer (owner of slot) |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | POST | `/bookings/{id}/cancel` | Student or Lecturer (participant) |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | POST | `/bookings/{id}/reschedule` | Student |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | POST | `/bookings/{id}/complete` | Lecturer |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | POST | `/bookings/{id}/no-show` | Lecturer |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | PATCH | `/bookings/{id}` | Lecturer (owner of slot) |
| 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10) | PATCH | `/bookings/{id}/meeting-record` | Lecturer |
| 5.1 Group Bookings (FR-15, Stretch; UC5) | POST | `/bookings/group` | Student |
| 5.1 Group Bookings (FR-15, Stretch; UC5) | POST | `/bookings/{id}/participants` | Student (existing participant) |
| 5.1 Group Bookings (FR-15, Stretch; UC5) | DELETE | `/bookings/{id}/participants/{studentId}` | Student (self) / Admin |
| 5.2 Recurring Bookings (FR-16, Stretch) | POST | `/bookings/recurring` | Student |
| 5.2 Recurring Bookings (FR-16, Stretch) | GET | `/bookings/recurring` | Student |
| 5.2 Recurring Bookings (FR-16, Stretch) | GET | `/bookings/recurring/{id}` | Owner / Admin |
| 5.2 Recurring Bookings (FR-16, Stretch) | DELETE | `/bookings/recurring/{id}` | Owner / Admin |
| 6. Waitlist (FR-12, Stretch — research vehicle; UC3) | POST | `/slots/{id}/waitlist` | Student |
| 6. Waitlist (FR-12, Stretch — research vehicle; UC3) | GET | `/waitlist/me` | Student |
| 6. Waitlist (FR-12, Stretch — research vehicle; UC3) | GET | `/slots/{id}/waitlist` | Lecturer (owner) / Admin |
| 6. Waitlist (FR-12, Stretch — research vehicle; UC3) | GET | `/lecturers/me/slot-waitlist` | Lecturer |
| 6. Waitlist (FR-12, Stretch — research vehicle; UC3) | DELETE | `/waitlist/{id}` | Student (owner) |
| 6. Waitlist (FR-12, Stretch — research vehicle; UC3) | POST | `/waitlist/{id}/accept` | Student (owner, while `OFFERED`) |
| 6. Waitlist (FR-12, Stretch — research vehicle; UC3) | POST | `/waitlist/{id}/decline` | Student (owner, while `OFFERED`) |
| 7. Allocation Engine (FR-13, FR-14; UC12, UC14; research core §11) | GET | `/allocation-policies` | Admin |
| 7. Allocation Engine (FR-13, FR-14; UC12, UC14; research core §11) | POST | `/allocation-policies` | Admin |
| 7. Allocation Engine (FR-13, FR-14; UC12, UC14; research core §11) | PATCH | `/allocation-policies/{id}` | Admin |
| 7. Allocation Engine (FR-13, FR-14; UC12, UC14; research core §11) | POST | `/allocation-policies/{id}/activate` | Admin |
| 7. Allocation Engine (FR-13, FR-14; UC12, UC14; research core §11) | POST | `/slots/{id}/run-allocation` | System (internal) / Admin (manual trigger for demo/testing) |
| 7. Allocation Engine (FR-13, FR-14; UC12, UC14; research core §11) | POST | `/slots/{id}/override` | Admin |
| 7. Allocation Engine (FR-13, FR-14; UC12, UC14; research core §11) | GET | `/allocation-events` | Admin |
| 7. Allocation Engine (FR-13, FR-14; UC12, UC14; research core §11) | GET | `/allocation-events/{id}` | Admin |
| 7.1 Research / Experiment Endpoints (supporting §11.4, not user-facing product features) | POST | `/research/synthetic-demand` | Admin (dev/research tooling) |
| 7.1 Research / Experiment Endpoints (supporting §11.4, not user-facing product features) | POST | `/research/experiments` | Admin |
| 7.1 Research / Experiment Endpoints (supporting §11.4, not user-facing product features) | GET | `/research/experiments/{id}` | Admin |
| 7.1 Research / Experiment Endpoints (supporting §11.4, not user-facing product features) | GET | `/research/experiments/{id}/export` | Admin |
| 8. Notifications (FR-11; UC15) | GET | `/notifications` | Authenticated |
| 8. Notifications (FR-11; UC15) | POST | `/notifications/{id}/read` | Authenticated (owner) |
| 8. Notifications (FR-11; UC15) | POST | `/notifications/read-all` | Authenticated |
| 8. Notifications (FR-11; UC15) | GET | `/notifications/stream` | Authenticated |
| 9. Admin Analytics (FR-17, Stretch; UC13) | GET | `/admin/analytics/advisor-load` | Admin |
| 9. Admin Analytics (FR-17, Stretch; UC13) | GET | `/admin/analytics/no-show-rate` | Admin |
| 9. Admin Analytics (FR-17, Stretch; UC13) | GET | `/admin/analytics/equity` | Admin |
| 9. Admin Analytics (FR-17, Stretch; UC13) | GET | `/admin/analytics/policy-comparison` | Admin |
| 10. Public Read-Only View (FR-18, Stretch) | GET | `/public/office-hours` | Public (no auth) |

## Extension P4 đã triển khai

| Method | Path | Quyền |
|---|---|---|
| PATCH | `/schedule-entries/{id}` | Owner / Admin |
| DELETE | `/users/me/schedule-entries/imported?semesterId=` | Student / Lecturer |
| DELETE | `/users/{userId}/schedule-entries/imported?semesterId=` | Admin |
| GET | `/users/{userId}/schedule-imports?semesterId=` | Admin |
| GET | `/schedule-entries?userId=&role=&department=&semesterId=&page=&size=` | Admin |

Chi tiết DTO/validation/locking/status: P4-SEMESTER-TIMETABLE.md. Mọi ID là UUID string.

## Extension P5 đã triển khai

| Method | Path | Quyền |
|---|---|---|
| POST | `/lecturers/{lecturerId}/availability-rules/regenerate` | Lecturer self / Admin |

Trả SlotRegenerationResponse (200), tính toàn bộ availability tương lai của lecturer. GET rule/exception che meetingUrl và reason cho người ngoài owner/admin; tạo exception nhận semesterId optional để kiểm bounds. Chi tiết P5-AVAILABILITY.md. P6/P7/P9 phải kiểm `slots.published` cho yêu cầu mới.

## P6 đã triển khai

GET /lecturers, /lecturers/{id}, /lecturers/{id}/slots, /slots/{id}, /slots (Admin), /users/me/suggested-slots (Student), /users/me/available-slots/today (Student), /public/office-hours (Public). Chi tiết range/pagination/privacy/category/defaults: P6-DISCOVERY-CONFLICT.md. Suggested feed là PageResponse, weekly/today là array; UUID string. Không bao gồm POST booking.

## P7 đã triển khai và extension

Booking §5 request/list/detail/confirm/decline/cancel/reschedule/complete/no-show/PATCH link/PATCH meeting-record đã có. Thêm GET /bookings/{id}/timeline (array event thật) và GET /bookings/{id}/meeting-record (record hoặc404), cùng quyền đọc booking. Group participant cũng đọc được booking của mình; cancel/reschedule cả booking chỉ owner, lecturer/Admin cancel theo rule. Create201, transitions/reschedule200. Idempotency-Key optional create/reschedule. Chi tiết P7-BOOKING.md; group creation/recurring đã bổ sung tại P11 (bảng dưới).

## P8 đã triển khai

GET /notifications (PageResponse +cursor string, own/unreadOnly/since inclusive/after, Accept-Language en/vi), POST /notifications/{id}/read và /notifications/read-all204, GET /notifications/stream SSE dotted events +DTO/sequence ID, ready/heartbeat/replay/auth recheck. BFF stream route cố định, scoped provider/reconnect/poll và badge thật. Profile email preferences hiện có được worker áp dụng. V13 durable jobs/reminders/reset mail; không thêm public API để gửi email tùy ý. Chi tiết P8-NOTIFICATIONS.md.

## P9 đã triển khai và extensions

Baseline §6: POST /slots/{id}/waitlist201; GET /waitlist/me200 array; GET /slots/{id}/waitlist200 instructor queue; GET /lecturers/me/slot-waitlist200 grouped queues; DELETE /waitlist/{id}204; POST /waitlist/{id}/accept200 Booking và /decline200 Waitlist với body offerVersion>=1.

Extensions: GET /lecturers/{id}/slot-waitlist (lecturer owner/Admin, semesterId/from/to optional); POST /slots/{id}/waitlist/offer-next (lecturer owner/Admin,200 queue offer hoặc204 no candidate). Aggregate default14days/max31days/1000slots/5000rows. Weekly student GET /lecturers/{id}/slots?includeWaitlist=true thêm queue-eligible full slots, default giữ eligible-only; DTO weekly/detail có waitlistAvailable. Own list chỉ chủ sở hữu, queue instructor có student identity/email, student không đọc queue người khác.

Chi tiết versions/rejoin/idempotence/expiry/pilot limits: P9-WAITLIST.md. P10 policy/run-allocation/override/events đã triển khai (phần dưới); offer-next dùng chung coordinator, research có endpoints riêng.

## P10 đã triển khai

Admin only: GET /allocation-policies array, POST /allocation-policies201 (fixed name missing), PATCH /allocation-policies/{id}200 full config replacement, POST /allocation-policies/{id}/activate200. Four names seeded, global active unique, no DELETE API.

POST /slots/{id}/run-allocation200 AllocationRunResponse, body optional {seed:int32}; POST /slots/{id}/override200 BookingResponse với {studentId:UUID,reason:1..255}. GET /allocation-events PageResponse và /allocation-events/{id} detail. Extensions GET /allocation-runs/{id} snapshot và POST /allocation-runs/{id}/replay200 {matches,storedWinnerId,replayedWinnerId,candidates}, không tạo thêm offer. Query events: slotId/policyId/decision/from/to Instant inclusive paired<=366days, page0/size20/max100, sort allocatedAt desc,id desc. Historical pre-P10 events có runId/inputSnapshot nullable; override fields policy/score/seed NULL.

Instructor/System P9 offer-next dùng cùng engine/coordinator, aggregate rankingMode ACTIVE_POLICY; position vẫn registration order. Chi tiết config/locks/history/expiry/override: P10-ALLOCATION.md. P12 có research endpoints riêng (bảng dưới); run replay vẫn không tạo experiment.

## P11–P12 đã triển khai

| Method | Path | Quyền / kết quả |
|---|---|---|
| POST | `/bookings/group` | Student;201, Idempotency-Key; slotId/topic/participantEmails (additional students) |
| POST | `/bookings/{id}/participants` | Owner hoặc member Student;200; body email |
| DELETE | `/bookings/{id}/participants/{studentId}` | Self hoặc Admin;204; owner không leave |
| POST | `/bookings/recurring` | Student;201, Idempotency-Key; lecturerId/semesterId/dayOfWeek/startTime/endTime |
| GET | `/bookings/recurring` | Student own array, tối đa200 series |
| GET | `/bookings/recurring/{id}` | Owner hoặc Admin; occurrences và snapshot skipped dates |
| DELETE | `/bookings/recurring/{id}?reason=...` | Owner hoặc Admin;204, chỉ future active occurrences; notice guard |
| GET | `/users/me/dashboard-summary` | Authenticated; current week, scoped by role |
| GET | `/admin/analytics/advisor-load` | Admin; array actual lecturer load |
| GET | `/admin/analytics/no-show-rate` | Admin; overall/byLecturer/byDepartment |
| GET | `/admin/analytics/equity` | Admin; cohort gồm zero grants, override excluded mặc định |
| GET | `/admin/analytics/policy-comparison` | Admin; observed allocation cohorts |
| POST | `/research/synthetic-demand` | Admin;201, saved dataset metadata/hash/modelVersion |
| GET | `/research/synthetic-demand` | Admin; page0,size20,max100 |
| GET | `/research/synthetic-demand/{id}` | Admin; actual typed dataset |
| POST | `/research/experiments` | Admin;201, body demandRunId/policyNames/seed; group UUID |
| GET | `/research/experiments` | Admin; page0,size20,max100 |
| GET | `/research/experiments/{id}` | Admin; policy/config/version/metrics snapshot |
| POST | `/research/experiments/{id}/replay` | Admin;200, full saved trace comparison, no writes |
| GET | `/research/experiments/{id}/export?format=json\|csv` | Admin; attachment JSON input+trace / CSV offer rows |

Analytics query: paired ISO dates from/to (inclusive, <=366days), semesterId and exact department optional; equity includeOverrides=false default. Snapshot details/metric definitions/workload bounds: P11-GROUP-RECURRING.md and P12-ANALYTICS-RESEARCH.md. Rule/exception DTOs now have capacity1..50 (BLOCK must1). BookingResponse now includes nullable recurringSeriesId. All live IDs are UUID strings. No success envelope or token exposure to browser JS.

## V2 phase1 — gradual migration

POST /bookings/{UUID}/confirm: wire contract200 BookingResponse /409 ProblemDetail giữ nguyên. Trong sandbox frontend3002, BFF route riêng đến clean booking API8081, còn các endpoints khác đến compatibility8082 cùng database. BOOKING_API_BASE_URL unset thì dùng V1 như trước; không fallback V2 failure sang V1. Database conflict mới9012 BOOKING_TIME_CONFLICT. Frontend giữ status/PENDING khi409 và hiển thị error message. Xem V2-CLEAN-ARCHITECTURE.md cho giới hạn phase1.
