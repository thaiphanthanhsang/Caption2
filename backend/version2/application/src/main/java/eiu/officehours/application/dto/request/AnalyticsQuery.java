package eiu.officehours.application.dto.request;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsQuery {
    private LocalDate from;
    private LocalDate to;
    private UUID semesterId;
    private @Size(max = 150) String department;
    private boolean includeOverrides;
}
