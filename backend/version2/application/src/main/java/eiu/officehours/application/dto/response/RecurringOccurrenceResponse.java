package eiu.officehours.application.dto.response;

import eiu.officehours.domain.enums.BookingStatus;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecurringOccurrenceResponse {
    private UUID id;
    private Instant startAt;
    private Instant endAt;
    private BookingStatus status;
}
