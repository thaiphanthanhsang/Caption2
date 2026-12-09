package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.AvailabilityException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AvailabilityExceptionRepository extends EntityStore<AvailabilityException, UUID> {

    List<AvailabilityException> findByLecturerIdInAndExceptionDateBetween(
            List<UUID> lecturerIds, LocalDate from, LocalDate to);

    List<AvailabilityException> findByLecturerIdOrderByExceptionDateAscStartTimeAscIdAsc(
            UUID lecturerId);

    List<AvailabilityException>
            findByLecturerIdAndExceptionDateBetweenOrderByExceptionDateAscStartTimeAscIdAsc(
                    UUID lecturerId, LocalDate from, LocalDate to);

    Optional<UUID> findOwnerId(UUID id);
}
