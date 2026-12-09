package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.RecurringBooking;

import java.util.*;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class RecurringBookingRepositoryAdapter implements RecurringBookingRepository {
    private final JpaRecurringBookingRepository delegate;

    public java.util.Optional<RecurringBooking> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<RecurringBooking> findAll() {
        return delegate.findAll();
    }

    public java.util.List<RecurringBooking> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<RecurringBooking> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends RecurringBooking> S save(S e) {
        return delegate.save(e);
    }

    public <S extends RecurringBooking> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends RecurringBooking> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(RecurringBooking e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends RecurringBooking> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public List<RecurringBooking> findTop201ByStudentIdOrderByCreatedAtDescIdAsc(UUID studentId) {
        return delegate.findTop201ByStudentIdOrderByCreatedAtDescIdAsc(studentId);
    }

    @Override
    public Optional<RecurringBooking> findDetailById(UUID id) {
        return delegate.findDetailById(id);
    }
}
