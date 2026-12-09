package eiu.officehours.domain.model;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Bộ nhu cầu mô phỏng có seed để chạy lại thí nghiệm với cùng đầu vào. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SyntheticDemandRun {

    UUID id;

    Integer seed;

    BigDecimal popularitySkew;

    String arrivalPattern;

    Integer numStudents;

    Integer numLecturers;

    @Builder.Default Instant generatedAt = Instant.now();

    // CẦN GIỮ: ánh xạ JSONB của PostgreSQL, không đổi thành cột VARCHAR.

    String dataset;

    int eventCount;
    int candidateCount;

    String datasetHash;

    @Builder.Default String modelVersion = "legacy";
}
