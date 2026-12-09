package eiu.officehours.application.dto.request;

import jakarta.validation.constraints.*;

import lombok.*;

/** Dữ liệu nhận từ client; validation chạy qua @Valid ở controller. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ForgotPasswordRequest {
    @NotBlank
    @Email
    @Size(max = 254)
    private String email;

    @Override
    public String toString() {
        return "ForgotPasswordRequest[REDACTED]";
    }
}
