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
public class AdvisorLoadResponse {
    private UUID lecturerId;
    private String lecturerName;
    private String department;
    private int bookings;
    private int pending;
    private int confirmed;
    private int completed;
    private int noShow;
    private double hours;
    private int studentAccesses;
}
