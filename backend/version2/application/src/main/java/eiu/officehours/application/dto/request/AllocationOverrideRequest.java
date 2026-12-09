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
public class AllocationOverrideRequest {
    private @NotNull UUID studentId;
    private @NotBlank @Size(max = 255) String reason;
}
