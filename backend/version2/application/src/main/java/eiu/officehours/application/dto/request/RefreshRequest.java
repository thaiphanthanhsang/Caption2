package eiu.officehours.application.dto.request;

import jakarta.validation.constraints.*;

import lombok.*;

/** Dữ liệu nhận từ client; validation chạy qua @Valid ở controller. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefreshRequest {
    @NotBlank
    @Size(max = 512)
    private String refreshToken;

    @Override
    public String toString() {
        return "RefreshRequest[REDACTED]";
    }
}
