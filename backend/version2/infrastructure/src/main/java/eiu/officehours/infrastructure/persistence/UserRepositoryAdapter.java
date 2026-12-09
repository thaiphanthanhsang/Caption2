package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.pagination.Page;
import eiu.officehours.application.pagination.Pageable;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.model.User;

import java.util.Optional;
import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class UserRepositoryAdapter implements UserRepository {
    private final JpaUserRepository delegate;

    public java.util.Optional<User> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<User> findAll() {
        return delegate.findAll();
    }

    public java.util.List<User> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<User> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends User> S save(S e) {
        return delegate.save(e);
    }

    public <S extends User> S saveAndFlush(S e) {
        try {
            return delegate.saveAndFlush(e);
        } catch (org.springframework.dao.DataIntegrityViolationException failure) {
            throw new eiu.officehours.application.port.DuplicateValue(failure);
        }
    }

    public <S extends User> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(User e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends User> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public Page<User> searchLecturers(
            UserRole role,
            String keyword,
            String department,
            boolean filterIds,
            java.util.List<UUID> ids,
            Pageable pageable) {
        return Paging.from(
                delegate.searchLecturers(
                        role, keyword, department, filterIds, ids, Paging.to(pageable)));
    }

    @Override
    public Optional<User> findByEmailIgnoreCase(String email) {
        return delegate.findByEmailIgnoreCase(email);
    }

    @Override
    public Optional<UUID> findIdByEmailIgnoreCase(String email) {
        return delegate.findIdByEmailIgnoreCase(email);
    }

    @Override
    public Optional<User> findLockedById(UUID id) {
        return delegate.findLockedById(id);
    }

    @Override
    public long countByRoleAndIsActiveTrue(UserRole role) {
        return delegate.countByRoleAndIsActiveTrue(role);
    }

    @Override
    public Optional<UserRole> findRoleById(UUID id) {
        return delegate.findRoleById(id);
    }

    @Override
    public Page<User> searchUsers(
            String keyword, String role, String department, Boolean active, Pageable pageable) {
        return Paging.from(
                delegate.searchUsers(keyword, role, department, active, Paging.to(pageable)));
    }

    @Override
    public boolean hasRoleDependencies(UUID id) {
        return delegate.hasRoleDependencies(id);
    }
}
