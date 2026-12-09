package eiu.officehours.domain.booking;

import lombok.Value;

import java.util.UUID;

@Value
public class Actor {
    UUID id;
    String role;
}
