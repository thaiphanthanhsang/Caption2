package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.AdminUserUpdateRequest;
import eiu.officehours.application.dto.request.UserUpdateRequest;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.mapper.UserMapper;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.UserRepository;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.NotificationPreferences;
import eiu.officehours.domain.model.User;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.util.*;

/** Nghiệp vụ profile và quản lý user; tất cả quyền sửa role nằm ở server. */
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;
    private final SessionRevocationService sessionRevocationService;
    private final LecturerProfileService lecturerProfileService;
    private final DataAccess jdbcTemplate;
    private final Clock clock;
    private final UserMapper userMapper;

    @UnitOfWork(readOnly = true)
    public UserProfileResponse getMyProfile(AccessIdentity jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        User user =
                userRepository
                        .findById(userId)
                        .orElseThrow(() -> new AppException(AuthError.UNAUTHENTICATED));
        if (!AccountIdentity.matches(user, jwt)) {
            throw new AppException(AuthError.UNAUTHENTICATED);
        }
        return userMapper.toUserProfileResponse(user);
    }

    @UnitOfWork
    public UserProfileResponse updateMyProfile(AccessIdentity jwt, UserUpdateRequest request) {
        User user = currentUserService.lock(jwt);
        if (request.getFullName() != null) {
            user.setFullName(request.getFullName().strip());
        }
        if (request.isDepartmentPresent()) {
            user.setDepartment(normalizeDepartment(request.getDepartment()));
        }
        if (request.getNotificationPrefs() != null) {
            mergeNotificationPreferences(user, request.getNotificationPrefs());
        }

        user.setUpdatedAt(clock.instant());
        userRepository.save(user);
        return userMapper.toUserProfileResponse(user);
    }

    // Dùng JPQL ở repository thay cho Criteria/Specification để luồng lọc dễ theo dõi.
    @UnitOfWork(readOnly = true)
    public PageResponse<AdminUserResponse> getUsers(
            String keyword, UserRole role, String department, Boolean active, Pageable pageable) {
        String searchPattern = createSearchPattern(keyword);
        String roleName = null;
        if (role != null) {
            roleName = role.name();
        }
        Pageable safePageable = createPageable(pageable);
        Page<User> users =
                userRepository.searchUsers(
                        searchPattern,
                        roleName,
                        normalizeDepartment(department),
                        active,
                        safePageable);

        // Chỉ lặp trong trang kết quả hiện tại, không tải toàn bộ bảng user về Java.
        List<AdminUserResponse> responses = new ArrayList<>();
        for (User user : users.getContent()) {
            responses.add(userMapper.toAdminUserResponse(user));
        }
        return new PageResponse<>(
                responses,
                users.getTotalElements(),
                users.getTotalPages(),
                users.getNumber(),
                users.getSize());
    }

    @UnitOfWork(readOnly = true)
    public AdminUserResponse getUserById(UUID id) {
        User user = findUser(id);
        return userMapper.toAdminUserResponse(user);
    }

    @UnitOfWork
    public AdminUserResponse updateUser(
            AccessIdentity jwt, UUID id, AdminUserUpdateRequest request) {
        lockAdminChanges(jwt);
        User user =
                userRepository
                        .findLockedById(id)
                        .orElseThrow(() -> new AppException(UserError.USER_NOT_FOUND));

        if (request.getRole() != null && request.getRole() != user.getRole()) {
            checkLastActiveAdmin(user);
            if (userRepository.hasRoleDependencies(id)) {
                throw new AppException(UserError.ROLE_HAS_DEPENDENCIES);
            }
            if (user.getRole() == UserRole.LECTURER) {
                lecturerProfileService.deleteProfileIfExists(user);
            }

            user.setRole(request.getRole());
            if (user.getRole() == UserRole.LECTURER) {
                lecturerProfileService.createProfileIfMissing(user);
            }
            sessionRevocationService.revokeAllSessions(user, true);
        }
        if (request.isDepartmentPresent()) {
            user.setDepartment(normalizeDepartment(request.getDepartment()));
        }

        user.setUpdatedAt(clock.instant());
        userRepository.save(user);
        return userMapper.toAdminUserResponse(user);
    }

    @UnitOfWork
    public void deactivateUser(AccessIdentity jwt, UUID id) {
        lockAdminChanges(jwt);
        User user =
                userRepository
                        .findLockedById(id)
                        .orElseThrow(() -> new AppException(UserError.USER_NOT_FOUND));
        if (!user.isActive()) {
            return;
        }
        checkLastActiveAdmin(user);
        user.setActive(false);
        sessionRevocationService.revokeAllSessions(user, true);
    }

    private void mergeNotificationPreferences(User user, Map<String, Boolean> changes) {
        NotificationPreferences preferences = user.getNotificationPrefs();
        // Chỉ sửa key client gửi lên, các lựa chọn khác giữ nguyên.
        if (changes.containsKey("bookingConfirmed")) {
            preferences.setBookingConfirmed(changes.get("bookingConfirmed"));
        }
        if (changes.containsKey("bookingDeclined")) {
            preferences.setBookingDeclined(changes.get("bookingDeclined"));
        }
        if (changes.containsKey("waitlistOffer")) {
            preferences.setWaitlistOffer(changes.get("waitlistOffer"));
        }
        if (changes.containsKey("reminders")) {
            preferences.setReminders(changes.get("reminders"));
        }
    }

    private Pageable createPageable(Pageable pageable) {
        Set<String> allowedFields =
                Set.of("id", "fullName", "email", "role", "department", "active", "createdAt");
        List<Sort.Order> orders = new ArrayList<>();
        boolean containsId = false;
        for (Sort.Order order : pageable.getSort()) {
            String field = order.getProperty();
            if (!allowedFields.contains(field)) {
                ValidationItem error =
                        ValidationItem.field(
                                "sort", ValidationError.FIELD_INVALID, "Unsupported sort field");
                throw new AppException(
                        ValidationError.VALIDATION_FAILED, Map.of("errors", List.of(error)));
            }
            if (field.equals("id")) {
                containsId = true;
            }
            if (field.equals("active")) {
                field = "isActive"; // Tên JSON khác tên field JPA.
            }
            orders.add(new Sort.Order(order.getDirection(), field));
        }
        if (orders.isEmpty()) {
            orders.add(Sort.Order.asc("fullName"));
        }
        if (!containsId) {
            orders.add(Sort.Order.asc("id")); // Kết quả phân trang có thứ tự ổn định khi trùng tên.
        }
        return PageRequest.of(
                pageable.getPageNumber(), Math.min(pageable.getPageSize(), 100), Sort.by(orders));
    }

    private String createSearchPattern(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String escapedKeyword =
                keyword.strip()
                        .toLowerCase(Locale.ROOT)
                        .replace("\\", "\\\\")
                        .replace("%", "\\%")
                        .replace("_", "\\_");
        return "%" + escapedKeyword + "%";
    }

    private void lockAdminChanges(AccessIdentity jwt) {
        // CẦN GIỮ: khóa chung trong PostgreSQL để hai admin không cùng xóa/hạ role
        // của nhau và vô tình khiến hệ thống không còn admin. Khóa tự nhả khi commit.
        // Không dùng synchronized: nhiều instance backend không dùng chung khóa Java.
        jdbcTemplate.execute("UserService.lockAdminChanges.1");
        User administrator = currentUserService.lock(jwt);
        if (administrator.getRole() != UserRole.ADMIN) {
            throw new AppException(AuthError.ACCESS_DENIED);
        }
    }

    private void checkLastActiveAdmin(User user) {
        if (user.isActive()
                && user.getRole() == UserRole.ADMIN
                && userRepository.countByRoleAndIsActiveTrue(UserRole.ADMIN) <= 1) {
            throw new AppException(UserError.LAST_ACTIVE_ADMIN);
        }
    }

    private User findUser(UUID id) {
        return userRepository
                .findById(id)
                .orElseThrow(() -> new AppException(UserError.USER_NOT_FOUND));
    }

    private String normalizeDepartment(String department) {
        if (department == null || department.isBlank()) {
            return null;
        }
        return department.strip();
    }
}
