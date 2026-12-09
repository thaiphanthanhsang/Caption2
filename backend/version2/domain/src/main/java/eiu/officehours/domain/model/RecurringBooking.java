package eiu.officehours.domain.model;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;

/** Thông tin chuỗi hẹn lặp; mỗi lần hẹn cụ thể vẫn có Booking riêng. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RecurringBooking {

    UUID id;

    User student;

    User lecturer;

    Semester semester;

    // CẦN GIỮ: field Java là Integer nhưng cột PostgreSQL là SMALLINT.

    Integer dayOfWeek;

    // CẦN GIỮ: giờ lặp theo tuần không có timezone; JDBC 4.2 giữ nguyên LocalTime,
    // tránh java.sql.Time bị dịch theo timezone Windows khi Hibernate cấu hình UTC.

    LocalTime startTime;

    LocalTime endTime;

    @Builder.Default String skippedDates = "[]";

    @Builder.Default boolean isCancelled = false;

    @Builder.Default Instant createdAt = Instant.now();
}
