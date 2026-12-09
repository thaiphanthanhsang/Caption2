package eiu.officehours.application.port;

import java.time.Instant;

/** Projection của query; không đưa java.sql.ResultSet qua boundary. */
public interface Row {
    Object getObject(String key);

    Object getObject(int key);

    <T> T getObject(String key, Class<T> type);

    <T> T getObject(int key, Class<T> type);

    String getString(String key);

    String getString(int key);

    int getInt(String key);

    int getInt(int key);

    long getLong(String key);

    long getLong(int key);

    double getDouble(String key);

    double getDouble(int key);

    boolean getBoolean(String key);

    Instant getInstant(String key);

    java.math.BigDecimal getBigDecimal(String key);
}
