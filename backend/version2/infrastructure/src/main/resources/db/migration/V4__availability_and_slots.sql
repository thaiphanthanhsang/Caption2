-- Source: frontend/docs/capstone-db-schema.md (15 October 2026 baseline).
-- Intentionally excludes deferred schedule_import_staging.

CREATE TABLE availability_rules (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    lecturer_id     uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    semester_id     uuid NOT NULL REFERENCES semesters (id) ON DELETE CASCADE,
    day_of_week     smallint NOT NULL CHECK (day_of_week BETWEEN 1 AND 7), -- ISO: 1=Monday .. 7=Sunday (same as schedule_entries and the API/FE)
    start_time      time NOT NULL,
    end_time        time NOT NULL,
    slot_minutes    int NOT NULL CHECK (slot_minutes > 0),
    effective_from  date NOT NULL,
    effective_to    date,                       -- NULL = semester.end_date
    meeting_url     varchar(500),               -- optional online-meeting link (Meet/Zoom/Teams...), copied to generated slots
    created_at      timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT chk_rule_time_order CHECK (end_time > start_time),
    CONSTRAINT chk_rule_meeting_url CHECK (meeting_url IS NULL OR meeting_url ~ '^https://'),
    CONSTRAINT chk_rule_effective_range CHECK (effective_to IS NULL OR effective_to >= effective_from),
    CONSTRAINT chk_rule_slot_fits CHECK (
        EXTRACT(EPOCH FROM (end_time - start_time)) / 60 >= slot_minutes
    )
);

-- app-level guard: lecturer_id in this table must resolve to a user with role = LECTURER
-- (enforced in application/service layer or via trigger — Postgres CHECK cannot cross-reference another table)
-- Effective dates must be within the semester. Slot generation uses COALESCE(effective_to, semester.end_date).
-- The API's derived active flag compares the institution-local date to that effective interval.

CREATE INDEX idx_avail_rules_lecturer_semester ON availability_rules (lecturer_id, semester_id);

CREATE TYPE exception_type AS ENUM ('BLOCK', 'ADD');

CREATE TABLE availability_exceptions (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    lecturer_id     uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    exception_date  date NOT NULL,
    type            exception_type NOT NULL,
    start_time      time NOT NULL,
    end_time        time NOT NULL,
    reason          varchar(255),
    meeting_url     varchar(500),               -- only meaningful for type = 'ADD'; copied to generated slots
    created_at      timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT chk_exception_time_order CHECK (end_time > start_time),
    CONSTRAINT chk_exception_meeting_url CHECK (meeting_url IS NULL OR meeting_url ~ '^https://')
);

CREATE INDEX idx_avail_exceptions_lecturer_date ON availability_exceptions (lecturer_id, exception_date);

CREATE TYPE slot_status AS ENUM ('OPEN', 'FULL', 'CLOSED');

CREATE TABLE slots (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    lecturer_id uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    rule_id     uuid REFERENCES availability_rules (id) ON DELETE SET NULL, -- null if generated from an exception
    start_at    timestamptz NOT NULL,
    end_at      timestamptz NOT NULL,
    capacity    int NOT NULL DEFAULT 1 CHECK (capacity >= 1), -- 1 = single booking, N = group
    status      slot_status NOT NULL DEFAULT 'OPEN',
    meeting_url varchar(500),                   -- copied from the rule/ADD exception at generation time; null = in person
    CONSTRAINT chk_slot_time_order CHECK (end_at > start_at),
    CONSTRAINT chk_slot_meeting_url CHECK (meeting_url IS NULL OR meeting_url ~ '^https://')
);

CREATE INDEX idx_slots_lecturer_start ON slots (lecturer_id, start_at);
CREATE INDEX idx_slots_status ON slots (status) WHERE status = 'OPEN';

-- A lecturer cannot have two overlapping slot definitions (independent of bookings)
ALTER TABLE slots ADD CONSTRAINT excl_slots_no_overlap
    EXCLUDE USING gist (
        lecturer_id WITH =,
        tstzrange(start_at, end_at) WITH &&
    );
