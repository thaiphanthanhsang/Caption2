"use client";
import { createContext, useCallback, useContext, useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/auth-context";
import { useI18n } from "@/i18n/provider";
import { officeHoursFetch } from "./api";
import { NOTIFICATION_EVENTS, type NotificationPage } from "./notifications";

type NotificationState = { unreadCount: number | null; revision: number; mode: "connecting" | "live" | "polling"; refresh: () => void };
const Context = createContext<NotificationState>({ unreadCount: null, revision: 0, mode: "connecting", refresh: () => {} });
export function NotificationProvider({ children }: { children: React.ReactNode }) {
  const { user } = useAuth();
  const { locale } = useI18n();
  return user ? <ScopedNotifications key={`${user.id}:${user.role}:${locale}`} locale={locale}>{children}</ScopedNotifications> : children;
}
function ScopedNotifications({ children, locale }: { children: React.ReactNode; locale: string }) {
  const [unreadCount, setUnreadCount] = useState<number | null>(null);
  const [revision, setRevision] = useState(0);
  const [reload, setReload] = useState(0);
  const [mode, setMode] = useState<NotificationState["mode"]>("connecting");
  const refresh = useCallback(() => { setRevision((value) => value + 1); setReload((value) => value + 1); }, []);
  useEffect(() => {
    const controller = new AbortController();
    officeHoursFetch<NotificationPage>("/notifications?unreadOnly=true&size=1", { signal: controller.signal, locale })
      .then((page) => { if (!controller.signal.aborted) setUnreadCount(page.totalElements); }, () => { if (!controller.signal.aborted) setUnreadCount(null); });
    return () => controller.abort();
  }, [locale, reload]);
  useEffect(() => {
    let alive = true;
    const stream = new EventSource("/api/auth/office-hours/notifications/stream");
    let debounce: ReturnType<typeof setTimeout> | undefined;
    const changed = () => { clearTimeout(debounce); debounce = setTimeout(() => { if (alive) refresh(); }, 150); };
    stream.addEventListener("ready", () => { if (alive) { setMode("live"); changed(); } });
    for (const event of NOTIFICATION_EVENTS) stream.addEventListener(event, changed);
    stream.addEventListener("session-expired", () => { if (alive) setMode("polling"); });
    stream.onerror = () => { if (alive) setMode("polling"); };
    // Always reconcile read changes made in other tabs, even while the SSE transport is healthy.
    const timer = setInterval(() => { if (alive) refresh(); }, 15_000);
    return () => { alive = false; clearTimeout(debounce); clearInterval(timer); stream.close(); };
  }, [locale, refresh]);
  return <Context.Provider value={{ unreadCount, revision, mode, refresh }}>{children}</Context.Provider>;
}
export function useNotificationState() { return useContext(Context); }
