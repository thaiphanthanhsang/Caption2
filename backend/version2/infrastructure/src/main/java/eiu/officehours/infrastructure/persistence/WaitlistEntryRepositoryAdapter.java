package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.enums.WaitlistStatus;
import eiu.officehours.domain.model.WaitlistEntry;

import java.time.Instant;
import java.util.*;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class WaitlistEntryRepositoryAdapter implements WaitlistEntryRepository {
    private final JpaWaitlistEntryRepository delegate;

    public java.util.Optional<WaitlistEntry> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<WaitlistEntry> findAll() {
        return delegate.findAll();
    }

    public java.util.List<WaitlistEntry> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<WaitlistEntry> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends WaitlistEntry> S save(S e) {
        return delegate.save(e);
    }

    public <S extends WaitlistEntry> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends WaitlistEntry> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(WaitlistEntry e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends WaitlistEntry> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public long countVisibleQueues(
            List<UUID> slotIds, WaitlistStatus waiting, WaitlistStatus offered) {
        return delegate.countVisibleQueues(slotIds, waiting, offered);
    }

    @Override
    public List<WaitlistEntry> findDispatchQueueForUpdate(
            UUID slotId, WaitlistStatus waiting, WaitlistStatus offered) {
        return delegate.findDispatchQueueForUpdate(slotId, waiting, offered);
    }

    @Override
    public List<WaitlistEntry> findVisibleQueues(
            List<UUID> slotIds, WaitlistStatus waiting, WaitlistStatus offered) {
        return delegate.findVisibleQueues(slotIds, waiting, offered);
    }

    @Override
    public Optional<WaitlistEntry> findLockedById(UUID id) {
        return delegate.findLockedById(id);
    }

    @Override
    public Optional<WaitlistEntry> findBySlotIdAndStudentId(UUID slotId, UUID studentId) {
        return delegate.findBySlotIdAndStudentId(slotId, studentId);
    }

    @Override
    public List<WaitlistEntry> findByStudentIdOrderByRequestedAtDescIdAsc(UUID studentId) {
        return delegate.findByStudentIdOrderByRequestedAtDescIdAsc(studentId);
    }

    @Override
    public List<UUID> findWaitingSlotIds(List<UUID> slotIds, WaitlistStatus waiting) {
        return delegate.findWaitingSlotIds(slotIds, waiting);
    }

    @Override
    public List<UUID> findHeldSlotIds(List<UUID> slotIds, Instant now, WaitlistStatus offered) {
        return delegate.findHeldSlotIds(slotIds, now, offered);
    }

    @Override
    public List<Object[]> countActiveBySlots(
            List<UUID> slotIds, Instant now, WaitlistStatus waiting, WaitlistStatus offered) {
        return delegate.countActiveBySlots(slotIds, now, waiting, offered);
    }
}
