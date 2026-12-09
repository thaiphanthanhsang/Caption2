package eiu.officehours.application.dto.response;

import eiu.officehours.domain.enums.UserRole;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminScheduleEntryResponse {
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
    private UUID ownerId;
    private String ownerName;
    private UserRole ownerRole;
}
