-- Keep booking/waitlist history while withdrawing availability from new requests.
-- No rewrite of V4/V9 and no weakening of the interval exclusion constraint.
ALTER TABLE slots ADD COLUMN exception_id uuid
    REFERENCES availability_exceptions(id) ON DELETE SET NULL;
ALTER TABLE slots ADD COLUMN published boolean NOT NULL DEFAULT true;
ALTER TABLE slots ADD CONSTRAINT chk_slots_single_source
    CHECK (rule_id IS NULL OR exception_id IS NULL);
CREATE INDEX idx_slots_exception ON slots(exception_id) WHERE exception_id IS NOT NULL;
CREATE INDEX idx_slots_published_lecturer_start ON slots(lecturer_id, start_at)
    WHERE published = true AND status = 'OPEN';
