package eiu.officehours.application.dto.request;

import jakarta.validation.constraints.*;

import lombok.*;

/** Dữ liệu nhận từ client; validation chạy qua @Valid ở controller. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {
    @NotBlank
    @Email
    @Size(max = 254)
    private String email;

    @NotBlank
    @Size(max = 72)
    private String password;

    @Override
    public String toString() {
        return "LoginRequest[REDACTED]";
    }
}
