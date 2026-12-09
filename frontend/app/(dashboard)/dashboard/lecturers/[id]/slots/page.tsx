"use client";
import { Suspense, useState } from "react";
import Link from "next/link";
import { useParams, useSearchParams } from "next/navigation";
import { useAuth } from "@/lib/auth/auth-context";
import { BookSlotModal } from "@/components/dashboard/BookSlotModal";
import { JoinWaitlistButton } from "@/components/dashboard/JoinWaitlistButton";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/dashboard/Card";
import { WeekSlotGrid } from "@/components/dashboard/WeekSlotGrid";
import { DiscoveryFeedback } from "@/components/dashboard/DiscoveryFeedback";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import { weekRange, schoolDate, schoolTime, type DiscoverySlot, type Lecturer, type SlotDetail } from "@/lib/office-hours/discovery";

export default function LecturerSlotsPage() {
  return <Suspense fallback={<p role="status">Loading slots…</p>}><LecturerSlots /></Suspense>;
}

function LecturerSlots() {
  const { id } = useParams<{ id: string }>();
  return <LecturerSlotsContent key={id} id={id} />;
}

function LecturerSlotsContent({ id }: { id: string }) {
  const { user } = useAuth();
  const search = useSearchParams();
  const [offset, setOffset] = useState(() => Math.max(0, Math.min(52, Number.parseInt(search.get("weekOffset") ?? "0", 10) || 0)));
  const [selected, setSelected] = useState<string | null>(search.get("slot"));
  const [requesting, setRequesting] = useState<DiscoverySlot | null>(null);
  const range = weekRange(offset);
  const lecturer = useDiscovery<Lecturer>(`/lecturers/${id}`);
  const slots = useDiscovery<DiscoverySlot[]>(`/lecturers/${id}/slots?from=${range.from}&to=${range.to}&includeWaitlist=true`);
  const detail = useDiscovery<SlotDetail>(selected ? `/slots/${encodeURIComponent(selected)}` : null);
  return <div className="flex flex-col gap-6">
    <Link className="text-[var(--brand-600)]" href="/dashboard/lecturers">← Back to lecturers</Link>
    <DiscoveryFeedback {...lecturer} />
    {lecturer.data && <div><h1 className="text-2xl font-bold">{lecturer.data.name}</h1><p>{lecturer.data.department}</p></div>}
    <Card><div className="flex justify-between items-center gap-3 mb-4"><Button variant="outline" disabled={offset === 0} onClick={() => { setOffset(offset - 1); setSelected(null); }}>Previous week</Button><span>{range.from} – {range.to} · Vietnam time</span><Button variant="outline" onClick={() => { setOffset(offset + 1); setSelected(null); }}>Next week</Button></div>
      <DiscoveryFeedback {...slots} />
      {slots.data && <WeekSlotGrid slots={slots.data} onSelectSlot={(slot) => setSelected(slot.id)} />}
    </Card>
    {selected && <Card><h2 className="font-semibold">Slot details</h2><DiscoveryFeedback {...detail} />
      {detail.data && detail.data.lecturerId === lecturer.data?.id && <div className="flex flex-col gap-2"><p>{schoolDate(detail.data.startAt)} · {schoolTime(detail.data.startAt)}–{schoolTime(detail.data.endAt)}</p><p>{detail.data.available && !detail.data.conflict ? "Currently available" : "Currently unavailable for your timetable"} · Capacity {detail.data.capacity} · Waitlist {detail.data.waitlistCount}</p>{user?.role === "STUDENT" && <Button disabled={!detail.data.available || detail.data.conflict} onClick={() => setRequesting(detail.data ?? null)}>Request booking</Button>}<p className="text-sm text-[var(--ink-500)]">A request needs the lecturer’s confirmation. Viewing a slot does not reserve it.</p></div>}
      {detail.data && detail.data.lecturerId === lecturer.data?.id && detail.data.waitlistAvailable && user?.role === "STUDENT" && <JoinWaitlistButton key={detail.data.id} slotId={detail.data.id} />}
      {detail.data && lecturer.data && detail.data.lecturerId !== lecturer.data.id && <p role="alert" className="text-sm text-[var(--coral-700)]">This slot belongs to another lecturer. Choose a slot from the weekly grid.</p>}
    </Card>}
    <BookSlotModal open={!!requesting} slot={requesting} lecturerName={lecturer.data?.name ?? "Lecturer"} onClose={() => setRequesting(null)} onBooked={() => { slots.retry(); detail.retry(); }} />
  </div>;
}
