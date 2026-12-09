package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.AvailabilityRule;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AvailabilityRuleRepository extends EntityStore<AvailabilityRule, UUID> {

    List<AvailabilityRule> findByLecturerIdAndSemesterIdOrderByDayOfWeekAscStartTimeAscIdAsc(
            UUID lecturerId, UUID semesterId);

    List<AvailabilityRule> findByLecturerIdOrderByEffectiveFromAscIdAsc(UUID lecturerId);

    Optional<UUID> findOwnerId(UUID id);
}
