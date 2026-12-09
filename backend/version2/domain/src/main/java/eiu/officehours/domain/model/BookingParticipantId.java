package eiu.officehours.domain.model;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.io.Serializable;
import java.util.UUID;

/** Khóa ghép JPA: cần Serializable và equals/hashCode theo hai UUID. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BookingParticipantId implements Serializable {
    UUID bookingId;
    UUID studentId;
}
