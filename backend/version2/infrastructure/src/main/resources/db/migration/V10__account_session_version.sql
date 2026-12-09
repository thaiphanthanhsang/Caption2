-- Incremented on logout/password changes/deactivation/role changes/reuse detection.
-- Access tokens carry this version so revoked account sessions cannot survive in JWTs.
ALTER TABLE users ADD COLUMN auth_version bigint NOT NULL DEFAULT 0 CHECK (auth_version >= 0);
