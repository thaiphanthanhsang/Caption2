package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.AvailabilityException;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Spring Data tự sinh CRUD từ JpaRepository; thêm query khi triển khai service của phần này. */
public interface JpaAvailabilityExceptionRepository
        extends JpaRepository<AvailabilityException, UUID> {
    List<AvailabilityException> findByLecturerIdInAndExceptionDateBetween(
            List<UUID> lecturerIds, LocalDate from, LocalDate to);

    List<AvailabilityException> findByLecturerIdOrderByExceptionDateAscStartTimeAscIdAsc(
            UUID lecturerId);

    List<AvailabilityException>
            findByLecturerIdAndExceptionDateBetweenOrderByExceptionDateAscStartTimeAscIdAsc(
                    UUID lecturerId, LocalDate from, LocalDate to);

    @Query(
            "select exception.lecturer.id from AvailabilityException exception where"
                    + " exception.id=:id")
    Optional<UUID> findOwnerId(@Param("id") UUID id);
}
