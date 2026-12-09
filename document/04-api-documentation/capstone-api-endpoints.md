# OfficeHours — API Endpoint Specification
### Derived from `capstone-officehours-plan.md` (Draft v0.2)

| | |
|---|---|
| **Base URL (dev)** | `http://localhost:8080/api/v1` |
| **Auth** | JWT bearer token (`Authorization: Bearer <token>`) unless marked `Public` |
| **Format** | JSON request/response; timestamps in ISO-8601 UTC (`timestamptz`) |
| **Roles** | `STUDENT` · `LECTURER` · `ADMIN` · `SYSTEM` (internal jobs, not externally callable) |
| **Source mapping** | Each endpoint cites the FR / UC / entity it implements from the plan |

> **Scope.** This contract describes the V1 and V2 backends shipped on `main`. See the [method/path inventory](API_COMPATIBILITY.md), the [P11–P13 extensions](API-MATRIX.md) and the [handoff verification](../06-testing/VERIFICATION.md). The standalone web repository targets `feature/realtime-hybrid`. See the [web contract comparison](WEB-API-CONTRACT-COMPARISON.md) for differences in endpoint availability, DTOs, errors and migrations.

---

## 0. Conventions

- **Pagination:** list endpoints accept `?page=0&size=20&sort=field,dir` (Spring Data default) and return `{ content[], totalElements, totalPages, page, size }`.
- **Errors:** RFC 7807-style problem JSON — `{ status, code, error, message, path, timestamp, details? }`. `code` is the numeric absolute error code (error-domain base + relative code, ranges per module); `error` is the stable machine key (e.g. `INVALID_CREDENTIALS`, `SLOT_ALREADY_CONFIRMED`); `message` is human-readable English. Clients branch on `error`/`code`, never on `message`. Success responses are the DTO itself (no envelope).
  - **Aggregated errors (reported once):** bean validation lists every invalid/missing field in one `400` — `error: "VALIDATION_FAILED"`, `details.errors[{ field, code, error, message }]` (e.g. `FIELD_REQUIRED`). Independent business checks are collected server-side; two or more → `400`, `error: "MULTIPLE_ERRORS"`, `details.errors[{ code, error, message, context? }]`; exactly one keeps its own status/key.
- **Idempotency.** An optional `Idempotency-Key` applies to `POST /bookings`, `POST /bookings/{id}/reschedule`, `POST /bookings/group` and `POST /bookings/recurring`. Allocation has separate replay and retry behavior described in §7 and the P10 addendum.
- **Concurrency:** booking creation relies on a DB exclusion constraint (§10.1); a 409 response means "lost the race," not a client bug — the FE should re-fetch slots.
- **Day of week:** every `dayOfWeek` in this API, the DB and the FE is **ISO — `1` = Monday … `7` = Sunday**. (An earlier draft used `0` = Sunday for availability/recurring; that was dropped to match `schedule_entries` and the FE.)
- **Time zone:** timestamps are UTC; availability-rule `time` values are the institution's local time (`Asia/Ho_Chi_Minh`, UTC+7, no DST) and are converted when slots are generated.
- **RBAC:** every endpoint enforces role at minimum; row-level checks (e.g., a student can only cancel their own booking) are noted per-endpoint. Maps to NFR-4.

### 0.1 Resolved field and response contracts

| Concern | Contract |
|---|---|
| API prefix | Spring serves `/api/v1`. The bundled Next.js BFF uses server-side `API_BASE_URL=http://localhost:8080/api/v1` and forwards bearer JWTs from its `httpOnly` session cookies. The Spring `dev` profile exposes `/api/v1/swagger` and `/api/v1/v3/api-docs`. |
| Identifiers | Every `id` and named reference (`slotId`, `lecturerId`, etc.) is a **UUID string** in JSON and `uuid` in the DB (`gen_random_uuid()`); path params such as `/users/{id}` are UUIDs, malformed → `400`. DB entity PKs are `id`, except shared `lecturer_profiles.user_id` and composite `booking_participants(booking_id, student_id)`. Generated diagrams use the same columns. |
| Active flags | JSON uses `active` for users, semesters and allocation policies; DB uses `is_active`. Availability-rule `active` is derived from the current institution-local date and effective range. |
| Availability end | `effectiveTo` is an ISO date or `null`; `null` means through that rule's semester `endDate`. Store NULL and use the semester end when generating slots; reject ranges outside the semester. |
| Collection shapes | Paginated resources use §0's envelope. Calendar rules/exceptions, weekly slots, schedule blocks, own import history, recurring series, own waitlist, lecturer queue groups, policies and policy-comparison rows return arrays as specified by their DTOs. Admin import history is paginated. |
| Error details | Validation errors may include `details.errors[{ rowIndex?, field, code?, error?, message }]`. `rowIndex` is zero-based. `SLOT_UNAVAILABLE` may include `details.waitlistAvailable`. Confirm has version-specific conflict errors in §5.0. |
| Notification types | REST `Notification.type` uses the uppercase FE enum in §8. DB types and SSE `event:` names use dotted names. SSE `data:` is the same `Notification` DTO as REST. |
| Override actor | `AllocationEvent` returns `overriddenByName` and `overrideReason` (null for policy decisions). Actor identity is persisted as `allocation_events.overridden_by`; a numeric actor ID is not currently part of this display DTO. |
| Scope | Group/recurring, waitlist/allocation, analytics, research and public listing retain their documented stretch priorities. Documenting a contract does not require implementing every stretch endpoint for the first backend milestone. Server PDF ingestion/staging is deferred. |

DTO optional fields may be omitted; fields explicitly typed `T | null` must be present and nullable. Do not expose raw database rows as responses.

---

## 1. Auth & Accounts (FR-1)

| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/auth/register` | Public | `{ email, password, fullName, role, department? }` → `201 AuthUser` (no tokens). Only `STUDENT`/`LECTURER` may self-register; `ADMIN` is created by seed/another admin only. |
| POST | `/auth/login` | Public | `{ email, password }` → `{ accessToken, refreshToken, expiresIn, user }`. |
| POST | `/auth/refresh` | Public | `{ refreshToken }` → `200 { accessToken, refreshToken, expiresIn }` (`RefreshResponse`, expiry in seconds). Rotate and revoke the submitted refresh token (sessions stored hashed in `refresh_tokens`; reusing a revoked token revokes all of the user's sessions); all three response fields are required by the BFF cookie writer. |
| POST | `/auth/logout` | Authenticated | Bearer token, no body → `204` without a response body. Revoke the authenticated user's refresh sessions (`refresh_tokens` table). The BFF clears both cookies even if revocation is unavailable. |
| POST | `/auth/forgot-password` | Public | `{ email }` → always `202` regardless of whether the email exists (no account enumeration). If the account exists, generates a single-use, short-lived (30 min) reset token, stores its hash (never the raw token) against the user, and emails a link `{FRONTEND_URL}/reset-password?token=...`. |
| POST | `/auth/reset-password` | Public | `{ token, newPassword }`. Validates token (unexpired, unused, hash match) → updates `password_hash`, marks token used, invalidates all existing refresh tokens for the user (forces re-login everywhere). `400` for invalid/expired/already-used token. |
| GET | `/users/me` | Authenticated | `200 UserProfile`: `AuthUser` fields plus all four `notificationPrefs` booleans. |
| PATCH | `/users/me` | Authenticated | Partial `{ fullName?, department?, notificationPrefs? }` (`UpdateProfilePayload`). Merge supplied preference keys and preserve others. → `200 UserProfile`. |
| POST | `/users/me/change-password` | Authenticated | `{ oldPassword, newPassword }`. |
| GET | `/users` | Admin | List/search users, filter by `role`, `department`. |
| GET | `/users/{id}` | Admin | Fetch a specific user. |
| PATCH | `/users/{id}` | Admin | Edit role/department (admin override). |
| DELETE | `/users/{id}` | Admin | Deactivate (soft-delete) a user. |

On `main`, `department` is optional free text up to 100 characters in registration and profile/admin updates. The `GET /departments` catalog, department codes and `officeRoomId` belong to the hybrid contract. Maps to the `USERS` entity. Passwords are hashed with bcrypt.

### 1.1 Implemented P3 details (25 October 2026)

- New passwords: at least 8 characters and at most 72 UTF-8 bytes (bcrypt limit); passwords are never trimmed. Email lookup/uniqueness is case-insensitive. Self-register rejects `ADMIN` and creates a lecturer profile for `LECTURER`.
- Forgot-password returns `202 { message }` with the same neutral message for existing/missing/inactive accounts. Reset-password and change-password return empty `204`. SMTP runs after commit, asynchronously; a durable retry queue is still P8 work.
- Access JWT includes internal `ver = users.auth_version`. Protected requests check the current active flag, role and version in PostgreSQL. Logout, password changes/reset, deactivation, role changes and refresh-token reuse increment the version and revoke refresh sessions; old access tokens then return 401 immediately.
- Refresh rotation locks the user before token state changes. A revoked-token replay commits revoke-all before returning `401 REFRESH_TOKEN_REUSED`; expired/unknown tokens return `401 INVALID_REFRESH_TOKEN`. Concurrent refresh of one token is treated as one rotation plus reuse, so the BFF must coalesce requests.
- Profile PATCH merges provided preference keys; an omitted department preserves it, explicit null clears it. Preference values must be non-null booleans using the four defined keys.
- Admin user listing also supports `q` (name/email) and `active`, caps size at 100 and accepts sort fields id/fullName/email/role/department/active/createdAt. Detail/PATCH return AdminUserRow; DELETE returns 204. The last active admin cannot be demoted/deactivated (`409 LAST_ACTIVE_ADMIN`). Role changes with existing slot/availability/booking/participant/waitlist/recurring data return `409 ROLE_HAS_DEPENDENCIES`.

Frontend P3: auth BFF retains full ProblemDetail, refreshes when the access cookie is absent, and exposes GET/PATCH `/api/auth/me` plus POST `/api/auth/change-password`. Profile changes are persisted. The admin user page is still queued for UI integration; the backend endpoints above are implemented. See `document/TASKS.md` for current progress.

---

## 2. Semesters (FR-2)

| Method | Path | Role | Description |
|---|---|---|---|
| GET | `/semesters` | Authenticated | `Semester[]` ordered by startDate descending: `{ id, name, startDate, endDate, active }`; UUID string ids. |
| GET | `/semesters/active` | Authenticated | The current active semester (used to scope most other calls). |
| POST | `/semesters` | Admin | `{ name, startDate, endDate }`. |
| PATCH | `/semesters/{id}` | Admin | Partial `{ name?, startDate?, endDate? }`; null rejected. Date changes with dependent data return 409 `SEMESTER_HAS_DEPENDENCIES`; renaming is allowed. |
| POST | `/semesters/{id}/activate` | Admin | Marks this semester `is_active = true`, deactivates others. |
| DELETE | `/semesters/{id}` | Admin | 204 only if no dependent entries/import history/rules/bookings/recurring series; otherwise 409 `SEMESTER_HAS_DEPENDENCIES`. No cascading deletion. |

Maps to `SEMESTERS` entity.

---

## 3. Availability Management (FR-3, FR-4; UC6, UC7)

| Method | Path | Role | Description |
|---|---|---|---|
| GET | `/lecturers/{lecturerId}/availability-rules` | Authenticated | List recurring weekly rules for a lecturer (scoped to active semester by default; `?semesterId=`). |
| POST | `/lecturers/{lecturerId}/availability-rules` | Lecturer (self) / Admin | `{ semesterId, dayOfWeek, startTime, endTime, slotLengthMinutes, effectiveFrom, effectiveTo, meetingUrl? }`. Generates `SLOTS` rows per design note §10.1. (Field is `slotLengthMinutes`, not `slotMinutes` — matches the FE's `AvailabilityRule` type in `lib/office-hours/types.ts`, though that type doesn't carry `semesterId` client-side since it's scoped by the active-semester context instead.) |
| PATCH | `/availability-rules/{id}` | Lecturer (owner) / Admin | Edit a rule. Regenerates future, unbooked `SLOTS`. |
| DELETE | `/availability-rules/{id}` | Lecturer (owner) / Admin | Removes rule; cancels/blocks future unbooked slots it generated. |
| GET | `/lecturers/{lecturerId}/availability-exceptions` | Authenticated | List one-off exceptions (`BLOCK`/`ADD`). |
| POST | `/lecturers/{lecturerId}/availability-exceptions` | Lecturer (self) / Admin | `{ date, type: BLOCK|ADD, startTime, endTime, reason, meetingUrl? }` (`meetingUrl` only applies to `ADD`). (Field is `date`, not `exceptionDate` — matches the FE's `AvailabilityException` type; the DB column itself is `exception_date` per `capstone-db-schema.md` §2.2, so the API layer is expected to rename on the way out.) |
| DELETE | `/availability-exceptions/{id}` | Lecturer (owner) / Admin | Remove an exception. |

`dayOfWeek` is ISO `1`–`7` (Mon–Sun), not `0`–`6`. `effectiveTo: null` means the semester end (§0.1). When generating slots: apply the rule, subtract `BLOCK` exceptions, add `ADD` exceptions, then subtract the lecturer's own `schedule_entries` (teaching). Editing/deleting a rule must never touch slots that already have a booking.

**Online meeting link (`meetingUrl`).** The platform does not host video; a lecturer pastes a Meet/Zoom/Teams link once per rule (or per `ADD` exception) and slot generation copies it to `slots.meeting_url`. It is optional (`null` = in person), must be an absolute `https://` URL of ≤ 500 chars, and is not restricted to specific domains. Editing a rule's link updates future unbooked slots only; a lecturer may override the link of a single booking via `PATCH /bookings/{id}` (§5). The booking DTO exposes the effective link `bookings.meeting_url ?? slots.meeting_url`, and only to the booking's participants, the slot's lecturer and Admin (never in the public slot listing before a booking is confirmed).

### P5 implemented behavior (26 October 2026)

- Rule responses include semesterId UUID; IDs are UUID strings. GET rule/exception accept semesterId (default active). Only owner/admin receive meetingUrl or an exception's private reason. Rule active is derived from the institution-local date and inclusive effective range.
- Rule PATCH is partial; absent values are kept, effectiveTo/meetingUrl can be null, required-value fields cannot be explicitly null. A rule cannot change lecturer/semester. Range must fit semester and be <=730 days; slotLengthMinutes is 1–1440 and fits the window. Up to 20,000 candidates are evaluated per regeneration; limit violation is 422 AVAILABILITY_LIMIT_EXCEEDED.
- Exception create accepts optional semesterId for date validation (default active); it stays date-scoped in storage. BLOCK cannot have meetingUrl. ADD creates one slot for the whole window, capacity 1, and can reopen a BLOCK. Teaching remains a conflict: creating ADD over teaching is 422 SCHEDULE_CONFLICT. Removing BLOCK that exposes overlapping rule/ADD candidates returns 409 and rolls back.
- POST `/lecturers/{lecturerId}/availability-rules/regenerate` (lecturer self/admin) returns 200 `{ createdCount, updatedCount, deletedCount, withdrawnCount, retainedCount }`, recalculating all future availability for that lecturer across semesters. Stable intervals retain IDs. Retained includes ongoing slots; withdrawn is a subset of updated, not a disjoint count.
- New BLOCK over future/ongoing PENDING or CONFIRMED lecturer booking returns 422 AVAILABILITY_HAS_BOOKINGS. A finished booking does not block the remaining future part of a BLOCK crossing now. Rule/delete does not cancel existing bookings.
- Regeneration skips past/ongoing slots and keeps slots referenced by any booking/waitlist/audit. V11's internal published flag withdraws these slots from new requests while preserving time/status/capacity/meeting link. Deleting a source uses SET NULL; publishing the same interval again can reuse its ID without replacing historical meeting metadata. Candidates overlapping retained history are skipped; overlapping candidate definitions reject the entire mutation.
- Lecturer timetable create/PATCH/delete/import/clear recalculates slots in the same transaction. New lecturer teaching cannot overlap PENDING/CONFIRMED bookings. Discovery and future booking/waitlist endpoints MUST check published along with status/active/conflicts for new requests; existing booking lifecycle remains valid after withdrawal.

Maps to `AVAILABILITY_RULES`, `AVAILABILITY_EXCEPTIONS`.

---

## 4. Schedule Import — Conflict Source (FR-5, FR-5a; UC10)

**Decision: the browser parses the PDF; the backend only receives and stores JSON.** Students and lecturers each import their **own** official AAO (Academic Affairs Office) timetable. The Next.js client reads the PDF(s) in a Web Worker (`pdfjs-dist`, `lib/timetable/parse-pdf.ts`), gathers **every parsed row from every file into one array**, and sends that array in a single request. The backend therefore has no PDF/OCR pipeline, no upload storage and no async job — it validates the payload, applies the import mode and writes `schedule_entries`.

**Trust model.** The backend can no longer verify that a file is a genuine AAO export, and it does not need to: a user can only write to **their own** timetable (or, for an Admin, a named target user's), so the worst case is a user mis-describing their own busy time. What the backend **must** do instead is treat the payload as untrusted input:

- validate every row against the JSON schema below (types, enums, `dayOfWeek` 1–7, `HH:mm` times, `startTime < endTime`, string length caps);
- cap request size at 2 000 rows and 1 MiB (1 048 576 bytes); oversized bodies → `413`, row-count/schema violations → `422`;
- derive the owner from the token (`/users/me/...`) or from the path for Admin — **never** from a `userId` in the body;
- apply `mode` and de-duplication server-side (never trust client-side dedup);
- validate the whole batch before modifying schedules; any invalid row rejects the entire batch with `422` and `details.errors[] = { rowIndex, field, message }` (zero-based row indexes). No partial schedule writes. An authenticated, schema-valid batch that fails during persistence may be recorded as a separate `FAILED` audit entry after rollback; authentication/schema/size rejection creates no import record.

**Timetable standard (unchanged):**
- **07:30 AM shift standard:** Ca Sáng `07:30–12:30`, Ca Chiều `12:30–16:30`, Ca Tối `16:30–20:30`.
- **7-day support:** `dayOfWeek` 1 (Thứ 2) … 7 (Chủ Nhật), for weekend labs/seminars.
- **Specific date label:** the column-header date (e.g. `Thứ 2 (13/07)`) is kept as the informational `date` string; entries import as a recurring weekly pattern.
- **Multi-file + modes:** the client merges several PDFs (lecture + lab) into the one `rows[]` array. `mode: REPLACE` replaces the user's previously imported blocks for the semester and keeps `MANUAL` ones; `mode: MERGE` appends and skips exact duplicates. Default for a fresh import is `REPLACE` (avoids stale duplicates).

### 4.1 Endpoints

| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/users/me/schedule-entries/batch` | Student / Lecturer | **The import endpoint.** Body: `{ semesterId, mode: "REPLACE"\|"MERGE", sourceFiles: string[], rows: ParsedTimetableRow[] }` (schema in §4.2). Returns `201 { importId, mode, addedCount, skippedCount, replacedCount }`. Writes one `schedule_imports` audit row (counts + `sourceFiles`) and the `schedule_entries` rows in a single transaction. |
| POST | `/users/{userId}/schedule-entries/batch` | Admin | Same body, on behalf of a user who cannot self-serve (FR-5a). The target is the path `userId`. |
| GET | `/users/me/schedule-entries` | Student / Lecturer | List own busy blocks (classes/teaching) for the active semester → `ScheduleBlock[]`. Field names/values match the FE's `ScheduleBlock` (`lib/office-hours/types.ts`) rather than DB column names (`group_code`→`group`, `date_label`→`date`, `AAO_IMPORT`→`IMPORTED`); the API layer renames. |
| GET | `/users/{userId}/schedule-entries` | Owner / Admin | A specific user's busy blocks (admin support/oversight). |
| POST | `/users/{userId}/schedule-entries` | Admin | Manually add **one** entry (fallback). `{ semesterId, title, dayOfWeek, startTime, endTime, room, locationType?, lecturerName? }`. |
| POST | `/users/me/schedule-entries` | Student / Lecturer | Manually add one block of your own (backs the "Add schedule event" modal; stored with `source: MANUAL`). Same body as above minus `semesterId` default (active semester). |
| DELETE | `/schedule-entries/{id}` | Owner / Admin | Remove one busy block. |
| GET | `/users/me/schedule-imports` | Student / Lecturer | `ScheduleImportHistoryEntry[]`: `{ id, importedAt, mode, sourceFiles[], addedCount, skippedCount, replacedCount, status: SUCCESS\|FAILED }`. Exactly one record per batch, including every source file; `importedAt` maps from `created_at`, counts from `rows_added/rows_skipped/rows_replaced`, and DB `COMPLETED` maps to API `SUCCESS`. Failed batches have all three mutation counts zero. No `fileName`/`rowCount` aliases. |
| GET | `/schedule-imports` | Admin | Paginated import history using the same batch DTO, with additional `{ uploadedBy, targetUserId }` UUID string fields; `targetUserId` is the resolved owner (`target_user_id ?? uploaded_by`). |

### P4 implemented extensions (25 October 2026)

The account role-change guard also includes owned timetable entries/import history (`ROLE_HAS_DEPENDENCIES`, 409). An administrator who uploads on behalf of someone else is the audit actor, not that timetable's owner.

| Method | Path | Role | Contract |
|---|---|---|---|
| PATCH | `/schedule-entries/{id}` | Owner / Admin | Partial title/dayOfWeek/startTime/endTime/room/locationType/lecturerName/notes/colorHue. Owner/semester/source/importBatch are immutable. Optional room/lecturerName/notes/colorHue can be explicitly null. |
| DELETE | `/users/me/schedule-entries/imported?semesterId=` | Student / Lecturer | `{ deletedCount }`; deletes AAO_IMPORT only, keeps MANUAL and import history. |
| DELETE | `/users/{userId}/schedule-entries/imported?semesterId=` | Admin | Same clear operation for a target owner. |
| GET | `/users/{userId}/schedule-imports?semesterId=` | Admin | Owner's `ScheduleImportHistoryEntry[]`, same as self history. |
| GET | `/schedule-entries?userId=&role=&department=&semesterId=&page=&size=` | Admin | Page of ScheduleBlock plus `{ ownerId, ownerName, ownerRole }`; stable day/time/id order, size capped at 100. |

Schedule list/history accept optional semesterId (default active); admin global import history accepts optional semesterId/userId and otherwise lists all batches, newest first. Manual self create may omit semesterId (active); admin create requires it. Admin writes target active STUDENT/LECTURER accounts only. New or edited entries must not overlap a CONFIRMED booking of owner or participant, in institution timezone, using `[start,end)`; existing busy blocks can overlap. Duplicate keys for manual create/PATCH return 409 `DUPLICATE_SCHEDULE_ENTRY`. Invalid time order returns 422 `INVALID_SCHEDULE_RANGE`. Backend does not create FAILED audit records for rejected/rolled-back requests in P4.

### 4.2 Batch payload schema (backend-defined; the FE type is `ScheduleBatchPayload` in `lib/office-hours/types.ts`)

```json
{
  "semesterId": "8e7e5f3e-8971-4b4e-a031-bd9e722c5201",
  "mode": "REPLACE",
  "sourceFiles": ["TimeTable-lecture.pdf", "TimeTable-lab.pdf"],
  "rows": [
    {
      "day": "Thứ 2",
      "date": "13/07",
      "startTime": "07:30",
      "endTime": "11:30",
      "subjectCode": "CSE 422",
      "subjectName": "Kỹ năng lập trình chuyên nghiệp",
      "group": "E",
      "room": "LAB403.B08",
      "lecturerName": "Rohit Kumar Kasera"
    }
  ]
}
```

| Field | Type / rule |
|---|---|
| `semesterId` | required UUID string, existing semester; the FE explicitly sends the active semester id, no implicit backend default |
| `mode` | required `REPLACE` \| `MERGE`; the FE defaults its selection to `REPLACE` |
| `sourceFiles` | required array (may be empty), ≤ 20 names, each ≤ 255 chars (audit only) |
| `rows` | required array, 1–2 000 rows |
| `rows[].day` | required `"Thứ 2"`…`"Thứ 7"`, `"Chủ Nhật"` — server maps to `dayOfWeek` 1…7; do not send a second `dayOfWeek` field |
| `rows[].date` | required nullable string: `null`, `dd/MM` or `dd/MM/yyyy`, ≤ 20 chars |
| `rows[].startTime`, `endTime` | `HH:mm` 24 h, `startTime < endTime` |
| `rows[].subjectCode`, `subjectName`, `group`, `room`, `lecturerName` | required strings (empty allowed), max 30/150/20/100/150 chars respectively; derive `title` from subject name/code within 200 chars. Normalize empty `subjectCode` to DB NULL before deduplication. Derive `locationType` server-side from room/title (`LAB`/`ROOM`/`ONLINE`/`OTHER`); it is not part of `ParsedTimetableRow`. |

Both modes de-duplicate repeated input rows on `(user_id, semester_id, day_of_week, start_time, end_time, subject_code)` (unique index `uq_schedule_entries_dedup`). `MERGE` also skips rows already stored. `REPLACE` deletes only prior `AAO_IMPORT` rows for that owner/semester, preserves manual rows, and skips an input row if its key already exists as a manual block. `addedCount` counts inserted rows, `skippedCount` counts received rows not inserted, and `replacedCount` counts deleted imported rows.

### 4.3 Deferred / not planned: server-side PDF ingestion

The earlier design — multipart upload of PDFs, an async parse job, a staging table, SSE progress, paginated preview and an atomic commit (`/users/me/schedule-imports`, `/schedule-imports/jobs*`, `schedule_import_staging`) — is **not part of the MVP**. It only becomes relevant if a department-wide, hundreds-of-pages export must be ingested by an Admin without a browser parse. Do not implement it unless that requirement appears; the DB sketch is kept in `capstone-db-schema.md` §2.5 for reference.

Maps to `SCHEDULE_ENTRIES` and `SCHEDULE_IMPORTS`. Feeds conflict detection in §5.

---

## 5. Slots & Conflict-Aware Booking (FR-6, FR-7; UC1, UC2; workflow §9.1)

### 5.0 Lecturer Directory & Proactive Suggestions (FR-6 support; Pages.txt #10)

**P6 implemented contract (26 October 2026).** UUID strings. Directory defaults availableOnly=false, page=0/size=20 (max100), sort=name/department/id with asc/desc. Profile is optional: missing slug falls back to UUID and photoUrl/blurb are null; GET does not create profiles. Directory availability/day filters use the requesting student's conflicts. Weekly slots accept `semesterId` (active default), strict ISO week or paired inclusive `from`/`to` dates (max 31 days). The default is the current ISO week, clipped to semester. Response and waitlist behavior are listed below. Admin /slots defaults availableOnly=true; false includes withdrawn/full/closed/past within range; filters lecturerId/q/department/status/semesterId/week/from/to, sort=startAt/endAt/id. Slot detail adds status/capacity/waitlistCount and may show unavailable slots, never a meeting URL or queue identities. Publication/source validity, lecturer/student timetable, confirmed own/group bookings, duplicate active same-slot requests and unexpired offers are checked in batches; no GET expiry mutation. More than 20,000 candidates returns 422 DISCOVERY_LIMIT_EXCEEDED, invalid week/range/sort returns 400 INVALID_SLOT_QUERY. Public/suggestions/today return empty if there is no active semester; weekly/admin queries require one or an explicit valid semester. Suggestions/today are Student only. GET /users/me/available-slots/today returns array `{lecturerId,lecturerName,department,startAt,endAt}`, size=6 default/max100 in institution-local day. Public rows remain exactly `{lecturerName,department,startAt,endAt}` for current ISO week, without IDs/photos/email/meeting links. Booking POST/lifecycle is implemented in P7 (contract below).


> `Lecturer.slug`, `photoUrl` and `blurb` are not columns of `users`; they come from the `lecturer_profiles` table (1-to-1 with a LECTURER user — `capstone-db-schema.md` §1.3). `slug` is derived from the name and unique.

| Method | Path | Role | Description |
|---|---|---|---|
| GET | `/lecturers` | Authenticated | Browse/search lecturers — the entry point into slot browsing. `?q=` (free-text over name + department), `?department=` (exact match), `?dayOfWeek=1-7` (Mon=1..Sun=7 — only lecturers with ≥1 remaining open slot that weekday), `?availableOnly=true` (has any open slot left this week). Returns `{ content: Lecturer[], totalElements, totalPages, page, size }` per §0 pagination convention, where `Lecturer = { id, slug, name, department, photoUrl, blurb }`. |
| GET | `/lecturers/{id}` | Authenticated | Single lecturer profile (same `Lecturer` shape) — backs the slot-picker page header. |
| GET | `/users/me/suggested-slots` | Student | P6 proactive feed, PageResponse of `{ id, lecturerId, lecturerName, department, photoUrl, startAt, endAt, dayOfWeek, dayLabel, formattedTime, specialtyTag, blurb, isConflictFree }`. `category=ALL/CS/MATH/SOON`, page=0, size=6 (max 20), chronological. CS contains computer; MATH contains math/physic/econ; SOON next 48h, other categories next 14 institution-local days. Only globally available, personally conflict-free future slots; missing profile fields nullable. |

| Method | Path | Role | Description |
|---|---|---|---|
| GET | `/lecturers/{lecturerId}/slots` | Authenticated | Returns an array of `{ id, lecturerId, startAt, endAt, available, conflict, waitlistAvailable }`. The default returns requestable slots. Students can set `includeWaitlist=true` to also receive slots they can join the waitlist for. This DTO has no `online` or meeting URL field. |
| GET | `/slots/{id}` | Authenticated | Returns slot detail with `status`, `capacity`, `waitlistCount` and `waitlistAvailable`. The meeting URL is handled on booking responses. |
| GET | `/slots` | Admin | Cross-lecturer slot search/filter (for analytics/ops). |
| POST | `/bookings` | Student | `{ slotId, topic? }` → `201 Booking` with `status: PENDING`. A nonempty `participantEmails` array fails validation (`400`); use `POST /bookings/group`. The server revalidates conflicts. Slot unavailability returns `409` and can include `details.waitlistAvailable`. Schedule conflict returns `422`. Multiple pending requests can coexist. |
| GET | `/bookings` | Authenticated | List own bookings (student) or bookings-to-review (lecturer), filterable by `status`. Admin can filter by any user. |
| GET | `/bookings/{id}` | Owner (student/lecturer) / Admin | Booking detail. |
| POST | `/bookings/{id}/confirm` | Owning lecturer | `200` with the confirmed booking. V1 has no request body. V2 accepts optional `{ reason }` (max 255 characters). Confirmation atomically declines competing PENDING requests for the slot. A subsequent confirm of an auto-declined request returns `409 SLOT_ALREADY_CONFIRMED`. See the version-specific behavior below. |
| POST | `/bookings/{id}/decline` | Lecturer (owner of slot) | `{ reason? }`. → `status: DECLINED`; notifies student; may trigger waitlist allocation (§7) if others are queued. |
| POST | `/bookings/{id}/cancel` | Owner Student / Lecturer / Admin | FR-9. Enforces configurable notice-period rule (reject if inside window, unless Admin override). → `status: CANCELLED`; triggers waitlist allocation if slot had a queue. |
| POST | `/bookings/{id}/reschedule` | Student | `{ newSlotId }` — the FE reschedule dialog lists the lecturer's open, conflict-free slots (`GET /lecturers/{id}/slots`) and sends the chosen slot id; free-form date/time is not accepted. Equivalent to cancel + create, executed atomically; subject to same conflict checks and notice-period rule. |
| POST | `/bookings/{id}/complete` | Owning lecturer | Transitions from `CONFIRMED` to `COMPLETED` after the slot ends. `main` has no equivalent of the hybrid overdue-booking job. |
| POST | `/bookings/{id}/no-show` | Lecturer | FR-10. → `status: NO_SHOW`. |
| PATCH | `/bookings/{id}` | Lecturer (owner of slot) | `{ meetingUrl: string \| null }` — override (or clear, falling back to the slot's link) the online-meeting link of one booking. `https://` only, ≤ 500 chars; `422` otherwise. |
| PATCH | `/bookings/{id}/meeting-record` | Lecturer | `{ attended, notes? }`. Optional text field only — explicitly **not** an LMS field (§5.3 scope guard). |

**Confirm differences.** Use an empty request body for both versions. For an overlapping confirmed appointment of the same student on a different slot, V1 returns `422 SCHEDULE_CONFLICT` (`6002`) and V2 returns `409 BOOKING_TIME_CONFLICT` (`9012`) when other checks pass. The bundled V1 and V2 share method/path inventory. Confirm body validation, errors and side effects are described in the [web contract comparison](WEB-API-CONTRACT-COMPARISON.md#logic-cần-sửa-hoặc-thống-nhất-trên-main).

**Booking response (DTO).** Besides display names, every booking carries the ids the UI needs: `{ id, slotId, lecturerId, studentId, lecturerName, studentName, department, topic, startAt, endAt, status, meetingUrl, participants? }` (`meetingUrl` is the effective link, `string | null`, see §3; FE type `Booking`, `lib/office-hours/types.ts`).

Maps to `SLOTS`, `BOOKINGS`, `MEETING_RECORDS`. State machine per §9.3.

**P7 implemented contract (26 October 2026).** Create201 returns PENDING; participantEmails must be absent, null or empty on this route. Create groups through the separate P11 route. Booking DTO additionally contains semesterId/group/declineReason/createdAt/confirmedAt/cancelledAt and participants is an array of `{id,name,email}` (UUID). Student list/detail includes existing group memberships; unrelated users receive404 for detail/timeline/record. Only owner student can cancel/reschedule the whole group, lecturer owner can cancel, Admin may cancel with reason to override notice. List accepts status/semesterId/q/paired from-to ISO inclusive dates(max366days), lecturerId/studentId identity filters Admin-only, size<=100 and sort=startAt/endAt/createdAt/id with stable id. Meeting links are returned only in CONFIRMED/COMPLETED/NO_SHOW for authorized booking viewers. Cancel and reschedule accept PENDING/CONFIRMED; before start and outside configurable app.booking.notice-period (BOOKING_NOTICE_PERIOD, default PT24H). Exact boundary allowed; admin cancel override inside notice needs nonblank reason<=255. Reschedule checks notice on old and target, same lecturer/different slot, creates a new PENDING Booking (200) and atomically cancels the old one; topic and existing group members carry over, meeting override does not. Auto-declined losers cannot be revived. Complete/no-show only after endAt. Meeting record PATCH is only COMPLETED(attended=true) or NO_SHOW(attended=false), notes<=10000; identical data does not add audit events. PATCH link requires explicit meetingUrl, HTTPS<=500 with no credentials; null clears override. Idempotency-Key optional for create/reschedule: non-space printable ASCII1–128, actor/key unique, exact typed payload+operation hash, original DTO snapshot replay, mismatch409 IDEMPOTENCY_KEY_REUSED; network retry should retain the key. P8 implements durable notification delivery/SSE; allocation on release remains P9/P10.

| Method | Path | Role | P7 extension |
|---|---|---|---|
| GET | `/bookings/{id}/timeline` | Booking viewer | Array `{id,label,at,status,fromStatus,actorId,reason,relatedBookingId}` of real events, ordered by persisted sequence. No fabricated legacy events; related IDs only for same-booking reschedule history, not another student's winning request. |
| GET | `/bookings/{id}/meeting-record` | Booking viewer | `{id,bookingId,attended,notes,recordedAt}` or404 MEETING_RECORD_NOT_FOUND. |

### 5.1 Group Bookings (FR-15, Stretch; UC5)

| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/bookings/group` | Student | `{ slotId, topic, participantEmails[] }` — resolve additional students by email; unknown email → `422` with `details.unresolvedEmails[]`. No auto-provisioning/invites. Requires capacity > 1; count the requester once plus additional participants under a slot-row lock. Reject duplicate/self emails with `422`, capacity overflow with `409`. Creates one booking plus participant rows atomically. |
| POST | `/bookings/{id}/participants` | Student (existing participant) | `{ email }` — add a participant to an existing group booking (capacity permitting; same email-resolution rule as above). |
| DELETE | `/bookings/{id}/participants/{studentId}` | Student (self) / Admin | Leave/remove from a group booking. |

### 5.2 Recurring Bookings (FR-16, Stretch)

| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/bookings/recurring` | Student | `{ lecturerId, dayOfWeek, startTime, endTime, semesterId }`. Creates a standing weekly booking across the semester, each occurrence subject to normal conflict checks; skips weeks with lecturer exceptions. |
| GET | `/bookings/recurring` | Student | List own recurring series (active + cancelled) — powers the series list on the recurring-booking setup page (Pages.txt #14). |
| GET | `/bookings/recurring/{id}` | Owner / Admin | View the recurring series and its generated occurrences. |
| DELETE | `/bookings/recurring/{id}` | Owner / Admin | Cancel the series (future occurrences only). |

---

## 6. Waitlist (FR-12, Stretch — research vehicle; UC3)

| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/slots/{id}/waitlist` | Student | Join the waitlist for an oversubscribed/full slot. `{ }` (student inferred from token). Creates `WAITLIST_ENTRIES` row, `status: WAITING`. |
| GET | `/waitlist/me` | Student | List own waitlist entries across all slots, with position/estimated status. |
| GET | `/slots/{id}/waitlist` | Lecturer (owner) / Admin | View queue for a slot (for transparency/audit). |
| GET | `/lecturers/me/slot-waitlist` | Lecturer | Aggregate, read-only queue transparency across all of the lecturer's own upcoming slots, grouped by slot (Pages.txt #20) — distinct from the single-slot `GET /slots/{id}/waitlist` above, which this list-view is built from. |
| DELETE | `/waitlist/{id}` | Student (owner) | Leave the waitlist. → `status: CANCELLED`. |
| POST | `/waitlist/{id}/accept` | Student (owner, while `OFFERED`) | Accept an offered slot before expiry → creates `CONFIRMED` booking, `status: FULFILLED` (workflow §9.2). |
| POST | `/waitlist/{id}/decline` | Student (owner, while `OFFERED`) | Explicitly decline an offer → re-run allocation for next candidate. |

A waitlist entry always belongs to **one concrete slot** (`waitlist_entries.slot_id`), because allocation runs per slot. `GET /waitlist/me` returns `{ id, slotId, lecturerName, department, desiredSlotLabel, position, status, offeredStartAt?, offeredExpiresAt? }` where `desiredSlotLabel` is built server-side from the slot (e.g. `"Tue 10:00-10:30"`) and `position` is computed on read (rank among `WAITING` entries of that slot by `requested_at`, or by `priority_score` when a policy has scored them). A scheduled job moves `OFFERED` entries past `offer_expires_at` to `EXPIRED` and re-runs allocation.

**P9 implemented contract (26 October 2026).** Join201; own list and queue200 arrays; leave204 (terminal retry is harmless). Accept/decline require `{ "offerVersion": 1 }`; accept200 returns a confirmed Booking, decline200 returns the own waitlist DTO. Same-version accept retry returns the linked booking without another booking/event. Changed version409 `WAITLIST_OFFER_CHANGED`; expired response409 `OFFER_EXPIRED` commits the expiry/event/outbox. Expiry is `now >= deadline`; GET reports `offerExpired` without writes. Rejoining CANCELLED/EXPIRED reuses the entry UUID, resets registration time, and preserves the monotonically increasing offer version; FULFILLED cannot rejoin.

Own DTO adds `lecturerId,startAt,endAt,requestedAt,offerVersion,bookingId,offerExpired`; nullable position applies only to active WAITING. Queue DTO has student identity/email for owner lecturer/Admin only. Ordering is `requested_at,id` (FCFS pilot); full policy scoring/run snapshots remain P10. Aggregate default next14days, optional semesterId and paired inclusive from/to up to31days, max1000slots/5000queue rows. Extension GET `/lecturers/{id}/slot-waitlist` allows lecturer self/Admin; extension POST `/slots/{id}/waitlist/offer-next` offers the earliest currently eligible candidate (200 queue entry, 204 if none), never extends an existing offer. Background DB scan every5s handles cancellation/decline and expiry. Default TTL15m is clipped at slot start. WAITING does not reserve; OFFERED reserves against ordinary request/confirm, including the offer owner.

Join requires an occupied/reserved/already queued slot and current publication/source/time/semester/timetable eligibility, max200 active entries/slot. Free unqueued slots should use booking requests. Weekly GET `/lecturers/{id}/slots?includeWaitlist=true` optionally includes waitlist-eligible full slots for students with `waitlistAvailable:true`; default discovery still returns only requestable slots. Detail also adds `waitlistAvailable`. P9 does not provide the P10 research policy/override API. See `document/P9-WAITLIST.md`.

Maps to `WAITLIST_ENTRIES` and `WAITLIST_EVENTS` (V14 lifecycle history).

---

## 7. Allocation Engine (FR-13, FR-14; UC12, UC14; research core §11)

| Method | Path | Role | Description |
|---|---|---|---|
| GET | `/allocation-policies` | Admin | `AllocationPolicy[]`: `{ id, name, config, active }`, fixed names `FCFS`, `NEED`, `ROUND_ROBIN`, `HYBRID`. HYBRID config uses `{ needWeight, waitTimeWeight, fairnessWeight }`. |
| POST | `/allocation-policies` | Admin | `{ name, config }` creates a missing fixed-name policy, initially `active: false`; duplicate name → `409`. Tune an existing policy using PATCH, not an additional row with the same name. |
| PATCH | `/allocation-policies/{id}` | Admin | Update `config` (weights, decay factors, randomization seed range). |
| POST | `/allocation-policies/{id}/activate` | Admin | UC12. Sets this policy `is_active = true`. **Global, single active policy** — the schema's `uq_allocation_policies_one_active` unique index is unscoped (no `department` column). Per-department policies were floated as a stretch idea but are explicitly cut from scope, not deferred: no doc models a department-scoped policy and none should be assumed. |
| POST | `/slots/{id}/run-allocation` | System (internal) / Admin (manual trigger for demo/testing) | UC14. Triggered automatically on cancel/decline, or manually invocable by Admin for the live policy-comparison demo (Risk #6 mitigation). Executes `allocate(slot, candidates, activePolicy)`, writes `ALLOCATION_EVENTS`, sends offer notification. |
| POST | `/slots/{id}/override` | Admin | **Manual override, bypasses the active policy.** `{ studentId, reason }`. Admin directly assigns the freed slot to a specific waitlisted (or new) student — e.g., the policy misbehaves, a lecturer objects to the algorithmic pick, or an edge case needs a human call during the pilot. Cancels any outstanding `OFFERED` waitlist entry for the slot, creates a `CONFIRMED` booking for `studentId`, and writes an `ALLOCATION_EVENTS` row with `decision: OVERRIDDEN` so the deviation is still logged and auditable — it does not bypass the reproducibility trail, only the automated selection. |
| GET | `/allocation-events` | Admin | Full audit log, filterable by `slotId`, `policyId`, `decision` (incl. `OVERRIDDEN`), `dateRange` — the reproducibility backbone (§10.1). |
| GET | `/allocation-events/{id}` | Admin | `AllocationEvent` includes `slotLabel`, `studentName`, `decision`, `policyName`, `computedScore`, `randomSeed`, `allocatedAt`, `overriddenByName`, `overrideReason`. The policy fields are null on override; override fields are null on policy decisions. Store the actor FK, resolve the display name in the DTO. |

Maps to `ALLOCATION_POLICIES`, `ALLOCATION_EVENTS`. This cluster is the **research API surface** — every field here should be exposed because the defense chapter depends on being able to pull and replay this data (NFR-3). `OVERRIDDEN` events should be **excluded by default** from the fairness/efficiency metric computations in §7.1 (they're human interventions, not policy output) but retained in the raw log for operational transparency — flag this in the experiment query filters.

### 7.1 Research / Experiment Endpoints (supporting §11.4, not user-facing product features)

| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/research/synthetic-demand` | Admin (dev/research tooling) | `{ seed, popularitySkew, arrivalPattern, numStudents, numLecturers }`. Generates a synthetic demand stream for experiments; may be a batch job endpoint rather than sync REST if long-running. |
| POST | `/research/experiments` | Admin | `{ demandRunId, policyNames[], seed }` → `201 Experiment`. Require 1–4 distinct fixed policy names; replay the same demand through each in request order. Atomically create an `experiment_groups` parent and its per-policy `experiments` results. Response `id` is the parent id; never group by equal seed/timestamp. |
| GET | `/research/experiments/{id}` | Admin | `Experiment` by `experiment_groups.id`: `{ id, demandRunId, seed, policyNames[], results: ExperimentPolicyResult[], runAt }`. Results are ordered by request order; each contains the §11.3 metrics. |
| GET | `/research/experiments/{id}/export` | Admin | Export raw results (CSV/JSON) for the notebook/plotting pipeline. |

---

## 8. Notifications (FR-11; UC15)

**P8 implemented contract (26 October 2026).** GET /notifications returns `{content,totalElements,totalPages,page,size,cursor}` (cursor is a decimal string). Page0/size20(default)/max100, unreadOnly=false, since ISO Instant inclusive, after nonnegative sequence cursor; newest sequence first. Same timestamps are retained; prefer cursor for exact replay. DTO contains exactly `{id,type,title,body,createdAt,read,bookingId}` (UUID strings, bookingId nullable), no raw payload/user/email/token. Scope is caller only, including Admin. Mark-read/read-all return204, preserve first readAt, foreign id404. Accept-Language en/vi/region/q-values, default en, renders at read time; email locale is server-configured for the common notification path. The V2 confirmation path currently queues email with locale `en`. Profile preferences affect email only, history/SSE always retained. Pending/cancelled/reset have no separate preference key.

SSE: Last-Event-ID takes precedence over after; ready event carries baseline cursor, dotted lifecycle event has sequence ID and the DTO; heartbeat comments, 45s bounded stream and 3s reconnect delay. Global publish transaction ordering prevents cursor skipping an earlier uncommitted notification. Exp/active/role/ver checked each batch, session-expired event closes the stream; max64/process with bounded executor,429 on limit. BFF cookie→bearer proxies a stream (not JSON), refreshes on reconnect and does not cache/buffer; browser always reconciles read status with15s polling. In-app list/SSE don't send email directly.

Delivery: notification/job commit with booking; claim/lease/fencing/retry/DEAD on persisted outbox, SMTP after commit and outside DB transactions. Current preferences/active/membership/booking/offer status rechecked before send, stale reminder/pending/expired offer skipped. Reminder24h lead per booking/recipient/window dedup. Reset mail uses references +HMAC reproducible token, DB hash-only; no raw token/mail body persisted. Legacy P7 notifications are not automatically emailed after upgrade. SMTP may duplicate if acknowledgment is lost, not exactly-once. Fake SMTP/HTTP SSE validated; browser/BFF runtime and a real SMTP server still require P13 verification.


| Method | Path | Role | Description |
|---|---|---|---|
| GET | `/notifications` | Authenticated | List own notifications, `?unreadOnly=true`. |
| POST | `/notifications/{id}/read` | Authenticated (owner) | Marks one as read and returns `204` without a response body. |
| POST | `/notifications/read-all` | Authenticated | Marks all as read and returns `204` without a response body. |
| GET | `/notifications/stream` | Authenticated | **SSE** (`text/event-stream`) — pushes the events in the catalogue below in real time. Browsers' `EventSource` cannot send an `Authorization` header, so the Next.js BFF proxies the stream (reads the httpOnly cookie, forwards with a bearer token); a polling fallback `GET /notifications?since=` is acceptable. |

**Event catalogue (single source of truth — FE enum in parentheses):**

| Event (`notifications.type`) | FE `NotificationType` | Recipient |
|---|---|---|
| `booking.pending` | `BOOKING_PENDING` | Lecturer |
| `booking.confirmed` | `BOOKING_CONFIRMED` | Student |
| `booking.declined` | `BOOKING_DECLINED` | Student |
| `booking.cancelled` | `BOOKING_CANCELLED` | The other party |
| `waitlist.offered` | `WAITLIST_OFFERED` | Winning student |
| `waitlist.expired` | `WAITLIST_EXPIRED` | Student whose offer lapsed |
| `reminder.upcoming` | `REMINDER` | Both parties (e.g. 24 h before) |

The API returns `{ id, type, title, body, createdAt, read, bookingId? }`; `type` is the **uppercase FE enum** from the table. SSE uses the dotted event name and the same DTO as its JSON data. The backend renders `title`/`body` in the requested locale (`Accept-Language: en|vi`, default `en`); `payload` remains internal. Per-user prefs (`NotificationPrefs`: `bookingConfirmed`, `bookingDeclined`, `waitlistOffer`, `reminders`) default to true, are stored as `users.notification_prefs`, and are read/edited through `/users/me`. Preferences control email delivery; retain in-app records and SSE for every lifecycle event.

Backing delivery (not directly called by FE, triggered internally on lifecycle events per §9.1/§9.2):
- Email via SMTP for the same event set — no separate REST surface, fired server-side alongside the SSE push and `NOTIFICATIONS` row insert.

Maps to `NOTIFICATIONS`.

---

## 9. Admin Analytics (FR-17, Stretch; UC13)

| Method | Path | Role | Description |
|---|---|---|---|
| GET | `/admin/analytics/advisor-load` | Admin | Bookings/hours per lecturer over a date range — load-balancing view. |
| GET | `/admin/analytics/no-show-rate` | Admin | No-show % overall, by lecturer, by department. |
| GET | `/admin/analytics/equity` | Admin | Access-equity dashboard: Gini coefficient of slots-per-student and lecturer-access-per-student, live-computed or backed by latest `/research/experiments` run. |
| GET | `/admin/analytics/policy-comparison` | Admin | Live side-by-side metrics for the active vs. alternative policies — powers the demo simulation (Risk #6 mitigation). |

---

## 10. Public Read-Only View (FR-18, Stretch)

| Method | Path | Role | Description |
|---|---|---|---|
| GET | `/public/office-hours` | Public (no auth) | "Office hours this week" — read-only listing of open (`slots.status = 'OPEN'`) slots across all lecturers, bounded to the current week, `?department=` (exact match, optional) `&page=&size=` (§0 pagination convention). Returns `{ content: PublicSlot[], totalElements, totalPages, page, size }` where `PublicSlot = { lecturerName, department, startAt, endAt }`. No student/lecturer PII beyond lecturer name/department — no email, no booking/student data joined in. |

---

## 11. Endpoint-to-Requirement Traceability

| FR / UC | Endpoints |
|---|---|
| FR-1 (auth/roles) | §1 |
| FR-2 (semesters) | §2 |
| FR-3, FR-4 (availability) | §3 |
| FR-5 (self-service AAO import, parsed in the browser) | §4 `POST /users/me/schedule-entries/batch` |
| FR-5a (admin schedule support/oversight) | §4 `POST /users/{userId}/schedule-entries/batch`, `GET /schedule-imports`, `POST /users/{userId}/schedule-entries` |
| FR-6 (lecturer discovery) | `GET /lecturers`, `GET /lecturers/{id}` (§5.0) |
| FR-6 (bookable slots) | `GET /lecturers/{id}/slots` |
| FR-7 (conflict-safe booking) | `POST /bookings` |
| FR-8 (confirm/decline) | `POST /bookings/{id}/confirm`\|`decline` |
| FR-9 (cancel/reschedule) | `POST /bookings/{id}/cancel`\|`reschedule` |
| FR-10 (attendance) | `POST /bookings/{id}/complete`\|`no-show` |
| FR-11 (notifications) | §8 |
| FR-12 (waitlist) | §6 |
| FR-13 (pluggable policy) | §7 |
| FR-14 (allocation audit log) | `GET /allocation-events*` |
| Risk #1 mitigation (admin trust/safety net) | `POST /slots/{id}/override` |
| FR-15 (group bookings) | §5.1 |
| FR-16 (recurring bookings) | §5.2 |
| FR-17 (admin analytics) | §9 |
| FR-18 (public view) | §10 |

---

## 12. Resolved workflow decisions and deferred work

1. **Slot listing:** authenticated, with per-student conflict filtering; `/public/office-hours` is the separate public aggregate. Availability rules/exceptions also require authentication.
2. **Allocation trigger:** automatic internal service calls; REST trigger is Admin-only for the demo. `SYSTEM` is not a self-selectable JWT role.
3. **Reschedule:** one atomic `POST /bookings/{id}/reschedule` with `{ newSlotId }` for the same lecturer. Roll back the cancellation if replacement fails.
4. **Notifications:** BFF-proxied SSE plus `GET /notifications?since=` polling. Override uses existing `booking.confirmed` / `booking.cancelled` event names with explicit administrator-reassignment text for affected parties.
5. **Override scope:** any Admin globally for the MVP, as already decided in the Vietnamese handoff. Override bypasses policy selection, not schedule-conflict checks, capacity or audit. If the student is not waitlisted, create the required waitlist entry in the same transaction before recording `OVERRIDDEN`.
6. **Confirmation race:** several PENDING requests are allowed. The first successful confirm changes competitors to DECLINED atomically. Confirming an already auto-declined loser returns `409 SLOT_ALREADY_CONFIRMED`; do not try to write after an unhandled PostgreSQL exclusion violation has aborted a transaction. Retry/rollback or acquire the slot lock before the transition.
7. **Research identity:** `Experiment.id` refers to `experiment_groups.id`, with one `experiments` child result per requested policy (§7.1). Research stays stretch scope. Retention and background PWA delivery are operational follow-ups, not alternate wire contracts.

## P10 implemented allocation contract (26 October 2026)

Section7 policy/config/activate, manual allocation, override and events are implemented, Admin only. Four fixed policy names are seeded; default FCFS is active if no policy was active. POST only recreates a missing fixed name; duplicate409, no DELETE API. PATCH replaces config and fills defaults, returns version. Strict config: FCFS {}; NEED needWeight/waitTimeWeight; HYBRID needWeight/waitTimeWeight/fairnessWeight; numeric0..100 and positive total. ROUND_ROBIN maxPerWindow1..100 and windowDays1..365 (defaults1/30).

Manual run POST /slots/{id}/run-allocation accepts optional {seed:int32}, returns200 AllocationRunResponse with frozen config/version/seed/clock/slot/candidate/result snapshots and OFFERED/NO_ELIGIBLE outcome. Valid existing offer returns its original run, without extension/rescoring. Instructor offer-next/System dispatch use the same engine. Active candidate business conflicts produce SKIPPED score0/reason; RR capped candidates keep their FCFS display score. Need uses COMPLETED end time; RR counts current access grants (confirmedAt, legacy createdAt fallback) and active offers across lecturers, including group participants once. Exact definitions: document/P10-ALLOCATION.md.

Override200 accepts {studentId,reason}, checks current published/source/time/active/timetable/capacity and refuses existing CONFIRMED. Invalidates an outstanding offer's version, assigns a confirmed appointment and writes OVERRIDDEN atomically, policy/score/seed NULL. Same actor/reason fulfilled retry returns linked current booking. Own individual pending is declined and replaced; pending group is rejected pending P11. Notifications explicitly describe administrator assignment/offer withdrawal; withdrawn offer remains CANCELLED even though the existing waitlist.expired transport is reused with a reassignment flag.

GET /allocation-events is PageResponse, page0/size20/max100, optional slotId/policyId/decision/paired from-to Instants inclusive <=366days, fixed allocatedAt desc/id desc. GET /allocation-events/{id} has runId/inputSnapshot/reason/offerVersion (nullable on pre-P10 history). Extensions GET /allocation-runs/{id} and POST /allocation-runs/{id}/replay read immutable snapshots; replay returns {runId,matches,storedWinnerId,replayedWinnerId,candidates} and performs no business mutation. Override replay409. P10 precision is milliseconds/UUID string tie/seededHash+mulberry32/raw-score selection then4digit rounding.

Waitlist aggregate rankingMode is ACTIVE_POLICY; registration position is not a guarantee of winning under NEED/RR/HYBRID. WAITING does not reserve; regular confirm can win before OFFERED commit. DB scan5s and no-eligible retry60s; new join wakes a queue, manual run bypasses cooldown. Research §7.1/analytics remain P12. Frontend Admin UI/BFF source is connected; frontend runtime/TS vectors have not been run.

## Implemented P11–P13 contract addendum (26 October 2026)

The authoritative implementation additions are [API-MATRIX](API-MATRIX.md), [group/recurring](../06-testing/P11-GROUP-RECURRING.md) and [analytics/research](../06-testing/P12-ANALYTICS-RESEARCH.md). Rule and exception requests/responses include capacity1..50 (BLOCK1). Booking DTO includes nullable recurringSeriesId. Additional participant emails exclude the owner; membership changes and recurring cancellation have dedicated endpoints and ownership/notice guards. Recurring creation returns saved actual occurrences and skipped dates rather than preview-generated bookings.

Research experiment IDs identify saved groups. Config and policy version, engine/model version, dataset hash, metric definitions and raw decisions/outcomes are saved; replay uses saved data, JSON export includes inputs+trace and CSV exports offer rows. Dataset/list/replay endpoints are documented in the matrix. No fake delete endpoint exists. All live UUIDs remain JSON strings; success responses remain direct DTOs, errors ProblemDetail. Analytics is Admin-only; dashboard-summary is scoped to the authenticated user's role.
