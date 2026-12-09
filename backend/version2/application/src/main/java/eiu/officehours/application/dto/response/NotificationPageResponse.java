package eiu.officehours.application.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPageResponse {
    private List<NotificationResponse> content;
    private long totalElements;
    private int totalPages;
    private int page;
    private int size;
    private String cursor;
}
