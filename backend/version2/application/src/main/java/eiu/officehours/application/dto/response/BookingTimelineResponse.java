package eiu.officehours.application.dto.response;

import eiu.officehours.domain.enums.BookingStatus;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.*;
import java.util.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingTimelineResponse {
    private UUID id;
    private String label;
    private Instant at;
    private BookingStatus status;
    private BookingStatus fromStatus;
    private UUID actorId;
    private String reason;
    private UUID relatedBookingId;
}
