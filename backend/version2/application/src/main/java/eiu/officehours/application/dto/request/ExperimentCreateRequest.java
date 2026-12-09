package eiu.officehours.application.dto.request;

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
public class ExperimentCreateRequest {
    private @NotNull UUID demandRunId;
    private @NotNull @Size(min = 1, max = 4) List<
                    @Pattern(regexp = "FCFS|NEED|ROUND_ROBIN|HYBRID") String>
            policyNames;
    private @NotNull JsonNode seed;

    @AssertTrue(message = "Seed must be an int32 and policy names must be distinct.")
    public boolean isConfigValid() {
        return seed != null
                && seed.isIntegralNumber()
                && seed.canConvertToInt()
                && policyNames != null
                && new HashSet<>(policyNames).size() == policyNames.size();
    }
}
