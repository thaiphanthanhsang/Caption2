ALTER TABLE availability_rules ADD COLUMN capacity integer NOT NULL DEFAULT 1 CHECK(capacity BETWEEN 1 AND 50);
ALTER TABLE availability_exceptions ADD COLUMN capacity integer NOT NULL DEFAULT 1 CHECK(capacity BETWEEN 1 AND 50);
ALTER TABLE availability_exceptions ADD CONSTRAINT chk_block_capacity CHECK(type<>'BLOCK' OR capacity=1);
ALTER TABLE recurring_bookings ADD COLUMN skipped_dates jsonb NOT NULL DEFAULT '[]';
CREATE UNIQUE INDEX uq_recurring_active_pattern ON recurring_bookings(student_id,lecturer_id,semester_id,day_of_week,start_time,end_time) WHERE is_cancelled=false;
CREATE INDEX idx_bookings_recurring ON bookings(recurring_booking_id) WHERE recurring_booking_id IS NOT NULL;
CREATE TABLE recurring_idempotency (
 actor_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 request_key varchar(128) NOT NULL,
 request_hash varchar(64) NOT NULL,
 response_snapshot jsonb NOT NULL,
 created_at timestamptz NOT NULL,
 PRIMARY KEY(actor_id,request_key)
);
