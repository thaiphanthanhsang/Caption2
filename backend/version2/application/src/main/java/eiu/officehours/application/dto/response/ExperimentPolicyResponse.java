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
public class ExperimentPolicyResponse {
    private UUID id;
    private String policyName;
    private JsonNode config;
    private ResearchMetricsResponse metrics;
    private int attemptCount;
    private long policyVersion;
}
