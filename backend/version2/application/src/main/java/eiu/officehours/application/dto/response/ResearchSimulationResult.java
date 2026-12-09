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
public class ResearchSimulationResult {
    private ResearchMetricsResponse metrics;
    private List<ResearchAttempt> attempts;
    private List<ResearchEventOutcome> events;
}
