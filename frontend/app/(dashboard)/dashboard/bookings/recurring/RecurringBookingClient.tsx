"use client";
import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { useSearchParams } from "next/navigation";
import { useAuth } from "@/lib/auth/auth-context";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import { useNotificationState } from "@/lib/office-hours/notification-provider";
import { loadAllPages, officeHoursFetch, requestError } from "@/lib/office-hours/api";
import { submissionKey } from "@/lib/office-hours/bookings";
import type { LiveRecurringSeries } from "@/lib/office-hours/recurring";
import { schoolDate, schoolTime, type Lecturer } from "@/lib/office-hours/discovery";
import type { Semester } from "@/lib/office-hours/types";
import { Card } from "@/components/dashboard/Card";
import { DiscoveryFeedback } from "@/components/dashboard/DiscoveryFeedback";
import { FormField, TextInput } from "@/components/dashboard/FormField";
import { StatusBadge } from "@/components/StatusBadge";
import { ConfirmModal } from "@/components/ConfirmModal";
import { SelectField } from "@/components/ui/select-field";
import { Button } from "@/components/ui/button";

const DAYS = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"];
export default function RecurringBookingClient() {
  const { user } = useAuth();
  if (!user) return <p role="status">Loading…</p>;
  if (user.role !== "STUDENT" && user.role !== "ADMIN") return <p>Open individual occurrences from your booking list.</p>;
  return <RecurringConsole key={user.id} />;
}
function RecurringConsole() {
  const { user } = useAuth(); const search = useSearchParams(); const { revision, refresh } = useNotificationState();
  const isStudent = user?.role === "STUDENT";
  const list = useDiscovery<LiveRecurringSeries[]>(isStudent ? "/bookings/recurring" : null, { revision });
  const semesters = useDiscovery<Semester[]>(isStudent ? "/semesters" : null);
  // Each lookup result is tagged with its attempt, so a retry shows loading again without resetting state in the effect.
  const [attempt, setAttempt] = useState(0);
  const [lookup, setLookup] = useState<{ attempt: number; lecturers: Lecturer[]; error?: string }>({ attempt: -1, lecturers: [] });
  const lookupLoading = isStudent && lookup.attempt !== attempt; const lookupError = lookupLoading ? undefined : lookup.error; const lecturers = lookup.lecturers;
  useEffect(() => {
    if (!isStudent) return;
    let alive = true;
    loadAllPages<Lecturer>("/lecturers?availableOnly=false").then((rows) => { if (alive) setLookup({ attempt, lecturers: rows }); }, (failure) => { if (alive) setLookup((previous) => ({ attempt, lecturers: previous.lecturers, error: requestError(failure) })); });
    return () => { alive = false; };
  }, [isStudent, attempt]);
  const [lecturerId, setLecturerId] = useState(search.get("lecturer") ?? ""); const [semesterId, setSemesterId] = useState("");
  const term = semesterId || semesters.data?.find((item) => item.active)?.id || semesters.data?.[0]?.id || "";
  const [dayOfWeek, setDayOfWeek] = useState("1"); const [startTime, setStartTime] = useState("09:00"); const [endTime, setEndTime] = useState("09:30");
  const [selectedId, setSelectedId] = useState<string | null>(search.get("series"));
  const detail = useDiscovery<LiveRecurringSeries>(selectedId ? `/bookings/recurring/${selectedId}` : null, { revision });
  const [pending, setPending] = useState(false); const [error, setError] = useState<string>(); const [message, setMessage] = useState<string>(); const [cancelling, setCancelling] = useState<string>(); const [reason, setReason] = useState("");
  const busy = useRef(false); const retry = useRef<{ body: string; key: string } | null>(null);
  async function create(event: React.FormEvent) {
    event.preventDefault(); if (busy.current) return; busy.current = true; setPending(true); setError(undefined); setMessage(undefined);
    const body = { lecturerId, semesterId: term, dayOfWeek: Number(dayOfWeek), startTime, endTime }; retry.current = submissionKey(retry.current, body);
    try { const result = await officeHoursFetch<LiveRecurringSeries>("/bookings/recurring", { method: "POST", body, idempotencyKey: retry.current.key }); setSelectedId(result.id); setMessage(`Created ${result.occurrences.length} pending appointments. ${result.skipped.length} dates were skipped.`); list.retry(); refresh(); }
    catch (failure) { setError(requestError(failure)); } finally { busy.current = false; setPending(false); }
  }
  async function cancel() {
    if (!cancelling || busy.current) return; busy.current = true; setPending(true); setError(undefined); setMessage(undefined);
    try { await officeHoursFetch(`/bookings/recurring/${cancelling}${user?.role === "ADMIN" && reason.trim() ? `?reason=${encodeURIComponent(reason.trim())}` : ""}`, { method: "DELETE" }); setCancelling(undefined); setMessage("The series was cancelled. Past and ongoing appointments were preserved."); list.retry(); detail.retry(); refresh(); }
    catch (failure) { setError(requestError(failure)); } finally { busy.current = false; setPending(false); }
  }
  return <div className="flex max-w-4xl flex-col gap-5"><div><h1 className="text-3xl font-bold">Recurring appointments</h1><p className="mt-2 text-sm text-[var(--ink-500)]">Request matching weekly slots in a semester. Each saved occurrence needs the lecturer’s confirmation.</p></div>
    {isStudent && <Card><form className="flex flex-col gap-4" onSubmit={create}>
      <DiscoveryFeedback {...semesters} /><DiscoveryFeedback loading={lookupLoading} error={lookupError} retry={() => setAttempt((value) => value + 1)} />
      <FormField label="Lecturer"><SelectField required disabled={pending || lookupLoading} value={lecturerId} onChange={(event) => setLecturerId(event.target.value)}><option value="">Select lecturer</option>{lecturers.map((lecturer) => <option key={lecturer.id} value={lecturer.id}>{lecturer.name} · {lecturer.department}</option>)}</SelectField></FormField>
      <FormField label="Semester"><SelectField required disabled={pending} value={term} onChange={(event) => setSemesterId(event.target.value)}><option value="">Select semester</option>{semesters.data?.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</SelectField></FormField>
      <div className="flex flex-wrap gap-3"><FormField label="Weekday"><SelectField value={dayOfWeek} disabled={pending} onChange={(event) => setDayOfWeek(event.target.value)}>{DAYS.map((day, index) => <option key={day} value={index + 1}>{day}</option>)}</SelectField></FormField><FormField label="Start (Vietnam time)"><TextInput required type="time" value={startTime} disabled={pending} onChange={(event) => setStartTime(event.target.value)} /></FormField><FormField label="End"><TextInput required type="time" value={endTime} disabled={pending} onChange={(event) => setEndTime(event.target.value)} /></FormField></div>
      <p className="text-sm text-[var(--ink-500)]">The server selects actual future slots. Unavailable lecturer dates are listed as skipped; a personal timetable conflict prevents the whole request.</p><Button type="submit" className="w-fit" disabled={pending || lookupLoading || !!lookupError || !term || !lecturerId}>{pending ? "Saving…" : "Create series"}</Button>
    </form></Card>}
    {error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error}</p>}{message && <p role="status" className="text-sm">{message}</p>}
    <DiscoveryFeedback {...list} />
    {list.data?.length === 0 && <Card><p>No recurring series yet.</p></Card>}
    {list.data?.map((series) => <Card key={series.id}><div className="flex flex-wrap items-center justify-between gap-3"><div><h2 className="font-semibold">{series.lecturerName} · {series.status}</h2><p className="text-sm text-[var(--ink-500)]">{DAYS[series.dayOfWeek - 1]} {series.startTime}–{series.endTime} · {series.semester} · {series.occurrences.length} appointments</p></div><Button variant="outline" onClick={() => setSelectedId(series.id)}>View occurrences</Button></div></Card>)}
    {selectedId && <Card><DiscoveryFeedback {...detail} />{detail.data && <div className="flex flex-col gap-3"><h2 className="font-semibold">{detail.data.lecturerName} · {detail.data.semester} · {detail.data.status}</h2>
      {detail.data.occurrences.map((occurrence) => <div key={occurrence.id} className="flex flex-wrap items-center justify-between gap-3 border-t border-[var(--paper-100)] py-3"><p className="text-sm">{schoolDate(occurrence.startAt)} {schoolTime(occurrence.startAt)}–{schoolTime(occurrence.endAt)}</p><StatusBadge status={occurrence.status} /><Link className="text-sm font-semibold text-[var(--brand-600)]" href={`/dashboard/bookings/${occurrence.id}`}>Open booking</Link></div>)}
      {detail.data.skipped.length > 0 && <details><summary className="cursor-pointer text-sm">Skipped dates ({detail.data.skipped.length})</summary>{detail.data.skipped.map((item) => <p key={item.date} className="text-sm">{item.date}: {item.reason.replaceAll("_", " ")}</p>)}</details>}
      {detail.data.status === "ACTIVE" && <>{user?.role === "ADMIN" && <FormField label="Reason (required inside the notice period)"><TextInput value={reason} maxLength={255} onChange={(event) => setReason(event.target.value)} /></FormField>}<p className="text-xs text-[var(--ink-500)]">Cancelling future appointments follows the booking notice period. A rejected cancellation preserves the whole series.</p><Button variant="outline-danger" disabled={pending} className="w-fit" onClick={() => { setError(undefined); setCancelling(detail.data?.id); }}>Cancel future appointments</Button></>}
    </div>}</Card>}
    <ConfirmModal open={!!cancelling} title="Cancel future appointments?" description="Past and ongoing occurrences remain in the history. Future active occurrences will be cancelled together." pending={pending} error={error} onCancel={() => { if (!pending) setCancelling(undefined); }} onConfirm={() => void cancel()} />
  </div>;
}
