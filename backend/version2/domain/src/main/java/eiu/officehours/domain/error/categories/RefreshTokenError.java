package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum RefreshTokenError implements ErrorCode {
    INVALID_REFRESH_TOKEN(
            3101, "The refresh token is invalid or expired.", FailureKind.UNAUTHENTICATED),
    REFRESH_TOKEN_REUSED(
            3102,
            "The session has been revoked. Please sign in again.",
            FailureKind.UNAUTHENTICATED);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
