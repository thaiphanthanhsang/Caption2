package eiu.officehours.application.dto.response;

import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.model.NotificationPreferences;

import lombok.*;

import java.util.UUID;

/** Dữ liệu trả về API, tách khỏi entity để kiểm soát các field được công khai. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {
    private UUID id;

    private String email;

    private String fullName;

    private UserRole role;

    private String department;

    private NotificationPreferences notificationPrefs;
}
