package eiu.officehours.domain.model;

import eiu.officehours.domain.enums.AllocationDecision;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Lưu dấu vết quyết định phân bổ để giải thích kết quả và phục vụ nghiên cứu. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AllocationEvent {

    UUID id;

    WaitlistEntry waitlistEntry;

    AllocationPolicy policy;

    BigDecimal computedScore;

    AllocationDecision decision;

    Integer randomSeed;

    User overriddenBy;

    String overrideReason;

    @Builder.Default Instant allocatedAt = Instant.now();
    UUID runId;

    String inputSnapshot;

    String reason;

    Long offerVersion;
}
