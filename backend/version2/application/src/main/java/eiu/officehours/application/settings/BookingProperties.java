package eiu.officehours.application.settings;

import jakarta.validation.constraints.*;

import lombok.*;

import java.time.Duration;

@Getter
@Setter
public class BookingProperties {
    @NotNull private Duration noticePeriod = Duration.ofHours(24);

    @AssertTrue(message = "Booking notice period must be between zero and 30 days")
    public boolean isNoticePeriodValid() {
        return noticePeriod != null
                && !noticePeriod.isNegative()
                && noticePeriod.compareTo(Duration.ofDays(30)) <= 0;
    }
}
