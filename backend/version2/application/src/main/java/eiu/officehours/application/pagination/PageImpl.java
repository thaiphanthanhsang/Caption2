package eiu.officehours.application.pagination;

import java.util.*;
import java.util.function.Function;

public class PageImpl<T> implements Page<T> {
    private final List<T> content;
    private final Pageable page;
    private final long total;

    public PageImpl(List<T> content, Pageable page, long total) {
        this.content = List.copyOf(content);
        this.page = page;
        this.total = total;
    }

    public List<T> getContent() {
        return content;
    }

    public long getTotalElements() {
        return total;
    }

    public int getTotalPages() {
        return (int) ((total + page.getPageSize() - 1) / page.getPageSize());
    }

    public int getNumber() {
        return page.getPageNumber();
    }

    public int getSize() {
        return page.getPageSize();
    }

    public <R> Page<R> map(Function<? super T, ? extends R> convert) {
        List<R> result = new ArrayList<>();
        for (T t : content) result.add(convert.apply(t));
        return new PageImpl<>(result, page, total);
    }
}
