package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.Booking;
import eiu.officehours.domain.model.Slot;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface BookingRepository extends EntityStore<Booking, UUID> {

    List<Object[]> findStudentBatchState(
            List<UUID> ids,
            List<eiu.officehours.domain.enums.BookingStatus> statuses,
            Instant from,
            Instant to);

    java.util.Optional<Booking> findLockedById(UUID id);

    java.util.Optional<Booking> findDetailById(UUID id);

    List<Booking> findPendingForUpdate(
            UUID slotId, eiu.officehours.domain.enums.BookingStatus status);

    boolean existsBySlotIdAndStatus(UUID slotId, eiu.officehours.domain.enums.BookingStatus status);

    boolean hasActiveRequest(
            UUID studentId, UUID slotId, List<eiu.officehours.domain.enums.BookingStatus> statuses);

    eiu.officehours.application.pagination.Page<Booking> searchBookings(
            String scope,
            UUID actorId,
            String status,
            UUID semesterId,
            UUID lecturerId,
            UUID studentId,
            boolean hasDates,
            Instant from,
            Instant to,
            String keyword,
            eiu.officehours.application.pagination.Pageable pageable);

    List<Booking> findLecturerCommitments(
            List<UUID> lecturerIds,
            Instant from,
            Instant to,
            eiu.officehours.domain.enums.BookingStatus status);

    List<UUID> findStudentRequestSlotIds(
            UUID studentId,
            Instant from,
            Instant to,
            List<eiu.officehours.domain.enums.BookingStatus> statuses);

    List<Slot> findScheduleCommitments(
            UUID ownerId,
            Instant from,
            Instant to,
            List<eiu.officehours.domain.enums.BookingStatus> statuses);

    boolean hasLecturerCommitment(
            UUID lecturerId,
            Instant from,
            Instant to,
            List<eiu.officehours.domain.enums.BookingStatus> statuses);
}
