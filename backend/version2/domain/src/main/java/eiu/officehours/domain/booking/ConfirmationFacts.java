package eiu.officehours.domain.booking;

import lombok.*;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class ConfirmationFacts {
    private final String slotStatus, lecturerRole;
    private final boolean lecturerActive,
            held,
            blocked,
            added,
            busy,
            studentsBusy,
            timeConflict,
            alreadyConfirmed,
            autoDeclined;
    private final int capacity;
    private final Instant semesterStart, semesterEnd;
    private final List<Participant> students;
}
