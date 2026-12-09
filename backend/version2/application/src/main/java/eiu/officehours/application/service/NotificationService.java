package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.NotificationQuery;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import lombok.RequiredArgsConstructor;

import java.time.*;
import java.util.*;

@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notifications;
    private final UserRepository users;
    private final CurrentUserService currentUserService;
    private final NotificationQueueService queue;
    private final NotificationRenderer renderer;
    private final DataAccess jdbc;
    private final Clock clock;

    @UnitOfWork(propagation = UnitOfWork.Propagation.MANDATORY)
    public UUID publish(User recipient, String type, String payload, String dedupKey) {
        if (!Set.of(
                        "booking.pending",
                        "booking.confirmed",
                        "booking.declined",
                        "booking.cancelled",
                        "waitlist.offered",
                        "waitlist.expired",
                        "reminder.upcoming")
                .contains(type))
            throw new IllegalArgumentException("Unsupported notification type");
        // CẦN GIỮ: business caller đã khóa users trước đây. Khóa publish giữ sequence
        // theo thứ tự COMMIT, tránh SSE cursor nhảy qua transaction chưa commit có sequence nhỏ
        // hơn.
        // Không giữ khóa này khi SMTP; không đẩy SSE trước commit.
        jdbc.execute("NotificationService.publish.1");
        UUID id = UUID.randomUUID();
        List<UUID> inserted =
                jdbc.query(
                        "NotificationService.publish.2",
                        (row, index) -> row.getObject(1, UUID.class),
                        id,
                        recipient.getId(),
                        type,
                        payload,
                        clock.instant(),
                        dedupKey);
        if (inserted.isEmpty()) return null;
        queue.notification(recipient.getId(), id);
        return id;
    }

    @UnitOfWork(readOnly = true, isolation = UnitOfWork.Isolation.REPEATABLE_READ)
    public NotificationPageResponse list(
            AccessIdentity jwt, NotificationQuery query, String language) {
        User actor = actor(jwt);
        long cursor = notifications.cursor(actor.getId());
        long after = query.getAfter() == null ? 0 : query.getAfter();
        validateCursor(after, cursor);
        Page<Notification> rows =
                notifications.search(
                        actor.getId(),
                        query.isUnreadOnly(),
                        query.getSince() != null,
                        query.getSince() == null ? Instant.EPOCH : query.getSince(),
                        after,
                        PageRequest.of(
                                query.getPage(),
                                query.getSize(),
                                Sort.by(Sort.Direction.DESC, "sequenceNo")));
        List<NotificationResponse> content = new ArrayList<>();
        for (Notification row : rows) content.add(renderer.render(row, language));
        return new NotificationPageResponse(
                content,
                rows.getTotalElements(),
                rows.getTotalPages(),
                rows.getNumber(),
                rows.getSize(),
                Long.toString(cursor));
    }

    @UnitOfWork
    public void read(AccessIdentity jwt, UUID id) {
        User user = currentUserService.lock(jwt);
        int updated = jdbc.update("NotificationService.read.1", clock.instant(), id, user.getId());
        if (updated == 0) throw new AppException(NotificationError.NOTIFICATION_NOT_FOUND);
    }

    @UnitOfWork
    public void readAll(AccessIdentity jwt) {
        User user = currentUserService.lock(jwt);
        jdbc.update("NotificationService.readAll.1", clock.instant(), user.getId());
    }

    @UnitOfWork(readOnly = true)
    public long streamCursor(AccessIdentity jwt, Long after) {
        User user = actor(jwt);
        long cursor = notifications.cursor(user.getId());
        if (after != null) validateCursor(after, cursor);
        return after == null ? cursor : after;
    }

    @UnitOfWork(readOnly = true)
    public List<Notification> streamRows(AccessIdentity jwt, long after) {
        User user = actor(jwt);
        return notifications.findByUserIdAndSequenceNoGreaterThanOrderBySequenceNoAsc(
                user.getId(), after, PageRequest.of(0, 50));
    }

    private User actor(AccessIdentity jwt) {
        User user =
                users.findById(UUID.fromString(jwt.getSubject()))
                        .orElseThrow(() -> new AppException(AuthError.UNAUTHENTICATED));
        if (!AccountIdentity.matches(user, jwt)
                || jwt.getExpiresAt() == null
                || !jwt.getExpiresAt().isAfter(clock.instant()))
            throw new AppException(AuthError.UNAUTHENTICATED);
        return user;
    }

    private void validateCursor(long after, long cursor) {
        if (after < 0 || after > cursor)
            throw new AppException(NotificationError.INVALID_NOTIFICATION_CURSOR);
    }
}
