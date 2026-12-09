package eiu.officehours.application.pagination;

public record PageRequest(int page, int size, Sort sort) implements Pageable {
    public PageRequest {
        if (page < 0 || size < 1) throw new IllegalArgumentException("Invalid page");
    }

    public static PageRequest of(int page, int size, Sort sort) {
        return new PageRequest(page, size, sort);
    }

    public static PageRequest of(int page, int size) {
        return of(page, size, Sort.unsorted());
    }

    public int getPageNumber() {
        return page;
    }

    public int getPageSize() {
        return size;
    }

    public long getOffset() {
        return (long) page * size;
    }

    public Sort getSort() {
        return sort;
    }
}
