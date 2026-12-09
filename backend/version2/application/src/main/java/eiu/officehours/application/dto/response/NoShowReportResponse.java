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
public class NoShowReportResponse {
    private int completed;
    private int noShow;
    private double ratePct;
    private List<NoShowGroupResponse> byLecturer;
    private List<NoShowGroupResponse> byDepartment;
}
