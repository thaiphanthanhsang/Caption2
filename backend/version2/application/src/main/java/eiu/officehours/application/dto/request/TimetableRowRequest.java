package eiu.officehours.application.dto.request;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimetableRowRequest {
    private String day;
    private String date;
    private String startTime;
    private String endTime;
    private String subjectCode;
    private String subjectName;
    private String group;
    private String room;
    private String lecturerName;
}
