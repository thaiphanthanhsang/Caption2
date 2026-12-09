package eiu.officehours.application.dto.request;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllocationEventQuery {
    private @Min(0) @Max(1000000) int page;
    private @Min(1) @Max(100) @Builder.Default int size = 20;
    private UUID slotId;
    private UUID policyId;
    private eiu.officehours.domain.enums.AllocationDecision decision;
    private Instant from;
    private Instant to;
}
