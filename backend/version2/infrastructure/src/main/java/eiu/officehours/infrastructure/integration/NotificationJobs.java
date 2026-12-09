package eiu.officehours.infrastructure.integration;

import eiu.officehours.application.service.*;

import lombok.RequiredArgsConstructor;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "app.notifications",
        name = "jobs-enabled",
        havingValue = "true",
        matchIfMissing = true)
public class NotificationJobs {
    private final NotificationDeliveryWorker deliveries;
    private final NotificationReminderService reminders;

    @Scheduled(
            fixedDelayString = "${app.notifications.delivery-delay-ms:5000}",
            initialDelayString = "${app.notifications.delivery-delay-ms:5000}")
    public void deliver() {
        deliveries.processBatch();
    }

    @Scheduled(
            fixedDelayString = "${app.notifications.reminder-delay-ms:60000}",
            initialDelayString = "${app.notifications.reminder-delay-ms:60000}")
    public void remind() {
        for (UUID id : reminders.candidates()) reminders.generate(id);
    }
}
