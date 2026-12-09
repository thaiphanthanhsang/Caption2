package eiu.officehours.domain.model;

import eiu.officehours.domain.enums.ScheduleLocationType;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalTime;
import java.util.UUID;

/** Một dòng thời khóa biểu lặp theo tuần trong học kỳ, không phải một slot hẹn. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ScheduleEntry {

    UUID id;

    User user;

    Semester semester;

    String title;

    String subjectCode;

    String subjectName;

    String groupCode;

    // CẦN GIỮ: field Java là Integer nhưng cột PostgreSQL là SMALLINT.

    Integer dayOfWeek;

    String dateLabel;

    // CẦN GIỮ: giờ lặp theo tuần không có timezone; JDBC 4.2 giữ nguyên LocalTime,
    // tránh java.sql.Time bị dịch theo timezone Windows khi Hibernate cấu hình UTC.

    LocalTime startTime;

    LocalTime endTime;

    String room;

    @Builder.Default ScheduleLocationType locationType = ScheduleLocationType.ROOM;

    String lecturerName;

    String colorHue;

    String notes;

    @Builder.Default String source = "AAO_IMPORT";

    ScheduleImport importBatch;
}
