package eiu.officehours.web.configuration;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import eiu.officehours.application.settings.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Set;
import java.util.regex.Pattern;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/** Cấu hình thư viện JWT; không tự viết thuật toán ký/kiểm chữ ký. */
@Configuration
public class JwtConfiguration {
    private static final Pattern UUID_SUBJECT =
            Pattern.compile(
                    "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    @Bean
    public SecretKey jwtSigningKey(JwtProperties properties) {
        byte[] secretBytes = properties.getSecretKey().getBytes(StandardCharsets.UTF_8);
        return new SecretKeySpec(secretBytes, "HmacSHA256");
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey key, JwtProperties properties) {
        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();

        // CẦN GIỮ: ngoài chữ ký phải kiểm đúng hệ thống phát hành, ứng dụng nhận và expiry.
        // Lambda ở đây là callback mà Spring gọi cho từng JWT, không phải nghiệp vụ ẩn.
        OAuth2TokenValidator<Jwt> audienceValidator = jwt -> validateAudience(jwt, properties);
        JwtClaimValidator<String> subjectValidator =
                new JwtClaimValidator<>(
                        "sub", value -> value != null && UUID_SUBJECT.matcher(value).matches());
        JwtClaimValidator<String> roleValidator =
                new JwtClaimValidator<>(
                        "role",
                        value ->
                                value != null
                                        && Set.of("STUDENT", "LECTURER", "ADMIN").contains(value));
        JwtClaimValidator<Instant> expiryValidator =
                new JwtClaimValidator<>("exp", value -> value != null);

        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        JwtValidators.createDefaultWithIssuer(properties.getIssuer()),
                        audienceValidator,
                        subjectValidator,
                        roleValidator,
                        expiryValidator));
        return decoder;
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter(
            CurrentAccountAuthorities authorities) {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    private OAuth2TokenValidatorResult validateAudience(Jwt jwt, JwtProperties properties) {
        if (jwt.getAudience() != null && jwt.getAudience().contains(properties.getAudience())) {
            return OAuth2TokenValidatorResult.success();
        }
        OAuth2Error error = new OAuth2Error("invalid_token", "Token audience is invalid", null);
        return OAuth2TokenValidatorResult.failure(error);
    }
}
