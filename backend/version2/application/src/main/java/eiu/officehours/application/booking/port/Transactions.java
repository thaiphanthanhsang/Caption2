package eiu.officehours.application.booking.port;

import java.util.function.Supplier;

public interface Transactions {
    <T> T required(Supplier<T> work);
}
