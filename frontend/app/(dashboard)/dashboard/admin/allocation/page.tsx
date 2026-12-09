"use client";

import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { useAuth } from "@/lib/auth/auth-context";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import { loadAllPages, officeHoursFetch, requestError, type PageResponse } from "@/lib/office-hours/api";
import type { LiveAllocationPolicy, LiveAllocationEvent, LiveAllocationRun, AllocationReplay } from "@/lib/office-hours/allocation";
import type { AdminUserRow, Semester, AllocationPolicyName } from "@/lib/office-hours/types";
import type { LiveBooking } from "@/lib/office-hours/bookings";
import { schoolDate, schoolTime, type AdminSlot } from "@/lib/office-hours/discovery";
import { AdminSlotSearch } from "@/components/dashboard/AdminSlotSearch";
import { DiscoveryFeedback } from "@/components/dashboard/DiscoveryFeedback";
import { Card } from "@/components/dashboard/Card";
import { FormField, TextInput } from "@/components/dashboard/FormField";
import { ConfirmModal } from "@/components/ConfirmModal";
import { Button } from "@/components/ui/button";
import { SelectField } from "@/components/ui/select-field";
import { Textarea } from "@/components/ui/textarea";
import { Badge } from "@/components/ui/badge";
import { ExportPdfButton } from "@/components/dashboard/ExportPdfButton";

const NAMES: AllocationPolicyName[] = ["FCFS", "NEED", "ROUND_ROBIN", "HYBRID"];
const HELP: Record<AllocationPolicyName, string> = {
  FCFS: "Registration order. Configuration: {}.",
  NEED: 'Weights: needWeight (default 1), waitTimeWeight (default 0).',
  ROUND_ROBIN: 'Access cap: maxPerWindow (default 1), windowDays (default 30).',
  HYBRID: 'Weights: needWeight (0.5), waitTimeWeight (0.3), fairnessWeight (0.2).',
};

function PolicyEditor({ policy, changed }: { policy: LiveAllocationPolicy; changed: () => void }) {
  const [config, setConfig] = useState(JSON.stringify(policy.config, null, 2));
  const [pending, setPending] = useState(false); const [error, setError] = useState<string>(); const busy = useRef(false);
  async function save(activate = false) {
    if (busy.current) return; busy.current = true; setPending(true); setError(undefined);
    try {
      await officeHoursFetch<LiveAllocationPolicy>(`/allocation-policies/${policy.id}${activate ? "/activate" : ""}`, { method: activate ? "POST" : "PATCH", ...(activate ? {} : { body: { config: JSON.parse(config) } }) });
      changed();
    } catch (failure) { setError(requestError(failure)); }
    finally { busy.current = false; setPending(false); }
  }
  return <Card><form className="flex flex-col gap-3" onSubmit={(event) => { event.preventDefault(); void save(); }}>
    <div className="flex items-center gap-3"><h3 className="font-semibold">{policy.name}</h3>{policy.active && <Badge variant="success">Active</Badge>}</div>
    <p className="text-sm text-[var(--ink-500)]">{HELP[policy.name]}</p>
    <FormField label="Configuration"><Textarea aria-label={`${policy.name} configuration`} value={config} disabled={pending} onChange={(event) => setConfig(event.target.value)} rows={5} className="font-mono text-sm" /></FormField>
    {error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error}</p>}
    <div className="flex gap-2"><Button type="submit" disabled={pending}>{pending ? "Saving…" : "Save configuration"}</Button><Button type="button" variant="outline" disabled={pending || policy.active} onClick={() => void save(true)}>Activate</Button></div>
  </form></Card>;
}

function RegisterMissingPolicy({ names, changed }: { names: AllocationPolicyName[]; changed: () => void }) {
  const [selected, setSelected] = useState<AllocationPolicyName>(names[0]); const name = names.includes(selected) ? selected : names[0];
  const [pending, setPending] = useState(false); const [error, setError] = useState<string>(); const busy = useRef(false);
  async function register() {
    if (busy.current) return; busy.current = true; setPending(true); setError(undefined);
    try { await officeHoursFetch<LiveAllocationPolicy>("/allocation-policies", { method: "POST", body: { name, config: {} } }); changed(); }
    catch (failure) { setError(requestError(failure)); }
    finally { busy.current = false; setPending(false); }
  }
  return <Card><div className="flex flex-wrap gap-3"><SelectField value={name} onChange={(event) => setSelected(event.target.value as AllocationPolicyName)} aria-label="Missing policy">{names.map((value) => <option key={value}>{value}</option>)}</SelectField><Button disabled={pending} onClick={() => void register()}>Register missing policy</Button></div>{error && <p role="alert">{error}</p>}</Card>;
}

function RunDetails({ id }: { id: string }) {
  const run = useDiscovery<LiveAllocationRun>(`/allocation-runs/${id}`);
  const [replay, setReplay] = useState<AllocationReplay>(); const [error, setError] = useState<string>(); const [pending, setPending] = useState(false); const busy = useRef(false);
  async function check() {
    if (busy.current) return; busy.current = true; setPending(true); setError(undefined);
    try { setReplay(await officeHoursFetch<AllocationReplay>(`/allocation-runs/${id}/replay`, { method: "POST" })); }
    catch (failure) { setError(requestError(failure)); }
    finally { busy.current = false; setPending(false); }
  }
  return <Card><h2 className="mb-3 font-semibold">Decision details</h2><DiscoveryFeedback {...run} />
    {run.data && <div className="flex flex-col gap-3"><p className="text-sm">{run.data.policyName ?? "Administrator assignment"} · {run.data.outcome} · {schoolDate(run.data.allocatedAt)} {schoolTime(run.data.allocatedAt)} (Vietnam time)</p>
      {run.data.policyName && <Button variant="outline" className="w-fit" disabled={pending} onClick={() => void check()}>{pending ? "Checking…" : "Replay saved decision"}</Button>}
      {error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error}</p>}
      {replay && <p role="status">{replay.matches ? "The saved inputs reproduce this decision." : "The recalculated result differs from the saved decision."}</p>}
      <details><summary className="cursor-pointer text-sm font-semibold">View saved policy, inputs and candidate decisions</summary><pre className="mt-3 max-h-96 overflow-auto rounded-lg bg-[var(--paper-50)] p-3 text-xs">{JSON.stringify(run.data, null, 2)}</pre></details>
    </div>}
  </Card>;
}

export default function AllocationPage() {
  const { user } = useAuth();
  if (!user) return <p role="status">Loading…</p>;
  if (user.role !== "ADMIN") return <p>Administrator access is required.</p>;
  return <AllocationConsole key={user.id} />;
}

function AllocationConsole() {
  const [revision, setRevision] = useState(0);
  const policies = useDiscovery<LiveAllocationPolicy[]>("/allocation-policies", { revision });
  const semesters = useDiscovery<Semester[]>("/semesters");
  const [semesterId, setSemesterId] = useState("");
  const term = semesterId || semesters.data?.find((item) => item.active)?.id || semesters.data?.[0]?.id || "";
  // Each load result is tagged with its attempt, so a retry shows loading again without resetting state in the effect.
  const [peopleAttempt, setPeopleAttempt] = useState(0);
  const [people, setPeople] = useState<{ attempt: number; students: AdminUserRow[]; error?: string }>({ attempt: -1, students: [] });
  const peopleLoading = people.attempt !== peopleAttempt; const peopleError = peopleLoading ? undefined : people.error; const students = people.students;
  useEffect(() => {
    let active = true;
    loadAllPages<AdminUserRow>("/users?role=STUDENT").then((rows) => { if (active) setPeople({ attempt: peopleAttempt, students: rows.filter((item) => item.active && item.role === "STUDENT") }); }, (failure) => { if (active) setPeople((previous) => ({ attempt: peopleAttempt, students: previous.students, error: requestError(failure) })); });
    return () => { active = false; };
  }, [peopleAttempt]);
  const [slot, setSlot] = useState<AdminSlot>(); const [studentId, setStudentId] = useState(""); const [reason, setReason] = useState(""); const [seed, setSeed] = useState("");
  const [pending, setPending] = useState(false); const busy = useRef(false); const [error, setError] = useState<string>(); const [notice, setNotice] = useState<string>(); const [bookingId, setBookingId] = useState<string>(); const [runId, setRunId] = useState<string>();
  const [confirmation, setConfirmation] = useState<{ slotId: string; studentId: string; reason: string }>();
  const [page, setPage] = useState(0); const [onlySlot, setOnlySlot] = useState(false); const [policyId, setPolicyId] = useState(""); const [decision, setDecision] = useState("");
  const [from, setFrom] = useState(""); const [to, setTo] = useState(""); const [dates, setDates] = useState<{ from: string; to: string }>();
  const params = new URLSearchParams({ page: String(page), size: "20" });
  if (onlySlot && slot) params.set("slotId", slot.id); if (policyId) params.set("policyId", policyId); if (decision) params.set("decision", decision);
  if (dates?.from && dates.to) { params.set("from", new Date(`${dates.from}T00:00:00+07:00`).toISOString()); params.set("to", new Date(`${dates.to}T23:59:59.999+07:00`).toISOString()); }
  const events = useDiscovery<PageResponse<LiveAllocationEvent>>(`/allocation-events?${params}`, { revision });
  const missing = NAMES.filter((name) => !policies.data?.some((policy) => policy.name === name));
  const changed = () => setRevision((value) => value + 1);
  async function run() {
    if (!slot || busy.current) return; busy.current = true; setPending(true); setError(undefined); setNotice(undefined); setBookingId(undefined);
    try {
      const result = await officeHoursFetch<LiveAllocationRun>(`/slots/${slot.id}/run-allocation`, { method: "POST", body: seed === "" ? {} : { seed: Number(seed) } });
      setRunId(result.id); setNotice(result.outcome === "OFFERED" ? "An offer is reserved. The student can accept it from their waitlist." : "No eligible winner for this run. See the saved candidate decisions."); changed();
    } catch (failure) { setError(requestError(failure)); }
    finally { busy.current = false; setPending(false); }
  }
  async function assign() {
    if (!confirmation || busy.current) return; busy.current = true; setPending(true); setError(undefined); setNotice(undefined); setBookingId(undefined);
    try {
      const result = await officeHoursFetch<LiveBooking>(`/slots/${confirmation.slotId}/override`, { method: "POST", body: { studentId: confirmation.studentId, reason: confirmation.reason } });
      setBookingId(result.id); setNotice("The appointment was assigned and its administrator decision was saved."); setConfirmation(undefined); setRunId(undefined); changed();
    } catch (failure) { setError(requestError(failure)); }
    finally { busy.current = false; setPending(false); }
  }
  return <div className="flex max-w-6xl flex-col gap-6">
    <div><h1 className="text-3xl font-bold tracking-tight">Allocation</h1><p className="mt-2 text-sm text-[var(--ink-500)]">Choose the global policy, allocate available slots and inspect saved decisions.</p></div>
    <DiscoveryFeedback {...policies} />
    {policies.data && <><div className="grid gap-4 lg:grid-cols-2">{policies.data.map((policy) => <PolicyEditor key={`${policy.id}:${policy.version}:${policy.active}`} policy={policy} changed={changed} />)}</div>{missing.length > 0 && <RegisterMissingPolicy names={missing} changed={changed} />}</>}
    <Card><FormField label="Semester"><SelectField value={term} disabled={pending} onChange={(event) => { setSemesterId(event.target.value); setSlot(undefined); setPage(0); }}><option value="">Select semester</option>{semesters.data?.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</SelectField></FormField><DiscoveryFeedback {...semesters} /></Card>
    <AdminSlotSearch key={`${term}:${revision}`} semesterId={term} onSelectSlot={(selected) => { setSlot(selected); setPage(0); setError(undefined); setNotice(undefined); setBookingId(undefined); }} />
    {slot && <Card><h2 className="mb-3 font-semibold">{slot.lecturerName} · {schoolDate(slot.startAt)} {schoolTime(slot.startAt)}–{schoolTime(slot.endAt)}</h2>
      <div className="flex flex-col gap-4"><form className="flex flex-wrap items-end gap-3" onSubmit={(event) => { event.preventDefault(); void run(); }}><FormField label="Seed (optional)"><TextInput type="number" step="1" min="-2147483648" max="2147483647" value={seed} disabled={pending} onChange={(event) => setSeed(event.target.value)} /></FormField><Button type="submit" disabled={pending}>Run active policy</Button></form>
        <form className="flex flex-col gap-3 border-t border-[var(--paper-200)] pt-4" onSubmit={(event) => { event.preventDefault(); setError(undefined); setConfirmation({ slotId: slot.id, studentId, reason: reason.trim() }); }}>
          <h3 className="font-semibold">Assign a student directly</h3><p className="text-sm text-[var(--ink-500)]">An existing offer will be withdrawn. A confirmed appointment keeps its place. The student must satisfy the current timetable and availability rules.</p>
          <DiscoveryFeedback loading={peopleLoading} error={peopleError} retry={() => setPeopleAttempt((value) => value + 1)} />
          <FormField label="Student"><SelectField required value={studentId} disabled={pending || peopleLoading || !!peopleError} onChange={(event) => setStudentId(event.target.value)}><option value="">Select student</option>{students.map((item) => <option key={item.id} value={item.id}>{item.fullName} · {item.email}</option>)}</SelectField></FormField>
          <FormField label="Reason"><Textarea required maxLength={255} value={reason} disabled={pending} onChange={(event) => setReason(event.target.value)} /></FormField><Button type="submit" variant="outline" className="w-fit" disabled={pending || !studentId || !reason.trim() || !!peopleError}>Review assignment</Button>
        </form>
      </div>
    </Card>}
    {error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error}</p>}{notice && <p role="status" className="text-sm">{notice} {bookingId && <Link className="font-semibold text-[var(--brand-600)]" href={`/dashboard/bookings/${bookingId}`}>Open booking</Link>}</p>}
    <div id="allocation-report"><Card><div className="mb-3 flex flex-wrap items-center justify-between gap-3"><h2 className="font-semibold">Allocation history</h2>{events.data && <ExportPdfButton targetId="allocation-report" title={`Allocation history${decision ? ` · ${decision}` : ""}${dates ? ` · ${dates.from} – ${dates.to}` : ""} · Page ${page + 1}`} />}</div><div data-print-hide className="mb-4 flex flex-wrap items-end gap-3">
      <FormField label="Policy"><SelectField value={policyId} onChange={(event) => { setPolicyId(event.target.value); setPage(0); }}><option value="">All policies</option>{policies.data?.map((policy) => <option key={policy.id} value={policy.id}>{policy.name}</option>)}</SelectField></FormField>
      <FormField label="Decision"><SelectField value={decision} onChange={(event) => { setDecision(event.target.value); setPage(0); }}><option value="">All decisions</option>{["SELECTED", "SKIPPED", "OVERRIDDEN"].map((value) => <option key={value}>{value}</option>)}</SelectField></FormField>
      <label className="text-sm"><input type="checkbox" checked={onlySlot} disabled={!slot} onChange={(event) => { setOnlySlot(event.target.checked); setPage(0); }} /> Selected slot only</label>
      <form className="flex flex-wrap items-end gap-2" onSubmit={(event) => { event.preventDefault(); setDates(from && to ? { from, to } : undefined); setPage(0); }}><FormField label="From"><TextInput type="date" required={!!to} value={from} onChange={(event) => setFrom(event.target.value)} /></FormField><FormField label="To (Vietnam time)"><TextInput type="date" required={!!from} min={from} value={to} onChange={(event) => setTo(event.target.value)} /></FormField><Button type="submit" variant="outline">Apply dates</Button></form>
    </div><DiscoveryFeedback {...events} />
      {events.data && <div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead><tr><th>Student / slot</th><th>Decision</th><th>Policy / score</th><th>Reason</th><th data-print-hide>Details</th></tr></thead><tbody>{events.data.content.map((event) => <tr key={event.id} className="border-t border-[var(--paper-200)]"><td className="py-3">{event.studentName}<span className="block text-xs text-[var(--ink-500)]">{event.slotLabel}</span></td><td><Badge variant={event.decision === "SELECTED" ? "success" : event.decision === "OVERRIDDEN" ? "warning" : "neutral"}>{event.decision}</Badge></td><td>{event.policyName ?? "Administrator"} / {event.computedScore ?? "—"}</td><td>{event.overrideReason ?? event.reason ?? "—"}</td><td data-print-hide>{event.runId ? <Button variant="outline" onClick={() => setRunId(event.runId ?? undefined)}>View</Button> : "Legacy event"}</td></tr>)}</tbody></table>{events.data.content.length === 0 && <p className="py-4 text-sm">No matching allocation decisions.</p>}</div>}
      <div data-print-hide className="mt-4 flex items-center gap-3"><Button variant="outline" disabled={page === 0 || events.loading} onClick={() => setPage(page - 1)}>Previous</Button><span className="text-sm">Page {page + 1}</span><Button variant="outline" disabled={!events.data || page + 1 >= events.data.totalPages || events.loading} onClick={() => setPage(page + 1)}>Next</Button><Button variant="outline" onClick={events.retry}>Refresh</Button></div>
    </Card></div>
    {runId && <RunDetails key={runId} id={runId} />}
    <ConfirmModal open={!!confirmation} title="Assign this appointment?" description="The selected student will receive a confirmed booking. Any outstanding offer for this slot will be withdrawn, and your reason will be saved in the history." confirmLabel="Assign appointment" pending={pending} error={error} onCancel={() => { if (!pending) setConfirmation(undefined); }} onConfirm={() => void assign()} />
  </div>;
}
