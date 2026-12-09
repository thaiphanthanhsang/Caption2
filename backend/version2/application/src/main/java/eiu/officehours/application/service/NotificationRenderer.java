package eiu.officehours.application.service;

import eiu.officehours.application.dto.response.NotificationResponse;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.domain.model.Notification;

import lombok.RequiredArgsConstructor;

import tools.jackson.databind.*;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RequiredArgsConstructor
public class NotificationRenderer {
    private final ObjectMapper mapper;
    private final ZoneId institutionZone;

    public String locale(String header) {
        if (header == null) return "en";
        try {
            for (Locale.LanguageRange range : Locale.LanguageRange.parse(header)) {
                if (range.getWeight() == 0) continue;
                if (range.getRange().equals("vi") || range.getRange().startsWith("vi-"))
                    return "vi";
                if (range.getRange().equals("en") || range.getRange().startsWith("en-"))
                    return "en";
            }
        } catch (IllegalArgumentException ignored) {
            /* Header không hợp lệ dùng default, không đưa vào template. */
        }
        return "en";
    }

    public NotificationResponse render(Notification notification, String language) {
        boolean vi = locale(language).equals("vi");
        JsonNode payload = payload(notification.getPayload());
        String lecturer = payload.path("lecturerName").asString(vi ? "giảng viên" : "the lecturer");
        String time = "";
        try {
            time =
                    Instant.parse(payload.path("startAt").asString())
                            .atZone(institutionZone)
                            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        } catch (RuntimeException ignored) {
        }
        String type, title, body;
        switch (notification.getType()) {
            case "booking.pending":
                type = "BOOKING_PENDING";
                title = vi ? "Yêu cầu đặt lịch mới" : "New booking request";
                body =
                        vi
                                ? "Bạn có một yêu cầu hẹn mới cần xem xét."
                                : "A student has requested an appointment for your review.";
                break;
            case "booking.confirmed":
                type = "BOOKING_CONFIRMED";
                title = vi ? "Lịch hẹn đã được xác nhận" : "Booking confirmed";
                body =
                        vi
                                ? "Lịch hẹn với " + lecturer + " đã được xác nhận."
                                : "Your appointment with " + lecturer + " has been confirmed.";
                break;
            case "booking.declined":
                type = "BOOKING_DECLINED";
                title = vi ? "Yêu cầu đã bị từ chối" : "Booking declined";
                body =
                        vi
                                ? "Yêu cầu hẹn với " + lecturer + " đã bị từ chối."
                                : "Your appointment request with " + lecturer + " was declined.";
                break;
            case "booking.cancelled":
                type = "BOOKING_CANCELLED";
                title = vi ? "Lịch hẹn đã bị hủy" : "Booking cancelled";
                body =
                        vi
                                ? "Một lịch hẹn đã bị hủy. Xem chi tiết để biết trạng thái hiện"
                                        + " tại."
                                : "An appointment was cancelled. Open the booking to see its"
                                        + " current status.";
                break;
            case "waitlist.offered":
                type = "WAITLIST_OFFERED";
                title = vi ? "Có lời mời nhận khung giờ" : "Waitlist offer";
                body =
                        vi
                                ? "Bạn có lời mời nhận khung giờ. Kiểm tra thời hạn trong danh sách"
                                        + " chờ."
                                : "A slot has been offered to you. Check the expiry time in your"
                                        + " waitlist.";
                break;
            case "waitlist.expired":
                type = "WAITLIST_EXPIRED";
                title = vi ? "Lời mời đã hết hạn" : "Waitlist offer expired";
                body =
                        vi
                                ? "Một lời mời nhận khung giờ đã hết hạn."
                                : "A waitlist offer has expired.";
                break;
            case "reminder.upcoming":
                type = "REMINDER";
                title = vi ? "Nhắc lịch hẹn sắp tới" : "Upcoming appointment";
                body =
                        vi
                                ? "Bạn có lịch hẹn đã xác nhận sắp diễn ra."
                                : "You have a confirmed appointment coming up.";
                break;
            default:
                type = "REMINDER";
                title = vi ? "Thông báo OfficeHours" : "OfficeHours notification";
                body =
                        vi
                                ? "Mở OfficeHours để xem cập nhật."
                                : "Open OfficeHours to see the update.";
        }
        if (notification.getType().equals("booking.pending")
                && payload.path("groupBooking").asBoolean(false)
                && !payload.path("recipientIsLecturer").asBoolean(false)) {
            body =
                    vi
                            ? "Bạn được thêm vào yêu cầu hẹn nhóm đang chờ giảng viên xác nhận."
                            : "You were added to a group appointment request awaiting lecturer"
                                    + " confirmation.";
        }
        if (payload.has("membershipAction")) {
            if (notification.getType().equals("booking.cancelled"))
                body =
                        vi
                                ? "Bạn đã được gỡ khỏi lịch hẹn nhóm này."
                                : "Your participation in this group appointment was cancelled.";
            else
                body =
                        vi
                                ? "Danh sách thành viên nhóm đã thay đổi. Mở lịch hẹn để xem chi"
                                        + " tiết."
                                : "The group participants changed. Open the booking for details.";
        }
        if (payload.path("administratorReassignment").asBoolean(false)) {
            if (notification.getType().equals("booking.confirmed"))
                body =
                        vi
                                ? "Quản trị viên đã gán lịch hẹn này. Mở lịch hẹn để xem chi tiết."
                                : "An administrator assigned this appointment. Open the booking for"
                                        + " details.";
            if (notification.getType().equals("waitlist.expired")) {
                title = vi ? "Lời mời đã được thu hồi" : "Offer withdrawn";
                body =
                        vi
                                ? "Quản trị viên đã phân bổ lại khung giờ; lời mời trước của bạn đã"
                                        + " được thu hồi."
                                : "An administrator reassigned this slot; your previous offer was"
                                        + " withdrawn.";
            }
        }
        if (!time.isEmpty())
            body += " " + time + " (" + (vi ? "giờ Việt Nam" : "Vietnam time") + ").";
        return new NotificationResponse(
                notification.getId(),
                type,
                title,
                body,
                notification.getCreatedAt(),
                notification.getReadAt() != null,
                notification.getType().equals("booking.cancelled")
                                && payload.has("membershipAction")
                        ? null
                        : uuid(payload, "bookingId"));
    }

    public JsonNode payload(String json) {
        try {
            return mapper.readTree(json);
        } catch (RuntimeException exception) {
            return mapper.createObjectNode();
        }
    }

    public UUID uuid(JsonNode node, String field) {
        try {
            return UUID.fromString(node.path(field).asString());
        } catch (RuntimeException exception) {
            return null;
        }
    }
}
