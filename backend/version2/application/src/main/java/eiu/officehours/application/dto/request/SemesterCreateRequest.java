package eiu.officehours.application.dto.request;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SemesterCreateRequest {
    @NotBlank
    @Size(max = 100)
    private String name;

    @NotNull private LocalDate startDate;
    @NotNull private LocalDate endDate;
}
