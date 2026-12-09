package eiu.officehours.domain.model;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.UUID;

/** Chỉ lưu HASH của token đặt lại mật khẩu; token gốc chỉ xuất hiện trong link email. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PasswordResetToken {

    UUID id;

    User user;

    String tokenHash;

    Instant expiresAt;

    Instant usedAt;

    @Builder.Default Instant createdAt = Instant.now();
}
