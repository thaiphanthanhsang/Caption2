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
public class AllocationReplayResponse {
    private UUID runId;
    private boolean matches;
    private UUID storedWinnerId;
    private UUID replayedWinnerId;
    private List<AllocationCandidateScore> candidates;
}
