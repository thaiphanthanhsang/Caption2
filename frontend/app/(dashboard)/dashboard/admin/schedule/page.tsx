"use client";

import { useEffect, useState } from "react";
import { ShieldAlert, Trash2 } from "lucide-react";
import { ConfirmModal } from "@/components/ConfirmModal";
import { Card } from "@/components/dashboard/Card";
import { AdminSlotSearch } from "@/components/dashboard/AdminSlotSearch";
import { FilterTabs } from "@/components/dashboard/FilterTabs";
import { FormField, TextInput } from "@/components/dashboard/FormField";
import { SectionHeader } from "@/components/dashboard/SectionHeader";
import { ScheduleSourceBadge, TimetableImport } from "@/components/dashboard/TimetableImport";
import type { AdminUserRow, ScheduleBlock, AdminScheduleEntry } from "@/lib/office-hours/types";
import { loadAllPages, requestError } from "@/lib/office-hours/api";
import { useTimetable } from "@/lib/office-hours/use-timetable";
import { useI18n } from "@/i18n/provider";
import { SelectField } from "@/components/ui/select-field";
import { Button } from "@/components/ui/button";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";

type OwnerRole = "LECTURER" | "STUDENT";

function OwnerRoleBadge({ role }: { role: OwnerRole }) {
  return (
    <span
      className={`inline-flex items-center px-2 py-0.5 rounded-full text-[10.5px] font-semibold uppercase tracking-wide ${
        role === "LECTURER" ? "bg-[var(--brand-50)] text-[var(--brand-700)]" : "bg-[var(--mint-100)] text-[var(--mint-700)]"
      }`}
    >
      {role === "LECTURER" ? "Lecturer" : "Student"}
    </span>
  );
}

// Shared "who is this on behalf of" picker for the Import and Manual Entry
// tabs — admin's schedule tools are a support fallback for *any* user
// (FR-5a), not lecturers only, so both tabs need a role + person selection
// upstream of building an AdminScheduleEntry.
function OwnerPicker({
  ownerRole,
  setOwnerRole,
  ownerId,
  setOwnerId,
  users,
}: {
  ownerRole: OwnerRole;
  setOwnerRole: (role: OwnerRole) => void;
  ownerId: string;
  setOwnerId: (id: string) => void;
  users: AdminUserRow[];
}) {
  const people = users.filter((u) => u.role === ownerRole && u.active);

  return (
    <Card>
      <SectionHeader title="On behalf of" />
      <div className="flex flex-col sm:flex-row sm:items-end gap-4">
        <div className="flex flex-col gap-1.5">
          <span className="text-[12.5px] font-semibold text-[var(--ink-700)]">Role</span>
          <FilterTabs
            options={[
              { value: "LECTURER" as OwnerRole, label: "Lecturer" },
              { value: "STUDENT" as OwnerRole, label: "Student" },
            ]}
            value={ownerRole}
            onChange={(role) => {
              setOwnerRole(role);
              const next = users.filter((u) => u.role === role && u.active)[0];
              setOwnerId(next?.id ?? "");
            }}
          />
        </div>
        <FormField label={ownerRole === "LECTURER" ? "Lecturer" : "Student"}>
          <SelectField
            value={ownerId}
            onChange={(e) => setOwnerId(e.target.value)}
            className="sm:w-64"
          >
            {!people.length && <option value="">No active account in this role</option>}
            {people.map((p) => (
              <option key={p.id} value={p.id}>
                {p.fullName}
              </option>
            ))}
          </SelectField>
        </FormField>
      </div>
    </Card>
  );
}

type Tab = "IMPORT" | "MANUAL" | "SEARCH" | "SLOTS";

const DAY_OPTIONS = [
  { value: "1", label: "Mon" },
  { value: "2", label: "Tue" },
  { value: "3", label: "Wed" },
  { value: "4", label: "Thu" },
  { value: "5", label: "Fri" },
  { value: "6", label: "Sat" },
  { value: "7", label: "Sun" },
];

const DAY_LABEL_LONG: Record<number, string> = {
  1: "Monday",
  2: "Tuesday",
  3: "Wednesday",
  4: "Thursday",
  5: "Friday",
  6: "Saturday",
  7: "Sunday",
};


// ---- Manual Entry tab -------------------------------------------------------

function ManualEntryTab({
  entries,
  onSave,
  onDelete,
  pending,
  error,
  ownerName,
  ownerRole,
}: {
  entries: ScheduleBlock[];
  onSave: (body: Record<string, unknown>, id?: string) => Promise<ScheduleBlock>;
  onDelete: (id: string) => Promise<void>;
  pending: boolean;
  error: string | null;
  ownerName: string;
  ownerRole: OwnerRole;
}) {
  const [editingId, setEditingId] = useState<string | null>(null);
  const [title, setTitle] = useState("");
  const [dayOfWeek, setDayOfWeek] = useState("1");
  const [startTime, setStartTime] = useState("09:00");
  const [endTime, setEndTime] = useState("10:00");
  const [pendingDeleteId, setPendingDeleteId] = useState<string | null>(null);

  const sorted = [...entries].sort((a, b) => a.dayOfWeek - b.dayOfWeek || a.startTime.localeCompare(b.startTime));

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!title.trim() || !ownerName || pending) return;
    try {
      await onSave({ title: title.trim(), dayOfWeek: Number(dayOfWeek), startTime, endTime }, editingId ?? undefined);
      setTitle(""); setEditingId(null);
    } catch { /* Error stays visible; keep the user's input. */ }
  }

  return (
    <fieldset disabled={pending} className="flex min-w-0 flex-col gap-6">
      <Card>
        <SectionHeader title={editingId ? "Edit schedule block" : "Add a schedule block"} />
        <form onSubmit={handleSubmit}
        className="flex flex-col gap-4">
          <div className="flex flex-wrap gap-4">
            <FormField label="Title">
              <TextInput value={title} onChange={(e) => setTitle(e.target.value)} placeholder="e.g. Department committee" className="w-56" />
            </FormField>
          </div>

          <div className="flex flex-col gap-1.5">
            <span className="text-[12.5px] font-semibold text-[var(--ink-700)]">Day of week</span>
            <FilterTabs options={DAY_OPTIONS} value={dayOfWeek} onChange={setDayOfWeek} />
          </div>

          <div className="flex flex-wrap gap-4">
            <FormField label="Start time">
              <TextInput type="time" value={startTime} onChange={(e) => setStartTime(e.target.value)} />
            </FormField>
            <FormField label="End time">
              <TextInput type="time" value={endTime} onChange={(e) => setEndTime(e.target.value)} />
            </FormField>
          </div>

          <Button
            type="submit" className="w-fit"
          >
            {editingId ? "Save changes" : "Add entry"}
          </Button>
          {editingId && <Button type="button" variant="ghost" onClick={() => { setEditingId(null); setTitle(""); }}>Cancel edit</Button>}
        </form>
      </Card>

      <div>
        <SectionHeader title="Selected user’s schedule entries" />
        {sorted.length === 0 ? (
          <Card className="text-center py-10">
            <p className="text-sm text-[var(--ink-500)]">No schedule entries yet.</p>
          </Card>
        ) : (
          <div className="flex flex-col gap-3">
            {sorted.map((entry) => (
              <Card key={entry.id}
              className="flex items-start justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2 mb-1">
                    <p className="font-semibold text-[var(--ink-900)]">{entry.title}</p>
                    <ScheduleSourceBadge source={entry.source} />
                    <OwnerRoleBadge role={ownerRole} />
                  </div>
                  <p className="text-[13px] text-[var(--ink-600)]">{ownerName}</p>
                  <p className="text-[12.5px] text-[var(--ink-500)] tabular-nums mt-0.5">
                    {DAY_LABEL_LONG[entry.dayOfWeek]} · {entry.startTime}–{entry.endTime}
                  </p>
                </div>
                <div className="flex items-center gap-1">
                <Button variant="link-muted" type="button" onClick={() => {
                  setEditingId(entry.id); setTitle(entry.title); setDayOfWeek(String(entry.dayOfWeek));
                  setStartTime(entry.startTime); setEndTime(entry.endTime);
                }}>Edit</Button>
                <Button variant="ghost-danger" size="icon-md"
                  type="button"
                  onClick={() => setPendingDeleteId(entry.id)}
                  aria-label="Delete entry" className="shrink-0"
                >
                  <Trash2 className="w-3.5 h-3.5" strokeWidth={2} />
                </Button>
                </div>
              </Card>
            ))}
          </div>
        )}
      </div>

      <ConfirmModal
        open={pendingDeleteId !== null}
        icon={ShieldAlert}
        title="Delete this schedule entry?"
        description={error ?? "This removes the selected timetable block. Existing bookings are retained."}
        confirmLabel="Delete entry"
        cancelLabel="Never mind"
        onCancel={() => setPendingDeleteId(null)}
        onConfirm={async () => {
          if (!pendingDeleteId || pending) return;
          try { await onDelete(pendingDeleteId); setPendingDeleteId(null); }
          catch { /* Keep the confirmation open. */ }
        }}
      />
    </fieldset>
  );
}

// ---- Admin aggregate timetable search ----------------------------------------
function BusyBlockSearch({ semesterId }: { semesterId: string }) {
  const [query, setQuery] = useState("");
  const [role, setRole] = useState("ALL");
  // The result is tagged with its semester, so changing semester shows loading without resetting state in the effect.
  const [result, setResult] = useState<{ semesterId: string; entries: AdminScheduleEntry[]; error: string | null } | null>(null);
  const loaded = result?.semesterId === semesterId ? result : null;
  const loading = !!semesterId && !loaded;
  const error = loaded?.error ?? null;
  const entries = loaded?.entries ?? [];
  useEffect(() => {
    if (!semesterId) return;
    let current = true;
    loadAllPages<AdminScheduleEntry>(`/schedule-entries?semesterId=${encodeURIComponent(semesterId)}`)
      .then((rows) => { if (current) setResult({ semesterId, entries: rows, error: null }); })
      .catch((reason: unknown) => { if (current) setResult({ semesterId, entries: [], error: requestError(reason) }); });
    return () => { current = false; };
  }, [semesterId]);
  const normalized = query.trim().toLowerCase();
  const filtered = entries.filter((entry) => (role === "ALL" || entry.ownerRole === role)
    && (!normalized || `${entry.ownerName} ${entry.title}`.toLowerCase().includes(normalized)));
  return <div className="flex flex-col gap-4">
    <FormField label="Search timetable owner or title"><TextInput value={query} onChange={(event) => setQuery(event.target.value)} /></FormField>
    <FilterTabs options={[{ value: "ALL", label: "All roles" }, { value: "STUDENT", label: "Student" }, { value: "LECTURER", label: "Lecturer" }]}
      value={role} onChange={setRole} />
    {loading && <p role="status">Loading schedules…</p>}
    {error && <p role="alert" className="text-sm text-[var(--danger-700)]">{error}</p>}
    {!loading && !error && <Card className="overflow-x-auto"><Table><TableHeader><TableRow>
      <TableHead>Owner</TableHead><TableHead>Schedule</TableHead><TableHead>Day / time</TableHead><TableHead>Source</TableHead>
    </TableRow></TableHeader><TableBody>
      {filtered.map((entry) => <TableRow key={entry.id}><TableCell>{entry.ownerName} ({entry.ownerRole})</TableCell>
        <TableCell>{entry.title}</TableCell><TableCell>{DAY_LABEL_LONG[entry.dayOfWeek]} · {entry.startTime}–{entry.endTime}</TableCell>
        <TableCell><ScheduleSourceBadge source={entry.source} /></TableCell></TableRow>)}
      {!filtered.length && <TableRow><TableCell colSpan={4}>No busy blocks match your search.</TableCell></TableRow>}
    </TableBody></Table></Card>}
  </div>;
}

// ---- Page --------------------------------------------------------------------

export default function AdminSchedulePage() {
  const { t } = useI18n();
  const [tab, setTab] = useState<Tab>("IMPORT");
  const [users, setUsers] = useState<AdminUserRow[]>([]);
  const [ownerRole, setOwnerRole] = useState<OwnerRole>("LECTURER");
  const [ownerId, setOwnerId] = useState("");
  const [loadError, setLoadError] = useState<string | null>(null);
  const timetable = useTimetable(ownerId, Boolean(ownerId));
  const owner = users.find((user) => user.id === ownerId);

  useEffect(() => {
    let current = true;
    loadAllPages<AdminUserRow>("/users?active=true").then((rows) => {
      if (!current) return;
      setUsers(rows);
      const first = rows.find((row) => row.role === "LECTURER") ?? rows.find((row) => row.role === "STUDENT");
      if (first) { setOwnerId(first.id); setOwnerRole(first.role as OwnerRole); }
    }).catch((reason: unknown) => { if (current) setLoadError(requestError(reason)); });
    return () => { current = false; };
  }, []);

  return (
    <div className="flex flex-col gap-6">
      <div>
        <h1 className="text-2xl font-bold text-[var(--ink-900)] mb-1">{t("admin.scheduleTitle")}</h1>
        <p className="text-sm text-[var(--ink-600)]">Manage a student or lecturer’s timetable, or browse schedules across users.</p>
      </div>
      <FormField label="Semester">
        <SelectField value={timetable.semesterId} disabled={timetable.pending || timetable.loading}
          onChange={(event) => timetable.setSemesterId(event.target.value)}>
          {!timetable.semesters.length && <option value="">No semester available</option>}
          {timetable.semesters.map((term) => <option key={term.id} value={term.id}>{term.name}{term.active ? " (active)" : ""}</option>)}
        </SelectField>
      </FormField>
      {(loadError || timetable.error) && <p role="alert" className="text-sm text-[var(--danger-700)]">{loadError || timetable.error}</p>}
      {timetable.loading && <p role="status" className="text-sm text-[var(--ink-500)]">Loading timetable…</p>}
      <FilterTabs options={[
        { value: "IMPORT" as Tab, label: "Import" },
        { value: "MANUAL" as Tab, label: "Manual Entry" },
        { value: "SEARCH" as Tab, label: "All busy blocks" },
        { value: "SLOTS" as Tab, label: "Office-hour slots" },
      ]} value={tab} onChange={setTab} />

      {(tab === "IMPORT" || tab === "MANUAL") && (
        <fieldset disabled={timetable.pending || timetable.loading} className="min-w-0">
          <OwnerPicker users={users} ownerRole={ownerRole} setOwnerRole={setOwnerRole}
            ownerId={ownerId} setOwnerId={setOwnerId} />
        </fieldset>
      )}
      {tab === "IMPORT" && <TimetableImport key={`${ownerId}:${timetable.semesterId}`}
        entries={timetable.entries} history={timetable.history} onImport={timetable.importBatch} onClear={timetable.clearImported}
        heading="Import timetable for the selected user"
        description="PDF files stay in your browser. The parsed timetable is saved to the selected account."
        disabled={!ownerId || !timetable.semesterId || timetable.loading || timetable.pending}
      />}
      {tab === "MANUAL" && owner && <ManualEntryTab key={`${ownerId}:${timetable.semesterId}`}
        entries={timetable.entries} ownerName={owner.fullName} ownerRole={ownerRole}
        onSave={timetable.saveEntry} onDelete={timetable.removeEntry}
        pending={timetable.pending || timetable.loading || !timetable.semesterId} error={timetable.error}
      />}
      {tab === "SEARCH" && <BusyBlockSearch key={timetable.semesterId} semesterId={timetable.semesterId} />}
      {tab === "SLOTS" && <AdminSlotSearch key={timetable.semesterId} semesterId={timetable.semesterId} />}
    </div>
  );
}
