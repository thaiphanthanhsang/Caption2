package eiu.officehours.application.port;

import java.time.Instant;
import java.util.Map;

/** Danh tính do Web xác thực; application không nhận Jwt của Spring Security. */
public record AccessIdentity(String subject, Instant expiresAt, Map<String, Object> claims) {
    public String getSubject() {
        return subject;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    @SuppressWarnings("unchecked")
    public <T> T getClaim(String key) {
        return (T) claims.get(key);
    }

    public String getClaimAsString(String key) {
        Object v = claims.get(key);
        return v == null ? null : v.toString();
    }
}
