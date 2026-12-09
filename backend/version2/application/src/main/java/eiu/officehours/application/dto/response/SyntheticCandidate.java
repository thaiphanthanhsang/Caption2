package eiu.officehours.application.dto.response;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyntheticCandidate {
    private UUID waitlistEntryId;
    private UUID studentId;
    private Instant requestedAt;
    private String responseOutcome;
    private int responseSeconds;
}
