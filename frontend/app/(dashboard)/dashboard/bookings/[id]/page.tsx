"use client";
import { useRef, useState } from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useAuth } from "@/lib/auth/auth-context";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import { officeHoursFetch, requestError } from "@/lib/office-hours/api";
import type { LiveBooking, LiveBookingEvent, MeetingRecord } from "@/lib/office-hours/bookings";
import { schoolDate, schoolTime } from "@/lib/office-hours/discovery";
import { StatusBadge } from "@/components/StatusBadge";
import { BookingTimeline } from "@/components/dashboard/BookingTimeline";
import { GroupMembers } from "@/components/dashboard/GroupMembers";
import { Card } from "@/components/dashboard/Card";
import { DiscoveryFeedback } from "@/components/dashboard/DiscoveryFeedback";
import { FormField, TextInput } from "@/components/dashboard/FormField";
import { RescheduleModal } from "@/components/dashboard/RescheduleModal";
import { ConfirmModal } from "@/components/ConfirmModal";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { useNow } from "@/components/dashboard/NextUpCard";

export default function BookingDetailPage() {
  const { id } = useParams<{ id: string }>();
  const { user } = useAuth();
  return user ? <BookingDetail key={`${user.id}:${id}`} id={id} /> : null;
}
function BookingDetail({ id }: { id: string }) {
  const { user } = useAuth();
  const router = useRouter();
  const result = useDiscovery<LiveBooking>(`/bookings/${id}`);
  const timeline = useDiscovery<LiveBookingEvent[]>(`/bookings/${id}/timeline`);
  const terminalMeeting = result.data?.status === "COMPLETED" || result.data?.status === "NO_SHOW";
  const record = useDiscovery<MeetingRecord>(terminalMeeting ? `/bookings/${id}/meeting-record` : null);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string>();
  const [message, setMessage] = useState<string>();
  const [reason, setReason] = useState("");
  const [confirmation, setConfirmation] = useState<"cancel" | "decline" | "no-show" | null>(null);
  const [rescheduling, setRescheduling] = useState(false);
  const now = useNow();
  const busy = useRef(false);
  async function transition(action: string) {
    if (busy.current) return; busy.current = true; setPending(true); setError(undefined); setMessage(undefined);
    try {
      await officeHoursFetch<LiveBooking>(`/bookings/${id}/${action}`, { method: "POST", body: { reason: reason.trim() || null } });
      setConfirmation(null); setMessage("Booking updated."); result.retry(); timeline.retry();
    } catch (failure) { setError(requestError(failure)); }
    finally { busy.current = false; setPending(false); }
  }
  const booking = result.data;
  const owner = booking?.studentId === user?.id;
  const lecturer = user?.role === "LECTURER" && booking?.lecturerId === user.id;
  const active = booking?.status === "PENDING" || booking?.status === "CONFIRMED";
  const ended = booking ? new Date(booking.endAt).getTime() <= now : false;
  return <div className="flex flex-col gap-5">
    <Link className="text-sm font-semibold text-[var(--brand-600)]" href="/dashboard/bookings">← Back to bookings</Link>
    <DiscoveryFeedback {...result} />
    {booking && <>
      <Card className="flex flex-col gap-3"><div className="flex justify-between items-start gap-3"><h1 className="text-xl font-bold">{booking.topic || "Office hours booking"}</h1><StatusBadge status={booking.status} /></div>
        <p>{booking.lecturerName} · {booking.studentName} · {booking.department}</p><p>{schoolDate(booking.startAt)} · {schoolTime(booking.startAt)}–{schoolTime(booking.endAt)} (Vietnam time)</p>
        {booking.declineReason && <p className="text-sm">Decline reason: {booking.declineReason}</p>}
        {!!booking.participants.length && <div><h2 className="font-semibold">Group participants</h2>{booking.participants.map((person) => <p className="text-sm" key={person.id}>{person.name} · {person.email}</p>)}</div>}
        {booking.meetingUrl && <a href={booking.meetingUrl} target="_blank" rel="noopener noreferrer" className="text-[var(--brand-600)] font-semibold">Open meeting link ↗</a>}
      </Card>
      {booking.group && <GroupMembers key={booking.id} booking={booking} onChanged={() => { result.retry(); timeline.retry(); }} />}
      {booking.recurringSeriesId && <Link className="text-sm font-semibold text-[var(--brand-600)]" href={`/dashboard/bookings/recurring?series=${booking.recurringSeriesId}`}>View recurring series</Link>}
      {(active || lecturer) && <Card className="flex flex-col gap-3"><h2 className="font-semibold">Actions</h2>
        {(lecturer || user?.role === "ADMIN") && active && <FormField label="Reason (required for an administrator notice-period override)"><TextInput maxLength={255} value={reason} disabled={pending} onChange={(event) => setReason(event.target.value)} /></FormField>}
        <div className="flex flex-wrap gap-2">
          {lecturer && booking.status === "PENDING" && <><Button disabled={pending} onClick={() => void transition("confirm")}>Confirm</Button><Button variant="outline-danger" disabled={pending} onClick={() => { setError(undefined); setConfirmation("decline"); }}>Decline</Button></>}
          {active && (owner || lecturer || user?.role === "ADMIN") && <Button variant="outline-danger" disabled={pending} onClick={() => { setError(undefined); setConfirmation("cancel"); }}>Cancel booking</Button>}
          {active && owner && <Button variant="outline" disabled={pending} onClick={() => setRescheduling(true)}>Reschedule</Button>}
          {lecturer && booking.status === "CONFIRMED" && <><Button disabled={pending || !ended} onClick={() => void transition("complete")}>Mark completed</Button><Button variant="outline-danger" disabled={pending || !ended} onClick={() => { setError(undefined); setConfirmation("no-show"); }}>Mark no-show</Button></>}
        </div>
        <p className="text-xs text-[var(--ink-500)]">Cancellation and rescheduling follow the server’s notice period. Rescheduling requires a new confirmation.</p>
        {error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error}</p>}{message && <p role="status" className="text-sm text-[var(--brand-700)]">{message}</p>}
      </Card>}
      {lecturer && booking.status !== "DECLINED" && booking.status !== "CANCELLED" && <MeetingLinkEditor key={booking.id} booking={booking} onSaved={() => { result.retry(); timeline.retry(); }} />}
      {terminalMeeting && <Card className="flex flex-col gap-3"><h2 className="font-semibold">Meeting record</h2>
        {record.errorStatus === 404 ? <p className="text-sm text-[var(--ink-500)]">No meeting record has been saved.</p> : <DiscoveryFeedback {...record} />}
        {lecturer && !record.loading && (!record.error || record.errorStatus === 404) ? <MeetingRecordEditor key={record.data?.recordedAt ?? "new"} booking={booking} record={record.data} onSaved={() => { record.retry(); timeline.retry(); }} /> : record.data && <><p>{record.data.attended ? "Attended" : "Did not attend"}</p><p className="whitespace-pre-wrap text-sm">{record.data.notes || "No notes"}</p></>}
      </Card>}
      <Card><h2 className="font-semibold mb-4">Timeline · Vietnam time</h2><DiscoveryFeedback {...timeline} />{timeline.data && <><BookingTimeline events={timeline.data.map((event) => ({ ...event, label: event.label.replaceAll("_", " ") }))} />{!timeline.data.length && <p className="text-sm text-[var(--ink-500)]">No recorded events. Earlier history has not been reconstructed.</p>}{timeline.data.filter((event) => event.reason || event.relatedBookingId).map((event) => <p key={event.id} className="text-sm py-1">{event.reason}{event.relatedBookingId && <> · <Link className="text-[var(--brand-600)]" href={`/dashboard/bookings/${event.relatedBookingId}`}>Related booking</Link></>}</p>)}</>}</Card>
      <RescheduleModal open={rescheduling} booking={booking} onClose={() => setRescheduling(false)} onRescheduled={(replacement) => router.push(`/dashboard/bookings/${replacement.id}`)} />
    </>}
    <ConfirmModal open={confirmation !== null} title={confirmation === "cancel" ? "Cancel this booking?" : confirmation === "decline" ? "Decline this request?" : "Mark this booking as no-show?"} description="This updates the saved booking and its history." pending={pending} error={error} onCancel={() => setConfirmation(null)} onConfirm={() => { if (confirmation) void transition(confirmation); }} />
  </div>;
}

function MeetingLinkEditor({ booking, onSaved }: { booking: LiveBooking; onSaved: () => void }) {
  const [url, setUrl] = useState(booking.meetingUrl ?? "");
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string>();
  const busy = useRef(false);
  async function save(event: React.FormEvent) {
    event.preventDefault(); if (busy.current) return; busy.current = true; setPending(true); setError(undefined);
    try { await officeHoursFetch(`/bookings/${booking.id}`, { method: "PATCH", body: { meetingUrl: url.trim() || null } }); onSaved(); }
    catch (failure) { setError(requestError(failure)); } finally { busy.current = false; setPending(false); }
  }
  return <Card><form className="flex flex-col gap-3" onSubmit={save}><FormField label="Meeting link override (HTTPS)"><TextInput type="url" maxLength={500} value={url} disabled={pending} onChange={(event) => setUrl(event.target.value)} /></FormField><p className="text-xs text-[var(--ink-500)]">An empty value clears the override and uses the slot’s link. Pending bookings reveal their link after confirmation.</p>{error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error}</p>}<Button type="submit" disabled={pending}>{pending ? "Saving…" : "Save meeting link"}</Button></form></Card>;
}
function MeetingRecordEditor({ booking, record, onSaved }: { booking: LiveBooking; record?: MeetingRecord; onSaved: () => void }) {
  const [notes, setNotes] = useState(record?.notes ?? "");
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string>();
  const busy = useRef(false);
  const attended = booking.status === "COMPLETED";
  async function save(event: React.FormEvent) {
    event.preventDefault(); if (busy.current) return; busy.current = true; setPending(true); setError(undefined);
    try { await officeHoursFetch(`/bookings/${booking.id}/meeting-record`, { method: "PATCH", body: { attended, notes: notes.trim() || null } }); onSaved(); }
    catch (failure) { setError(requestError(failure)); } finally { busy.current = false; setPending(false); }
  }
  return <form className="flex flex-col gap-3" onSubmit={save}><p className="text-sm">{attended ? "Attended · completed booking" : "Absent · no-show booking"}</p><label className="text-sm font-semibold">Meeting notes<Textarea maxLength={10000} value={notes} disabled={pending} onChange={(event) => setNotes(event.target.value)} /></label>{error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error}</p>}<Button disabled={pending} type="submit">{pending ? "Saving…" : "Save record"}</Button></form>;
}
