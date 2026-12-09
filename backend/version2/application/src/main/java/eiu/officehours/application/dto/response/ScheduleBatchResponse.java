package eiu.officehours.application.dto.response;

import eiu.officehours.domain.enums.ImportMode;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleBatchResponse {
    private UUID importId;
    private ImportMode mode;
    private int addedCount;
    private int skippedCount;
    private int replacedCount;
}
