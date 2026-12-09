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
public class LorenzPointResponse {
    private double cumulativeStudentsPct;
    private double cumulativeSlotsPct;
}
