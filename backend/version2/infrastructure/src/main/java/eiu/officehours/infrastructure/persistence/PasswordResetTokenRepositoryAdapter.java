package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.PasswordResetToken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class PasswordResetTokenRepositoryAdapter implements PasswordResetTokenRepository {
    private final JpaPasswordResetTokenRepository delegate;

    public java.util.Optional<PasswordResetToken> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<PasswordResetToken> findAll() {
        return delegate.findAll();
    }

    public java.util.List<PasswordResetToken> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<PasswordResetToken> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends PasswordResetToken> S save(S e) {
        return delegate.save(e);
    }

    public <S extends PasswordResetToken> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends PasswordResetToken> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(PasswordResetToken e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends PasswordResetToken> entities) {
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
    public Optional<PasswordResetToken> findByTokenHash(String hash) {
        return delegate.findByTokenHash(hash);
    }

    @Override
    public int invalidateAll(UUID userId, Instant now) {
        return delegate.invalidateAll(userId, now);
    }
}
