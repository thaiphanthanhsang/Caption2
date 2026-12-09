package eiu.officehours.application.port.repository;

import eiu.officehours.application.pagination.*;
import eiu.officehours.domain.model.Notification;

import java.time.Instant;
import java.util.*;

public interface NotificationRepository extends EntityStore<Notification, UUID> {

    Page<Notification> search(
            UUID owner,
            boolean unread,
            boolean hasSince,
            Instant since,
            long after,
            Pageable pageable);

    long cursor(UUID owner);

    List<Notification> findByUserIdAndSequenceNoGreaterThanOrderBySequenceNoAsc(
            UUID userId, long sequence, Pageable pageable);
}
