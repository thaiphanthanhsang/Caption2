package eiu.officehours.application.service;

import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.UserRepository;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.AuthError;
import eiu.officehours.domain.model.User;

import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Đọc danh tính từ JWT đã xác thực; không lấy userId do client tự khai trong body. */
@RequiredArgsConstructor
public class CurrentUserService {
    private final UserRepository userRepository;

    // CẦN GIỮ: gọi từ một @UnitOfWork đang mở. Kiểm lại quyền SAU khi giữ khóa,
    // vì user có thể vừa bị admin khóa trong lúc request này đang chờ.
    public User lock(AccessIdentity jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        User user =
                userRepository
                        .findLockedById(userId)
                        .orElseThrow(() -> new AppException(AuthError.UNAUTHENTICATED));
        if (!AccountIdentity.matches(user, jwt)) {
            throw new AppException(AuthError.UNAUTHENTICATED);
        }
        return user;
    }
}
