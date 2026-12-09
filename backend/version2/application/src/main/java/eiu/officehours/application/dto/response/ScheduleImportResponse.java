package eiu.officehours.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import eiu.officehours.domain.enums.ImportMode;

import lombok.*;

import java.time.Instant;
import java.util.*;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleImportResponse {
    private UUID id;
    private Instant importedAt;
    private ImportMode mode;
    private List<String> sourceFiles;
    private int addedCount;
    private int skippedCount;
    private int replacedCount;
    private String status;
    private UUID uploadedBy;
    private UUID targetUserId;
}
