package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.RecurringBooking;

import java.util.*;

public interface RecurringBookingRepository extends EntityStore<RecurringBooking, UUID> {

    List<RecurringBooking> findTop201ByStudentIdOrderByCreatedAtDescIdAsc(UUID studentId);

    Optional<RecurringBooking> findDetailById(UUID id);
}
