package eiu.officehours.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import eiu.officehours.domain.error.ErrorCode;

import lombok.*;

/** Dữ liệu trả về API, tách khỏi entity để kiểm soát các field được công khai. */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidationItem {
    private String field;

    private int code;

    private String error;

    private String message;

    private Integer rowIndex;

    public static ValidationItem field(String field, ErrorCode code, String message) {
        return new ValidationItem(field, code.getCode(), code.getError(), message, null);
    }
}
