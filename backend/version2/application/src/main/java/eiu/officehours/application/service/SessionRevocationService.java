package eiu.officehours.application.service;

import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.model.User;

import lombok.RequiredArgsConstructor;

import java.time.Clock;

/** Thu hồi các phiên của một user, dùng chung cho logout/đổi mật khẩu/khóa tài khoản. */
@RequiredArgsConstructor
public class SessionRevocationService {
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    // CẦN GIỮ: caller phải mở @UnitOfWork và khóa user trước khi gọi.
    public void revokeAllSessions(User user, boolean invalidateResetTokens) {
        // authVersion là phiên bản đăng nhập, không phải @Version chống ghi đè entity.
        // JWT cũ giữ version cũ nên bị từ chối dù exp của nó chưa hết hạn.
        user.setAuthVersion(Math.addExact(user.getAuthVersion(), 1));
        user.setUpdatedAt(clock.instant());
        refreshTokenRepository.revokeAll(user.getId(), clock.instant());
        if (invalidateResetTokens) {
            passwordResetTokenRepository.invalidateAll(user.getId(), clock.instant());
        }
        userRepository.save(user);
    }
}
