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
public class BookingResponse {
    private UUID id;
    private UUID slotId;
    private UUID lecturerId;
    private UUID studentId;
    private UUID semesterId;
    private String lecturerName;
    private String studentName;
    private String department;
    private String topic;
    private Instant startAt;
    private Instant endAt;
    private BookingStatus status;
    private String meetingUrl;
    private List<BookingParticipantResponse> participants;
    private String declineReason;
    private Instant createdAt;
    private Instant confirmedAt;
    private Instant cancelledAt;
    private boolean group;
    private UUID recurringSeriesId;
}
