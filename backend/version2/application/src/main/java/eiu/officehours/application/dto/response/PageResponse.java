package eiu.officehours.application.dto.response;

import eiu.officehours.application.pagination.Page;

import lombok.*;

import java.util.List;

/** Dữ liệu trả về API, tách khỏi entity để kiểm soát các field được công khai. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {

    private List<T> content;

    private long totalElements;

    private int totalPages;

    private int page;

    private int size;

    public static <T> PageResponse<T> from(Page<T> source) {
        return new PageResponse<>(
                source.getContent(),
                source.getTotalElements(),
                source.getTotalPages(),
                source.getNumber(),
                source.getSize());
    }
}
