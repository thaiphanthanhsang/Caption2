package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.BookingIdempotency;

import java.util.*;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class BookingIdempotencyRepositoryAdapter implements BookingIdempotencyRepository {
    private final JpaBookingIdempotencyRepository delegate;

    public java.util.Optional<BookingIdempotency> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<BookingIdempotency> findAll() {
        return delegate.findAll();
    }

    public java.util.List<BookingIdempotency> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<BookingIdempotency> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends BookingIdempotency> S save(S e) {
        return delegate.save(e);
    }

    public <S extends BookingIdempotency> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends BookingIdempotency> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(BookingIdempotency e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends BookingIdempotency> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public Optional<BookingIdempotency> findByActorIdAndIdempotencyKey(
            UUID actorId, String idempotencyKey) {
        return delegate.findByActorIdAndIdempotencyKey(actorId, idempotencyKey);
    }
}
