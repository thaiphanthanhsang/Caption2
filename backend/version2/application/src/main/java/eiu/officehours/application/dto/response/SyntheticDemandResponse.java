package eiu.officehours.application.dto.response;

import jakarta.validation.constraints.*;

import lombok.*;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyntheticDemandResponse {
    private UUID id;
    private int seed;
    private BigDecimal popularitySkew;
    private String arrivalPattern;
    private int numStudents;
    private int numLecturers;
    private Instant generatedAt;
    private String datasetHash;
    private String modelVersion;
    private int eventCount;
    private int candidateCount;
}
