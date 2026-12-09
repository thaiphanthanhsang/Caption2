ALTER TABLE waitlist_entries ADD COLUMN offer_version bigint NOT NULL DEFAULT 0 CHECK(offer_version>=0);
ALTER TABLE waitlist_entries ADD COLUMN fulfilled_booking_id uuid UNIQUE REFERENCES bookings(id) ON DELETE SET NULL;
ALTER TABLE waitlist_entries ADD CONSTRAINT chk_waitlist_booking_status CHECK(fulfilled_booking_id IS NULL OR status='FULFILLED');
ALTER TABLE slots ADD COLUMN waitlist_checked_at timestamptz;
CREATE INDEX idx_waitlist_expiry ON waitlist_entries(offer_expires_at,id) WHERE status='OFFERED';

CREATE TABLE waitlist_events (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    sequence_no bigint GENERATED ALWAYS AS IDENTITY UNIQUE,
    waitlist_entry_id uuid NOT NULL REFERENCES waitlist_entries(id) ON DELETE CASCADE,
    actor_id uuid REFERENCES users(id) ON DELETE SET NULL,
    action varchar(30) NOT NULL CHECK(action IN ('JOINED','LEFT','OFFERED','ACCEPTED','DECLINED','EXPIRED')),
    from_status waitlist_status,
    to_status waitlist_status NOT NULL,
    offer_version bigint NOT NULL,
    booking_id uuid REFERENCES bookings(id) ON DELETE SET NULL,
    reason varchar(255),
    occurred_at timestamptz NOT NULL
);
CREATE INDEX idx_waitlist_events_history ON waitlist_events(waitlist_entry_id,sequence_no);

-- Scalar identity is discovered before locks. Keep it stable throughout the lifecycle.
CREATE FUNCTION protect_waitlist_identity() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.slot_id IS DISTINCT FROM OLD.slot_id OR NEW.student_id IS DISTINCT FROM OLD.student_id THEN
        RAISE EXCEPTION 'Waitlist slot and student cannot change';
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER trg_waitlist_identity BEFORE UPDATE ON waitlist_entries
FOR EACH ROW EXECUTE FUNCTION protect_waitlist_identity();
