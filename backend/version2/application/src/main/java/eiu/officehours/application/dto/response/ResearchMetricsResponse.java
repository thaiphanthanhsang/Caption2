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
public class ResearchMetricsResponse {
    private String policyName;
    private int populationSize;
    private int slotCount;
    private int filledSlots;
    private int offers;
    private int rejectedOffers;
    private double giniSlotsPerStudent;
    private double giniLecturerAccess;
    private double maxMinRatio;
    private double pctStudentsWithSlot;
    private double slotUtilizationPct;
    private int avgTimeToFillSeconds;
    private double offerRejectionRatePct;
    private int avgWaitTimeSeconds;
    private double waitTimeVariance;
}
