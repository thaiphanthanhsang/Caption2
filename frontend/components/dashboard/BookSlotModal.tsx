"use client";
import { useRef, useState } from "react";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogDescription, DialogTitle } from "@/components/ui/dialog";
import { FormField, TextInput } from "./FormField";
import { schoolDate, schoolTime, type DiscoverySlot } from "@/lib/office-hours/discovery";
import { submissionKey, type LiveBooking } from "@/lib/office-hours/bookings";
import { OfficeHoursApiError, officeHoursFetch, requestError } from "@/lib/office-hours/api";
import { JoinWaitlistButton } from "./JoinWaitlistButton";
import { Textarea } from "@/components/ui/textarea";

export function BookSlotModal({ open, slot, lecturerName, onClose, onBooked }: {
  open: boolean; slot: DiscoverySlot | null; lecturerName: string; onClose: () => void; onBooked: (booking: LiveBooking) => void;
}) {
  return open && slot ? <BookingForm key={slot.id} slot={slot} lecturerName={lecturerName} onClose={onClose} onBooked={onBooked} /> : null;
}
function BookingForm({ slot, lecturerName, onClose, onBooked }: { slot: DiscoverySlot; lecturerName: string; onClose: () => void; onBooked: (booking: LiveBooking) => void }) {
  const [topic, setTopic] = useState("");
  const [participantEmails, setParticipantEmails] = useState("");
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string>();
  const [waitlistAvailable, setWaitlistAvailable] = useState(false);
  const [submitted, setSubmitted] = useState<LiveBooking>();
  const busy = useRef(false);
  const retry = useRef<{ body: string; key: string } | null>(null);
  async function submit(event: React.FormEvent) {
    event.preventDefault(); if (busy.current) return;
    busy.current = true; setPending(true); setError(undefined);
    const emails = participantEmails.split(/[\n,;]/).map((email) => email.trim()).filter(Boolean);
    const body = { slotId: slot.id, topic: topic.trim() || null, ...(emails.length ? { participantEmails: emails } : {}) };
    retry.current = submissionKey(retry.current, body);
    try {
      const booking = await officeHoursFetch<LiveBooking>(emails.length ? "/bookings/group" : "/bookings", { method: "POST", body, idempotencyKey: retry.current.key });
      setSubmitted(booking); onBooked(booking);
    } catch (failure) {
      setError(requestError(failure));
      setWaitlistAvailable(failure instanceof OfficeHoursApiError && failure.status === 409 && (failure.problem?.details as { waitlistAvailable?: boolean } | undefined)?.waitlistAvailable === true);
    }
    finally { busy.current = false; setPending(false); }
  }
  return <Dialog open onOpenChange={(next) => { if (!next && !pending) onClose(); }}><DialogContent className="sm:max-w-md" showCloseButton={!pending}>
    <DialogTitle>{submitted ? "Request sent" : "Request a booking"}</DialogTitle>
    <DialogDescription>{lecturerName} · {schoolDate(slot.startAt)} · {schoolTime(slot.startAt)}–{schoolTime(slot.endAt)} (Vietnam time)</DialogDescription>
    {submitted ? <div className="flex flex-col gap-4"><p className="text-sm">Your request was saved. Open the booking to see its current status. Other students may request this slot until the lecturer confirms one request.</p><Link className="text-[var(--brand-600)] font-semibold" href={`/dashboard/bookings/${submitted.id}`}>View booking</Link><Button onClick={onClose}>Done</Button></div> : <form onSubmit={submit} className="flex flex-col gap-4">
      <FormField label="Topic (optional)"><TextInput maxLength={255} value={topic} disabled={pending} onChange={(event) => setTopic(event.target.value)} /></FormField>
      <FormField label="Additional participants (optional)"><Textarea value={participantEmails} disabled={pending} onChange={(event) => setParticipantEmails(event.target.value)} placeholder="One existing student email per line" maxLength={12500} /></FormField>
      <p className="text-xs text-[var(--ink-500)]">Group requests include you and the additional students. The slot must have enough capacity and everyone must be available.</p>
      {error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error}</p>}
      {waitlistAvailable && <JoinWaitlistButton slotId={slot.id} />}
      <div className="flex gap-2"><Button disabled={pending || !slot.available || slot.conflict} type="submit">{pending ? "Sending…" : "Request booking"}</Button><Button disabled={pending} variant="outline" type="button" onClick={onClose}>Cancel</Button></div>
    </form>}
  </DialogContent></Dialog>;
}
