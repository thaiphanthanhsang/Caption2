package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.categories.*;

import org.postgresql.util.PSQLException;

import java.sql.SQLException;
import java.util.*;

/** Read SQLSTATE and structured diagnostic fields; never expose database messages. */
public class DatabaseConflictTranslator {
    public ErrorCode translate(Throwable failure) {
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<Throwable> pending = new ArrayDeque<>();
        pending.add(failure);
        while (!pending.isEmpty()) {
            Throwable current = pending.removeFirst();
            if (!visited.add(current)) continue;
            if (current instanceof SQLException sql) {
                if ("23P01".equals(sql.getSQLState())) {
                    String constraint =
                            sql instanceof PSQLException pg && pg.getServerErrorMessage() != null
                                    ? pg.getServerErrorMessage().getConstraint()
                                    : null;
                    if ("excl_bookings_no_double_booking".equals(constraint))
                        return BookingError.SLOT_ALREADY_CONFIRMED;
                    if ("excl_booking_commitments_no_overlap".equals(constraint))
                        return BookingError.BOOKING_TIME_CONFLICT;
                    if ("excl_slots_no_overlap".equals(constraint))
                        return AvailabilityRuleError.AVAILABILITY_OVERLAP;
                    return CommonError.DATABASE_CONFLICT;
                }
                if (sql.getNextException() != null) pending.add(sql.getNextException());
            }
            if (current.getCause() != null) pending.add(current.getCause());
        }
        return null;
    }
}
