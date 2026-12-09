package eiu.officehours.application.service;

import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.NotificationDeliveryRepository;
import eiu.officehours.application.settings.NotificationProperties;
import eiu.officehours.domain.model.*;

import lombok.RequiredArgsConstructor;

import java.time.*;
import java.util.UUID;

@RequiredArgsConstructor
@UnitOfWork(propagation = UnitOfWork.Propagation.MANDATORY)
public class NotificationQueueService {
    private final NotificationDeliveryRepository deliveries;
    private final ResetTokenDerivationService resetTokens;
    private final RandomTokenService randomTokens;
    private final NotificationProperties properties;
    private final DataAccess jdbc;
    private final Clock clock;

    public void notification(UUID userId, UUID notificationId) {
        deliveries.save(
                NotificationDelivery.builder()
                        .userId(userId)
                        .notificationId(notificationId)
                        .kind("NOTIFICATION")
                        .dedupKey("notification:" + notificationId)
                        .locale(properties.getEmailLocale())
                        .createdAt(clock.instant())
                        .nextAttemptAt(clock.instant())
                        .build());
    }

    public void passwordReset(User user, Instant expiresAt) {
        UUID resetId = UUID.randomUUID();
        String hash = randomTokens.hashToken(resetTokens.derive(resetId));
        // CẦN GIỮ: chủ động gán UUID để HMAC tái tạo được token, SQL chỉ nhận HASH.
        jdbc.update(
                "NotificationQueueService.passwordReset.1",
                resetId,
                user.getId(),
                hash,
                expiresAt,
                clock.instant());
        deliveries.save(
                NotificationDelivery.builder()
                        .userId(user.getId())
                        .resetTokenId(resetId)
                        .kind("PASSWORD_RESET")
                        .dedupKey("reset:" + resetId)
                        .locale(properties.getEmailLocale())
                        .createdAt(clock.instant())
                        .nextAttemptAt(clock.instant())
                        .build());
    }
}
