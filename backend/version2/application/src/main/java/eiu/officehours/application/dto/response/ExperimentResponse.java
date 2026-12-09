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
public class ExperimentResponse {
    private UUID id;
    private UUID demandRunId;
    private int seed;
    private Instant runAt;
    private String engineVersion;
    private String datasetHash;
    private JsonNode metricsDefinition;
    private List<String> policyNames;
    private List<ExperimentPolicyResponse> results;
}
