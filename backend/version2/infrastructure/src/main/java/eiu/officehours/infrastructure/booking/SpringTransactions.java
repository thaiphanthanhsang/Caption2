package eiu.officehours.infrastructure.booking;

import eiu.officehours.application.booking.port.Transactions;

import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

public class SpringTransactions implements Transactions {
    private final TransactionTemplate transaction;

    public SpringTransactions(TransactionTemplate transaction) {
        this.transaction = transaction;
    }

    public <T> T required(Supplier<T> work) {
        try {
            return transaction.execute(status -> work.get());
        } catch (RuntimeException failure) {
            throw new PostgresErrors().translate(failure);
        }
    }
}
