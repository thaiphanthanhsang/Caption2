import type { NotificationType } from "./types";
import type { PageResponse } from "./api";
export interface LiveNotification {
  id: string; type: NotificationType; title: string; body: string; createdAt: string;
  read: boolean; bookingId: string | null;
}
export interface NotificationPage extends PageResponse<LiveNotification> { cursor: string }
export const NOTIFICATION_EVENTS = ["booking.pending", "booking.confirmed", "booking.declined", "booking.cancelled", "waitlist.offered", "waitlist.expired", "reminder.upcoming"];
