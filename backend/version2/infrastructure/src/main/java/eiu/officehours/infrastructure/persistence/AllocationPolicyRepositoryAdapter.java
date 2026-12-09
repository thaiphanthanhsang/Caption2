package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.AllocationPolicy;

import java.util.*;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class AllocationPolicyRepositoryAdapter implements AllocationPolicyRepository {
    private final JpaAllocationPolicyRepository delegate;

    public java.util.Optional<AllocationPolicy> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<AllocationPolicy> findAll() {
        return delegate.findAll();
    }

    public java.util.List<AllocationPolicy> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<AllocationPolicy> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends AllocationPolicy> S save(S e) {
        return delegate.save(e);
    }

    public <S extends AllocationPolicy> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends AllocationPolicy> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(AllocationPolicy e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends AllocationPolicy> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public List<AllocationPolicy> findAllByOrderByNameAsc() {
        return delegate.findAllByOrderByNameAsc();
    }

    @Override
    public Optional<AllocationPolicy> findByIsActiveTrue() {
        return delegate.findByIsActiveTrue();
    }

    @Override
    public boolean existsByName(String name) {
        return delegate.existsByName(name);
    }
}
