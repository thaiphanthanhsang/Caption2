package eiu.officehours.domain.model;

import eiu.officehours.domain.enums.WaitlistStatus;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Một sinh viên chờ một slot; trạng thái offer được lưu để xử lý nhận/hết hạn. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class WaitlistEntry {

    UUID id;

    Slot slot;

    User student;

    @Builder.Default Instant requestedAt = Instant.now();

    BigDecimal priorityScore;

    @Builder.Default WaitlistStatus status = WaitlistStatus.WAITING;

    Instant offeredAt;

    Instant offerExpiresAt;

    @Builder.Default long offerVersion = 0;

    UUID fulfilledBookingId;
}
