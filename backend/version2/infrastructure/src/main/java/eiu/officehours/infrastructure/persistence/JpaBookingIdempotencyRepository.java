package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.BookingIdempotency;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface JpaBookingIdempotencyRepository extends JpaRepository<BookingIdempotency, UUID> {
    Optional<BookingIdempotency> findByActorIdAndIdempotencyKey(
            UUID actorId, String idempotencyKey);
}
