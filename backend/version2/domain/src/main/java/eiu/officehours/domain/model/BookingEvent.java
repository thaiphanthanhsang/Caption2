package eiu.officehours.domain.model;

import eiu.officehours.domain.enums.BookingStatus;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

/** Audit chỉ append; không suy diễn timestamp từ status hiện tại. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingEvent {

    private UUID id;

    private Long sequenceNo;

    private Booking booking;

    private UUID actorId;

    private String action;

    private BookingStatus fromStatus;

    private BookingStatus toStatus;

    private String reason;

    private UUID relatedBookingId;

    private Instant occurredAt;
}
