package eiu.officehours.domain.model;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

/** References only: không lưu mail body, raw reset token hay credential vào outbox. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDelivery {

    private UUID id;

    private UUID userId;

    private UUID notificationId;
    private UUID resetTokenId;

    private String kind;

    @Builder.Default private String status = "PENDING";

    private String dedupKey;

    private String locale;

    private int attempts;

    private Instant nextAttemptAt;

    private Instant leaseUntil;
    private UUID claimToken;

    private String lastFailure;

    private Instant createdAt;

    private Instant sentAt;
}
