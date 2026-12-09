package eiu.officehours.application.dto.request;

import com.fasterxml.jackson.annotation.*;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
// DTO PATCH dùng constructor rỗng + setter. Trong cấu hình Jackson 3 hiện tại,
// constructor tất cả field có thể khiến field vắng bị xử lý như explicit null.
@NoArgsConstructor
public class SemesterUpdateRequest {
    @JsonSetter(nulls = Nulls.FAIL)
    @Size(min = 1, max = 100)
    @Pattern(regexp = "(?s).*\\S.*")
    private String name;

    @JsonSetter(nulls = Nulls.FAIL)
    private LocalDate startDate;

    @JsonSetter(nulls = Nulls.FAIL)
    private LocalDate endDate;
}
