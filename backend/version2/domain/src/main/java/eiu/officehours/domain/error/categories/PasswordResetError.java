package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum PasswordResetError implements ErrorCode {
    INVALID_RESET_TOKEN(
            3201,
            "The password reset token is invalid, expired or already used.",
            FailureKind.INVALID_INPUT),
    INVALID_OLD_PASSWORD(3202, "The current password is incorrect.", FailureKind.INVALID_INPUT);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
