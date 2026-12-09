package eiu.officehours.application.dto.response;

import jakarta.validation.constraints.*;

import lombok.*;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllocationCandidateScore {
    private UUID waitlistEntryId;
    private UUID studentId;
    private BigDecimal computedScore;
    private double rawScore;
    private String decision;
    private String reason;
}
