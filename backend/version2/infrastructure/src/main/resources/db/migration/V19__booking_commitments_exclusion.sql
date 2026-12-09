-- One confirmed appointment per person, including lecturer, owner and group members.
-- Keep V5's lecturer exclusion too. [start,end) permits adjacent appointments.
CREATE TABLE booking_commitments (
    booking_id uuid NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    time_range tstzrange NOT NULL,
    PRIMARY KEY(booking_id,user_id),
    CONSTRAINT excl_booking_commitments_no_overlap EXCLUDE USING gist
        (user_id WITH =, time_range WITH &&)
);

-- This must fail rather than silently deleting conflicting historical data.
INSERT INTO booking_commitments(booking_id,user_id,time_range)
SELECT b.id,people.user_id,b.time_range FROM bookings b
CROSS JOIN LATERAL (
    SELECT b.student_id AS user_id UNION SELECT b.lecturer_id
    UNION SELECT p.student_id FROM booking_participants p WHERE p.booking_id=b.id
) people WHERE b.status='CONFIRMED';

CREATE FUNCTION sync_booking_commitments(target uuid) RETURNS void LANGUAGE plpgsql AS $$
DECLARE appointment bookings%ROWTYPE;
BEGIN
    -- NO KEY UPDATE serializes membership changes without fighting FK KEY SHARE locks.
    SELECT * INTO appointment FROM bookings WHERE id=target FOR NO KEY UPDATE;
    DELETE FROM booking_commitments WHERE booking_id=target;
    IF appointment.id IS NOT NULL AND appointment.status='CONFIRMED' THEN
        INSERT INTO booking_commitments(booking_id,user_id,time_range)
        SELECT target,people.user_id,appointment.time_range FROM (
            SELECT appointment.student_id AS user_id UNION SELECT appointment.lecturer_id
            UNION SELECT p.student_id FROM booking_participants p WHERE p.booking_id=target
        ) people ORDER BY people.user_id::text;
    END IF;
END;
$$;

CREATE FUNCTION booking_commitments_changed() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    PERFORM sync_booking_commitments(NEW.id);
    RETURN NEW;
END;
$$;
CREATE TRIGGER trg_booking_commitments AFTER INSERT OR UPDATE OF status,student_id ON bookings
FOR EACH ROW EXECUTE FUNCTION booking_commitments_changed();

CREATE FUNCTION participant_commitments_changed() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP IN ('DELETE','UPDATE') THEN PERFORM sync_booking_commitments(OLD.booking_id); END IF;
    IF TG_OP IN ('INSERT','UPDATE') THEN PERFORM sync_booking_commitments(NEW.booking_id); END IF;
    RETURN NULL;
END;
$$;
CREATE TRIGGER trg_participant_commitments AFTER INSERT OR UPDATE OR DELETE ON booking_participants
FOR EACH ROW EXECUTE FUNCTION participant_commitments_changed();

CREATE FUNCTION protect_participant_identity() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.booking_id IS DISTINCT FROM OLD.booking_id OR NEW.student_id IS DISTINCT FROM OLD.student_id THEN
        RAISE EXCEPTION 'Remove and add a participant instead of changing membership identity'
            USING ERRCODE='23514';
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER trg_participant_identity BEFORE UPDATE ON booking_participants
FOR EACH ROW EXECUTE FUNCTION protect_participant_identity();
