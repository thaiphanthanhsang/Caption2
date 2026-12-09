package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.ScheduleImport;

import java.util.List;
import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class ScheduleImportRepositoryAdapter implements ScheduleImportRepository {
    private final JpaScheduleImportRepository delegate;

    public java.util.Optional<ScheduleImport> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<ScheduleImport> findAll() {
        return delegate.findAll();
    }

    public java.util.List<ScheduleImport> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<ScheduleImport> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends ScheduleImport> S save(S e) {
        return delegate.save(e);
    }

    public <S extends ScheduleImport> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends ScheduleImport> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(ScheduleImport e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends ScheduleImport> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public List<ScheduleImport> findOwnerHistory(UUID ownerId, UUID semesterId) {
        return delegate.findOwnerHistory(ownerId, semesterId);
    }

    @Override
    public Page<ScheduleImport> searchHistory(UUID ownerId, UUID semesterId, Pageable pageable) {
        return Paging.from(delegate.searchHistory(ownerId, semesterId, Paging.to(pageable)));
    }
}
