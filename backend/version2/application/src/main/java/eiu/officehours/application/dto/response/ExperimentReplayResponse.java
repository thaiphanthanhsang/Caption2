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
public class ExperimentReplayResponse {
    private UUID id;
    private boolean matches;
    private List<ResearchMetricsResponse> results;
}
