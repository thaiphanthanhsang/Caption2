package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.*;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.*;

public interface JpaBookingParticipantRepository
        extends JpaRepository<BookingParticipant, BookingParticipantId> {
    @Query(
            """
            select participant.student.id,participant.booking.slot,participant.booking.status from BookingParticipant participant
            where participant.student.id in :ids and participant.booking.status in :statuses
             and participant.booking.slot.startAt<:to and participant.booking.slot.endAt>:from
            """)
    List<Object[]> findStudentBatchState(
            @Param("ids") List<UUID> ids,
            @Param("statuses") List<eiu.officehours.domain.enums.BookingStatus> statuses,
            @Param("from") java.time.Instant from,
            @Param("to") java.time.Instant to);

    @EntityGraph(attributePaths = {"student"})
    List<BookingParticipant> findByBookingIdInOrderByJoinedAtAscIdStudentIdAsc(
            List<UUID> bookingIds);

    @Query(
            "select participant.student.id from BookingParticipant participant where"
                    + " participant.booking.id=:id")
    List<UUID> findStudentIds(@Param("id") UUID id);

    boolean existsByBookingIdAndStudentId(UUID bookingId, UUID studentId);
}
