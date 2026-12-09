package eiu.officehours.application.settings;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.Duration;

@Getter
@Setter
public class WaitlistProperties {
    private boolean jobsEnabled = true;

    @Min(1)
    @Max(100)
    private int batchSize = 20;

    @Min(1)
    @Max(200)
    private int maxActivePerSlot = 200;

    @NotNull private Duration offerTtl = Duration.ofMinutes(15);

    @AssertTrue(message = "Offer TTL must be between one minute and 24 hours")
    public boolean isTtlValid() {
        return offerTtl != null
                && offerTtl.compareTo(Duration.ofMinutes(1)) >= 0
                && offerTtl.compareTo(Duration.ofHours(24)) <= 0;
    }
}
