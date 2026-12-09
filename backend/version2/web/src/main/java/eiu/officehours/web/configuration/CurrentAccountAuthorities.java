package eiu.officehours.web.configuration;

import eiu.officehours.application.port.repository.UserRepository;
import eiu.officehours.application.settings.*;
import eiu.officehours.domain.model.User;

import lombok.RequiredArgsConstructor;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Spring Security gọi converter sau khi chữ ký và thời hạn JWT đã hợp lệ. */
@Component
@RequiredArgsConstructor
public class CurrentAccountAuthorities implements Converter<Jwt, Collection<GrantedAuthority>> {
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        User user =
                userRepository
                        .findById(UUID.fromString(jwt.getSubject()))
                        .orElseThrow(() -> new OAuth2AuthenticationException("invalid_token"));
        if (!matches(user, jwt)) {
            throw new OAuth2AuthenticationException("invalid_token");
        }
        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }

    // CẦN GIỮ: chữ ký JWT đúng không có nghĩa user vẫn active hoặc role vẫn còn đúng.
    public static boolean matches(User user, Jwt jwt) {
        return eiu.officehours.application.port.AccountIdentity.matches(
                user,
                new eiu.officehours.application.port.AccessIdentity(
                        jwt.getSubject(), jwt.getExpiresAt(), jwt.getClaims()));
    }
}
