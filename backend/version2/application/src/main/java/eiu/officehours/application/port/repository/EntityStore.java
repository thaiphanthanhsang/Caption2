package eiu.officehours.application.port.repository;

import eiu.officehours.application.pagination.*;

import java.util.*;

/** Persistence port; adapter giữ entity identity/lazy lifecycle trong UnitOfWork. */
public interface EntityStore<T, ID> {
    Optional<T> findById(ID id);

    List<T> findAll();

    List<T> findAllById(Iterable<ID> ids);

    Page<T> findAll(Pageable page);

    boolean existsById(ID id);

    long count();

    <S extends T> S save(S entity);

    <S extends T> S saveAndFlush(S entity);

    <S extends T> List<S> saveAll(Iterable<S> entities);

    void delete(T entity);

    void deleteById(ID id);

    void deleteAll();

    void deleteAll(Iterable<? extends T> entities);

    void flush();

    default T getReferenceById(ID id) {
        return findById(id).orElseThrow();
    }

    default void deleteAllById(Iterable<ID> ids) {
        for (ID id : ids) deleteById(id);
    }

    default <S extends T> List<S> saveAllAndFlush(Iterable<S> entities) {
        List<S> saved = saveAll(entities);
        flush();
        return saved;
    }
}
