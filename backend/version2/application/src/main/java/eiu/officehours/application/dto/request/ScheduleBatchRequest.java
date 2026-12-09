package eiu.officehours.application.dto.request;

import eiu.officehours.domain.enums.ImportMode;

import lombok.*;

import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleBatchRequest {
    private UUID semesterId;
    private ImportMode mode;
    private List<String> sourceFiles;
    private List<TimetableRowRequest> rows;
}
