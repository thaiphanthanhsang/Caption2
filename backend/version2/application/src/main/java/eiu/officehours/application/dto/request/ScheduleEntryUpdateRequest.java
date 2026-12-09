package eiu.officehours.application.dto.request;

import com.fasterxml.jackson.annotation.*;

import eiu.officehours.domain.enums.ScheduleLocationType;

import jakarta.validation.constraints.*;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
public class ScheduleEntryUpdateRequest {
    @JsonSetter(nulls = Nulls.FAIL)
    @Size(min = 1, max = 200)
    @Pattern(regexp = "(?s).*\\S.*")
    private String title;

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
    private ScheduleLocationType locationType;

    @Size(max = 100)
    private String room;

    @Size(max = 150)
    private String lecturerName;

    @Size(max = 4000)
    private String notes;

    @Pattern(regexp = "brand|coral|rose|mint|info|warning")
    private String colorHue;

    @JsonIgnore private boolean roomPresent;
    @JsonIgnore private boolean lecturerNamePresent;
    @JsonIgnore private boolean notesPresent;
    @JsonIgnore private boolean colorHuePresent;

    // PATCH: thiếu field là giữ nguyên, explicit null là xóa thông tin tùy chọn.
    @JsonSetter
    public void setRoom(String value) {
        room = value;
        roomPresent = true;
    }

    @JsonSetter
    public void setLecturerName(String value) {
        lecturerName = value;
        lecturerNamePresent = true;
    }

    @JsonSetter
    public void setNotes(String value) {
        notes = value;
        notesPresent = true;
    }

    @JsonSetter
    public void setColorHue(String value) {
        colorHue = value;
        colorHuePresent = true;
    }
}
