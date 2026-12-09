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
public class AllocationPolicyResponse {
    private UUID id;
    private String name;
    private JsonNode config;
    private boolean active;
    private long version;
}
