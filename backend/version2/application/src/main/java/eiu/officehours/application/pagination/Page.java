package eiu.officehours.application.pagination;

import java.util.*;
import java.util.function.Function;

public interface Page<T> extends Iterable<T> {
    List<T> getContent();

    long getTotalElements();

    int getTotalPages();

    int getNumber();

    int getSize();

    <R> Page<R> map(Function<? super T, ? extends R> convert);

    default Iterator<T> iterator() {
        return getContent().iterator();
    }

    default boolean isEmpty() {
        return getContent().isEmpty();
    }
}
