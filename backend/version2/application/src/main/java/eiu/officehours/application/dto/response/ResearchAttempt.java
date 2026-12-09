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
public class ResearchAttempt {
    private UUID slotId;
    private UUID lecturerId;
    private Instant offeredAt;
    private int randomSeed;
    private List<AllocationCandidateScore> candidates;
    private UUID selectedStudentId;
    private UUID selectedEntryId;
    private Instant requestedAt;
    private Instant responseAt;
    private String outcome;
}
