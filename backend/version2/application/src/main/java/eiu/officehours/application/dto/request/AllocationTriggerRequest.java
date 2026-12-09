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
public class AllocationTriggerRequest {
    private JsonNode seed;

    // CẦN GIỮ: đọc raw JSON để không âm thầm cắt seed thập phân thành integer.
    @AssertTrue(message = "Seed must be a signed 32-bit integer.")
    public boolean isSeedValid() {
        return seed == null || seed.isNull() || (seed.isIntegralNumber() && seed.canConvertToInt());
    }

    public Integer value() {
        return seed == null || seed.isNull() ? null : seed.asInt();
    }
}
