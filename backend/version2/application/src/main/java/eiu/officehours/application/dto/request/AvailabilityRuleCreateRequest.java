package eiu.officehours.application.dto.request;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class AvailabilityRuleCreateRequest {
    @NotNull
    @Min(1)
    @Max(50)
    private Integer capacity = 1;

    @NotNull private UUID semesterId;

    @NotNull
    @Min(1)
    @Max(7)
    private Integer dayOfWeek;

    @NotNull
    @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]")
    private String startTime;

    @NotNull
    @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]")
    private String endTime;

    @NotNull
    @Min(1)
    @Max(1440)
    private Integer slotLengthMinutes;

    @NotNull private LocalDate effectiveFrom;
    private LocalDate effectiveTo;

    @Size(max = 500)
    private String meetingUrl;
}
