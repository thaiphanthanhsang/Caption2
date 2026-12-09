package eiu.officehours.web;

import eiu.officehours.application.port.AccessIdentity;

import org.springframework.security.oauth2.jwt.Jwt;

public final class IdentityAdapter {
    private IdentityAdapter() {}

    public static AccessIdentity from(Jwt jwt) {
        return new AccessIdentity(jwt.getSubject(), jwt.getExpiresAt(), jwt.getClaims());
    }
}
