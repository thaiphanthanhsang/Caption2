package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.RefreshToken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends EntityStore<RefreshToken, UUID> {

    Optional<UUID> findOwnerByHash(String hash);

    Optional<RefreshToken> findByTokenHash(String hash);

    int revokeAll(UUID userId, Instant now);
}
