package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.ScheduleEntry;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class ScheduleEntryRepositoryAdapter implements ScheduleEntryRepository {
    private final JpaScheduleEntryRepository delegate;

    public java.util.Optional<ScheduleEntry> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<ScheduleEntry> findAll() {
        return delegate.findAll();
    }

    public java.util.List<ScheduleEntry> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<ScheduleEntry> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends ScheduleEntry> S save(S e) {
        return delegate.save(e);
    }

    public <S extends ScheduleEntry> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends ScheduleEntry> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(ScheduleEntry e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends ScheduleEntry> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public List<ScheduleEntry> findForConflictCheck(
            List<UUID> ownerIds, java.time.LocalDate fromDate, java.time.LocalDate toDate) {
        return delegate.findForConflictCheck(ownerIds, fromDate, toDate);
    }

    @Override
    public List<ScheduleEntry> findByUserId(UUID userId) {
        return delegate.findByUserId(userId);
    }

    @Override
    public List<ScheduleEntry> findByUserIdAndSemesterIdOrderByDayOfWeekAscStartTimeAscIdAsc(
            UUID userId, UUID semesterId) {
        return delegate.findByUserIdAndSemesterIdOrderByDayOfWeekAscStartTimeAscIdAsc(
                userId, semesterId);
    }

    @Override
    public Optional<UUID> findOwnerId(UUID id) {
        return delegate.findOwnerId(id);
    }

    @Override
    public boolean existsDuplicate(
            UUID userId,
            UUID semesterId,
            int day,
            LocalTime start,
            LocalTime end,
            String subject,
            UUID excludedId) {
        return delegate.existsDuplicate(userId, semesterId, day, start, end, subject, excludedId);
    }

    @Override
    public Page<ScheduleEntry> searchEntries(
            UUID semesterId, UUID userId, String role, String department, Pageable pageable) {
        return Paging.from(
                delegate.searchEntries(semesterId, userId, role, department, Paging.to(pageable)));
    }
}
