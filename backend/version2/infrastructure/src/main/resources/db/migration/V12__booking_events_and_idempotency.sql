-- P7: lịch sử thật, append cùng transaction với thay đổi booking.
CREATE TABLE booking_events (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    sequence_no bigint GENERATED ALWAYS AS IDENTITY UNIQUE,
    booking_id uuid NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    actor_id uuid REFERENCES users(id) ON DELETE SET NULL,
    action varchar(40) NOT NULL,
    from_status booking_status,
    to_status booking_status NOT NULL,
    reason varchar(1000),
    related_booking_id uuid REFERENCES bookings(id) ON DELETE SET NULL,
    occurred_at timestamptz NOT NULL,
    CONSTRAINT chk_booking_event_action CHECK (action IN
      ('REQUESTED','CONFIRMED','AUTO_DECLINED','DECLINED','CANCELLED','RESCHEDULED',
       'COMPLETED','NO_SHOW','LINK_UPDATED','RECORD_UPDATED'))
);
CREATE INDEX idx_booking_events_timeline ON booking_events(booking_id,occurred_at,id);

CREATE TABLE booking_idempotency (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    idempotency_key varchar(128) NOT NULL,
    request_hash varchar(64) NOT NULL,
    response_body jsonb NOT NULL,
    created_at timestamptz NOT NULL,
    UNIQUE(actor_id,idempotency_key)
);
