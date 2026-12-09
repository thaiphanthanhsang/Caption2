package eiu.officehours.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.*;

import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleBlockResponse {
    private UUID id;
    private String title;
    private int dayOfWeek;
    private String date;
    private String startTime;
    private String endTime;
    private String source;
    private String subjectCode;
    private String subjectName;
    private String group;
    private String room;
    private String lecturerName;
    private String locationType;
    private String colorHue;
    private String notes;
}
