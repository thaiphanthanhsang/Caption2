package eiu.officehours.domain.model;

import eiu.officehours.domain.enums.ExceptionType;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** Ngoại lệ BLOCK/ADD cho ngày cụ thể, khác với lịch khả dụng lặp mỗi tuần. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AvailabilityException {

    UUID id;

    User lecturer;

    LocalDate exceptionDate;

    ExceptionType type;

    // CẦN GIỮ: giờ lặp theo tuần không có timezone; JDBC 4.2 giữ nguyên LocalTime,
    // tránh java.sql.Time bị dịch theo timezone Windows khi Hibernate cấu hình UTC.

    LocalTime startTime;

    LocalTime endTime;

    String reason;

    String meetingUrl;

    @Builder.Default int capacity = 1;

    @Builder.Default Instant createdAt = Instant.now();
}
