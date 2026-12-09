package eiu.officehours.web.configuration;

import eiu.officehours.application.settings.*;
import eiu.officehours.web.error.SecurityProblemHandler;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;

import java.util.List;

/** Cấu hình Spring Security bằng DSL của framework; kiểm tra quyền nghiệp vụ nằm thêm ở service. */
@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {
    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            JwtDecoder decoder,
            JwtAuthenticationConverter converter,
            SecurityProblemHandler problems,
            @Qualifier("corsConfigurationSource") CorsConfigurationSource cors,
            Environment environment)
            throws Exception {
        http.cors(config -> config.configurationSource(cors))
                // Backend xác thực bằng Authorization: Bearer, không dùng cookie để xác thực.
                // Nếu sau này nhận auth cookie trực tiếp ở backend, phải xem lại bảo vệ CSRF.
                .csrf(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(
                        config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(
                        config ->
                                config.authenticationEntryPoint(problems)
                                        .accessDeniedHandler(problems))
                .authorizeHttpRequests(
                        config -> {
                            // Spring đã bỏ context path /api/v1 trước khi so khớp đường dẫn ở đây.
                            config.requestMatchers(
                                            HttpMethod.POST,
                                            "/auth/register",
                                            "/auth/login",
                                            "/auth/refresh",
                                            "/auth/forgot-password",
                                            "/auth/reset-password")
                                    .permitAll();
                            config.requestMatchers(
                                            HttpMethod.GET,
                                            "/public/office-hours",
                                            "/actuator/health",
                                            "/actuator/health/liveness",
                                            "/actuator/health/readiness")
                                    .permitAll();
                            if (environment.acceptsProfiles(Profiles.of("dev"))) {
                                config.requestMatchers(
                                                "/swagger", "/swagger-ui/**", "/v3/api-docs/**")
                                        .permitAll();
                            }
                            config.requestMatchers("/actuator/**").hasRole("ADMIN");
                            config.anyRequest().authenticated();
                        })
                .oauth2ResourceServer(
                        config ->
                                config.authenticationEntryPoint(problems)
                                        .accessDeniedHandler(problems)
                                        .jwt(
                                                jwt ->
                                                        jwt.decoder(decoder)
                                                                .jwtAuthenticationConverter(
                                                                        converter)));
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(CorsProperties properties) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(properties.getAllowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(
                List.of(
                        "Authorization",
                        "Content-Type",
                        "Accept",
                        "Accept-Language",
                        "Idempotency-Key",
                        "Last-Event-ID"));
        config.setExposedHeaders(List.of("Location", "Retry-After"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
