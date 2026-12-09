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
public class NoShowGroupResponse {
    private String key;
    private String label;
    private int completed;
    private int noShow;
    private double ratePct;
}
