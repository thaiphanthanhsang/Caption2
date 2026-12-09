ALTER TABLE notifications ADD COLUMN sequence_no bigint GENERATED ALWAYS AS IDENTITY;
ALTER TABLE notifications ADD CONSTRAINT uq_notification_sequence UNIQUE(sequence_no);
ALTER TABLE notifications ADD COLUMN dedup_key varchar(220) UNIQUE;
CREATE INDEX idx_notifications_user_sequence ON notifications(user_id,sequence_no DESC);

CREATE TABLE notification_deliveries (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    notification_id uuid REFERENCES notifications(id) ON DELETE CASCADE,
    reset_token_id uuid REFERENCES password_reset_tokens(id) ON DELETE CASCADE,
    kind varchar(30) NOT NULL CHECK(kind IN ('NOTIFICATION','PASSWORD_RESET')),
    status varchar(20) NOT NULL DEFAULT 'PENDING'
        CHECK(status IN ('PENDING','PROCESSING','RETRY','SENT','SKIPPED','DEAD')),
    dedup_key varchar(220) NOT NULL UNIQUE,
    locale varchar(2) NOT NULL DEFAULT 'en' CHECK(locale IN ('en','vi')),
    attempts integer NOT NULL DEFAULT 0 CHECK(attempts>=0),
    next_attempt_at timestamptz NOT NULL,
    lease_until timestamptz,
    claim_token uuid,
    last_failure varchar(100),
    created_at timestamptz NOT NULL,
    sent_at timestamptz,
    CHECK((kind='NOTIFICATION' AND notification_id IS NOT NULL AND reset_token_id IS NULL)
       OR (kind='PASSWORD_RESET' AND notification_id IS NULL AND reset_token_id IS NOT NULL))
);
CREATE INDEX idx_notification_delivery_due ON notification_deliveries(status,next_attempt_at,lease_until);
