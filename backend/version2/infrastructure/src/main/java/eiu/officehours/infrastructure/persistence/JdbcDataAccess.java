package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.port.DataAccess;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

/** CẦN GIỮ: chỉ thực thi tên operation có trong catalog, không nhận SQL từ HTTP/application. */
public final class JdbcDataAccess implements DataAccess {
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate named;

    public JdbcDataAccess(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.named = new NamedParameterJdbcTemplate(jdbc);
    }

    public DataAccess named() {
        return this;
    }

    private Object value(Object input) {
        return input instanceof Instant instant ? Timestamp.from(instant) : input;
    }

    private Object[] args(Object[] args) {
        return Arrays.stream(args).map(this::value).toArray();
    }

    private Map<String, ?> args(Map<String, ?> input) {
        Map<String, Object> result = new HashMap<>();
        input.forEach((key, value) -> result.put(key, value(value)));
        return result;
    }

    public void execute(String op) {
        jdbc.execute(QueryCatalog.sql(op));
    }

    public int update(String op, Object... params) {
        return jdbc.update(QueryCatalog.sql(op), args(params));
    }

    public int update(String op, Map<String, ?> params) {
        return named.update(QueryCatalog.sql(op), args(params));
    }

    public <T> T queryForObject(String op, Class<T> type, Object... params) {
        return jdbc.queryForObject(QueryCatalog.sql(op), type, args(params));
    }

    public <T> T queryForObject(String op, Map<String, ?> params, Class<T> type) {
        return named.queryForObject(QueryCatalog.sql(op), args(params), type);
    }

    public Map<String, Object> queryForMap(String op, Map<String, ?> params) {
        return named.queryForMap(QueryCatalog.sql(op), args(params));
    }

    public List<Map<String, Object>> queryForList(String op, Object... params) {
        return jdbc.queryForList(QueryCatalog.sql(op), args(params));
    }

    public List<Map<String, Object>> queryForList(String op, Map<String, ?> params) {
        return named.queryForList(QueryCatalog.sql(op), args(params));
    }

    public <T> List<T> queryForList(String op, Map<String, ?> params, Class<T> type) {
        return named.queryForList(QueryCatalog.sql(op), args(params), type);
    }

    public <T> List<T> query(String op, Mapper<T> mapper, Object... params) {
        return jdbc.query(
                QueryCatalog.sql(op),
                (row, index) -> mapper.map(new JdbcRow(row), index),
                args(params));
    }

    public <T> List<T> query(String op, Map<String, ?> params, Mapper<T> mapper) {
        return named.query(
                QueryCatalog.sql(op),
                args(params),
                (row, index) -> mapper.map(new JdbcRow(row), index));
    }

    public void query(String op, Map<String, ?> params, Consumer consumer) {
        named.query(
                QueryCatalog.sql(op),
                args(params),
                (org.springframework.jdbc.core.RowCallbackHandler)
                        row -> consumer.accept(new JdbcRow(row)));
    }

    public void query(String op, Consumer consumer, Object... params) {
        jdbc.query(
                QueryCatalog.sql(op),
                (org.springframework.jdbc.core.RowCallbackHandler)
                        row -> consumer.accept(new JdbcRow(row)),
                args(params));
    }
}
