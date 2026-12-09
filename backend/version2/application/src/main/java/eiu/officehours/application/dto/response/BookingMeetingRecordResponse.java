package eiu.officehours.application.dto.response;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.*;
import java.util.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingMeetingRecordResponse {
    private UUID id;
    private UUID bookingId;
    private boolean attended;
    private String notes;
    private Instant recordedAt;
}
