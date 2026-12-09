package eiu.officehours.application.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.nio.charset.StandardCharsets;

/** Quy tắc mật khẩu dùng chung cho đăng ký, đổi và đặt lại mật khẩu. */
public class NewPasswordValidator implements ConstraintValidator<NewPassword, String> {
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // @NotBlank ở DTO kiểm tra null/rỗng; validator này chỉ kiểm tra quy tắc mật khẩu.
        if (value == null) {
            return true;
        }
        // CẦN GIỮ: BCrypt giới hạn 72 BYTE, không phải 72 ký tự (tiếng Việt có nhiều byte).
        int byteLength = value.getBytes(StandardCharsets.UTF_8).length;
        return value.length() >= 8 && byteLength <= 72;
    }
}
