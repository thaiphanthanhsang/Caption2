package eiu.officehours.domain.model;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.UUID;

/** Thông tin kết quả buổi gặp, tách khỏi trạng thái đặt hẹn. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MeetingRecord {

    UUID id;

    Booking booking;

    boolean attended;

    String notes;

    @Builder.Default Instant recordedAt = Instant.now();
}
