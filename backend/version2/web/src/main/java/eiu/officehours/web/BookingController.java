package eiu.officehours.web;

import eiu.officehours.application.booking.*;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController("confirmationController")
public class BookingController {
    private final ConfirmBooking confirm;

    public BookingController(ConfirmBooking confirm) {
        this.confirm = confirm;
    }

    @Getter
    @Setter
    public static class Reason {
        @Size(max = 255)
        private String reason;
    }

    @PostMapping("/bookings/{id}/confirm")
    public Map<String, Object> confirm(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) Reason request) {
        Identity identity;
        try {
            Object version = jwt.getClaim("ver");
            if (!(version instanceof Number) || jwt.getExpiresAt() == null)
                throw new AppException(AuthError.UNAUTHENTICATED);
            identity =
                    new Identity(
                            UUID.fromString(jwt.getSubject()),
                            jwt.getClaimAsString("role"),
                            ((Number) version).longValue(),
                            jwt.getExpiresAt());
        } catch (IllegalArgumentException error) {
            throw new AppException(AuthError.UNAUTHENTICATED);
        }
        return confirm.execute(identity, id, request == null ? null : request.getReason());
    }
}
