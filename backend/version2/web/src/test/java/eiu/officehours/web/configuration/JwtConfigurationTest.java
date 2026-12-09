package eiu.officehours.web.configuration;

import static org.junit.jupiter.api.Assertions.*;

import eiu.officehours.application.settings.*;

import jakarta.validation.Validation;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

class JwtConfigurationTest {
    private final JwtProperties properties =
            new JwtProperties(
                    "test-secret-of-at-least-32-bytes-for-jwt",
                    "officehours",
                    "officehours-bff",
                    Duration.ofMinutes(15),
                    Duration.ofDays(30),
                    Duration.ofMinutes(30));
    private final JwtConfiguration config = new JwtConfiguration();
    private final JwtEncoder encoder = config.jwtEncoder(config.jwtSigningKey(properties));
    private final JwtDecoder decoder =
            config.jwtDecoder(config.jwtSigningKey(properties), properties);

    @Test
    void acceptsOurTokenAndRejectsWrongIssuerAudienceSubjectRoleAndExpiry() {
        Map<String, Object> valid =
                new HashMap<>(
                        Map.of(
                                "sub",
                                UUID.randomUUID().toString(),
                                "role",
                                "STUDENT",
                                "iss",
                                properties.getIssuer(),
                                "aud",
                                List.of(properties.getAudience()),
                                "exp",
                                Instant.now().plusSeconds(900)));
        assertNotNull(decoder.decode(token(valid)));
        for (var wrong :
                List.of(
                        Map.entry("iss", (Object) "another-issuer"),
                        Map.entry("aud", (Object) List.of("other-app")),
                        Map.entry("sub", (Object) "1"),
                        Map.entry("role", (Object) "SYSTEM"),
                        Map.entry("exp", (Object) Instant.now().minusSeconds(300)))) {
            var claims = new HashMap<>(valid);
            claims.put(wrong.getKey(), wrong.getValue());
            assertThrows(JwtException.class, () -> decoder.decode(token(claims)), wrong.getKey());
        }
        valid.remove("exp");
        assertThrows(JwtException.class, () -> decoder.decode(token(valid)));
    }

    @Test
    void rejectsWeakSecretsAndNonPositiveLifetimeWithoutExposingSecretInToString() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var bad =
                    new JwtProperties(
                            "short",
                            "issuer",
                            "audience",
                            Duration.ZERO,
                            Duration.ofDays(30),
                            Duration.ofMinutes(30));
            assertEquals(2, factory.getValidator().validate(bad).size());
            assertFalse(properties.toString().contains(properties.getSecretKey()));
        }
    }

    private String token(Map<String, Object> claims) {
        return encoder.encode(
                        JwtEncoderParameters.from(
                                JwsHeader.with(MacAlgorithm.HS256).build(),
                                JwtClaimsSet.builder()
                                        .claims(values -> values.putAll(claims))
                                        .build()))
                .getTokenValue();
    }
}
