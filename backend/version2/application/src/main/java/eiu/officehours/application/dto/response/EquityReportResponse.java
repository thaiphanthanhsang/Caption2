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
public class EquityReportResponse {
    private int populationSize;
    private int grantCount;
    private double giniSlotsPerStudent;
    private double giniLecturerAccess;
    private double pctStudentsWithSlot;
    private double maxMinRatio;
    private boolean includesOverrides;
    private List<LorenzPointResponse> lorenzCurve;
}
