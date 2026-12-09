-- Source: frontend/docs/capstone-db-schema.md (15 October 2026 baseline).
-- Intentionally excludes deferred schedule_import_staging.

CREATE TYPE user_role AS ENUM ('STUDENT', 'LECTURER', 'ADMIN');

CREATE TABLE users (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    email           citext NOT NULL UNIQUE,      -- requires citext extension; else use LOWER(email) unique index
    password_hash   text NOT NULL,                -- bcrypt/argon2, never plaintext (NFR-4)
    full_name       varchar(150) NOT NULL,
    role            user_role NOT NULL,
    department      varchar(100),
    notification_prefs jsonb NOT NULL DEFAULT '{"bookingConfirmed":true,"bookingDeclined":true,"waitlistOffer":true,"reminders":true}',
    is_active       boolean NOT NULL DEFAULT true, -- soft-delete flag
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_users_role ON users (role);
CREATE INDEX idx_users_department ON users (department) WHERE department IS NOT NULL;

CREATE TABLE password_reset_tokens (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  text NOT NULL UNIQUE,          -- SHA-256 of the raw token; raw value only ever exists in the emailed link
    expires_at  timestamptz NOT NULL,          -- created_at + 30 min
    used_at     timestamptz,                   -- set on successful reset; NULL = still redeemable
    created_at  timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_password_reset_tokens_user ON password_reset_tokens (user_id);

CREATE TABLE refresh_tokens (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  text NOT NULL UNIQUE,          -- SHA-256 of the raw 256-bit token; the raw value lives only in the BFF's httpOnly cookie
    expires_at  timestamptz NOT NULL,          -- created_at + 30 days (matches the BFF cookie)
    revoked_at  timestamptz,                   -- set on rotation, logout, password change/reset, deactivation
    created_at  timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);

CREATE TABLE lecturer_profiles (
    user_id     uuid PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    slug        varchar(80)  NOT NULL UNIQUE,   -- derived from full_name, e.g. 'amara-chen'; used in URLs
    photo_url   text,
    blurb       varchar(280),                   -- short description shown on the directory card
    specialty   varchar(100)                    -- e.g. 'Algorithms & Capstone' (feeds suggested-slot tags)
);

CREATE TABLE semesters (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name        varchar(100) NOT NULL,
    start_date  date NOT NULL,
    end_date    date NOT NULL,
    is_active   boolean NOT NULL DEFAULT false,
    CONSTRAINT chk_semester_dates CHECK (end_date > start_date)
);

-- Only one active semester at a time
CREATE UNIQUE INDEX uq_semesters_one_active ON semesters (is_active) WHERE is_active = true;
