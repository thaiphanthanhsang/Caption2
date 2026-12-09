package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.Semester;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class SemesterRepositoryAdapter implements SemesterRepository {
    private final JpaSemesterRepository delegate;

    public java.util.Optional<Semester> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<Semester> findAll() {
        return delegate.findAll();
    }

    public java.util.List<Semester> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<Semester> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends Semester> S save(S e) {
        return delegate.save(e);
    }

    public <S extends Semester> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends Semester> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(Semester e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends Semester> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public List<Semester>
            findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByIsActiveDescStartDateDescIdAsc(
                    java.time.LocalDate start, java.time.LocalDate end) {
        return delegate
                .findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByIsActiveDescStartDateDescIdAsc(
                        start, end);
    }

    @Override
    public List<Semester> findAllByOrderByStartDateDescIdAsc() {
        return delegate.findAllByOrderByStartDateDescIdAsc();
    }

    @Override
    public Optional<Semester> findByIsActiveTrue() {
        return delegate.findByIsActiveTrue();
    }

    @Override
    public int deactivateAll() {
        return delegate.deactivateAll();
    }

    @Override
    public boolean hasDependencies(UUID id) {
        return delegate.hasDependencies(id);
    }
}
