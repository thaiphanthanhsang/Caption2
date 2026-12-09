package eiu.officehours.domain.error;

import eiu.officehours.domain.error.categories.RefreshTokenError;

/** Phân biệt lỗi dùng lại refresh token để vẫn commit việc thu hồi phiên dù trả HTTP 401. */
public class RefreshTokenReuseException extends AppException {
    public RefreshTokenReuseException() {
        super(RefreshTokenError.REFRESH_TOKEN_REUSED);
    }
}
