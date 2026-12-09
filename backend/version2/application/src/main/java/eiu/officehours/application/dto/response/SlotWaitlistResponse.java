package eiu.officehours.application.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SlotWaitlistResponse {
    private UUID slotId;
    private String lecturerName;
    private String department;
    private Instant startAt;
    private Instant endAt;
    private List<WaitlistQueueResponse> queue;
    private String rankingMode;
}
