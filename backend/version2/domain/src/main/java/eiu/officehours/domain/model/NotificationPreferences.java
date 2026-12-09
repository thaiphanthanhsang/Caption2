package eiu.officehours.domain.model;

import lombok.*;

/**
 * Giá trị lưu trong users.notification_prefs (JSONB), không phải bảng riêng. @Data giúp so sánh
 * thay đổi JSON.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPreferences {

    private boolean bookingConfirmed;

    private boolean bookingDeclined;

    private boolean waitlistOffer;

    private boolean reminders;

    public static NotificationPreferences defaults() {
        return new NotificationPreferences(true, true, true, true);
    }
}
