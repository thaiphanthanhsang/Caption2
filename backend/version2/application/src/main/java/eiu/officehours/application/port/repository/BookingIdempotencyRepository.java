package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.BookingIdempotency;

import java.util.*;

public interface BookingIdempotencyRepository extends EntityStore<BookingIdempotency, UUID> {

    Optional<BookingIdempotency> findByActorIdAndIdempotencyKey(
            UUID actorId, String idempotencyKey);
}
