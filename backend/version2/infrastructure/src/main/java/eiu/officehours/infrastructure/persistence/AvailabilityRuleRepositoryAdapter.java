package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.AvailabilityRule;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class AvailabilityRuleRepositoryAdapter implements AvailabilityRuleRepository {
    private final JpaAvailabilityRuleRepository delegate;

    public java.util.Optional<AvailabilityRule> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<AvailabilityRule> findAll() {
        return delegate.findAll();
    }

    public java.util.List<AvailabilityRule> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<AvailabilityRule> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends AvailabilityRule> S save(S e) {
        return delegate.save(e);
    }

    public <S extends AvailabilityRule> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends AvailabilityRule> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(AvailabilityRule e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends AvailabilityRule> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public List<AvailabilityRule> findByLecturerIdAndSemesterIdOrderByDayOfWeekAscStartTimeAscIdAsc(
            UUID lecturerId, UUID semesterId) {
        return delegate.findByLecturerIdAndSemesterIdOrderByDayOfWeekAscStartTimeAscIdAsc(
                lecturerId, semesterId);
    }

    @Override
    public List<AvailabilityRule> findByLecturerIdOrderByEffectiveFromAscIdAsc(UUID lecturerId) {
        return delegate.findByLecturerIdOrderByEffectiveFromAscIdAsc(lecturerId);
    }

    @Override
    public Optional<UUID> findOwnerId(UUID id) {
        return delegate.findOwnerId(id);
    }
}
