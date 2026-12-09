package eiu.officehours.domain.booking;

import eiu.officehours.domain.error.*;
import eiu.officehours.domain.error.categories.*;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class BookingConfirmation {
    private final UUID id, slotId, studentId, lecturerId, semesterId;
    private String status;
    private final Instant startAt, endAt;

    public void confirm(Actor actor, ConfirmationFacts facts, Instant now) {
        if (!"LECTURER".equals(actor.getRole()) || !lecturerId.equals(actor.getId()))
            throw new AppException(AuthError.ACCESS_DENIED);
        if (facts.isAlreadyConfirmed() || ("DECLINED".equals(status) && facts.isAutoDeclined()))
            throw new AppException(BookingError.SLOT_ALREADY_CONFIRMED);
        if (!"PENDING".equals(status))
            throw new AppException(BookingError.INVALID_BOOKING_TRANSITION);
        for (Participant student : facts.getStudents())
            if (!student.isActive() || !"STUDENT".equals(student.getRole()))
                throw new AppException(BookingError.INVALID_BOOKING_PARTICIPANT);
        // Existing PENDING requests may outlive a withdrawn rule/publication, as in V1.
        boolean available =
                "OPEN".equals(facts.getSlotStatus())
                        && facts.isLecturerActive()
                        && "LECTURER".equals(facts.getLecturerRole())
                        && facts.getStudents().size() <= facts.getCapacity()
                        && !startAt.isBefore(facts.getSemesterStart())
                        && !endAt.isAfter(facts.getSemesterEnd())
                        && !facts.isHeld()
                        && !(facts.isBlocked() && !facts.isAdded())
                        && !facts.isBusy();
        if (!startAt.isAfter(now) || !available) throw new AppException(SlotError.SLOT_UNAVAILABLE);
        if (facts.isStudentsBusy()) throw new AppException(ScheduleEntryError.SCHEDULE_CONFLICT);
        if (facts.isTimeConflict()) throw new AppException(BookingError.BOOKING_TIME_CONFLICT);
        status = "CONFIRMED";
    }

    public void declineCompetingRequest() {
        if (!"PENDING".equals(status)) throw new AppException(BookingError.BOOKING_CHANGED);
        status = "DECLINED";
    }
}
