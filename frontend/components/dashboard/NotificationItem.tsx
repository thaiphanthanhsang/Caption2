import { Button } from "@/components/ui/button";
import type { LiveNotification } from "@/lib/office-hours/notifications";
import { NOTIFICATION_TYPE_CONFIG, notificationTone } from "@/lib/ui/notification-config";
import { useI18n } from "@/i18n/provider";
import { formatDateTime } from "@/i18n/formatters";
import { IconChip } from "./IconChip";

export function NotificationItem({
  notification,
  onClick,
  disabled = false,
}: {
  notification: LiveNotification;
  onClick?: () => void;
  disabled?: boolean;
}) {
  const { locale } = useI18n();
  const { icon } = NOTIFICATION_TYPE_CONFIG[notification.type];
  const tone = notificationTone(notification.type);

  return (
    <Button variant="bare" size="bare"
      type="button"
      onClick={onClick}
      disabled={disabled}
      className={`w-full flex items-start gap-3 px-5 py-4 text-left border-b border-[var(--paper-100)] last:border-0 transition-colors hover:bg-[var(--paper-50)] ${
        notification.read ? "" : "bg-[var(--brand-50)]"
      }`}
    >
      <IconChip icon={icon} tone={tone} />
      <span className="min-w-0 flex-1">
        <span className="flex items-center gap-2">
          <span className="font-semibold text-sm text-[var(--ink-900)] truncate">{notification.title}</span>
          {!notification.read && <span className="w-1.5 h-1.5 rounded-full bg-[var(--brand-500)] shrink-0" />}
        </span>
        <span className="block text-[13px] text-[var(--ink-600)] mt-0.5">{notification.body}</span>
        <span className="block text-[12px] text-[var(--ink-500)] tabular-nums mt-1">
          {formatDateTime(notification.createdAt, locale, { timeZone: "Asia/Ho_Chi_Minh", dateStyle: "short", timeStyle: "short" })}
        </span>
      </span>
    </Button>
  );
}
