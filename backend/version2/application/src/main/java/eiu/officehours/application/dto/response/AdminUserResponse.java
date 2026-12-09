package eiu.officehours.application.dto.response;

import eiu.officehours.domain.enums.UserRole;

import lombok.*;

import java.util.UUID;

/** Dữ liệu trả về API, tách khỏi entity để kiểm soát các field được công khai. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserResponse {
    private UUID id;

    private String email;

    private String fullName;

    private UserRole role;

    private String department;

    private boolean active;
}
