package eiu.officehours.application.dto.response;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecurringSeriesResponse {
    private UUID id;
    private UUID studentId;
    private UUID lecturerId;
    private String lecturerName;
    private String department;
    private UUID semesterId;
    private String semester;
    private int dayOfWeek;
    private String startTime;
    private String endTime;
    private String status;
    private Instant createdAt;
    private List<RecurringOccurrenceResponse> occurrences;
    private List<RecurringSkipResponse> skipped;
}
