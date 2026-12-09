package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.Notification;

import java.time.Instant;
import java.util.*;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class NotificationRepositoryAdapter implements NotificationRepository {
    private final JpaNotificationRepository delegate;

    public java.util.Optional<Notification> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<Notification> findAll() {
        return delegate.findAll();
    }

    public java.util.List<Notification> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<Notification> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends Notification> S save(S e) {
        return delegate.save(e);
    }

    public <S extends Notification> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends Notification> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(Notification e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends Notification> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public Page<Notification> search(
            UUID owner,
            boolean unread,
            boolean hasSince,
            Instant since,
            long after,
            Pageable pageable) {
        return Paging.from(
                delegate.search(owner, unread, hasSince, since, after, Paging.to(pageable)));
    }

    @Override
    public long cursor(UUID owner) {
        return delegate.cursor(owner);
    }

    @Override
    public List<Notification> findByUserIdAndSequenceNoGreaterThanOrderBySequenceNoAsc(
            UUID userId, long sequence, Pageable pageable) {
        return delegate.findByUserIdAndSequenceNoGreaterThanOrderBySequenceNoAsc(
                userId, sequence, Paging.to(pageable));
    }
}
