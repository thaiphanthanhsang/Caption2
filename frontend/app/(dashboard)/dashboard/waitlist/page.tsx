"use client";

import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { ChevronDown, ShieldAlert } from "lucide-react";
import { ConfirmModal } from "@/components/ConfirmModal";
import { useToast } from "@/components/ToastProvider";
import { Card } from "@/components/dashboard/Card";
import { WaitlistStatusBadge } from "@/components/dashboard/WaitlistStatusBadge";
import { useAuth } from "@/lib/auth/auth-context";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import { officeHoursFetch, requestError } from "@/lib/office-hours/api";
import { useNotificationState } from "@/lib/office-hours/notification-provider";
import { DiscoveryFeedback } from "@/components/dashboard/DiscoveryFeedback";
import type { LiveBooking } from "@/lib/office-hours/bookings";
import type { LiveWaitlistEntry as WaitlistEntry } from "@/lib/office-hours/waitlist";
import { formatDate, formatTime } from "@/i18n/formatters";
import { useI18n } from "@/i18n/provider";
import { Button } from "@/components/ui/button";
import { FilterTabs } from "@/components/dashboard/FilterTabs";

type Filter = "ALL" | "WAITING" | "OFFERED";

function secondsUntil(iso?: string | null): number {
  if (!iso) return 0;
  return Math.max(0, Math.floor((new Date(iso).getTime() - Date.now()) / 1000));
}

function formatCountdown(totalSeconds: number): string {
  const totalMinutes = Math.floor(totalSeconds / 60);
  const hours = Math.floor(totalMinutes / 60);
  const minutes = totalMinutes % 60;
  return `${hours}:${minutes.toString().padStart(2, "0")}`;
}

function WaitlistEntryCard({
  entry,
  onAccept,
  onDecline,
  expanded,
  onToggle,
  pending,
}: {
  entry: WaitlistEntry;
  onAccept: () => void;
  onDecline: () => void;
  expanded: boolean;
  onToggle: () => void;
  pending: boolean;
}) {
  const { locale, t } = useI18n();
  const [remainingSeconds, setRemainingSeconds] = useState(() => secondsUntil(entry.offeredExpiresAt));

  useEffect(() => {
    if (entry.status !== "OFFERED" || !entry.offeredExpiresAt) return;
    const tick = () => setRemainingSeconds(secondsUntil(entry.offeredExpiresAt));
    const first = window.setTimeout(tick, 0);
    const timer = window.setInterval(tick, 1000);
    return () => { window.clearTimeout(first); window.clearInterval(timer); };
  }, [entry.offeredExpiresAt, entry.status]);

  if (entry.status === "OFFERED" && entry.offeredStartAt && entry.offeredExpiresAt) {
    return (
      <Card className="rounded-[15px] border-[var(--info-500)] p-[18px] shadow-[0_8px_24px_rgba(124,92,255,0.1)]">
        <Button variant="bare" size="bare"
          type="button"
          onClick={onToggle}
          aria-expanded={expanded}
          aria-controls={`waitlist-entry-${entry.id}`}
          className="flex w-full items-start justify-between gap-3.5 text-left"
        >
          <div className="min-w-0">
            <WaitlistStatusBadge status={entry.status} labelOverride={t("waitlist.offerWaiting")} />
            <h3 className="mt-[11px] text-sm font-semibold tracking-[-0.02em] text-[var(--ink-900)]">{entry.lecturerName}</h3>
            <p className="mt-1 text-[11px] text-[var(--ink-500)]">
              {entry.department || t("waitlist.requestedSlot")} · {entry.desiredSlotLabel}
            </p>
          </div>
          <div className="flex shrink-0 items-start gap-3">
            <div className="grid justify-items-end gap-1.5 text-[11px] font-bold text-[var(--warning-700)]">
              <span>{t("waitlist.expiresIn")}</span>
              <strong className="text-lg tracking-[-0.04em] text-[var(--ink-900)] tabular-nums">
                {remainingSeconds > 0 ? formatCountdown(remainingSeconds) : t("waitlist.status.expired")}
              </strong>
            </div>
            <ChevronDown className={`mt-0.5 h-4 w-4 text-[var(--ink-400)] transition-transform ${expanded ? "rotate-180" : ""}`} aria-hidden="true" />
          </div>
        </Button>

        {expanded && (
          <div id={`waitlist-entry-${entry.id}`}>
            <div className="my-4 flex flex-wrap gap-x-[18px] gap-y-2 border-y border-[var(--paper-100)] py-3 text-[11px] text-[var(--ink-700)]">
              <span>{formatDate(entry.offeredStartAt, locale, { weekday: "short", month: "long", day: "numeric" })}</span>
              <span>{formatTime(entry.offeredStartAt, locale)}</span>
              <span>{entry.department || t("waitlist.requestedSlot")}</span>
            </div>
          </div>
        )}

        <div className="mt-4 flex flex-wrap gap-2">
          <Button
            type="button"
            disabled={pending || entry.offerExpired}
            onClick={onAccept}
            className="min-h-[38px] border border-[var(--brand-500)] font-extrabold shadow-[0_5px_14px_rgba(52,101,224,0.17)]"
          >
            {t("waitlist.acceptOffer")}
          </Button>
          <Button
            type="button"
            variant="outline"
            disabled={pending || entry.offerExpired}
            onClick={onDecline}
            className="min-h-[38px] font-extrabold text-[var(--ink-700)] hover:border-[var(--brand-300)] hover:bg-[var(--brand-50)] hover:text-[var(--brand-700)]"
          >
            {t("waitlist.decline")}
          </Button>
        </div>
      </Card>
    );
  }

  return (
    <Card className="flex flex-col items-stretch gap-4 rounded-[15px] p-[15px_17px]">
      <Button variant="bare" size="bare"
        type="button"
        onClick={onToggle}
        aria-expanded={expanded}
        aria-controls={`waitlist-entry-${entry.id}`}
        className="flex w-full items-center justify-between gap-4 text-left"
      >
        <div className="min-w-0">
          <h3 className="text-sm font-semibold tracking-[-0.02em] text-[var(--ink-900)]">{entry.lecturerName}</h3>
          <p className="mt-1 text-[11px] text-[var(--ink-500)]">
            {entry.department || t("waitlist.requestedSlot")} · {entry.desiredSlotLabel}
          </p>
        </div>
        <div className="flex shrink-0 items-center gap-3">
          {entry.status === "WAITING" ? (
            <span className="whitespace-nowrap text-xs font-extrabold text-[var(--brand-700)]">
              {t("waitlist.position")} #{entry.position}
            </span>
          ) : (
            <WaitlistStatusBadge status={entry.status} />
          )}
          <ChevronDown className={`h-4 w-4 text-[var(--ink-400)] transition-transform ${expanded ? "rotate-180" : ""}`} aria-hidden="true" />
        </div>
      </Button>
      {expanded && (
        <div id={`waitlist-entry-${entry.id}`}
        className="mt-3 flex flex-wrap items-center gap-x-5 gap-y-2 border-t border-[var(--paper-100)] pt-3 text-[11px] text-[var(--ink-600)]">
          <span>{t("waitlist.requestedSlot")}: {entry.desiredSlotLabel}</span>
          {entry.status === "WAITING" && <span>{t("waitlist.position")} #{entry.position}</span>}
        </div>
      )}
      {entry.status === "WAITING" && <Button variant="outline" disabled={pending} onClick={onDecline}>Leave queue</Button>}
      {entry.bookingId && <Link className="text-sm font-semibold text-[var(--brand-600)]" href={`/dashboard/bookings/${entry.bookingId}`}>View booking</Link>}
    </Card>
  );
}

export default function WaitlistPage() {
  const { user } = useAuth();
  if (!user) return <p role="status">Loading…</p>;
  if (user.role !== "STUDENT") return <p>Students can manage their own queue here. Lecturers and administrators can view queues from Availability.</p>;
  return <StudentWaitlist key={user.id} />;
}

function StudentWaitlist() {
  const { t } = useI18n();
  const { revision, refresh } = useNotificationState();
  const list = useDiscovery<WaitlistEntry[]>("/waitlist/me", { revision });
  const entries = list.data ?? [];
  const [expandedId, setExpandedId] = useState<string | null>(null);
  const [filter, setFilter] = useState<Filter>("ALL");
  const [confirmation, setConfirmation] = useState<WaitlistEntry | null>(null);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string>();
  const [accepted, setAccepted] = useState<string>();
  const busy = useRef(false);
  const toast = useToast();

  async function mutate(entry: WaitlistEntry, action: "accept" | "decline" | "leave") {
    if (busy.current) return;
    busy.current = true; setPending(true); setError(undefined);
    try {
      if (action === "leave") await officeHoursFetch<void>(`/waitlist/${entry.id}`, { method: "DELETE" });
      else {
        const result = await officeHoursFetch<LiveBooking | WaitlistEntry>(`/waitlist/${entry.id}/${action}`, { method: "POST", body: { offerVersion: entry.offerVersion } });
        if (action === "accept") { setAccepted(result.id); toast.success(t("waitlist.offerAccepted")); }
        else toast.show("neutral", t("waitlist.offerDeclined"));
      }
      setConfirmation(null); setExpandedId(null); list.retry(); refresh();
    } catch (failure) {
      setError(requestError(failure)); setConfirmation(null); list.retry();
    } finally { busy.current = false; setPending(false); }
  }

  const filtered = filter === "ALL" ? entries : entries.filter((entry) => entry.status === filter);
  return <div className="w-full max-w-[1060px]">
    <div className="mb-6 flex flex-wrap items-end justify-between gap-4">
      <div><h1 className="text-3xl font-bold tracking-tight text-[var(--ink-900)]">{t("waitlist.title")}</h1><p className="mt-2 text-sm text-[var(--ink-500)]">{t("waitlist.description")}</p></div>
      <Link href="/dashboard/lecturers" className="text-sm font-semibold text-[var(--brand-600)]">{t("waitlist.browseOpenSlots")}</Link>
    </div>
    <p className="mb-4 text-sm text-[var(--ink-500)]">{t("waitlist.policyOrderDescription")}</p>
    <DiscoveryFeedback {...list} />
    {error && <p role="alert" className="mb-4 text-sm text-[var(--coral-700)]">{error}</p>}
    {accepted && <p role="status" className="mb-4"><Link href={`/dashboard/bookings/${accepted}`} className="font-semibold text-[var(--brand-600)]">View confirmed booking</Link></p>}
    {list.data && <>
      <div className="mb-5 grid grid-cols-2 gap-3">
        <Card><p className="text-sm text-[var(--ink-500)]">{t("waitlist.inQueue")}</p><strong className="text-2xl">{entries.filter((entry) => entry.status === "WAITING").length}</strong></Card>
        <Card><p className="text-sm text-[var(--ink-500)]">{t("waitlist.offersWaiting")}</p><strong className="text-2xl">{entries.filter((entry) => entry.status === "OFFERED" && !entry.offerExpired).length}</strong></Card>
      </div>
      <FilterTabs<Filter> variant="compact" className="mb-5" options={[{ value: "ALL", label: t("waitlist.all") }, { value: "WAITING", label: t("waitlist.waiting") }, { value: "OFFERED", label: t("waitlist.offered") }]} value={filter} onChange={setFilter} />
      {filtered.length === 0 ? <Card><p className="text-sm text-[var(--ink-500)]">{t("waitlist.nothing")}</p></Card> : <div className="grid gap-3">
        {filtered.map((entry) => <WaitlistEntryCard key={entry.id} entry={entry} pending={pending} onAccept={() => void mutate(entry, "accept")} onDecline={() => setConfirmation(entry)} expanded={expandedId === entry.id} onToggle={() => setExpandedId((current) => current === entry.id ? null : entry.id)} />)}
      </div>}
    </>}
    <ConfirmModal open={confirmation !== null} icon={ShieldAlert} title={confirmation?.status === "WAITING" ? "Leave this queue?" : t("waitlist.declineQuestion")} description={confirmation?.status === "WAITING" ? "You will lose your current queue position." : t("waitlist.declineDescription")} confirmLabel={confirmation?.status === "WAITING" ? "Leave queue" : t("waitlist.declineOffer")} cancelLabel={t("bookings.neverMind")} pending={pending} onCancel={() => { if (!pending) setConfirmation(null); }} onConfirm={() => { if (confirmation) void mutate(confirmation, confirmation.status === "WAITING" ? "leave" : "decline"); }} />
  </div>;
}
