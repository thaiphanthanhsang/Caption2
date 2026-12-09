package eiu.officehours.domain.model;

import eiu.officehours.domain.enums.ImportMode;
import eiu.officehours.domain.enums.ImportStatus;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Lịch sử import theo lô: nguồn file, chế độ và số dòng xử lý. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ScheduleImport {

    UUID id;

    Semester semester;

    User uploadedBy;

    User targetUser;

    // CẦN GIỮ: danh sách nằm trong một cột text[], không phải bảng quan hệ phụ.

    @Builder.Default List<String> sourceFiles = new java.util.ArrayList<>();

    @Builder.Default ImportMode mode = ImportMode.REPLACE;

    @Builder.Default ImportStatus status = ImportStatus.COMPLETED;

    @Builder.Default Integer rowsProcessed = 0;

    @Builder.Default Integer rowsAdded = 0;

    @Builder.Default Integer rowsReplaced = 0;

    @Builder.Default Integer rowsFailed = 0;

    @Builder.Default Integer rowsSkipped = 0;

    // CẦN GIỮ: ánh xạ JSONB của PostgreSQL, không đổi thành cột VARCHAR.

    String errorLog;

    @Builder.Default Instant createdAt = Instant.now();

    Instant completedAt;
}
