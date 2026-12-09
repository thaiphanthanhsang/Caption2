package eiu.officehours.domain.model;

import eiu.officehours.domain.enums.BookingStatus;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.UUID;

/** Một yêu cầu hẹn của sinh viên trên slot; không đổi slot trực tiếp sau khi tạo. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Booking {

    UUID id;

    // LAZY chỉ tải slot khi cần; đổi entity sang DTO bên trong transaction để tránh lỗi lazy
    // loading.

    Slot slot;

    User student;

    Semester semester;

    // CẦN GIỮ: trigger lấy lecturer/time_range từ slot, client không được tự ghi hai giá trị này.

    UUID lecturerId;

    @Builder.Default BookingStatus status = BookingStatus.PENDING;

    @Builder.Default boolean isGroup = false;

    String topic;

    // @Formula là giá trị chỉ đọc từ PostgreSQL range, không phải cột String có thể sửa.

    String timeRange;

    String declineReason;

    String meetingUrl;

    @Builder.Default Instant createdAt = Instant.now();

    Instant confirmedAt;

    Instant cancelledAt;

    User cancelledBy;

    RecurringBooking recurringBooking;
}
