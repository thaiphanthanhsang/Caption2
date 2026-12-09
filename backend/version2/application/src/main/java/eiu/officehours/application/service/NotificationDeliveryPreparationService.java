package eiu.officehours.application.service;

import eiu.officehours.application.dto.response.NotificationResponse;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.enums.*;
import eiu.officehours.domain.model.*;

import lombok.*;

import tools.jackson.databind.JsonNode;

import java.time.*;
import java.util.*;

@RequiredArgsConstructor
public class NotificationDeliveryPreparationService {
    private final UserRepository users;
    private final PasswordResetTokenRepository resetTokens;
    private final NotificationRepository notifications;
    private final BookingRepository bookings;
    private final BookingParticipantRepository participants;
    private final WaitlistEntryRepository waitlists;
    private final NotificationRenderer renderer;
    private final ResetTokenDerivationService derivation;
    private final RandomTokenService randomTokens;
    private final MailLinks mail;
    private final Clock clock;

    @Getter
    @AllArgsConstructor
    public static class PreparedMail {
        private final String recipient;
        private final String subject;
        private final String text;
        private final String skipReason;

        @Override
        public String toString() {
            return "PreparedMail[REDACTED]";
        }
    }

    private PreparedMail skip(String reason) {
        return new PreparedMail(null, null, null, reason);
    }

    @UnitOfWork(readOnly = true)
    public PreparedMail prepare(NotificationDelivery delivery) {
        User user = users.findById(delivery.getUserId()).orElse(null);
        if (user == null || !user.isActive()) return skip("USER_INACTIVE");
        Instant now = clock.instant();
        boolean vi = delivery.getLocale().equals("vi");
        if (delivery.getKind().equals("PASSWORD_RESET")) {
            PasswordResetToken token =
                    resetTokens.findById(delivery.getResetTokenId()).orElse(null);
            if (token == null
                    || !token.getUser().getId().equals(user.getId())
                    || token.getUsedAt() != null
                    || !token.getExpiresAt().isAfter(now)) return skip("RESET_INVALIDATED");
            String raw = derivation.derive(token.getId());
            if (!randomTokens.hashToken(raw).equals(token.getTokenHash()))
                return skip("RESET_KEY_CHANGED");
            return new PreparedMail(
                    user.getEmail(),
                    vi ? "Đặt lại mật khẩu OfficeHours" : "Reset your OfficeHours password",
                    (vi
                                    ? "Dùng liên kết một lần này để đặt lại mật khẩu trước "
                                    : "Use this one-time link to reset your password before ")
                            + token.getExpiresAt()
                            + ":\n"
                            + mail.link("/reset-password?token=" + raw),
                    null);
        }
        Notification notification =
                notifications.findById(delivery.getNotificationId()).orElse(null);
        if (notification == null || !notification.getUser().getId().equals(user.getId()))
            return skip("INVALID_RECIPIENT");
        if (!Set.of(
                        "booking.pending",
                        "booking.confirmed",
                        "booking.declined",
                        "booking.cancelled",
                        "waitlist.offered",
                        "waitlist.expired",
                        "reminder.upcoming")
                .contains(notification.getType())) return skip("UNKNOWN_TYPE");
        if (!enabled(user.getNotificationPrefs(), notification.getType()))
            return skip("PREFERENCE_DISABLED");
        JsonNode payload = renderer.payload(notification.getPayload());
        UUID bookingId = renderer.uuid(payload, "bookingId");
        if (notification.getType().startsWith("booking.")
                || notification.getType().equals("reminder.upcoming")) {
            Booking booking =
                    bookingId == null ? null : bookings.findDetailById(bookingId).orElse(null);
            if (booking == null) return skip("BOOKING_MISSING");
            boolean viewer =
                    user.getId().equals(booking.getStudent().getId())
                            || user.getId().equals(booking.getLecturerId())
                            || participants.existsByBookingIdAndStudentId(
                                    booking.getId(), user.getId());
            boolean removalReceipt =
                    notification.getType().equals("booking.cancelled")
                            && payload.path("membershipAction").asString("").equals("REMOVED")
                            && user.getId().equals(renderer.uuid(payload, "affectedStudentId"))
                            && !viewer;
            if (!viewer && !removalReceipt) return skip("RECIPIENT_REMOVED");
            if (viewer
                    && notification.getType().equals("booking.cancelled")
                    && payload.path("membershipAction").asString("").equals("REMOVED"))
                return skip("SUPERSEDED");
            BookingStatus status = booking.getStatus();
            if (notification.getType().equals("booking.pending") && status != BookingStatus.PENDING)
                return skip("SUPERSEDED");
            if (notification.getType().equals("booking.declined")
                    && status != BookingStatus.DECLINED) return skip("SUPERSEDED");
            if (notification.getType().equals("booking.cancelled")
                    && status != BookingStatus.CANCELLED
                    && !removalReceipt) return skip("SUPERSEDED");
            if (notification.getType().equals("booking.confirmed")
                    || notification.getType().equals("reminder.upcoming"))
                if (status != BookingStatus.CONFIRMED
                        || !booking.getSlot().getStartAt().isAfter(now)) return skip("SUPERSEDED");
        } else if (notification.getType().startsWith("waitlist.")) {
            UUID entryId = renderer.uuid(payload, "waitlistId");
            WaitlistEntry entry = entryId == null ? null : waitlists.findById(entryId).orElse(null);
            if (entry == null || !entry.getStudent().getId().equals(user.getId()))
                return skip("INVALID_RECIPIENT");
            // CẦN GIỮ: cùng UUID có thể rejoin. Email của phiên bản offer cũ phải bỏ qua.
            // Payload P8 chưa có version chỉ hợp lệ với entry legacy version 0.
            JsonNode version = payload.get("offerVersion");
            if (version == null
                    ? entry.getOfferVersion() != 0
                    : !version.isIntegralNumber() || version.asLong() != entry.getOfferVersion())
                return skip("SUPERSEDED");
            if (notification.getType().equals("waitlist.offered")
                    && (entry.getStatus() != WaitlistStatus.OFFERED
                            || entry.getOfferExpiresAt() == null
                            || !entry.getOfferExpiresAt().isAfter(now)))
                return skip("OFFER_EXPIRED");
            if (notification.getType().equals("waitlist.expired")
                    && entry.getStatus() != WaitlistStatus.EXPIRED
                    && !(entry.getStatus() == WaitlistStatus.CANCELLED
                            && payload.path("administratorReassignment").asBoolean(false)))
                return skip("SUPERSEDED");
        } else return skip("UNKNOWN_TYPE");
        NotificationResponse dto = renderer.render(notification, delivery.getLocale());
        String path =
                notification.getType().equals("booking.cancelled")
                                && payload.has("membershipAction")
                        ? "/dashboard/bookings"
                        : bookingId == null
                                ? "/dashboard/waitlist"
                                : "/dashboard/bookings/" + bookingId;
        return new PreparedMail(
                user.getEmail(), dto.getTitle(), dto.getBody() + "\n\n" + mail.link(path), null);
    }

    private boolean enabled(NotificationPreferences prefs, String type) {
        if (prefs == null) prefs = NotificationPreferences.defaults();
        switch (type) {
            case "booking.confirmed":
                return prefs.isBookingConfirmed();
            case "booking.declined":
                return prefs.isBookingDeclined();
            case "waitlist.offered":
            case "waitlist.expired":
                return prefs.isWaitlistOffer();
            case "reminder.upcoming":
                return prefs.isReminders();
            default:
                return true;
        }
    }
}
