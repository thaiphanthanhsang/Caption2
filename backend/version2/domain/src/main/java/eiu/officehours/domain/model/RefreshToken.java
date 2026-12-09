package eiu.officehours.domain.model;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

/** Refresh token đã hash; revokedAt hỗ trợ thu hồi và phát hiện token bị dùng lại. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefreshToken {

    private UUID id;

    private User user;

    private String tokenHash;

    private Instant expiresAt;

    private Instant revokedAt;
    @Builder.Default private Instant createdAt = Instant.now();
}
