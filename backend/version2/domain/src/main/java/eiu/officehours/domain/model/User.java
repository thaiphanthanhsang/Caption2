package eiu.officehours.domain.model;

import eiu.officehours.domain.enums.UserRole;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.UUID;

/** Tài khoản dùng chung ba vai trò. Trả DTO ra API để không lộ passwordHash. */
// Dùng @Getter/@Setter thay @Data cho entity có quan hệ: tránh equals/toString tải thêm quan hệ.

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class User {

    UUID id;

    // PostgreSQL CITEXT + UNIQUE: không thể đăng ký hai email chỉ khác chữ hoa/thường.

    String email;

    String passwordHash;

    String fullName;

    // CẦN GIỮ: database dùng kiểu enum riêng, không phải VARCHAR thông thường.

    UserRole role;

    String department;

    // CẦN GIỮ: ánh xạ JSONB của PostgreSQL, không đổi thành cột VARCHAR.

    @Builder.Default NotificationPreferences notificationPrefs = NotificationPreferences.defaults();

    @Builder.Default boolean isActive = true;

    // CẦN GIỮ: tăng số này để vô hiệu hóa JWT cũ ngay khi logout/đổi mật khẩu/đổi role.
    // Đây là phiên bản xác thực, không phải @Version dùng cho optimistic locking của JPA.

    @Builder.Default long authVersion = 0;

    @Builder.Default Instant createdAt = Instant.now();

    @Builder.Default Instant updatedAt = Instant.now();
}
