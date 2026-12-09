package eiu.officehours.application.dto.response;

import eiu.officehours.domain.enums.WaitlistStatus;

import lombok.*;

import java.time.Instant;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WaitlistResponse {
    private UUID id;
    private UUID slotId;
    private UUID lecturerId;
    private String lecturerName;
    private String department;
    private String desiredSlotLabel;
    private Integer position;
    private WaitlistStatus status;
    private Instant startAt;
    private Instant endAt;
    private Instant requestedAt;
    private Instant offeredStartAt;
    private Instant offeredExpiresAt;
    private long offerVersion;
    private UUID bookingId;
    private boolean offerExpired;
}
