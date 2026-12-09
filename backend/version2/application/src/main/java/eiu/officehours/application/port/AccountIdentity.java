package eiu.officehours.application.port;

import eiu.officehours.domain.model.User;

public final class AccountIdentity {
    private AccountIdentity() {}

    public static boolean matches(User user, AccessIdentity identity) {
        Object version = identity.getClaim("ver");
        return user.isActive()
                && version instanceof Number n
                && n.longValue() == user.getAuthVersion()
                && user.getRole().name().equals(identity.getClaimAsString("role"));
    }
}
