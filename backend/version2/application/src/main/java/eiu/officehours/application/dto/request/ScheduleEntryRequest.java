package eiu.officehours.application.dto.request;

import eiu.officehours.domain.enums.ScheduleLocationType;

import jakarta.validation.constraints.*;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleEntryRequest {
    private UUID semesterId;

    @NotBlank
    @Size(max = 200)
    private String title;

    @NotNull
    @Min(1)
    @Max(7)
    private Integer dayOfWeek;

    @NotNull
    @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]")
    private String startTime;

    @NotNull
    @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]")
    private String endTime;

    @Size(max = 100)
    private String room;

    private ScheduleLocationType locationType;

    @Size(max = 150)
    private String lecturerName;

    @Size(max = 4000)
    private String notes;

    @Pattern(regexp = "brand|coral|rose|mint|info|warning")
    private String colorHue;
}
