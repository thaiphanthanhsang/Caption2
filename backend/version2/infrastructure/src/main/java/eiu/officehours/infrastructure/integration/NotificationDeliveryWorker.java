package eiu.officehours.infrastructure.integration;

import eiu.officehours.application.service.*;
import eiu.officehours.application.settings.NotificationProperties;
import eiu.officehours.domain.model.NotificationDelivery;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationDeliveryWorker {
    private final NotificationDeliveryStateService state;
    private final NotificationDeliveryPreparationService preparation;
    private final NotificationMailService mail;
    private final NotificationProperties properties;

    public int processBatch() {
        int count = 0;
        for (int index = 0; index < properties.getBatchSize(); index++) {
            // Claim từng mail ngay trước xử lý để mail cuối batch không hết lease khi SMTP chậm.
            NotificationDelivery claimed = state.claim();
            if (claimed == null) break;
            count++;
            try {
                NotificationDeliveryPreparationService.PreparedMail message =
                        preparation.prepare(claimed);
                if (message.getSkipReason() != null)
                    state.finish(claimed, "SKIPPED", message.getSkipReason());
                else {
                    mail.send(message.getRecipient(), message.getSubject(), message.getText());
                    state.finish(claimed, "SENT", null);
                }
            } catch (RuntimeException failure) {
                // Không log getMessage(): exception SMTP có thể chứa email, credential hoặc body.
                state.fail(claimed, failure.getClass().getSimpleName());
            }
        }
        return count;
    }
}
