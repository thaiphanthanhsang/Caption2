-- Source: frontend/docs/capstone-db-schema.md (15 October 2026 baseline).
-- Intentionally excludes deferred schedule_import_staging.

CREATE TABLE recurring_bookings (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id      uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    lecturer_id     uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    semester_id     uuid NOT NULL REFERENCES semesters (id),
    day_of_week     smallint NOT NULL CHECK (day_of_week BETWEEN 1 AND 7), -- ISO: 1=Monday .. 7=Sunday
    start_time      time NOT NULL,
    end_time        time NOT NULL,
    is_cancelled    boolean NOT NULL DEFAULT false,
    created_at      timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT chk_recurring_time_order CHECK (end_time > start_time)
);



CREATE TYPE booking_status AS ENUM (
    'PENDING', 'CONFIRMED', 'DECLINED', 'CANCELLED', 'COMPLETED', 'NO_SHOW'
);

CREATE TABLE bookings (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    slot_id         uuid NOT NULL REFERENCES slots (id) ON DELETE RESTRICT,
    student_id      uuid NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    semester_id     uuid NOT NULL REFERENCES semesters (id),
    status          booking_status NOT NULL DEFAULT 'PENDING',
    is_group        boolean NOT NULL DEFAULT false,
    topic           varchar(255),
    time_range      tstzrange NOT NULL,     -- denormalized copy of the slot's [start_at, end_at) for the EXCLUDE constraint
    decline_reason  varchar(255),
    meeting_url     varchar(500),           -- optional per-booking override of slots.meeting_url (effective link = COALESCE(bookings, slots))
    created_at      timestamptz NOT NULL DEFAULT now(),
    confirmed_at    timestamptz,
    cancelled_at    timestamptz,
    cancelled_by    uuid REFERENCES users (id),
    CONSTRAINT chk_booking_meeting_url CHECK (meeting_url IS NULL OR meeting_url ~ '^https://')
);

CREATE INDEX idx_bookings_student ON bookings (student_id, status);
CREATE INDEX idx_bookings_slot ON bookings (slot_id);
CREATE INDEX idx_bookings_semester ON bookings (semester_id);

-- THE double-booking guard (§10.1 design note):
-- No two CONFIRMED bookings for the same lecturer may have overlapping time ranges,
-- enforced at the storage layer — survives concurrent requests, not just app-level checks.
-- Requires a lecturer_id column reachable without a join; denormalize it onto bookings.
ALTER TABLE bookings ADD COLUMN lecturer_id uuid NOT NULL REFERENCES users (id);

ALTER TABLE bookings ADD CONSTRAINT excl_bookings_no_double_booking
    EXCLUDE USING gist (
        lecturer_id WITH =,
        time_range WITH &&
    ) WHERE (status = 'CONFIRMED');

-- Populate denormalized fields automatically
CREATE OR REPLACE FUNCTION fn_bookings_denormalize_slot()
RETURNS trigger AS $$
BEGIN
    SELECT s.lecturer_id, tstzrange(s.start_at, s.end_at)
    INTO NEW.lecturer_id, NEW.time_range
    FROM slots s WHERE s.id = NEW.slot_id;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_bookings_denormalize_slot
    BEFORE INSERT ON bookings
    FOR EACH ROW EXECUTE FUNCTION fn_bookings_denormalize_slot();

CREATE TABLE booking_participants (
    booking_id  uuid NOT NULL REFERENCES bookings (id) ON DELETE CASCADE,
    student_id  uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    joined_at   timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (booking_id, student_id)
);

CREATE TABLE meeting_records (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id  uuid NOT NULL UNIQUE REFERENCES bookings (id) ON DELETE CASCADE,
    attended    boolean NOT NULL,
    notes       text,          -- optional free text; explicitly NOT an LMS field (scope guard §5.3)
    recorded_at timestamptz NOT NULL DEFAULT now()
);


ALTER TABLE bookings ADD COLUMN recurring_booking_id uuid REFERENCES recurring_bookings (id) ON DELETE SET NULL;
