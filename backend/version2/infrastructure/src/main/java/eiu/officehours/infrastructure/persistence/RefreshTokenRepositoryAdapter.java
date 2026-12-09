package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.RefreshToken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class RefreshTokenRepositoryAdapter implements RefreshTokenRepository {
    private final JpaRefreshTokenRepository delegate;

    public java.util.Optional<RefreshToken> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<RefreshToken> findAll() {
        return delegate.findAll();
    }

    public java.util.List<RefreshToken> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<RefreshToken> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends RefreshToken> S save(S e) {
        return delegate.save(e);
    }

    public <S extends RefreshToken> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends RefreshToken> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(RefreshToken e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends RefreshToken> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public Optional<UUID> findOwnerByHash(String hash) {
        return delegate.findOwnerByHash(hash);
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String hash) {
        return delegate.findByTokenHash(hash);
    }

    @Override
    public int revokeAll(UUID userId, Instant now) {
        return delegate.revokeAll(userId, now);
    }
}
