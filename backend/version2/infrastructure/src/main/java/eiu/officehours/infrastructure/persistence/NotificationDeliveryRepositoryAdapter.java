package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.NotificationDelivery;

import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class NotificationDeliveryRepositoryAdapter implements NotificationDeliveryRepository {
    private final JpaNotificationDeliveryRepository delegate;

    public java.util.Optional<NotificationDelivery> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<NotificationDelivery> findAll() {
        return delegate.findAll();
    }

    public java.util.List<NotificationDelivery> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<NotificationDelivery> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends NotificationDelivery> S save(S e) {
        return delegate.save(e);
    }

    public <S extends NotificationDelivery> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends NotificationDelivery> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(NotificationDelivery e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends NotificationDelivery> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }
}
