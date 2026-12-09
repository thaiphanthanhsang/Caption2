package eiu.officehours.application.dto.response;

import eiu.officehours.domain.enums.SlotStatus;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SlotDetailResponse {
    private UUID id;
    private UUID lecturerId;
    private Instant startAt;
    private Instant endAt;
    private boolean available;
    private boolean conflict;
    private SlotStatus status;
    private int capacity;
    private long waitlistCount;
    private boolean waitlistAvailable;
}
