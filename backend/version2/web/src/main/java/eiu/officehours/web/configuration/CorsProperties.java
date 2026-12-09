package eiu.officehours.web.configuration;

import eiu.officehours.application.settings.*;

import jakarta.validation.constraints.*;

import lombok.*;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.util.List;

/** Spring đọc app.cors trong application.yaml vào class này. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Validated
@ConfigurationProperties("app.cors")
public class CorsProperties {
    @NotEmpty private List<@NotBlank String> allowedOrigins;

    @AssertTrue(
            message = "CORS origins must be explicit HTTP(S) origins without paths or wildcards")
    public boolean isOriginListValid() {
        if (allowedOrigins == null) {
            return false;
        }
        for (String origin : allowedOrigins) {
            if (!isValidOrigin(origin)) {
                return false;
            }
        }
        return true;
    }

    private boolean isValidOrigin(String origin) {
        try {
            URI uri = URI.create(origin);
            boolean http = "http".equals(uri.getScheme()) || "https".equals(uri.getScheme());
            boolean noPath = uri.getPath() == null || uri.getPath().isEmpty();
            // Không mở mọi origin bằng * khi ứng dụng có credential.
            return http
                    && uri.getHost() != null
                    && !origin.contains("*")
                    && noPath
                    && uri.getUserInfo() == null
                    && uri.getQuery() == null
                    && uri.getFragment() == null;
        } catch (IllegalArgumentException | NullPointerException exception) {
            return false;
        }
    }
}
