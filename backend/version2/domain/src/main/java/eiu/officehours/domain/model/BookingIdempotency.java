package eiu.officehours.domain.model;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

/** CẦN GIỮ: snapshot và booking commit/rollback cùng nhau, không dùng cache in-memory cho retry. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingIdempotency {

    private UUID id;

    private UUID actorId;

    private String idempotencyKey;

    private String requestHash;

    private String responseBody;

    private Instant createdAt;
}
