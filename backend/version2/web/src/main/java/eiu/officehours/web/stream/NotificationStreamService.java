package eiu.officehours.web.stream;

import eiu.officehours.application.port.AccessIdentity;
import eiu.officehours.application.service.*;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.NotificationError;
import eiu.officehours.domain.model.Notification;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class NotificationStreamService {
    private final NotificationService notifications;
    private final NotificationRenderer renderer;
    private final ThreadPoolTaskExecutor executor;
    private final Map<UUID, Connection> connections = new ConcurrentHashMap<>();

    public NotificationStreamService(
            NotificationService notifications,
            NotificationRenderer renderer,
            @Qualifier("notificationStreamExecutor") ThreadPoolTaskExecutor executor) {
        this.notifications = notifications;
        this.renderer = renderer;
        this.executor = executor;
    }

    @RequiredArgsConstructor
    private static class Connection {
        private final UUID id;
        private final AccessIdentity jwt;
        private final String locale;
        private final SseEmitter emitter;
        private long cursor;
        private final AtomicBoolean busy = new AtomicBoolean(false);
    }

    public synchronized SseEmitter open(AccessIdentity jwt, Long after, String language) {
        long cursor = notifications.streamCursor(jwt, after);
        if (connections.size() >= 64)
            throw new AppException(NotificationError.NOTIFICATION_STREAM_LIMIT);
        SseEmitter emitter = new SseEmitter(45000L);
        UUID id = UUID.randomUUID();
        Connection connection = new Connection(id, jwt, renderer.locale(language), emitter);
        connection.cursor = cursor;
        connections.put(id, connection);
        emitter.onCompletion(() -> connections.remove(id));
        emitter.onError(error -> connections.remove(id));
        emitter.onTimeout(() -> close(connection));
        try {
            emitter.send(
                    SseEmitter.event()
                            .name("ready")
                            .reconnectTime(3000)
                            .data(Map.of("cursor", Long.toString(cursor))));
        } catch (Exception exception) {
            close(connection);
        }
        return emitter;
    }

    // CẦN GIỮ: registry chỉ giữ connection của process, dữ liệu/cursor thật ở DB.
    // Bounded executor + busy flag không tạo thread vô hạn hoặc hai batch đảo thứ tự một stream.
    @Scheduled(fixedDelayString = "${app.notifications.stream-delay-ms:2000}")
    public void poll() {
        for (Connection connection : connections.values())
            if (connection.busy.compareAndSet(false, true)) {
                try {
                    executor.execute(() -> send(connection));
                } catch (RuntimeException exception) {
                    connection.busy.set(false);
                    close(connection);
                }
            }
    }

    private void send(Connection connection) {
        try {
            // Mỗi batch mở transaction read riêng và kiểm lại exp/active/role/ver.
            List<Notification> rows = notifications.streamRows(connection.jwt, connection.cursor);
            if (!connections.containsKey(connection.id)) return;
            for (Notification row : rows) {
                connection.emitter.send(
                        SseEmitter.event()
                                .id(Long.toString(row.getSequenceNo()))
                                .name(row.getType())
                                .data(renderer.render(row, connection.locale)));
                connection.cursor = row.getSequenceNo();
            }
            if (rows.isEmpty()) connection.emitter.send(SseEmitter.event().comment("heartbeat"));
        } catch (AppException exception) {
            try {
                connection.emitter.send(
                        SseEmitter.event().name("session-expired").data(Map.of("status", 401)));
            } catch (Exception ignored) {
            }
            close(connection);
        } catch (Exception exception) {
            close(connection);
        } finally {
            connection.busy.set(false);
        }
    }

    private void close(Connection connection) {
        connections.remove(connection.id);
        connection.emitter.complete();
    }
}
