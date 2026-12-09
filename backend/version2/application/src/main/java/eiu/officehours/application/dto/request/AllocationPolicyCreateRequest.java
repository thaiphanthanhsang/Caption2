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
public class AllocationPolicyCreateRequest {
    private @NotBlank @Pattern(regexp = "FCFS|NEED|ROUND_ROBIN|HYBRID") String name;
    private @NotNull JsonNode config;
}
