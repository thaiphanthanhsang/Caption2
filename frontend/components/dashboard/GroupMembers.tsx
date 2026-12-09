"use client";
import { useRef, useState } from "react";
import { useRouter } from "next/navigation";
import { useAuth } from "@/lib/auth/auth-context";
import { officeHoursFetch, requestError } from "@/lib/office-hours/api";
import type { LiveBooking } from "@/lib/office-hours/bookings";
import { Card } from "./Card";
import { FormField, TextInput } from "./FormField";
import { Button } from "@/components/ui/button";
import { ConfirmModal } from "@/components/ConfirmModal";
import { useNow } from "./NextUpCard";
export function GroupMembers({ booking, onChanged }: { booking: LiveBooking; onChanged: () => void }) {
  const { user } = useAuth(); const router = useRouter();
  const [email, setEmail] = useState(""); const [pending, setPending] = useState(false); const [error, setError] = useState<string>();
  const [removing, setRemoving] = useState<string>(); const busy = useRef(false); const now = useNow();
  const editable = (booking.status === "PENDING" || booking.status === "CONFIRMED") && new Date(booking.startAt).getTime() > now;
  const member = user?.id === booking.studentId || booking.participants.some((person) => person.id === user?.id);
  async function add(event: React.FormEvent) {
    event.preventDefault(); if (busy.current) return; busy.current = true; setPending(true); setError(undefined);
    try { await officeHoursFetch(`/bookings/${booking.id}/participants`, { method: "POST", body: { email: email.trim() } }); setEmail(""); onChanged(); }
    catch (failure) { setError(requestError(failure)); } finally { busy.current = false; setPending(false); }
  }
  async function remove() {
    if (!removing || busy.current) return; busy.current = true; setPending(true); setError(undefined);
    try { await officeHoursFetch(`/bookings/${booking.id}/participants/${removing}`, { method: "DELETE" }); setRemoving(undefined); if (removing === user?.id) router.push("/dashboard/bookings"); else onChanged(); }
    catch (failure) { setError(requestError(failure)); } finally { busy.current = false; setPending(false); }
  }
  return <Card className="flex flex-col gap-3"><h2 className="font-semibold">Group participants</h2><p className="text-sm">Owner: {booking.studentName}</p>
    {booking.participants.map((person) => <div key={person.id} className="flex flex-wrap items-center justify-between gap-3 text-sm"><p>{person.name} · {person.email}</p>{editable && (user?.role === "ADMIN" || user?.id === person.id) && <Button variant="outline-danger" disabled={pending} onClick={() => { setError(undefined); setRemoving(person.id); }}>{user?.id === person.id ? "Leave group" : "Remove participant"}</Button>}</div>)}
    {editable && member && user?.role === "STUDENT" && <form className="flex flex-wrap items-end gap-3" onSubmit={add}><FormField label="Add existing student"><TextInput type="email" required value={email} disabled={pending} onChange={(event) => setEmail(event.target.value)} /></FormField><Button type="submit" disabled={pending}>Add participant</Button></form>}
    {error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error}</p>}
    <ConfirmModal open={!!removing} title="Remove this participation?" description="The participant will lose access to this appointment. The group appointment remains scheduled." pending={pending} error={error} onCancel={() => { if (!pending) setRemoving(undefined); }} onConfirm={() => void remove()} />
  </Card>;
}
