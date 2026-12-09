package eiu.officehours.domain.model;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** Quy tắc giờ rảnh theo tuần trong học kỳ; giờ ở đây là giờ địa phương của trường. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AvailabilityRule {

    UUID id;

    User lecturer;

    Semester semester;

    // CẦN GIỮ: field Java là Integer nhưng cột PostgreSQL là SMALLINT.

    Integer dayOfWeek;

    // CẦN GIỮ: giờ lặp theo tuần không có timezone; JDBC 4.2 giữ nguyên LocalTime,
    // tránh java.sql.Time bị dịch theo timezone Windows khi Hibernate cấu hình UTC.

    LocalTime startTime;

    LocalTime endTime;

    Integer slotMinutes;

    LocalDate effectiveFrom;

    LocalDate effectiveTo;

    String meetingUrl;

    @Builder.Default int capacity = 1;

    @Builder.Default Instant createdAt = Instant.now();
}
