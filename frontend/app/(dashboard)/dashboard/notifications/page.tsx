"use client";
import { useRef, useState } from "react";
import { useRouter } from "next/navigation";
import { Radio } from "lucide-react";
import { useI18n } from "@/i18n/provider";
import { Card } from "@/components/dashboard/Card";
import { FilterTabs } from "@/components/dashboard/FilterTabs";
import { NotificationItem } from "@/components/dashboard/NotificationItem";
import { DiscoveryFeedback } from "@/components/dashboard/DiscoveryFeedback";
import { Button } from "@/components/ui/button";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import { useNotificationState } from "@/lib/office-hours/notification-provider";
import { officeHoursFetch, requestError } from "@/lib/office-hours/api";
import type { NotificationPage, LiveNotification } from "@/lib/office-hours/notifications";

export default function NotificationsPage() {
  const { locale } = useI18n();
  const vi = locale === "vi";
  const router = useRouter();
  const state = useNotificationState();
  const [filter, setFilter] = useState("ALL");
  const [page, setPage] = useState(0);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string>();
  const busy = useRef(false);
  const result = useDiscovery<NotificationPage>(`/notifications?page=${page}&size=20&unreadOnly=${filter === "UNREAD"}`, { locale, revision: state.revision });
  async function mark(notification?: LiveNotification) {
    if (busy.current) return; busy.current = true; setPending(true); setError(undefined);
    try {
      await officeHoursFetch(notification ? `/notifications/${notification.id}/read` : "/notifications/read-all", { method: "POST" });
      state.refresh();
      if (notification?.bookingId) router.push(`/dashboard/bookings/${notification.bookingId}`);
      else if (notification?.type === "WAITLIST_OFFERED") router.push("/dashboard/waitlist");
    } catch (failure) { setError(requestError(failure)); }
    finally { busy.current = false; setPending(false); }
  }
  return <div className="flex flex-col gap-5 max-w-2xl">
    <div className="flex items-center justify-between gap-3"><h1 className="text-2xl font-bold">{vi ? "Thông báo" : "Notifications"}</h1>
      <Button variant="link-brand" disabled={pending || !state.unreadCount} onClick={() => void mark()}>{vi ? "Đánh dấu tất cả đã đọc" : "Mark all read"}</Button>
    </div>
    <div className="flex flex-wrap items-center justify-between gap-3">
      <FilterTabs options={[{ value: "ALL", label: vi ? "Tất cả" : "All" }, { value: "UNREAD", label: `${vi ? "Chưa đọc" : "Unread"}${state.unreadCount !== null ? ` (${state.unreadCount})` : ""}` }]} value={filter} onChange={(value) => { setFilter(value); setPage(0); }} />
      <span className="inline-flex gap-1.5 items-center text-xs text-[var(--ink-500)]"><Radio className="w-3.5 h-3.5" />{state.mode === "live" ? (vi ? "Đang kết nối trực tiếp" : "Live updates") : state.mode === "connecting" ? (vi ? "Đang kết nối…" : "Connecting…") : (vi ? "Kiểm tra mỗi 15 giây" : "Polling every 15 seconds")}</span>
    </div>
    {error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error}</p>}
    <DiscoveryFeedback {...result} />
    {result.data && <Card className="p-0 overflow-hidden">{result.data.content.length ? result.data.content.map((notification) => <NotificationItem key={notification.id} notification={notification} disabled={pending} onClick={() => void mark(notification)} />) : <p className="text-sm text-[var(--ink-500)] text-center py-8">{vi ? "Không có thông báo phù hợp." : "No matching notifications."}</p>}</Card>}
    {result.data && <div className="flex gap-3 items-center"><Button variant="outline" disabled={pending || page === 0} onClick={() => setPage(page - 1)}>{vi ? "Trước" : "Previous"}</Button><span className="text-sm">{vi ? "Trang" : "Page"} {page + 1}</span><Button variant="outline" disabled={pending || page + 1 >= result.data.totalPages} onClick={() => setPage(page + 1)}>{vi ? "Sau" : "Next"}</Button></div>}
  </div>;
}
