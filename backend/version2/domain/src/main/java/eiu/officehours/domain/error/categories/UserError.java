package eiu.officehours.domain.error.categories;

import eiu.officehours.domain.error.ErrorCode;
import eiu.officehours.domain.error.FailureKind;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Nhóm lỗi riêng; giữ ổn định code/name vì frontend dùng chúng để xử lý thông báo. */
@Getter
@RequiredArgsConstructor
public enum UserError implements ErrorCode {
    USER_NOT_FOUND(4001, "The user was not found.", FailureKind.NOT_FOUND),
    EMAIL_ALREADY_EXISTS(4002, "This email is already registered.", FailureKind.CONFLICT),
    USER_INACTIVE(4003, "This account is inactive.", FailureKind.FORBIDDEN),
    LAST_ACTIVE_ADMIN(
            4004,
            "The last active administrator cannot be removed or demoted.",
            FailureKind.CONFLICT),
    ROLE_HAS_DEPENDENCIES(
            4005,
            "This user's scheduling history prevents changing their role.",
            FailureKind.CONFLICT);

    private final int code;
    private final String message;
    private final FailureKind kind;

    @Override
    public String getError() {
        return name();
    }
}
