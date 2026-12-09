package eiu.officehours.domain.model;

import eiu.officehours.domain.enums.WaitlistStatus;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WaitlistEvent {

    private UUID id;

    private Long sequenceNo;

    private WaitlistEntry waitlistEntry;

    private UUID actorId;

    private String action;

    private WaitlistStatus fromStatus;

    private WaitlistStatus toStatus;

    private long offerVersion;

    private UUID bookingId;

    private String reason;

    private Instant occurredAt;
}
