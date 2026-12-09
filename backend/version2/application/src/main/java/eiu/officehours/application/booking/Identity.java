package eiu.officehours.application.booking;

import lombok.Value;

import java.time.Instant;
import java.util.UUID;

@Value
public class Identity {
    UUID id;
    String role;
    long version;
    Instant expiresAt;
}
