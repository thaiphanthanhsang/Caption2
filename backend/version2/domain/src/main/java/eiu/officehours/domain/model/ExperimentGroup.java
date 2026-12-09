package eiu.officehours.domain.model;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

/** Nhóm các lần chạy thí nghiệm trên cùng bộ nhu cầu và seed. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExperimentGroup {

    private UUID id;

    private SyntheticDemandRun demandRun;

    private Integer seed;

    @Builder.Default private Instant runAt = Instant.now();

    @Builder.Default private String policySnapshots = "[]";

    @Builder.Default private String engineVersion = "legacy";

    @Builder.Default private String metricsDefinition = "{}";
}
