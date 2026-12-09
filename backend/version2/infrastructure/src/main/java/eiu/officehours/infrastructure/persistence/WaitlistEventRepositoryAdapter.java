package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.WaitlistEvent;

import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class WaitlistEventRepositoryAdapter implements WaitlistEventRepository {
    private final JpaWaitlistEventRepository delegate;

    public java.util.Optional<WaitlistEvent> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<WaitlistEvent> findAll() {
        return delegate.findAll();
    }

    public java.util.List<WaitlistEvent> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<WaitlistEvent> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends WaitlistEvent> S save(S e) {
        return delegate.save(e);
    }

    public <S extends WaitlistEvent> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends WaitlistEvent> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(WaitlistEvent e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends WaitlistEvent> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }
}
