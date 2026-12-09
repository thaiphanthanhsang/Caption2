package eiu.officehours.application.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SuggestedSlotResponse {
    private UUID id;
    private UUID lecturerId;
    private String lecturerName;
    private String department;
    private String photoUrl;
    private Instant startAt;
    private Instant endAt;
    private int dayOfWeek;
    private String dayLabel;
    private String formattedTime;
    private String specialtyTag;
    private String blurb;

    @com.fasterxml.jackson.annotation.JsonProperty("isConflictFree")
    private boolean conflictFree;
}
