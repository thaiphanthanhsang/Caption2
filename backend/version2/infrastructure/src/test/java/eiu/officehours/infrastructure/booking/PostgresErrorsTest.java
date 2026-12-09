package eiu.officehours.infrastructure.booking;

import static org.junit.jupiter.api.Assertions.*;

import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;

import org.junit.jupiter.api.Test;
import org.postgresql.util.*;

import java.sql.*;

class PostgresErrorsTest {
    @Test
    void readsStructuredConstraintWithoutDependingOnMessageLanguage() {
        PSQLException sql =
                new PSQLException(
                        new ServerErrorMessage(
                                "SERROR\0C23P01\0Mmessage in any"
                                        + " language\0nexcl_booking_commitments_no_overlap\0\0"));
        RuntimeException result = new PostgresErrors().translate(new RuntimeException(sql));
        assertInstanceOf(AppException.class, result);
        assertEquals(BookingError.BOOKING_TIME_CONFLICT, ((AppException) result).getErrorCode());
    }

    @Test
    void walksJdbcNextExceptionChains() {
        SQLException batch = new SQLException("batch", "00000");
        batch.setNextException(new SQLException("hidden diagnostics", "23P01"));
        assertEquals(
                CommonError.DATABASE_CONFLICT,
                ((AppException) new PostgresErrors().translate(new RuntimeException(batch)))
                        .getErrorCode());
    }

    @Test
    void connectionFailuresAreNotReportedAsConflicts() {
        RuntimeException error = new RuntimeException(new SQLException("offline", "08006"));
        assertSame(error, new PostgresErrors().translate(error));
    }
}
