package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.Row;

import org.springframework.dao.DataRetrievalFailureException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;

/** ResultSet chỉ tồn tại trong adapter và trong thời gian xử lý một dòng. */
final class JdbcRow implements Row {
    private final ResultSet row;

    JdbcRow(ResultSet row) {
        this.row = row;
    }

    @FunctionalInterface
    private interface Read<T> {
        T get() throws SQLException;
    }

    private <T> T read(Read<T> action) {
        try {
            return action.get();
        } catch (SQLException failure) {
            throw new DataRetrievalFailureException("Cannot read query projection", failure);
        }
    }

    public Object getObject(String key) {
        return read(() -> row.getObject(key));
    }

    public Object getObject(int key) {
        return read(() -> row.getObject(key));
    }

    public <T> T getObject(String key, Class<T> type) {
        return read(() -> row.getObject(key, type));
    }

    public <T> T getObject(int key, Class<T> type) {
        return read(() -> row.getObject(key, type));
    }

    public String getString(String key) {
        return read(() -> row.getString(key));
    }

    public String getString(int key) {
        return read(() -> row.getString(key));
    }

    public int getInt(String key) {
        return read(() -> row.getInt(key));
    }

    public int getInt(int key) {
        return read(() -> row.getInt(key));
    }

    public long getLong(String key) {
        return read(() -> row.getLong(key));
    }

    public long getLong(int key) {
        return read(() -> row.getLong(key));
    }

    public double getDouble(String key) {
        return read(() -> row.getDouble(key));
    }

    public java.math.BigDecimal getBigDecimal(String key) {
        return read(() -> row.getBigDecimal(key));
    }

    public double getDouble(int key) {
        return read(() -> row.getDouble(key));
    }

    public boolean getBoolean(String key) {
        return read(() -> row.getBoolean(key));
    }

    public Instant getInstant(String key) {
        return read(
                () -> {
                    var value = row.getTimestamp(key);
                    return value == null ? null : value.toInstant();
                });
    }
}
