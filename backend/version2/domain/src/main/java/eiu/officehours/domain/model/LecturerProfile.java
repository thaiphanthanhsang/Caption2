package eiu.officehours.domain.model;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.UUID;

/** Thông tin riêng giảng viên; @MapsId dùng cùng khóa chính với User. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LecturerProfile {
    UUID userId;

    User user;

    String slug;

    String photoUrl;

    String blurb;

    String specialty;
}
