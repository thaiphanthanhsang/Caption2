package eiu.officehours.domain.booking;

import static org.junit.jupiter.api.Assertions.*;

import eiu.officehours.domain.error.*;
import eiu.officehours.domain.error.categories.*;

import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.*;

class BookingTest {
    final UUID teacher = UUID.randomUUID(), student = UUID.randomUUID();
    final Instant start = Instant.parse("2027-01-01T10:00:00Z");

    BookingConfirmation booking() {
        return new BookingConfirmation(
                UUID.randomUUID(),
                UUID.randomUUID(),
                student,
                teacher,
                UUID.randomUUID(),
                "PENDING",
                start,
                start.plusSeconds(1800));
    }

    ConfirmationFacts.ConfirmationFactsBuilder facts() {
        return ConfirmationFacts.builder()
                .slotStatus("OPEN")
                .lecturerRole("LECTURER")
                .lecturerActive(true)
                .capacity(1)
                .semesterStart(start.minusSeconds(86400))
                .semesterEnd(start.plusSeconds(86400))
                .students(List.of(new Participant(student, "STUDENT", true)));
    }

    @Test
    void ownerLecturerCanConfirm() {
        BookingConfirmation b = booking();
        b.confirm(new Actor(teacher, "LECTURER"), facts().build(), start.minusSeconds(1));
        assertEquals("CONFIRMED", b.getStatus());
    }

    @Test
    void otherLecturerIsForbidden() {
        assertEquals(
                AuthError.ACCESS_DENIED,
                assertThrows(
                                AppException.class,
                                () ->
                                        booking()
                                                .confirm(
                                                        new Actor(UUID.randomUUID(), "LECTURER"),
                                                        facts().build(),
                                                        start.minusSeconds(1)))
                        .getErrorCode());
    }

    @Test
    void exactStartBoundaryCannotConfirm() {
        assertEquals(
                SlotError.SLOT_UNAVAILABLE,
                assertThrows(
                                AppException.class,
                                () ->
                                        booking()
                                                .confirm(
                                                        new Actor(teacher, "LECTURER"),
                                                        facts().build(),
                                                        start))
                        .getErrorCode());
    }

    @Test
    void personConflictIsADomainFailure() {
        assertEquals(
                BookingError.BOOKING_TIME_CONFLICT,
                assertThrows(
                                AppException.class,
                                () ->
                                        booking()
                                                .confirm(
                                                        new Actor(teacher, "LECTURER"),
                                                        facts().timeConflict(true).build(),
                                                        start.minusSeconds(1)))
                        .getErrorCode());
    }

    @Test
    void holdCapacityAndBusyAreChecked() {
        for (ConfirmationFacts f :
                List.of(
                        facts().held(true).build(),
                        facts().capacity(0).build(),
                        facts().busy(true).build()))
            assertEquals(
                    SlotError.SLOT_UNAVAILABLE,
                    assertThrows(
                                    AppException.class,
                                    () ->
                                            booking()
                                                    .confirm(
                                                            new Actor(teacher, "LECTURER"),
                                                            f,
                                                            start.minusSeconds(1)))
                            .getErrorCode());
    }

    @Test
    void addSourceCanOverrideBlock() {
        BookingConfirmation b = booking();
        b.confirm(
                new Actor(teacher, "LECTURER"),
                facts().blocked(true).added(true).build(),
                start.minusSeconds(1));
        assertEquals("CONFIRMED", b.getStatus());
    }

    @Test
    void studentClassConflictKeepsItsValidationCategory() {
        var failure =
                assertThrows(
                        AppException.class,
                        () ->
                                booking()
                                        .confirm(
                                                new Actor(teacher, "LECTURER"),
                                                facts().studentsBusy(true).build(),
                                                start.minusSeconds(1)));
        assertEquals(ScheduleEntryError.SCHEDULE_CONFLICT, failure.getErrorCode());
    }
}
