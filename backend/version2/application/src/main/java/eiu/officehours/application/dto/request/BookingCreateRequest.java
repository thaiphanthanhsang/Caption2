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
public class BookingCreateRequest {
    @NotNull private UUID slotId;

    @Size(max = 255)
    private String topic;

    @Size(max = 0, message = "Group creation is available in P11")
    private List<String> participantEmails;
}
