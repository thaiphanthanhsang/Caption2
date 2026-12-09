package eiu.officehours.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AvailabilityRuleResponse {
    private int capacity;
    private UUID id;
    private UUID semesterId;
    private int dayOfWeek;
    private String startTime;
    private String endTime;
    private int slotLengthMinutes;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private boolean active;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String meetingUrl;
}
