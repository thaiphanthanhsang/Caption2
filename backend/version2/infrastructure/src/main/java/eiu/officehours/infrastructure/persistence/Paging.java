package eiu.officehours.infrastructure.persistence;

import eiu.officehours.application.pagination.*;

/** Chuyển kiểu phân trang tại boundary; application không import Spring Data. */
public final class Paging {
    private Paging() {}

    public static org.springframework.data.domain.Pageable to(Pageable page) {
        var orders =
                page.getSort().orders().stream()
                        .map(
                                order ->
                                        new org.springframework.data.domain.Sort.Order(
                                                org.springframework.data.domain.Sort.Direction
                                                        .valueOf(order.direction().name()),
                                                order.property()))
                        .toList();
        return org.springframework.data.domain.PageRequest.of(
                page.getPageNumber(),
                page.getPageSize(),
                org.springframework.data.domain.Sort.by(orders));
    }

    public static Pageable from(org.springframework.data.domain.Pageable page) {
        var orders =
                page.getSort().stream()
                        .map(
                                order ->
                                        new Sort.Order(
                                                Sort.Direction.valueOf(order.getDirection().name()),
                                                order.getProperty()))
                        .toList();
        return PageRequest.of(page.getPageNumber(), page.getPageSize(), new Sort(orders));
    }

    public static <T> Page<T> from(org.springframework.data.domain.Page<T> page) {
        return new PageImpl<>(page.getContent(), from(page.getPageable()), page.getTotalElements());
    }

    public static <T> Slice<T> from(org.springframework.data.domain.Slice<T> slice) {
        return new Slice<>() {
            public java.util.List<T> getContent() {
                return slice.getContent();
            }

            public boolean hasNext() {
                return slice.hasNext();
            }
        };
    }
}
