"use client";
import { useRef, useState } from "react";
import { Card } from "./Card";
import { DiscoveryFeedback } from "./DiscoveryFeedback";
import { WaitlistStatusBadge } from "./WaitlistStatusBadge";
import { Button } from "@/components/ui/button";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import { useNotificationState } from "@/lib/office-hours/notification-provider";
import { officeHoursFetch, requestError } from "@/lib/office-hours/api";
import { schoolDate, schoolTime } from "@/lib/office-hours/discovery";
import type { SlotWaitlist, WaitlistQueueEntry } from "@/lib/office-hours/waitlist";

export function LecturerWaitlistQueue({ lecturerId, semesterId }: { lecturerId: string; semesterId: string }) {
  const { revision } = useNotificationState();
  const [from, setFrom] = useState(""); const [to, setTo] = useState("");
  const [range, setRange] = useState<{ from: string; to: string }>();
  const [error, setError] = useState<string>(); const [pending, setPending] = useState<string>();
  const [notice, setNotice] = useState<string>(); const busy = useRef(false);
  const query = new URLSearchParams(); if (semesterId) query.set("semesterId", semesterId);
  if (range) { query.set("from", range.from); query.set("to", range.to); }
  const list = useDiscovery<SlotWaitlist[]>(lecturerId ? `/lecturers/${lecturerId}/slot-waitlist?${query}` : null, { revision });
  async function offer(slotId: string) {
    if (busy.current) return; busy.current = true; setPending(slotId); setError(undefined); setNotice(undefined);
    try {
      const result = await officeHoursFetch<WaitlistQueueEntry | undefined>(`/slots/${slotId}/waitlist/offer-next`, { method: "POST" });
      setNotice(result ? `An offer is reserved for ${result.studentName}.` : "No eligible candidate, or this slot is still occupied."); list.retry();
    } catch (failure) { setError(requestError(failure)); }
    finally { busy.current = false; setPending(undefined); }
  }
  return <div className="flex flex-col gap-4">
    <p className="text-sm text-[var(--ink-500)]">Offers follow the active allocation policy and current eligibility. Positions show registration order. The default view covers the next 14 days.</p>
    <form className="flex flex-wrap items-end gap-3" onSubmit={(event) => { event.preventDefault(); setRange({ from, to }); }}>
      <label className="text-sm">From<input required type="date" value={from} onChange={(event) => setFrom(event.target.value)} className="block rounded border border-[var(--paper-200)] p-2" /></label>
      <label className="text-sm">To (up to 31 days)<input required type="date" min={from} value={to} onChange={(event) => setTo(event.target.value)} className="block rounded border border-[var(--paper-200)] p-2" /></label>
      <Button type="submit" variant="outline">Apply dates</Button><Button type="button" variant="outline" onClick={() => { setFrom(""); setTo(""); setRange(undefined); }}>Next 14 days</Button>
    </form>
    <DiscoveryFeedback {...list} />
    {error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error}</p>}
    {notice && <p role="status" className="text-sm">{notice}</p>}
    {list.data?.length === 0 && <Card><p>No active waitlist entries in this date range.</p></Card>}
    {list.data?.map((slot) => <Card key={slot.slotId}>
      <div className="mb-3 flex flex-wrap items-center justify-between gap-3"><h3 className="font-semibold">{schoolDate(slot.startAt)} · {schoolTime(slot.startAt)}–{schoolTime(slot.endAt)}</h3><Button variant="outline" disabled={!!pending} onClick={() => offer(slot.slotId)}>{pending === slot.slotId ? "Processing…" : "Offer next eligible student"}</Button></div>
      <div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead><tr><th>Position</th><th>Student</th><th>Status</th><th>Offer deadline</th></tr></thead><tbody>
        {slot.queue.map((entry) => <tr key={entry.id} className="border-t border-[var(--paper-100)]"><td className="py-3">{entry.position ?? "—"}</td><td>{entry.studentName}<span className="block text-xs text-[var(--ink-500)]">{entry.studentEmail}</span></td><td><WaitlistStatusBadge status={entry.status} />{entry.offerExpired && <span className="block text-xs">Deadline reached; awaiting expiry processing</span>}</td><td>{entry.offerExpiresAt ? `${schoolDate(entry.offerExpiresAt)} ${schoolTime(entry.offerExpiresAt)}` : "—"}</td></tr>)}
      </tbody></table></div>
    </Card>)}
  </div>;
}
