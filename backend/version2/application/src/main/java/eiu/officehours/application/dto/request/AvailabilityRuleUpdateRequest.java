package eiu.officehours.application.dto.request;

import com.fasterxml.jackson.annotation.*;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class AvailabilityRuleUpdateRequest {
    @Min(1)
    @Max(50)
    private Integer capacity;

    @JsonSetter(nulls = Nulls.FAIL)
    @Min(1)
    @Max(7)
    private Integer dayOfWeek;

    @JsonSetter(nulls = Nulls.FAIL)
    @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]")
    private String startTime;

    @JsonSetter(nulls = Nulls.FAIL)
    @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]")
    private String endTime;

    @JsonSetter(nulls = Nulls.FAIL)
    @Min(1)
    @Max(1440)
    private Integer slotLengthMinutes;

    @JsonSetter(nulls = Nulls.FAIL)
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    @Size(max = 500)
    private String meetingUrl;

    @JsonIgnore private boolean effectiveToPresent;
    @JsonIgnore private boolean meetingUrlPresent;

    // PATCH: thiếu field là giữ nguyên; explicit null là xóa giới hạn/link.
    @JsonSetter
    public void setEffectiveTo(LocalDate value) {
        effectiveTo = value;
        effectiveToPresent = true;
    }

    @JsonSetter
    public void setMeetingUrl(String value) {
        meetingUrl = value;
        meetingUrlPresent = true;
    }
}
