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
public class WaitlistQueueResponse {
    private UUID id;
    private UUID studentId;
    private String studentName;
    private String studentEmail;
    private Instant requestedAt;
    private Integer position;
    private WaitlistStatus status;
    private long offerVersion;
    private Instant offerExpiresAt;
    private boolean offerExpired;
}
