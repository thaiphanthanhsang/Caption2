package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.Semester;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SemesterRepository extends EntityStore<Semester, UUID> {

    List<Semester>
            findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByIsActiveDescStartDateDescIdAsc(
                    java.time.LocalDate start, java.time.LocalDate end);

    List<Semester> findAllByOrderByStartDateDescIdAsc();

    Optional<Semester> findByIsActiveTrue();

    int deactivateAll();

    boolean hasDependencies(UUID id);
}
