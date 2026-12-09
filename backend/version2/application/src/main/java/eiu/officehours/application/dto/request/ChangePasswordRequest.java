package eiu.officehours.application.dto.request;

import eiu.officehours.application.validation.NewPassword;

import jakarta.validation.constraints.*;

import lombok.*;

/** Dữ liệu nhận từ client; validation chạy qua @Valid ở controller. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChangePasswordRequest {
    @NotBlank
    @Size(max = 72)
    private String oldPassword;

    @NotBlank @NewPassword private String newPassword;

    @Override
    public String toString() {
        return "ChangePasswordRequest[REDACTED]";
    }
}
