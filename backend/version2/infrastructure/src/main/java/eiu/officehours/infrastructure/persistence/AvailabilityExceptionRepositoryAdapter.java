package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.AvailabilityException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class AvailabilityExceptionRepositoryAdapter implements AvailabilityExceptionRepository {
    private final JpaAvailabilityExceptionRepository delegate;

    public java.util.Optional<AvailabilityException> findById(UUID id) {
        return delegate.findById(id);
    }

    public java.util.List<AvailabilityException> findAll() {
        return delegate.findAll();
    }

    public java.util.List<AvailabilityException> findAllById(Iterable<UUID> ids) {
        return delegate.findAllById(ids);
    }

    public eiu.officehours.application.pagination.Page<AvailabilityException> findAll(
            eiu.officehours.application.pagination.Pageable page) {
        return Paging.from(delegate.findAll(Paging.to(page)));
    }

    public boolean existsById(UUID id) {
        return delegate.existsById(id);
    }

    public long count() {
        return delegate.count();
    }

    public <S extends AvailabilityException> S save(S e) {
        return delegate.save(e);
    }

    public <S extends AvailabilityException> S saveAndFlush(S e) {
        return delegate.saveAndFlush(e);
    }

    public <S extends AvailabilityException> java.util.List<S> saveAll(Iterable<S> e) {
        return delegate.saveAll(e);
    }

    public void delete(AvailabilityException e) {
        delegate.delete(e);
    }

    public void deleteById(UUID id) {
        delegate.deleteById(id);
    }

    public void deleteAll() {
        delegate.deleteAll();
    }

    public void deleteAll(Iterable<? extends AvailabilityException> entities) {
        delegate.deleteAll(entities);
    }

    public void flush() {
        delegate.flush();
    }

    @Override
    public List<AvailabilityException> findByLecturerIdInAndExceptionDateBetween(
            List<UUID> lecturerIds, LocalDate from, LocalDate to) {
        return delegate.findByLecturerIdInAndExceptionDateBetween(lecturerIds, from, to);
    }

    @Override
    public List<AvailabilityException> findByLecturerIdOrderByExceptionDateAscStartTimeAscIdAsc(
            UUID lecturerId) {
        return delegate.findByLecturerIdOrderByExceptionDateAscStartTimeAscIdAsc(lecturerId);
    }

    @Override
    public List<AvailabilityException>
            findByLecturerIdAndExceptionDateBetweenOrderByExceptionDateAscStartTimeAscIdAsc(
                    UUID lecturerId, LocalDate from, LocalDate to) {
        return delegate
                .findByLecturerIdAndExceptionDateBetweenOrderByExceptionDateAscStartTimeAscIdAsc(
                        lecturerId, from, to);
    }

    @Override
    public Optional<UUID> findOwnerId(UUID id) {
        return delegate.findOwnerId(id);
    }
}
