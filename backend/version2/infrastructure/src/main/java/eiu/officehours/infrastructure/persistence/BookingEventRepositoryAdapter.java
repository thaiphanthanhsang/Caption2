package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.BookingEvent;

import java.util.*;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class BookingEventRepositoryAdapter implements BookingEventRepository {
    private final JpaBookingEventRepository delegate;

    public java.util.Optional<BookingEvent> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<BookingEvent> findAll() {
        return delegate.findAll();
    }

    public java.util.List<BookingEvent> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<BookingEvent> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends BookingEvent> S save(S e) {
        return delegate.save(e);
    }

    public <S extends BookingEvent> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends BookingEvent> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(BookingEvent e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends BookingEvent> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public boolean existsByBookingIdAndAction(UUID bookingId, String action) {
        return delegate.existsByBookingIdAndAction(bookingId, action);
    }

    @Override
    public List<BookingEvent> findByBookingIdOrderBySequenceNoAsc(UUID bookingId) {
        return delegate.findByBookingIdOrderBySequenceNoAsc(bookingId);
    }
}
