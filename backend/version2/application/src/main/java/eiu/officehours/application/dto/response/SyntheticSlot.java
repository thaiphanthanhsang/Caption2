package eiu.officehours.application.dto.response;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyntheticSlot {
    private UUID id;
    private UUID lecturerId;
    private Instant freedAt;
    private Instant startAt;
    private Instant endAt;
    private List<SyntheticCandidate> candidates;
}
