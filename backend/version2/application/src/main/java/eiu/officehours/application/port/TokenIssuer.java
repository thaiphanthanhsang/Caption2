package eiu.officehours.application.port;

import java.time.Instant;
import java.util.UUID;

public interface TokenIssuer {
    String issue(UUID id, String role, long version, Instant issuedAt, Instant expiresAt);
}
