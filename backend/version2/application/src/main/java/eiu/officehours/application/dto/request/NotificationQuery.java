package eiu.officehours.application.dto.request;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
public class NotificationQuery {
    @Min(0)
    @Max(1000000)
    private int page = 0;

    @Min(1)
    @Max(100)
    private int size = 20;

    private boolean unreadOnly = false;
    private Instant since;

    @Min(0)
    private Long after;
}
