package eiu.officehours.application.dto.response;

import lombok.*;

/** Dữ liệu trả về API, tách khỏi entity để kiểm soát các field được công khai. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {
    private String accessToken;

    private String refreshToken;

    private long expiresIn;

    private AuthUserResponse user;

    @Override
    public String toString() {
        return "LoginResponse[REDACTED]";
    }
}
