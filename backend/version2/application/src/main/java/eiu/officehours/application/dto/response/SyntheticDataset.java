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
public class SyntheticDataset {
    private String modelVersion;
    private Instant baseTime;
    private int numStudents;
    private int numLecturers;
    private List<UUID> students;
    private List<SyntheticSlot> slots;
}
