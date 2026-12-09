package eiu.officehours.application.dto.request;

import eiu.officehours.application.validation.NewPassword;
import eiu.officehours.domain.enums.RegistrationRole;

import jakarta.validation.constraints.*;

import lombok.*;

/** Dữ liệu nhận từ client; validation chạy qua @Valid ở controller. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {
    @NotBlank
    @Email
    @Size(max = 254)
    private String email;

    @NotBlank @NewPassword private String password;

    @NotBlank
    @Size(max = 150)
    private String fullName;

    @NotNull private RegistrationRole role;

    @Size(max = 100)
    private String department;

    @Override
    public String toString() {
        return "RegisterRequest[REDACTED]";
    }
}
