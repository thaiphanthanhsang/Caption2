package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.SyntheticDemandRun;

import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class SyntheticDemandRunRepositoryAdapter implements SyntheticDemandRunRepository {
    private final JpaSyntheticDemandRunRepository delegate;

    public java.util.Optional<SyntheticDemandRun> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<SyntheticDemandRun> findAll() {
        return delegate.findAll();
    }

    public java.util.List<SyntheticDemandRun> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<SyntheticDemandRun> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends SyntheticDemandRun> S save(S e) {
        return delegate.save(e);
    }

    public <S extends SyntheticDemandRun> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends SyntheticDemandRun> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(SyntheticDemandRun e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends SyntheticDemandRun> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }
}
