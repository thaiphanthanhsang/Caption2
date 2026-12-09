package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.BookingEvent;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface JpaBookingEventRepository extends JpaRepository<BookingEvent, UUID> {
    boolean existsByBookingIdAndAction(UUID bookingId, String action);

    List<BookingEvent> findByBookingIdOrderBySequenceNoAsc(UUID bookingId);
}
