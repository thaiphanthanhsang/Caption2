package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum CommonError implements ErrorCode {
    INTERNAL_ERROR(1001, "An unexpected error occurred.", FailureKind.UNEXPECTED),
    RESOURCE_NOT_FOUND(1002, "The requested resource was not found.", FailureKind.NOT_FOUND),
    METHOD_NOT_ALLOWED(
            1003, "This HTTP method is not supported.", FailureKind.UNSUPPORTED_OPERATION),
    DATABASE_CONFLICT(1004, "The request conflicts with existing data.", FailureKind.CONFLICT),
    UNSUPPORTED_MEDIA_TYPE(
            1005, "This media type is not supported.", FailureKind.UNSUPPORTED_FORMAT),
    NOT_ACCEPTABLE(
            1006,
            "The requested response format is not supported.",
            FailureKind.UNAVAILABLE_FORMAT);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
