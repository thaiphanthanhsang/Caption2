package eiu.officehours.domain.model;

import eiu.officehours.domain.enums.SlotStatus;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.UUID;

/** Khung giờ hẹn cụ thể lưu theo Instant; capacity là số người của buổi gặp. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Slot {

    UUID id;

    User lecturer;

    AvailabilityRule rule;

    // ADD tạo một slot riêng; FK SET NULL giữ slot/lịch sử khi xóa ngoại lệ.

    AvailabilityException exception;

    // CẦN GIỮ: rút giờ khả dụng không được xóa booking hay đổi status/link đã chốt.
    // P6/P7 phải kiểm published khi hiển thị/nhận yêu cầu mới; booking cũ vẫn còn nguyên.
    @Builder.Default boolean published = true;

    Instant startAt;

    Instant endAt;

    // Nội bộ scheduler: luân phiên slot chưa có candidate hợp lệ, không làm đói batch sau.
    Instant waitlistCheckedAt;

    String meetingUrl;

    @Builder.Default Integer capacity = 1;

    @Builder.Default SlotStatus status = SlotStatus.OPEN;
}
