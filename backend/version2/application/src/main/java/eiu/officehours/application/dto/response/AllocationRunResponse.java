package eiu.officehours.application.dto.response;

import jakarta.validation.constraints.*;

import lombok.*;

import tools.jackson.databind.JsonNode;

import java.time.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllocationRunResponse {
    private UUID id;
    private UUID slotId;
    private UUID actorId;
    private String triggerType;
    private UUID policyId;
    private String policyName;
    private Long policyVersion;
    private JsonNode policyConfig;
    private String engineVersion;
    private Integer randomSeed;
    private Instant allocatedAt;
    private JsonNode slotSnapshot;
    private JsonNode candidateSnapshot;
    private JsonNode resultSnapshot;
    private UUID winnerEntryId;
    private Long offerVersion;
    private String outcome;
}
