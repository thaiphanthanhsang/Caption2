package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.BookingEvent;

import java.util.*;

public interface BookingEventRepository extends EntityStore<BookingEvent, UUID> {

    boolean existsByBookingIdAndAction(UUID bookingId, String action);

    List<BookingEvent> findByBookingIdOrderBySequenceNoAsc(UUID bookingId);
}
