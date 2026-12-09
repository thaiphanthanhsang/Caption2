package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.RecurringBooking;

import org.springframework.data.jpa.repository.*;

import java.util.*;

public interface JpaRecurringBookingRepository extends JpaRepository<RecurringBooking, UUID> {
    @EntityGraph(attributePaths = {"student", "lecturer", "semester"})
    List<RecurringBooking> findTop201ByStudentIdOrderByCreatedAtDescIdAsc(UUID studentId);

    @EntityGraph(attributePaths = {"student", "lecturer", "semester"})
    Optional<RecurringBooking> findDetailById(UUID id);
}
