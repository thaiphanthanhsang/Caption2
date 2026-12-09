package eiu.officehours.infrastructure.booking;

import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;

import org.postgresql.util.PSQLException;

import java.sql.SQLException;
import java.util.*;

/** Vendor diagnostics stay outside Domain/Application. Never parse localized SQL messages. */
public class PostgresErrors {
    public RuntimeException translate(RuntimeException failure) {
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<Throwable> queue = new ArrayDeque<>();
        queue.add(failure);
        while (!queue.isEmpty()) {
            Throwable error = queue.removeFirst();
            if (!visited.add(error)) continue;
            if (error instanceof SQLException sql) {
                if ("23P01".equals(sql.getSQLState())) {
                    String name =
                            sql instanceof PSQLException pg && pg.getServerErrorMessage() != null
                                    ? pg.getServerErrorMessage().getConstraint()
                                    : null;
                    eiu.officehours.domain.error.ErrorCode code =
                            "excl_bookings_no_double_booking".equals(name)
                                    ? BookingError.SLOT_ALREADY_CONFIRMED
                                    : "excl_booking_commitments_no_overlap".equals(name)
                                            ? BookingError.BOOKING_TIME_CONFLICT
                                            : CommonError.DATABASE_CONFLICT;
                    AppException translated = new AppException(code);
                    translated.initCause(failure);
                    return translated;
                }
                if ("23505".equals(sql.getSQLState())) {
                    AppException translated = new AppException(CommonError.DATABASE_CONFLICT);
                    translated.initCause(failure);
                    return translated;
                }
                if (sql.getNextException() != null) queue.add(sql.getNextException());
            }
            if (error.getCause() != null) queue.add(error.getCause());
        }
        return failure;
    }
}
