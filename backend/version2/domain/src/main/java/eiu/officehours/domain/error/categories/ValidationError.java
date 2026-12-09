package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum ValidationError implements ErrorCode {
    VALIDATION_FAILED(1101, "One or more fields are invalid.", FailureKind.INVALID_INPUT),
    MULTIPLE_ERRORS(1102, "Multiple independent checks failed.", FailureKind.INVALID_INPUT),
    FIELD_REQUIRED(1103, "This field is required.", FailureKind.INVALID_INPUT),
    FIELD_INVALID(1104, "This field is invalid.", FailureKind.INVALID_INPUT),
    MALFORMED_REQUEST(1105, "The request could not be read.", FailureKind.INVALID_INPUT);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
