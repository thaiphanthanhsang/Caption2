package eiu.officehours.application.settings;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.*;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Spring gán cấu hình app.jwt.* vào class này và kiểm tra @Validated khi khởi động. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JwtProperties {
    @NotBlank private String secretKey;

    @NotBlank private String issuer;

    @NotBlank private String audience;

    @NotNull private Duration accessTtl;

    @NotNull private Duration refreshTtl;

    @NotNull private Duration resetTtl;

    @AssertTrue(message = "JWT secret must contain at least 32 UTF-8 bytes")
    public boolean isSecretLongEnough() {
        return secretKey != null && secretKey.getBytes(StandardCharsets.UTF_8).length >= 32;
    }

    @AssertTrue(message = "JWT lifetimes must be at least one second")
    public boolean isLifetimeValid() {
        return positive(accessTtl) && positive(refreshTtl) && positive(resetTtl);
    }

    private boolean positive(Duration value) {
        return value != null && value.compareTo(Duration.ofSeconds(1)) >= 0;
    }

    @Override
    public String toString() {
        return "JwtProperties[secretKey=REDACTED, issuer="
                + issuer
                + ", audience="
                + audience
                + "]";
    }
}
