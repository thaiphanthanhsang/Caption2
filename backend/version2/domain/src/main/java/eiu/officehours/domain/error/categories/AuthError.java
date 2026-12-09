package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum AuthError implements ErrorCode {
    UNAUTHENTICATED(3001, "Authentication is required.", FailureKind.UNAUTHENTICATED),
    INVALID_CREDENTIALS(3002, "Email or password is incorrect.", FailureKind.UNAUTHENTICATED),
    ACCESS_DENIED(
            3003, "You do not have permission to perform this action.", FailureKind.FORBIDDEN);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
