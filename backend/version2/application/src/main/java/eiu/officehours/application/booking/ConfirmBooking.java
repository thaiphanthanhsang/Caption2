package eiu.officehours.application.booking;

import eiu.officehours.application.booking.port.*;
import eiu.officehours.domain.booking.BookingConfirmation;

import java.time.*;
import java.util.*;

public class ConfirmBooking {
    private final Transactions transactions;
    private final BookingGateway gateway;
    private final Clock clock;

    public ConfirmBooking(Transactions transactions, BookingGateway gateway, Clock clock) {
        this.transactions = transactions;
        this.gateway = gateway;
        this.clock = clock;
    }

    public Map<String, Object> execute(Identity identity, UUID id, String reason) {
        return transactions.required(
                () -> {
                    ConfirmationContext context = gateway.lock(identity, id, clock.instant());
                    Instant now = clock.instant();
                    BookingConfirmation booking = context.getBooking();
                    booking.confirm(context.getActor(), context.getFacts(), now);
                    gateway.save(booking, context.getActor(), "CONFIRMED", reason, now);
                    for (BookingConfirmation competitor : context.getCompetitors()) {
                        competitor.declineCompetingRequest();
                        gateway.save(
                                competitor,
                                context.getActor(),
                                "AUTO_DECLINED",
                                "Another request was confirmed for this slot.",
                                now);
                    }
                    gateway.markSlotFull(booking.getSlotId());
                    Map<String, Object> response = gateway.view(id);
                    // CẦN GIỮ: mọi ghi/khóa nghiệp vụ xong trước khi publish notification/outbox.
                    gateway.publish(booking, context.getActor(), now);
                    for (BookingConfirmation competitor : context.getCompetitors())
                        gateway.publish(competitor, context.getActor(), now);
                    return response;
                });
    }
}
