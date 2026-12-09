package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.AvailabilityRule;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Spring Data tự sinh CRUD từ JpaRepository; thêm query khi triển khai service của phần này. */
public interface JpaAvailabilityRuleRepository extends JpaRepository<AvailabilityRule, UUID> {
    List<AvailabilityRule> findByLecturerIdAndSemesterIdOrderByDayOfWeekAscStartTimeAscIdAsc(
            UUID lecturerId, UUID semesterId);

    @EntityGraph(attributePaths = {"semester"})
    List<AvailabilityRule> findByLecturerIdOrderByEffectiveFromAscIdAsc(UUID lecturerId);

    @Query("select rule.lecturer.id from AvailabilityRule rule where rule.id=:id")
    Optional<UUID> findOwnerId(@Param("id") UUID id);
}
