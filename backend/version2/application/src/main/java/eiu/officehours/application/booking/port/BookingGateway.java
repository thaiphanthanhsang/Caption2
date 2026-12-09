package eiu.officehours.application.booking.port;

import eiu.officehours.application.booking.*;
import eiu.officehours.domain.booking.*;

import java.time.Instant;
import java.util.*;

public interface BookingGateway {
    ConfirmationContext lock(Identity identity, UUID bookingId, Instant now);

    void save(BookingConfirmation booking, Actor actor, String action, String reason, Instant now);

    void markSlotFull(UUID slotId);

    Map<String, Object> view(UUID bookingId);

    void publish(BookingConfirmation booking, Actor actor, Instant now);
}
