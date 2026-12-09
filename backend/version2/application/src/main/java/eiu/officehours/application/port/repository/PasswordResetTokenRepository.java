package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.PasswordResetToken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository extends EntityStore<PasswordResetToken, UUID> {

    Optional<UUID> findOwnerByHash(String hash);

    Optional<PasswordResetToken> findByTokenHash(String hash);

    int invalidateAll(UUID userId, Instant now);
}
