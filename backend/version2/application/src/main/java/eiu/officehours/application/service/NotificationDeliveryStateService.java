package eiu.officehours.application.service;

import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.NotificationDeliveryRepository;
import eiu.officehours.application.settings.NotificationProperties;
import eiu.officehours.domain.model.NotificationDelivery;

import lombok.RequiredArgsConstructor;

import java.time.*;
import java.util.*;

@RequiredArgsConstructor
public class NotificationDeliveryStateService {
    private final DataAccess jdbc;
    private final NotificationDeliveryRepository deliveries;
    private final NotificationProperties properties;
    private final Clock clock;

    @UnitOfWork(propagation = UnitOfWork.Propagation.REQUIRES_NEW)
    public NotificationDelivery claim() {
        Instant now = clock.instant();
        jdbc.update("NotificationDeliveryStateService.claim.1", now, properties.getMaxAttempts());
        List<UUID> ids =
                jdbc.query(
                        "NotificationDeliveryStateService.claim.2",
                        (row, index) -> row.getObject(1, UUID.class),
                        properties.getMaxAttempts(),
                        now,
                        now);
        if (ids.isEmpty()) return null;
        NotificationDelivery delivery = deliveries.findById(ids.get(0)).orElseThrow();
        delivery.setAttempts(delivery.getAttempts() + 1);
        delivery.setStatus("PROCESSING");
        delivery.setClaimToken(UUID.randomUUID());
        delivery.setLeaseUntil(now.plus(properties.getLease()));
        return delivery;
    }

    @UnitOfWork(propagation = UnitOfWork.Propagation.REQUIRES_NEW)
    public void finish(NotificationDelivery claimed, String status, String reason) {
        Instant now = clock.instant();
        // CẦN GIỮ: claim token ngăn worker chậm ghi đè kết quả sau khi lease đã bị reclaim.
        jdbc.update(
                "NotificationDeliveryStateService.finish.1",
                status,
                reason,
                status.equals("SENT") ? now : null,
                claimed.getId(),
                claimed.getClaimToken(),
                now);
    }

    @UnitOfWork(propagation = UnitOfWork.Propagation.REQUIRES_NEW)
    public void fail(NotificationDelivery claimed, String failure) {
        Instant now = clock.instant();
        long seconds =
                Math.min(
                        3600,
                        properties.getRetryDelay().toSeconds()
                                * (1L << Math.min(claimed.getAttempts() - 1, 16)));
        String status = claimed.getAttempts() >= properties.getMaxAttempts() ? "DEAD" : "RETRY";
        jdbc.update(
                "NotificationDeliveryStateService.fail.1",
                status,
                failure,
                now.plusSeconds(seconds),
                claimed.getId(),
                claimed.getClaimToken(),
                now);
    }
}
