-- Source: frontend/docs/capstone-db-schema.md (15 October 2026 baseline).
-- Intentionally excludes deferred schedule_import_staging.

CREATE TYPE import_status AS ENUM ('QUEUED', 'PROCESSING', 'COMPLETED', 'FAILED');
CREATE TYPE import_mode AS ENUM ('REPLACE', 'MERGE');

CREATE TABLE schedule_imports (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    semester_id     uuid NOT NULL REFERENCES semesters (id),
    uploaded_by     uuid NOT NULL REFERENCES users (id),  -- who performed the upload
    target_user_id  uuid REFERENCES users (id),           -- whose schedule this import populates (NULL = self)
    source_files    text[] NOT NULL DEFAULT '{}',            -- original PDF names sent by the client (audit only)
    mode            import_mode NOT NULL DEFAULT 'REPLACE', -- 'REPLACE' or 'MERGE'
    status          import_status NOT NULL DEFAULT 'COMPLETED',
    rows_processed  int NOT NULL DEFAULT 0,                 -- rows received in the payload
    rows_added      int NOT NULL DEFAULT 0,                 -- rows inserted into schedule_entries
    rows_replaced   int NOT NULL DEFAULT 0,                 -- previously imported rows removed by REPLACE
    rows_failed     int NOT NULL DEFAULT 0,
    rows_skipped    int NOT NULL DEFAULT 0,                 -- duplicate count skipped during MERGE mode
    error_log       jsonb,                                  -- array of {row, message}
    created_at      timestamptz NOT NULL DEFAULT now(),
    completed_at    timestamptz
);

CREATE TYPE schedule_location_type AS ENUM ('LAB', 'ROOM', 'ONLINE', 'OTHER');

CREATE TABLE schedule_entries (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    semester_id     uuid NOT NULL REFERENCES semesters (id) ON DELETE CASCADE,
    title           varchar(200) NOT NULL,      -- e.g. "Thiết kế trải nghiệm người dùng (CSW 437)"
    subject_code    varchar(30),                -- e.g. "CSW 437", "CSE 422"
    subject_name    varchar(150),               -- e.g. "Thiết kế trải nghiệm người dùng"
    group_code      varchar(20),                -- e.g. "E1", "01" (AAO course group)
    day_of_week     smallint NOT NULL CHECK (day_of_week BETWEEN 1 AND 7), -- 1=Monday (Thứ 2) .. 7=Sunday (Chủ Nhật)
    date_label      varchar(20),                -- e.g. "13/07" (scanned specific calendar date from column header)
    start_time      time NOT NULL,              -- 07:30 AM onward standard
    end_time        time NOT NULL,
    room            varchar(100),               -- e.g. "LAB405.B08", "213.B08", "ONLINE 3"
    location_type   schedule_location_type NOT NULL DEFAULT 'ROOM',
    lecturer_name   varchar(150),               -- e.g. "Dr. Amara Chen" or teaching instructor
    color_hue       varchar(20),                -- 'brand' | 'coral' | 'rose' | 'mint' | 'info' | 'warning'
    notes           text,                       -- optional user/import notes
    source          varchar(20) NOT NULL DEFAULT 'AAO_IMPORT', -- 'AAO_IMPORT' | 'MANUAL'
    import_batch_id uuid REFERENCES schedule_imports (id) ON DELETE SET NULL,
    CONSTRAINT chk_schedule_time_order CHECK (end_time > start_time)
);

CREATE INDEX idx_schedule_entries_user_semester ON schedule_entries (user_id, semester_id);
CREATE INDEX idx_schedule_entries_day ON schedule_entries (semester_id, day_of_week);
-- MERGE-mode de-duplication. UNIQUE (not just an index) so `INSERT ... ON CONFLICT DO NOTHING` can use it;
-- NULLS NOT DISTINCT (PostgreSQL 15+) so rows without a subject_code (MANUAL blocks) also collapse.
CREATE UNIQUE INDEX uq_schedule_entries_dedup ON schedule_entries (user_id, semester_id, day_of_week, start_time, end_time, subject_code) NULLS NOT DISTINCT;
