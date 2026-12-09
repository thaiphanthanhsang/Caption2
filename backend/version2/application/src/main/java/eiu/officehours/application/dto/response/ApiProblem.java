package eiu.officehours.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.*;

import java.time.Instant;
import java.util.Map;

/** Dữ liệu trả về API, tách khỏi entity để kiểm soát các field được công khai. */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiProblem {
    private int status;

    private int code;

    private String error;

    private String message;

    private String path;

    private Instant timestamp;

    private Map<String, ?> details;
}
