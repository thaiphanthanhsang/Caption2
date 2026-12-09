package eiu.officehours.application.dto.request;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.*;
import java.util.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingMeetingRecordRequest {
    @NotNull private Boolean attended;

    @Size(max = 10000)
    private String notes;
}
