package eiu.officehours.application.pagination;

import java.util.*;

public interface Slice<T> extends Iterable<T> {
    List<T> getContent();

    boolean hasNext();

    default Iterator<T> iterator() {
        return getContent().iterator();
    }

    default boolean isEmpty() {
        return getContent().isEmpty();
    }
}
