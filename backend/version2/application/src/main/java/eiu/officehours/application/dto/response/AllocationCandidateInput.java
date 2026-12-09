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
public class AllocationCandidateInput {
    private UUID waitlistEntryId;
    private UUID studentId;
    private String studentName;
    private String studentEmail;
    private Instant requestedAt;
    private Double daysSinceLastMeetingThisLecturer;
    private Double daysSinceLastMeetingAnyLecturer;
    private int recentAccessCount;
    private boolean eligible;
    private String ineligibleReason;
}
