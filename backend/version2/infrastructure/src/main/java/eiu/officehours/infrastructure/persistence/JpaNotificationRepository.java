package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.Notification;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.*;

public interface JpaNotificationRepository extends JpaRepository<Notification, UUID> {
    @Query(
            """
            select notification from Notification notification where notification.user.id=:owner
             and (:unread=false or notification.readAt is null)
             and (:hasSince=false or notification.createdAt>=:since)
             and notification.sequenceNo>:after
            """)
    Page<Notification> search(
            @Param("owner") UUID owner,
            @Param("unread") boolean unread,
            @Param("hasSince") boolean hasSince,
            @Param("since") Instant since,
            @Param("after") long after,
            Pageable pageable);

    @Query(
            "select coalesce(max(notification.sequenceNo),0) from Notification notification where"
                    + " notification.user.id=:owner")
    long cursor(@Param("owner") UUID owner);

    List<Notification> findByUserIdAndSequenceNoGreaterThanOrderBySequenceNoAsc(
            UUID userId, long sequence, Pageable pageable);
}
