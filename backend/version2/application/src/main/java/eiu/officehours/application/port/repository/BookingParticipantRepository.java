package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.*;

import java.util.*;

public interface BookingParticipantRepository
        extends EntityStore<BookingParticipant, BookingParticipantId> {

    List<Object[]> findStudentBatchState(
            List<UUID> ids,
            List<eiu.officehours.domain.enums.BookingStatus> statuses,
            java.time.Instant from,
            java.time.Instant to);

    List<BookingParticipant> findByBookingIdInOrderByJoinedAtAscIdStudentIdAsc(
            List<UUID> bookingIds);

    List<UUID> findStudentIds(UUID id);

    boolean existsByBookingIdAndStudentId(UUID bookingId, UUID studentId);
}
