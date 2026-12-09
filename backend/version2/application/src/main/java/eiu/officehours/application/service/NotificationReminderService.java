package eiu.officehours.application.service;

import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.application.settings.NotificationProperties;
import eiu.officehours.domain.enums.BookingStatus;
import eiu.officehours.domain.model.*;

import lombok.RequiredArgsConstructor;

import tools.jackson.databind.ObjectMapper;

import java.time.*;
import java.util.*;

@RequiredArgsConstructor
public class NotificationReminderService {
    private final DataAccess jdbc;
    private final NotificationProperties properties;
    private final UserRepository users;
    private final SlotRepository slots;
    private final BookingRepository bookings;
    private final BookingParticipantRepository participants;
    private final SemesterService semesters;
    private final NotificationService notifications;
    private final ObjectMapper mapper;
    private final Clock clock;

    public List<UUID> candidates() {
        Instant now = clock.instant();
        // Bỏ những booking đã đủ recipients, để batch đầu không làm đói các booking phía sau.
        return jdbc.query(
                "NotificationReminderService.candidates.1",
                (row, index) -> row.getObject(1, UUID.class),
                now,
                now.plus(properties.getReminderLead()),
                Long.toString(properties.getReminderLead().toSeconds()),
                properties.getBatchSize());
    }

    @UnitOfWork
    public int generate(UUID bookingId) {
        List<UUID> slotIds =
                jdbc.query(
                        "NotificationReminderService.generate.1",
                        (row, index) -> row.getObject(1, UUID.class),
                        bookingId);
        if (slotIds.isEmpty()) return 0;
        List<UUID> owners =
                jdbc.query(
                        "NotificationReminderService.generate.2",
                        (row, index) -> row.getObject(1, UUID.class),
                        bookingId,
                        bookingId,
                        bookingId);
        owners.sort(Comparator.comparing(UUID::toString));
        Map<UUID, User> locked = new HashMap<>();
        // CẦN GIỮ: cùng user → catalog → slot → booking order của P7; không gửi SMTP ở đây.
        for (UUID id : owners) {
            List<UUID> held =
                    jdbc.query(
                            "NotificationReminderService.generate.3",
                            (row, index) -> row.getObject(1, UUID.class),
                            id);
            if (held.isEmpty()) return 0;
            locked.put(id, users.findById(id).orElseThrow());
        }
        semesters.lockForScheduling();
        Slot slot = slots.findLockedById(slotIds.get(0)).orElse(null);
        Booking booking = bookings.findLockedById(bookingId).orElse(null);
        Instant now = clock.instant();
        if (slot == null
                || booking == null
                || booking.getStatus() != BookingStatus.CONFIRMED
                || !slot.getStartAt().isAfter(now)
                || slot.getStartAt().isAfter(now.plus(properties.getReminderLead()))) return 0;
        for (UUID member : participants.findStudentIds(bookingId))
            if (!locked.containsKey(member)) return 0;
        String payload =
                mapper.writeValueAsString(
                        Map.of(
                                "bookingId",
                                bookingId,
                                "lecturerName",
                                slot.getLecturer().getFullName(),
                                "startAt",
                                slot.getStartAt()));
        int count = 0;
        for (User user : locked.values())
            if (user.isActive()) {
                String dedup =
                        "reminder:"
                                + bookingId
                                + ":"
                                + user.getId()
                                + ":"
                                + properties.getReminderLead().toSeconds();
                if (notifications.publish(user, "reminder.upcoming", payload, dedup) != null)
                    count++;
            }
        return count;
    }
}
