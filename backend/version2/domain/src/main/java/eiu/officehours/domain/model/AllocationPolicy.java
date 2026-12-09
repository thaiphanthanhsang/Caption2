package eiu.officehours.domain.model;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.UUID;

/** Cấu hình thuật toán phân bổ; JSON giữ tham số riêng của từng policy. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AllocationPolicy {

    UUID id;

    String name;

    // CẦN GIỮ: ánh xạ JSONB của PostgreSQL, không đổi thành cột VARCHAR.

    String config;

    @Builder.Default boolean isActive = false;

    @Builder.Default long version = 1;
}
