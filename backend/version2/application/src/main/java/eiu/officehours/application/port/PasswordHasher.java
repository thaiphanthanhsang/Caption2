package eiu.officehours.application.port;

public interface PasswordHasher {
    String encode(CharSequence raw);

    boolean matches(CharSequence raw, String hash);
}
