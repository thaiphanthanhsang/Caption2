package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.MeetingRecord;

import java.util.*;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class MeetingRecordRepositoryAdapter implements MeetingRecordRepository {
    private final JpaMeetingRecordRepository delegate;

    public java.util.Optional<MeetingRecord> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<MeetingRecord> findAll() {
        return delegate.findAll();
    }

    public java.util.List<MeetingRecord> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<MeetingRecord> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends MeetingRecord> S save(S e) {
        return delegate.save(e);
    }

    public <S extends MeetingRecord> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends MeetingRecord> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(MeetingRecord e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends MeetingRecord> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public Optional<MeetingRecord> findByBookingId(UUID bookingId) {
        return delegate.findByBookingId(bookingId);
    }
}
