"use client";
import { useRef, useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogDescription, DialogTitle } from "@/components/ui/dialog";
import { WeekSlotGrid } from "./WeekSlotGrid";
import { DiscoveryFeedback } from "./DiscoveryFeedback";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import { weekRange, type DiscoverySlot } from "@/lib/office-hours/discovery";
import { submissionKey, type LiveBooking } from "@/lib/office-hours/bookings";
import { officeHoursFetch, requestError } from "@/lib/office-hours/api";

export function RescheduleModal({ open, booking, onClose, onRescheduled }: { open: boolean; booking: LiveBooking | null; onClose: () => void; onRescheduled: (replacement: LiveBooking) => void }) {
  return open && booking ? <RescheduleForm key={booking.id} booking={booking} onClose={onClose} onRescheduled={onRescheduled} /> : null;
}
function RescheduleForm({ booking, onClose, onRescheduled }: { booking: LiveBooking; onClose: () => void; onRescheduled: (replacement: LiveBooking) => void }) {
  const [offset, setOffset] = useState(0);
  const [selected, setSelected] = useState<DiscoverySlot>();
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string>();
  const busy = useRef(false);
  const retry = useRef<{ body: string; key: string } | null>(null);
  const range = weekRange(offset);
  const result = useDiscovery<DiscoverySlot[]>(`/lecturers/${booking.lecturerId}/slots?from=${range.from}&to=${range.to}`);
  async function submit(event: React.FormEvent) {
    event.preventDefault(); if (!selected || busy.current) return;
    busy.current = true; setPending(true); setError(undefined);
    const body = { newSlotId: selected.id }; retry.current = submissionKey(retry.current, body);
    try {
      const replacement = await officeHoursFetch<LiveBooking>(`/bookings/${booking.id}/reschedule`, { method: "POST", body, idempotencyKey: retry.current.key });
      onRescheduled(replacement); onClose();
    } catch (failure) { setError(requestError(failure)); }
    finally { busy.current = false; setPending(false); }
  }
  return <Dialog open onOpenChange={(next) => { if (!next && !pending) onClose(); }}><DialogContent className="sm:max-w-3xl" showCloseButton={!pending}>
    <DialogTitle>Reschedule with {booking.lecturerName}</DialogTitle><DialogDescription>A successful change cancels this booking and creates a new pending request. The server applies its notice period to both appointments.</DialogDescription>
    <form onSubmit={submit} className="flex flex-col gap-4">
      <div className="flex justify-between items-center gap-2"><Button type="button" variant="outline" disabled={pending || offset === 0} onClick={() => { setOffset(offset - 1); setSelected(undefined); }}>Previous week</Button><span className="text-xs">{range.from} – {range.to}</span><Button type="button" variant="outline" disabled={pending} onClick={() => { setOffset(offset + 1); setSelected(undefined); }}>Next week</Button></div>
      <DiscoveryFeedback {...result} />
      {result.data && <WeekSlotGrid slots={result.data.filter((slot) => slot.id !== booking.slotId)} onSelectSlot={(slot) => { if (!pending) setSelected(slot); }} />}
      {selected && <p className="text-sm">Selected: {new Date(selected.startAt).toLocaleString("en-GB", { timeZone: "Asia/Ho_Chi_Minh" })}</p>}
      {error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error} Retry the same selection to retrieve the result if the connection was interrupted.</p>}
      <div className="flex gap-2"><Button type="submit" disabled={!selected || pending}>{pending ? "Saving…" : "Request change"}</Button><Button type="button" variant="outline" disabled={pending} onClick={onClose}>Keep current booking</Button></div>
    </form>
  </DialogContent></Dialog>;
}
