package eiu.officehours.application.dto.response;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicSlotResponse {
    private String lecturerName;
    private String department;
    private Instant startAt;
    private Instant endAt;
}
