package eiu.officehours.domain.model;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.UUID;

/** Thông báo của một user; payload JSON lưu dữ liệu bổ sung tùy loại thông báo. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Notification {

    UUID id;

    Long sequenceNo;

    String dedupKey;

    User user;

    String type;

    // CẦN GIỮ: ánh xạ JSONB của PostgreSQL, không đổi thành cột VARCHAR.

    String payload;

    Instant readAt;

    @Builder.Default Instant createdAt = Instant.now();
}
