package eiu.officehours.domain.booking;

import lombok.Value;

import java.util.UUID;

@Value
public class Participant {
    UUID id;
    String role;
    boolean active;
}
