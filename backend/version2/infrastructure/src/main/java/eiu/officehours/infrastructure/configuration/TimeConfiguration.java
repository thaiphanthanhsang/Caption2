package eiu.officehours.infrastructure.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/** Clock giúp kiểm thử thời gian; Instant lưu UTC, ZoneId dùng khi tính giờ địa phương. */
@Configuration
public class TimeConfiguration {
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public ZoneId institutionZone(@Value("${app.institution-zone}") String zone) {
        return ZoneId.of(zone);
    }
}
