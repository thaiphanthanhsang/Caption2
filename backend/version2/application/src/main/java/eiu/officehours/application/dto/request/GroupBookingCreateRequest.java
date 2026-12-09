package eiu.officehours.application.dto.request;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.*;
import java.util.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupBookingCreateRequest {
    @NotNull private UUID slotId;

    @Size(max = 255)
    private String topic;

    @NotNull
    @Size(min = 1, max = 49)
    private List<@NotBlank @Email String> participantEmails;
}
