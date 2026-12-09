package eiu.officehours.application.port;

import java.util.*;

/** Named operations only. SQL và JDBC nằm trong Infrastructure/query catalog. */
public interface DataAccess {
    @FunctionalInterface
    interface Mapper<T> {
        T map(Row row, int index);
    }

    @FunctionalInterface
    interface Consumer {
        void accept(Row row);
    }

    DataAccess named();

    void execute(String operation);

    int update(String operation, Object... args);

    int update(String operation, Map<String, ?> args);

    <T> T queryForObject(String operation, Class<T> type, Object... args);

    <T> T queryForObject(String operation, Map<String, ?> args, Class<T> type);

    Map<String, Object> queryForMap(String operation, Map<String, ?> args);

    List<Map<String, Object>> queryForList(String operation, Object... args);

    List<Map<String, Object>> queryForList(String operation, Map<String, ?> args);

    <T> List<T> queryForList(String operation, Map<String, ?> args, Class<T> type);

    <T> List<T> query(String operation, Mapper<T> mapper, Object... args);

    <T> List<T> query(String operation, Map<String, ?> args, Mapper<T> mapper);

    void query(String operation, Map<String, ?> args, Consumer consumer);

    void query(String operation, Consumer consumer, Object... args);
}
