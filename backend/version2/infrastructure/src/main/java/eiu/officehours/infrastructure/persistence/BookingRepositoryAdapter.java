package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.Booking;
import eiu.officehours.domain.model.Slot;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class BookingRepositoryAdapter implements BookingRepository {
    private final JpaBookingRepository delegate;

    public java.util.Optional<Booking> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<Booking> findAll() {
        return delegate.findAll();
    }

    public java.util.List<Booking> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<Booking> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends Booking> S save(S e) {
        return delegate.save(e);
    }

    public <S extends Booking> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends Booking> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(Booking e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends Booking> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public List<Object[]> findStudentBatchState(
            List<UUID> ids,
            List<eiu.officehours.domain.enums.BookingStatus> statuses,
            Instant from,
            Instant to) {
        return delegate.findStudentBatchState(ids, statuses, from, to);
    }

    @Override
    public java.util.Optional<Booking> findLockedById(UUID id) {
        return delegate.findLockedById(id);
    }

    @Override
    public java.util.Optional<Booking> findDetailById(UUID id) {
        return delegate.findDetailById(id);
    }

    @Override
    public List<Booking> findPendingForUpdate(
            UUID slotId, eiu.officehours.domain.enums.BookingStatus status) {
        return delegate.findPendingForUpdate(slotId, status);
    }

    @Override
    public boolean existsBySlotIdAndStatus(
            UUID slotId, eiu.officehours.domain.enums.BookingStatus status) {
        return delegate.existsBySlotIdAndStatus(slotId, status);
    }

    @Override
    public boolean hasActiveRequest(
            UUID studentId,
            UUID slotId,
            List<eiu.officehours.domain.enums.BookingStatus> statuses) {
        return delegate.hasActiveRequest(studentId, slotId, statuses);
    }

    @Override
    public eiu.officehours.application.pagination.Page<Booking> searchBookings(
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
            eiu.officehours.application.pagination.Pageable pageable) {
        return Paging.from(
                delegate.searchBookings(
                        scope,
                        actorId,
                        status,
                        semesterId,
                        lecturerId,
                        studentId,
                        hasDates,
                        from,
                        to,
                        keyword,
                        Paging.to(pageable)));
    }

    @Override
    public List<Booking> findLecturerCommitments(
            List<UUID> lecturerIds,
            Instant from,
            Instant to,
            eiu.officehours.domain.enums.BookingStatus status) {
        return delegate.findLecturerCommitments(lecturerIds, from, to, status);
    }

    @Override
    public List<UUID> findStudentRequestSlotIds(
            UUID studentId,
            Instant from,
            Instant to,
            List<eiu.officehours.domain.enums.BookingStatus> statuses) {
        return delegate.findStudentRequestSlotIds(studentId, from, to, statuses);
    }

    @Override
    public List<Slot> findScheduleCommitments(
            UUID ownerId,
            Instant from,
            Instant to,
            List<eiu.officehours.domain.enums.BookingStatus> statuses) {
        return delegate.findScheduleCommitments(ownerId, from, to, statuses);
    }

    @Override
    public boolean hasLecturerCommitment(
            UUID lecturerId,
            Instant from,
            Instant to,
            List<eiu.officehours.domain.enums.BookingStatus> statuses) {
        return delegate.hasLecturerCommitment(lecturerId, from, to, statuses);
    }
}
