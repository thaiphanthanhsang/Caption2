package eiu.officehours.application.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookableSlotResponse {
    private UUID id;
    private UUID lecturerId;
    private Instant startAt;
    private Instant endAt;
    private boolean available;
    private boolean conflict;
    private boolean waitlistAvailable;
}
