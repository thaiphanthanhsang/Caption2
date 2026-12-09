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
public class PolicyComparisonResponse {
    private String policyName;
    private boolean active;
    private int runs;
    private int slots;
    private int offers;
    private int accepted;
    private int rejected;
    private int pending;
    private int filledSlots;
    private double giniSlotsPerStudent;
    private double giniLecturerAccess;
    private Double utilizationPct;
    private Double avgWaitMinutes;
}
