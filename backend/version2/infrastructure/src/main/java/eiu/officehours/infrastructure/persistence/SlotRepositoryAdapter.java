package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.Slot;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class SlotRepositoryAdapter implements SlotRepository {
    private final JpaSlotRepository delegate;

    public java.util.Optional<Slot> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<Slot> findAll() {
        return delegate.findAll();
    }

    public java.util.List<Slot> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<Slot> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends Slot> S save(S e) {
        return delegate.save(e);
    }

    public <S extends Slot> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends Slot> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(Slot e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends Slot> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public java.util.Optional<Slot> findLockedById(UUID id) {
        return delegate.findLockedById(id);
    }

    @Override
    public eiu.officehours.application.pagination.Slice<Slot> findDiscoveryCandidates(
            eiu.officehours.domain.enums.UserRole lecturerRole,
            Instant from,
            Instant to,
            UUID semesterId,
            UUID lecturerId,
            String department,
            String keyword,
            String status,
            boolean includeUnavailable,
            eiu.officehours.domain.enums.SlotStatus openStatus,
            Instant now,
            eiu.officehours.application.pagination.Pageable pageable) {
        return Paging.from(
                delegate.findDiscoveryCandidates(
                        lecturerRole,
                        from,
                        to,
                        semesterId,
                        lecturerId,
                        department,
                        keyword,
                        status,
                        includeUnavailable,
                        openStatus,
                        now,
                        Paging.to(pageable)));
    }

    @Override
    public java.util.Optional<Slot> findDetailById(UUID id) {
        return delegate.findDetailById(id);
    }

    @Override
    public List<Slot> findFutureForUpdate(UUID lecturerId, Instant now) {
        return delegate.findFutureForUpdate(lecturerId, now);
    }

    @Override
    public List<UUID> findReferencedIds(UUID lecturerId) {
        return delegate.findReferencedIds(lecturerId);
    }
}
