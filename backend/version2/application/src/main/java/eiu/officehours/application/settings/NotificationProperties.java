package eiu.officehours.application.settings;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.Duration;

@Getter
@Setter
public class NotificationProperties {
    private boolean jobsEnabled = true;

    @Min(1)
    @Max(100)
    private int batchSize = 20;

    @Min(1)
    @Max(20)
    private int maxAttempts = 5;

    @NotNull private Duration lease = Duration.ofMinutes(2);
    @NotNull private Duration retryDelay = Duration.ofSeconds(30);
    @NotNull private Duration reminderLead = Duration.ofHours(24);

    @Pattern(regexp = "en|vi")
    private String emailLocale = "en";

    @AssertTrue(message = "Lease must be 30s..10m, retry delay 1s..1h, reminder lead 1m..7d")
    public boolean isTimingValid() {
        return lease != null
                && lease.compareTo(Duration.ofSeconds(30)) >= 0
                && lease.compareTo(Duration.ofMinutes(10)) <= 0
                && retryDelay != null
                && retryDelay.compareTo(Duration.ofSeconds(1)) >= 0
                && retryDelay.compareTo(Duration.ofHours(1)) <= 0
                && reminderLead != null
                && reminderLead.compareTo(Duration.ofMinutes(1)) >= 0
                && reminderLead.compareTo(Duration.ofDays(7)) <= 0;
    }
}
