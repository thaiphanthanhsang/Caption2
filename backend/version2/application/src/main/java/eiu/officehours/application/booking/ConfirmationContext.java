package eiu.officehours.application.booking;

import eiu.officehours.domain.booking.*;

import lombok.Value;

import java.util.List;

@Value
public class ConfirmationContext {
    Actor actor;
    BookingConfirmation booking;
    ConfirmationFacts facts;
    List<BookingConfirmation> competitors;
}
