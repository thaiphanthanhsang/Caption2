package eiu.officehours.domain.model;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.util.UUID;

/** Một lần chạy policy trong nhóm thí nghiệm để so sánh cùng bộ nhu cầu. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Experiment {

    UUID id;

    ExperimentGroup experimentGroup;

    AllocationPolicy policy;

    Short policyOrder;

    BigDecimal giniSlotsPerStudent;

    BigDecimal giniLecturerAccess;

    BigDecimal maxMinRatio;

    BigDecimal pctStudentsWithSlot;

    BigDecimal slotUtilizationPct;

    Integer avgTimeToFillSeconds;

    BigDecimal offerRejectionRatePct;

    Integer avgWaitTimeSeconds;

    BigDecimal waitTimeVariance;

    @Builder.Default String resultSnapshot = "{}";
}
