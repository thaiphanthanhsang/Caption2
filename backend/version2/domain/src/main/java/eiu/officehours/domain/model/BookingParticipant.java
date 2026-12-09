package eiu.officehours.domain.model;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

/** Thành viên của buổi hẹn nhóm; dùng khóa ghép bookingId + studentId. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BookingParticipant {
    // @MapsId bên dưới điền từng phần của khóa ghép từ booking và student.
    BookingParticipantId id;

    Booking booking;

    User student;

    @Builder.Default Instant joinedAt = Instant.now();
}
