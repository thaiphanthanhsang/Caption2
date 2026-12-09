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
public class AllocationPolicyUpdateRequest {
    private @NotNull JsonNode config;
}
