package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.*;

import java.util.*;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class BookingParticipantRepositoryAdapter implements BookingParticipantRepository {
    private final JpaBookingParticipantRepository delegate;

    public java.util.Optional<BookingParticipant> findById(BookingParticipantId id) {
        return delegate.findById(id);
    }

    public java.util.List<BookingParticipant> findAll() {
        return delegate.findAll();
    }

    public java.util.List<BookingParticipant> findAllById(Iterable<BookingParticipantId> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<BookingParticipant> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(BookingParticipantId id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends BookingParticipant> S save(S e) {
        return delegate.save(e);
    }

    public <S extends BookingParticipant> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends BookingParticipant> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(BookingParticipant e) {
        delegate.delete(e);
    }

    public void deleteById(BookingParticipantId id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends BookingParticipant> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public List<Object[]> findStudentBatchState(
            List<UUID> ids,
            List<eiu.officehours.domain.enums.BookingStatus> statuses,
            java.time.Instant from,
            java.time.Instant to) {
        return delegate.findStudentBatchState(ids, statuses, from, to);
    }

    @Override
    public List<BookingParticipant> findByBookingIdInOrderByJoinedAtAscIdStudentIdAsc(
            List<UUID> bookingIds) {
        return delegate.findByBookingIdInOrderByJoinedAtAscIdStudentIdAsc(bookingIds);
    }

    @Override
    public List<UUID> findStudentIds(UUID id) {
        return delegate.findStudentIds(id);
    }

    @Override
    public boolean existsByBookingIdAndStudentId(UUID bookingId, UUID studentId) {
        return delegate.existsByBookingIdAndStudentId(bookingId, studentId);
    }
}
