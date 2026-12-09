package eiu.officehours.infrastructure.configuration;

import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableScheduling
public class NotificationSchedulingConfiguration {
    @Bean
    public ThreadPoolTaskExecutor notificationStreamExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(64);
        executor.setThreadNamePrefix("notification-stream-");
        executor.setAwaitTerminationSeconds(5);
        return executor;
    }
}
