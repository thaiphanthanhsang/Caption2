package eiu.officehours.application.pagination;

public interface Pageable {
    int getPageNumber();

    int getPageSize();

    long getOffset();

    Sort getSort();
}
