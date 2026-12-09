package eiu.officehours.application.dto.request;

import jakarta.validation.constraints.*;

import lombok.*;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyntheticDemandRequest {
    private @NotNull JsonNode seed;
    private @NotNull @DecimalMin("0.1") @DecimalMax("5") BigDecimal popularitySkew;
    private @NotNull @Pattern(regexp = "UNIFORM|POISSON|BURST_BEFORE_DEADLINE") String
            arrivalPattern;
    private @NotNull JsonNode numStudents;
    private @NotNull JsonNode numLecturers;

    @AssertTrue(
            message =
                    "Use int32 seed, 1..1000 students, 1..100 lecturers, and at most 100000"
                            + " potential candidate edges.")
    public boolean isSizeValid() {
        return integer(seed, Integer.MIN_VALUE, Integer.MAX_VALUE)
                && integer(numStudents, 1, 1000)
                && integer(numLecturers, 1, 100);
    }

    private boolean integer(JsonNode value, int min, int max) {
        return value != null
                && value.isIntegralNumber()
                && value.canConvertToInt()
                && value.asInt() >= min
                && value.asInt() <= max;
    }
}
