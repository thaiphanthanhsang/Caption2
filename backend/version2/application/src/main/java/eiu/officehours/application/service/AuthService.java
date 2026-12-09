package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.mapper.UserMapper;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.application.settings.JwtProperties;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.RefreshTokenReuseException;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/** Xử lý tài khoản và phiên đăng nhập; controller chỉ nhận request rồi gọi service này. */
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordHasher passwordEncoder;
    private final RandomTokenService randomTokenService;
    private final TokenIssuer tokenIssuer;
    private final JwtProperties jwtProperties;
    private final Clock clock;
    private final SessionRevocationService sessionRevocationService;
    private final LecturerProfileService lecturerProfileService;
    private final CurrentUserService currentUserService;
    private final NotificationQueueService notificationQueueService;
    private final UserMapper userMapper;

    private String dummyPasswordHash;

    // Spring gọi sau khi inject các dependency, tương tự vòng đời @PrePersist của JPA.
    // Hash giả giúp login bằng email không tồn tại vẫn phải chạy phép kiểm tra BCrypt.

    public void initializeDummyPasswordHash() {
        dummyPasswordHash = passwordEncoder.encode(randomTokenService.generateToken());
    }

    // CẦN GIỮ: user và lecturer profile phải cùng thành công hoặc cùng rollback.
    @UnitOfWork
    public AuthUserResponse register(RegisterRequest request) {
        String email = request.getEmail().strip().toLowerCase(Locale.ROOT);
        if (userRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new AppException(UserError.EMAIL_ALREADY_EXISTS);
        }

        User user =
                User.builder()
                        .email(email)
                        .fullName(request.getFullName().strip())
                        .role(UserRole.valueOf(request.getRole().name()))
                        .department(normalizeDepartment(request.getDepartment()))
                        .passwordHash(passwordEncoder.encode(request.getPassword()))
                        .createdAt(clock.instant())
                        .updatedAt(clock.instant())
                        .build();

        try {
            // flush để phát hiện email bị request khác đăng ký đồng thời trước khi trả response.
            userRepository.saveAndFlush(user);
        } catch (DuplicateValue exception) {
            // Transaction đã lỗi: chỉ ném lỗi để rollback, không truy vấn tiếp trong catch.
            throw new AppException(UserError.EMAIL_ALREADY_EXISTS);
        }

        if (user.getRole() == UserRole.LECTURER) {
            lecturerProfileService.createProfileIfMissing(user);
        }
        return userMapper.toAuthUserResponse(user);
    }

    @UnitOfWork
    public LoginResponse login(LoginRequest request) {
        Optional<UUID> userId = userRepository.findIdByEmailIgnoreCase(request.getEmail().strip());
        if (userId.isEmpty()) {
            matchesPassword(request.getPassword(), dummyPasswordHash);
            throw new AppException(AuthError.INVALID_CREDENTIALS);
        }

        // Chỉ lấy ID trước; đọc user sau khi khóa để không dùng dữ liệu mật khẩu/role cũ.
        User user =
                userRepository
                        .findLockedById(userId.get())
                        .orElseThrow(() -> new AppException(AuthError.INVALID_CREDENTIALS));
        boolean correctPassword = matchesPassword(request.getPassword(), user.getPasswordHash());
        if (!correctPassword || !user.isActive()) {
            // Cùng một thông báo để không tiết lộ email có tồn tại hay tài khoản bị khóa.
            throw new AppException(AuthError.INVALID_CREDENTIALS);
        }

        RefreshResponse tokens = createSession(user);
        return new LoginResponse(
                tokens.getAccessToken(),
                tokens.getRefreshToken(),
                tokens.getExpiresIn(),
                userMapper.toAuthUserResponse(user));
    }

    // CẦN GIỮ: thông thường RuntimeException sẽ rollback.
    // Riêng token bị dùng lại: phải COMMIT thao tác thu hồi mọi phiên rồi mới trả lỗi 401.
    @UnitOfWork(noRollbackFor = RefreshTokenReuseException.class)
    public RefreshResponse refresh(RefreshRequest request) {
        String tokenHash = randomTokenService.hashToken(request.getRefreshToken());
        UUID userId =
                refreshTokenRepository
                        .findOwnerByHash(tokenHash)
                        .orElseThrow(
                                () -> new AppException(RefreshTokenError.INVALID_REFRESH_TOKEN));
        User user =
                userRepository
                        .findLockedById(userId)
                        .orElseThrow(
                                () -> new AppException(RefreshTokenError.INVALID_REFRESH_TOKEN));
        RefreshToken refreshToken =
                refreshTokenRepository
                        .findByTokenHash(tokenHash)
                        .orElseThrow(
                                () -> new AppException(RefreshTokenError.INVALID_REFRESH_TOKEN));

        boolean expired = !refreshToken.getExpiresAt().isAfter(clock.instant());
        if (!user.isActive() || expired) {
            throw new AppException(RefreshTokenError.INVALID_REFRESH_TOKEN);
        }
        if (refreshToken.getRevokedAt() != null) {
            sessionRevocationService.revokeAllSessions(user, false);
            throw new RefreshTokenReuseException();
        }

        refreshToken.setRevokedAt(clock.instant());
        refreshTokenRepository.save(refreshToken);
        return createSession(user);
    }

    @UnitOfWork
    public void logout(AccessIdentity jwt) {
        User user = currentUserService.lock(jwt);
        sessionRevocationService.revokeAllSessions(user, false);
    }

    @UnitOfWork
    public void forgotPassword(ForgotPasswordRequest request) {
        Optional<UUID> userId = userRepository.findIdByEmailIgnoreCase(request.getEmail().strip());
        if (userId.isEmpty()) {
            return;
        }
        User user = userRepository.findLockedById(userId.get()).orElseThrow();
        if (!user.isActive()) {
            return;
        }

        passwordResetTokenRepository.invalidateAll(user.getId(), clock.instant());
        // Token hash và job cùng transaction; không queue raw token trong RAM/DB.
        notificationQueueService.passwordReset(
                user, clock.instant().plus(jwtProperties.getResetTtl()));
    }

    @UnitOfWork
    public void resetPassword(ResetPasswordRequest request) {
        String tokenHash = randomTokenService.hashToken(request.getToken());
        UUID userId =
                passwordResetTokenRepository
                        .findOwnerByHash(tokenHash)
                        .orElseThrow(
                                () -> new AppException(PasswordResetError.INVALID_RESET_TOKEN));
        User user =
                userRepository
                        .findLockedById(userId)
                        .orElseThrow(
                                () -> new AppException(PasswordResetError.INVALID_RESET_TOKEN));
        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findByTokenHash(tokenHash)
                        .orElseThrow(
                                () -> new AppException(PasswordResetError.INVALID_RESET_TOKEN));

        boolean alreadyUsed = resetToken.getUsedAt() != null;
        boolean expired = !resetToken.getExpiresAt().isAfter(clock.instant());
        if (!user.isActive() || alreadyUsed || expired) {
            throw new AppException(PasswordResetError.INVALID_RESET_TOKEN);
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        resetToken.setUsedAt(clock.instant());
        passwordResetTokenRepository.save(resetToken);
        sessionRevocationService.revokeAllSessions(user, true);
    }

    @UnitOfWork
    public void changePassword(AccessIdentity jwt, ChangePasswordRequest request) {
        User user = currentUserService.lock(jwt);
        if (!matchesPassword(request.getOldPassword(), user.getPasswordHash())) {
            throw new AppException(PasswordResetError.INVALID_OLD_PASSWORD);
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        sessionRevocationService.revokeAllSessions(user, true);
    }

    private RefreshResponse createSession(User user) {
        String rawRefreshToken = randomTokenService.generateToken();
        RefreshToken refreshToken =
                RefreshToken.builder()
                        .user(user)
                        .tokenHash(randomTokenService.hashToken(rawRefreshToken))
                        .createdAt(clock.instant())
                        .expiresAt(clock.instant().plus(jwtProperties.getRefreshTtl()))
                        .build();
        refreshTokenRepository.save(refreshToken);

        // CẦN GIỮ: ver cho phép server từ chối JWT cũ ngay sau logout/đổi mật khẩu.
        // Clock và Instant giúp các mốc thời gian được tính theo UTC và kiểm thử được.
        String accessToken =
                tokenIssuer.issue(
                        user.getId(),
                        user.getRole().name(),
                        user.getAuthVersion(),
                        clock.instant(),
                        clock.instant().plus(jwtProperties.getAccessTtl()));
        return new RefreshResponse(
                accessToken, rawRefreshToken, jwtProperties.getAccessTtl().toSeconds());
    }

    private boolean matchesPassword(String rawPassword, String passwordHash) {
        try {
            return passwordEncoder.matches(rawPassword, passwordHash);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private String normalizeDepartment(String department) {
        if (department == null || department.isBlank()) {
            return null;
        }
        return department.strip();
    }
}
