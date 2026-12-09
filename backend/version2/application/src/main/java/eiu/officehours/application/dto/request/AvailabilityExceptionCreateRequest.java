package eiu.officehours.application.dto.request;

import eiu.officehours.domain.enums.ExceptionType;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class AvailabilityExceptionCreateRequest {
    @NotNull
    @Min(1)
    @Max(50)
    private Integer capacity = 1;

    private UUID semesterId;
    @NotNull private LocalDate date;
    @NotNull private ExceptionType type;

    @NotNull
    @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]")
    private String startTime;

    @NotNull
    @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]")
    private String endTime;

    @Size(max = 255)
    private String reason;

    @Size(max = 500)
    private String meetingUrl;
}
