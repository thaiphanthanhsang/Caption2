package eiu.officehours.application.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TodayAvailabilityResponse {
    private UUID lecturerId;
    private String lecturerName;
    private String department;
    private Instant startAt;
    private Instant endAt;
}
