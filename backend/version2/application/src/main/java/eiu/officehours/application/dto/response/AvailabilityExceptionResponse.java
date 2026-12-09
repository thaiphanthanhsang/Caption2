package eiu.officehours.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import eiu.officehours.domain.enums.ExceptionType;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AvailabilityExceptionResponse {
    private int capacity;
    private UUID id;
    private LocalDate date;
    private ExceptionType type;
    private String startTime;
    private String endTime;
    private String reason;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String meetingUrl;
}
