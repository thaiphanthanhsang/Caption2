package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.LecturerProfile;

import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class LecturerProfileRepositoryAdapter implements LecturerProfileRepository {
    private final JpaLecturerProfileRepository delegate;

    public java.util.Optional<LecturerProfile> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<LecturerProfile> findAll() {
        return delegate.findAll();
    }

    public java.util.List<LecturerProfile> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<LecturerProfile> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends LecturerProfile> S save(S e) {
        return delegate.save(e);
    }

    public <S extends LecturerProfile> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends LecturerProfile> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(LecturerProfile e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends LecturerProfile> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }
}
