-- Internal integrity additions to the baseline. Scheduling mutations must also
-- lock affected users and slots in a consistent order in the service layer.
CREATE OR REPLACE FUNCTION fn_bookings_protect_identity()
RETURNS trigger AS $$
BEGIN
    IF NEW.slot_id IS DISTINCT FROM OLD.slot_id
       OR NEW.lecturer_id IS DISTINCT FROM OLD.lecturer_id
       OR NEW.time_range IS DISTINCT FROM OLD.time_range THEN
        RAISE EXCEPTION 'Booking slot identity and interval are immutable'
            USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_bookings_protect_identity
    BEFORE UPDATE ON bookings
    FOR EACH ROW EXECUTE FUNCTION fn_bookings_protect_identity();

CREATE OR REPLACE FUNCTION fn_slots_protect_booked_interval()
RETURNS trigger AS $$
BEGIN
    IF (NEW.lecturer_id IS DISTINCT FROM OLD.lecturer_id
        OR NEW.start_at IS DISTINCT FROM OLD.start_at
        OR NEW.end_at IS DISTINCT FROM OLD.end_at)
       AND EXISTS (SELECT 1 FROM bookings WHERE slot_id = OLD.id) THEN
        RAISE EXCEPTION 'A booked slot interval is immutable'
            USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_slots_protect_booked_interval
    BEFORE UPDATE ON slots
    FOR EACH ROW EXECUTE FUNCTION fn_slots_protect_booked_interval();

-- Distinct students may have PENDING requests for the same slot.
CREATE UNIQUE INDEX uq_bookings_student_slot_active
    ON bookings (student_id, slot_id) WHERE status IN ('PENDING', 'CONFIRMED');

-- Expired reservations are released by a transaction, never by an index using now().
CREATE UNIQUE INDEX uq_waitlist_one_offer_per_slot
    ON waitlist_entries (slot_id) WHERE status = 'OFFERED';
