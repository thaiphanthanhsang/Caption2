package eiu.officehours.domain.model;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;
import java.util.UUID;

/** Khoảng ngày học kỳ; quy tắc chỉ một học kỳ active được bảo vệ thêm ở database. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Semester {

    UUID id;

    String name;

    LocalDate startDate;

    LocalDate endDate;

    @Builder.Default boolean isActive = false;
}
