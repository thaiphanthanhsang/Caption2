package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.ExperimentGroup;

import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class ExperimentGroupRepositoryAdapter implements ExperimentGroupRepository {
    private final JpaExperimentGroupRepository delegate;

    public java.util.Optional<ExperimentGroup> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<ExperimentGroup> findAll() {
        return delegate.findAll();
    }

    public java.util.List<ExperimentGroup> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<ExperimentGroup> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends ExperimentGroup> S save(S e) {
        return delegate.save(e);
    }

    public <S extends ExperimentGroup> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends ExperimentGroup> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(ExperimentGroup e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends ExperimentGroup> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }
}
