package eiu.officehours.application.dto.response;

import jakarta.validation.constraints.*;

import lombok.*;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllocationEventResponse {
    private UUID id;
    private UUID runId;
    private UUID slotId;
    private String slotLabel;
    private String studentName;
    private UUID studentId;
    private String decision;
    private UUID policyId;
    private String policyName;
    private BigDecimal computedScore;
    private Integer randomSeed;
    private Instant allocatedAt;
    private UUID overriddenBy;
    private String overriddenByName;
    private String overrideReason;
    private String reason;
    private Long offerVersion;
    private JsonNode inputSnapshot;
}
