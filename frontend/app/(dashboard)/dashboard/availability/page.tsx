"use client";

import { useEffect, useState } from "react";
import { Pencil, ShieldAlert, Trash2 } from "lucide-react";
import { CalendarPlus, CalendarX, UsersThree } from "@phosphor-icons/react";
import { ConfirmModal } from "@/components/ConfirmModal";
import { Card } from "@/components/dashboard/Card";
import { LecturerWaitlistQueue } from "@/components/dashboard/LecturerWaitlistQueue";
import { FilterTabs } from "@/components/dashboard/FilterTabs";
import { FormField, TextInput } from "@/components/dashboard/FormField";
import { SectionHeader } from "@/components/dashboard/SectionHeader";
import { StatTile } from "@/components/dashboard/StatTile";
import type { AvailabilityException, AvailabilityRule, ExceptionType, AdminUserRow } from "@/lib/office-hours/types";
import { useAuth } from "@/lib/auth/auth-context";
import { useAvailability } from "@/lib/office-hours/use-availability";
import { loadAllPages, requestError } from "@/lib/office-hours/api";
import { ACCENT_TOKENS } from "@/lib/ui/accent-palette";
import { HUE_TOKENS } from "@/lib/ui/status-hues";
import { useI18n } from "@/i18n/provider";
import { SelectField } from "@/components/ui/select-field";
import { Button } from "@/components/ui/button";

// ISO weekdays: support weekend office hours as well as weekdays.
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

const SLOT_LENGTH_OPTIONS = [15, 30, 45, 60];

const dateFormatter = new Intl.DateTimeFormat("en-US", { month: "short", day: "numeric" });

function institutionToday(): string {
  const parts = new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Ho_Chi_Minh", year: "numeric", month: "2-digit", day: "2-digit" }).formatToParts(new Date());
  const value = (type: string) => parts.find((part) => part.type === type)?.value ?? "";
  return `${value("year")}-${value("month")}-${value("day")}`;
}

function formatDate(iso: string): string {
  // Avoid UTC-shift-by-a-day on plain "YYYY-MM-DD" strings.
  return dateFormatter.format(new Date(`${iso}T00:00:00`));
}

type Tab = "RULES" | "EXCEPTIONS" | "WAITLIST";

// ---- Rules tab ----------------------------------------------------------

interface RuleFormState {
  dayOfWeek: string;
  startTime: string;
  endTime: string;
  slotLengthMinutes: number;
  effectiveFrom: string;
  effectiveTo: string;
  meetingUrl: string;
  capacity: number;
}

const EMPTY_RULE_FORM: RuleFormState = {
  dayOfWeek: "1",
  startTime: "09:00",
  endTime: "11:00",
  slotLengthMinutes: 30,
  effectiveFrom: institutionToday(),
  effectiveTo: "",
  meetingUrl: "",
  capacity: 1,
};

function RuleCard({
  rule,
  onEdit,
  onDelete,
}: {
  rule: AvailabilityRule;
  onEdit: () => void;
  onDelete: () => void;
}) {
  return (
    <Card className="flex items-start justify-between gap-3">
      <div>
        <div className="flex items-center gap-2 mb-1">
          <p className="font-semibold text-[var(--ink-900)]">{DAY_LABEL_LONG[rule.dayOfWeek]}</p>
          {!rule.active && (
            <span className="px-2 py-0.5 rounded-full text-[11px] font-semibold bg-[var(--paper-100)] text-[var(--ink-500)]">
              Inactive
            </span>
          )}
        </div>
        <p className="text-[13px] text-[var(--ink-600)] tabular-nums">
          {rule.startTime}–{rule.endTime} · {rule.slotLengthMinutes} min slots
        </p>
        <p className="text-[12px] text-[var(--ink-500)] tabular-nums mt-0.5">
          From {formatDate(rule.effectiveFrom)}
          {rule.effectiveTo ? ` to ${formatDate(rule.effectiveTo)}` : " · ongoing"}
        </p>
      </div>
      <div className="flex items-center gap-1 shrink-0">
        <Button variant="ghost-brand" size="icon-md"
          type="button"
          onClick={onEdit}
          aria-label="Edit rule"
        >
          <Pencil className="w-3.5 h-3.5" strokeWidth={2} />
        </Button>
        <Button variant="ghost-danger" size="icon-md"
          type="button"
          onClick={onDelete}
          aria-label="Delete rule"
        >
          <Trash2 className="w-3.5 h-3.5" strokeWidth={2} />
        </Button>
      </div>
    </Card>
  );
}

function RulesTab({
  rules,
  onSave, onDelete, pending, error, defaultDate, minDate, maxDate,
}: {
  rules: AvailabilityRule[];
  onSave: (payload: Record<string, unknown>, id?: string) => Promise<AvailabilityRule>;
  onDelete: (id: string) => Promise<void>;
  pending: boolean;
  error: string | null;
  defaultDate: string;
  minDate?: string;
  maxDate?: string;
}) {
  const [form, setForm] = useState<RuleFormState>({ ...EMPTY_RULE_FORM, effectiveFrom: defaultDate });
  const [editingId, setEditingId] = useState<string | null>(null);
  const [pendingDeleteId, setPendingDeleteId] = useState<string | null>(null);

  const sorted = [...rules].sort((a, b) => a.dayOfWeek - b.dayOfWeek);

  function startEdit(rule: AvailabilityRule) {
    setEditingId(rule.id);
    setForm({
      dayOfWeek: String(rule.dayOfWeek),
      startTime: rule.startTime,
      endTime: rule.endTime,
      slotLengthMinutes: rule.slotLengthMinutes,
      effectiveFrom: rule.effectiveFrom,
      effectiveTo: rule.effectiveTo ?? "",
      meetingUrl: rule.meetingUrl ?? "",
      capacity: rule.capacity ?? 1,
    });
  }

  function resetForm() {
    setEditingId(null);
    setForm({ ...EMPTY_RULE_FORM, effectiveFrom: defaultDate });
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (pending) return;
    const payload: Record<string, unknown> = {
      dayOfWeek: Number(form.dayOfWeek),
      startTime: form.startTime,
      endTime: form.endTime,
      slotLengthMinutes: form.slotLengthMinutes,
      capacity: form.capacity,
      effectiveFrom: form.effectiveFrom,
      effectiveTo: form.effectiveTo || null,
      meetingUrl: form.meetingUrl.trim() || null,
    };

    try { await onSave(payload, editingId ?? undefined); resetForm(); }
    catch { /* Keep input and display the backend error. */ }
  }

  return (
    <fieldset disabled={pending} className="flex min-w-0 flex-col gap-6">
      <Card>
        <SectionHeader title={editingId !== null ? "Edit rule" : "Add a rule"} />
        <form onSubmit={handleSubmit}
        className="flex flex-col gap-4">
          <div className="flex flex-col gap-1.5">
            <span className="text-[12.5px] font-semibold text-[var(--ink-700)]">Day of week</span>
            <FilterTabs options={DAY_OPTIONS} value={form.dayOfWeek} onChange={(v) => setForm((f) => ({ ...f, dayOfWeek: v }))} />
          </div>

          <div className="flex flex-wrap gap-4">
            <FormField label="Start time">
              <TextInput type="time" value={form.startTime} onChange={(e) => setForm((f) => ({ ...f, startTime: e.target.value }))} />
            </FormField>
            <FormField label="End time">
              <TextInput type="time" value={form.endTime} onChange={(e) => setForm((f) => ({ ...f, endTime: e.target.value }))} />
            </FormField>
            <FormField label="Slot length">
              <SelectField
                value={form.slotLengthMinutes}
                onChange={(e) => setForm((f) => ({ ...f, slotLengthMinutes: Number(e.target.value) }))}
                className="w-full"
              >
                {Array.from(new Set([...SLOT_LENGTH_OPTIONS, form.slotLengthMinutes])).sort((a, b) => a - b).map((m) => (
                  <option key={m} value={m}>
                    {m} min
                  </option>
                ))}
              </SelectField>
            </FormField>
          </div>

          <div className="flex flex-wrap gap-4">
            <FormField label="Effective from">
              <TextInput
                type="date"
                min={minDate} max={maxDate}
                value={form.effectiveFrom}
                onChange={(e) => setForm((f) => ({ ...f, effectiveFrom: e.target.value }))}
              />
            </FormField>
            <FormField label="Effective to (optional)">
              <TextInput
                type="date"
                min={form.effectiveFrom || minDate} max={maxDate}
                value={form.effectiveTo}
                onChange={(e) => setForm((f) => ({ ...f, effectiveTo: e.target.value }))}
              />
            </FormField>
          </div>

          <FormField label="Capacity (including the booking owner)"><TextInput required type="number" min="1" max="50" value={form.capacity} onChange={(event) => setForm((current) => ({ ...current, capacity: Number(event.target.value) }))} /></FormField>
          <p className="text-xs text-[var(--ink-500)]">Capacity changes apply to new or unreferenced future slots. Existing booking and waitlist history keeps its saved capacity.</p>
          <FormField label="Online meeting link (optional)">
            <TextInput type="url" maxLength={500} value={form.meetingUrl} placeholder="https://meet.example/your-room"
              onChange={(event) => setForm((form) => ({ ...form, meetingUrl: event.target.value }))} />
          </FormField>
          <div className="flex items-center gap-3">
            <Button
              type="submit" className="w-fit"
            >
              {editingId !== null ? "Save changes" : "Add rule"}
            </Button>
            {editingId !== null && (
              <Button variant="link-muted"
                type="button"
                onClick={resetForm}
              >
                Cancel
              </Button>
            )}
          </div>
        </form>
      </Card>

      <div>
        <SectionHeader title="Your rules" />
        {sorted.length === 0 ? (
          <Card className="text-center py-10">
            <p className="text-sm text-[var(--ink-500)]">No availability rules yet.</p>
          </Card>
        ) : (
          <div className="flex flex-col gap-3">
            {sorted.map((rule) => (
              <RuleCard key={rule.id} rule={rule} onEdit={() => startEdit(rule)} onDelete={() => setPendingDeleteId(rule.id)} />
            ))}
          </div>
        )}
      </div>

      <ConfirmModal
        open={pendingDeleteId !== null}
        icon={ShieldAlert}
        title="Delete this rule?"
        description={error ?? "Future availability will be withdrawn. Existing bookings and their meeting links are kept."}
        confirmLabel="Delete rule"
        cancelLabel="Never mind"
        onCancel={() => setPendingDeleteId(null)}
        onConfirm={async () => {
          if (!pendingDeleteId || pending) return;
          try { await onDelete(pendingDeleteId); if (editingId === pendingDeleteId) resetForm(); setPendingDeleteId(null); }
          catch { /* Keep the confirmation open. */ }
        }}
      />
    </fieldset>
  );
}

// ---- Exceptions tab ------------------------------------------------------

interface ExceptionFormState {
  date: string;
  type: ExceptionType;
  startTime: string;
  endTime: string;
  reason: string;
  meetingUrl: string;
  capacity: number;
}

const EMPTY_EXCEPTION_FORM: ExceptionFormState = {
  date: institutionToday(),
  type: "BLOCK",
  startTime: "09:00",
  endTime: "10:00",
  reason: "",
  meetingUrl: "",
  capacity: 1,
};

function ExceptionCard({ exception, onDelete }: { exception: AvailabilityException; onDelete: () => void }) {
  const hue = exception.type === "BLOCK" ? HUE_TOKENS.danger : HUE_TOKENS.success;
  return (
    <Card className="flex items-start justify-between gap-3">
      <div>
        <div className="flex items-center gap-2 mb-1">
          <span
            className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-[11.5px] font-semibold"
            style={{ background: hue.bg, color: hue.text }}
          >
            <span className="w-1.5 h-1.5 rounded-full" style={{ background: hue.dot }} />
            {exception.type === "BLOCK" ? "Blocked" : "Added"}
          </span>
          <p className="text-[13px] font-semibold text-[var(--ink-900)] tabular-nums">{formatDate(exception.date)}</p>
        </div>
        <p className="text-[13px] text-[var(--ink-600)] tabular-nums">
          {exception.startTime}–{exception.endTime}
        </p>
        {exception.reason && <p className="text-[12.5px] text-[var(--ink-500)] mt-0.5">{exception.reason}</p>}
      </div>
      <Button variant="ghost-danger" size="icon-md"
        type="button"
        onClick={onDelete}
        aria-label="Delete exception" className="shrink-0"
      >
        <Trash2 className="w-3.5 h-3.5" strokeWidth={2} />
      </Button>
    </Card>
  );
}

function ExceptionsTab({
  exceptions,
  onCreate, onDelete, pending, error, defaultDate, minDate, maxDate,
}: {
  exceptions: AvailabilityException[];
  onCreate: (payload: Record<string, unknown>) => Promise<AvailabilityException>;
  onDelete: (id: string) => Promise<void>;
  pending: boolean;
  error: string | null;
  defaultDate: string;
  minDate?: string;
  maxDate?: string;
}) {
  const [form, setForm] = useState<ExceptionFormState>({ ...EMPTY_EXCEPTION_FORM, date: defaultDate });
  const [pendingDeleteId, setPendingDeleteId] = useState<string | null>(null);

  const sorted = [...exceptions].sort((a, b) => a.date.localeCompare(b.date));

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (pending) return;
    try {
      await onCreate({ date: form.date, type: form.type, startTime: form.startTime, endTime: form.endTime,
        reason: form.reason.trim() || null, capacity: form.type === "ADD" ? form.capacity : 1, meetingUrl: form.type === "ADD" ? form.meetingUrl.trim() || null : null });
      setForm({ ...EMPTY_EXCEPTION_FORM, date: defaultDate });
    } catch { /* Preserve the form on validation/booking conflicts. */ }
  }

  return (
    <fieldset disabled={pending} className="flex min-w-0 flex-col gap-6">
      <Card>
        <SectionHeader title="Add an exception" />
        <form onSubmit={handleSubmit}
        className="flex flex-col gap-4">
          <div className="flex flex-col gap-1.5">
            <span className="text-[12.5px] font-semibold text-[var(--ink-700)]">Type</span>
            <FilterTabs
              options={[
                { value: "BLOCK" as ExceptionType, label: "Block time off" },
                { value: "ADD" as ExceptionType, label: "Add extra hours" },
              ]}
              value={form.type}
              onChange={(v) => setForm((f) => ({ ...f, type: v, meetingUrl: v === "ADD" ? f.meetingUrl : "" }))}
            />
          </div>

          <div className="flex flex-wrap gap-4">
            <FormField label="Date">
              <TextInput type="date" min={minDate} max={maxDate} value={form.date} onChange={(e) => setForm((f) => ({ ...f, date: e.target.value }))} />
            </FormField>
            <FormField label="Start time">
              <TextInput type="time" value={form.startTime} onChange={(e) => setForm((f) => ({ ...f, startTime: e.target.value }))} />
            </FormField>
            <FormField label="End time">
              <TextInput type="time" value={form.endTime} onChange={(e) => setForm((f) => ({ ...f, endTime: e.target.value }))} />
            </FormField>
          </div>

          <FormField label="Reason (optional)">
            <TextInput
              type="text"
              value={form.reason}
              onChange={(e) => setForm((f) => ({ ...f, reason: e.target.value }))}
              placeholder="e.g. Faculty meeting"
            />
          </FormField>

          {form.type === "ADD" && <FormField label="Capacity"><TextInput required type="number" min="1" max="50" value={form.capacity} onChange={(event) => setForm((current) => ({ ...current, capacity: Number(event.target.value) }))} /></FormField>}
          {form.type === "ADD" && <FormField label="Online meeting link (optional)">
            <TextInput type="url" maxLength={500} value={form.meetingUrl} placeholder="https://meet.example/extra-hours"
              onChange={(event) => setForm((form) => ({ ...form, meetingUrl: event.target.value }))} />
          </FormField>}
          <Button
            type="submit" className="w-fit"
          >
            Add exception
          </Button>
        </form>
      </Card>

      <div>
        <SectionHeader title="Upcoming exceptions" />
        {sorted.length === 0 ? (
          <Card className="text-center py-10">
            <p className="text-sm text-[var(--ink-500)]">No exceptions on your calendar.</p>
          </Card>
        ) : (
          <div className="flex flex-col gap-3">
            {sorted.map((exception) => (
              <ExceptionCard key={exception.id} exception={exception} onDelete={() => setPendingDeleteId(exception.id)} />
            ))}
          </div>
        )}
      </div>

      <ConfirmModal
        open={pendingDeleteId !== null}
        icon={ShieldAlert}
        title="Delete this exception?"
        description={error ?? "Remove this one-off change and recalculate future availability. Existing bookings are kept."}
        confirmLabel="Delete exception"
        cancelLabel="Never mind"
        onCancel={() => setPendingDeleteId(null)}
        onConfirm={async () => {
          if (!pendingDeleteId || pending) return;
          try { await onDelete(pendingDeleteId); setPendingDeleteId(null); }
          catch { /* The backend error is also shown in this dialog. */ }
        }}
      />
    </fieldset>
  );
}

// Waitlist data belongs to the P9 API; do not show mock students as a live queue.

// ---- Page -----------------------------------------------------------------

export default function AvailabilityPage() {
  const { t } = useI18n();
  const [tab, setTab] = useState<Tab>("RULES");
  const { user } = useAuth();
  const [lecturers, setLecturers] = useState<AdminUserRow[]>([]);
  const [selectedLecturerId, setSelectedLecturerId] = useState("");
  const [accountError, setAccountError] = useState<string | null>(null);
  const isAdmin = user?.role === "ADMIN";
  const lecturerId = user?.role === "LECTURER" ? user.id : selectedLecturerId;
  const availability = useAvailability(lecturerId);
  const { rules, exceptions } = availability;
  const semester = availability.semesters.find((term) => term.id === availability.semesterId);
  const [today] = useState(institutionToday);
  let defaultDate = today;
  if (semester && defaultDate < semester.startDate) defaultDate = semester.startDate;
  if (semester && defaultDate > semester.endDate) defaultDate = semester.endDate;
  const disabled = availability.pending || availability.loading || !lecturerId || !semester;
  const scope = `${lecturerId}:${availability.semesterId}`;

  useEffect(() => {
    let current = true;
    if (!isAdmin) return;
    loadAllPages<AdminUserRow>("/users?role=LECTURER&active=true").then((rows) => {
      if (current) { setLecturers(rows); setSelectedLecturerId(rows[0]?.id ?? ""); }
    }).catch((reason: unknown) => { if (current) setAccountError(requestError(reason)); });
    return () => { current = false; };
  }, [isAdmin]);

  if (user?.role === "STUDENT") return <Card>Only lecturers and administrators can manage availability.</Card>;

  return (
    <div className="flex flex-col gap-6 max-w-2xl">
      <div>
        <h1 className="text-2xl font-bold text-[var(--ink-900)] mb-1">{t("availability.title")}</h1>
        <p className="text-sm text-[var(--ink-600)]">{t("availability.description")}</p>
      </div>

      <fieldset disabled={availability.pending || availability.loading} className="flex min-w-0 flex-wrap gap-4">
        <FormField label="Semester"><SelectField value={availability.semesterId} onChange={(event) => availability.setSemesterId(event.target.value)}>
          {!semester && <option value="">No semester available</option>}
          {availability.semesters.map((term) => <option key={term.id} value={term.id}>{term.name}{term.active ? " (active)" : ""}</option>)}
        </SelectField></FormField>
        {isAdmin && <FormField label="Lecturer"><SelectField value={selectedLecturerId} onChange={(event) => setSelectedLecturerId(event.target.value)}>
          {!lecturers.length && <option value="">No active lecturer available</option>}
          {lecturers.map((lecturer) => <option key={lecturer.id} value={lecturer.id}>{lecturer.fullName} ({lecturer.email})</option>)}
        </SelectField></FormField>}
      </fieldset>
      {availability.loading && <p role="status" className="text-sm text-[var(--ink-500)]">Loading availability…</p>}
      {(accountError || availability.error) && <p role="alert" className="text-sm text-[var(--danger-700)]">{accountError || availability.error}</p>}
      {availability.summary && <p role="status" className="text-sm text-[var(--success-700)]">{availability.summary}</p>}
      <Button type="button" variant="ghost" disabled={disabled} onClick={() => { void availability.regenerate().catch(() => {}); }}>Recalculate future slots</Button>
      <p className="text-xs text-[var(--ink-500)]">Recalculation covers this lecturer’s future availability across all semesters. Existing bookings and their meeting links are retained.</p>
      <div className="grid grid-cols-3 gap-4">
        <StatTile icon={CalendarPlus} tone={ACCENT_TOKENS.mint} value={rules.filter((r) => r.active).length} label={t("availability.activeRules")} />
        <StatTile icon={CalendarX} tone={HUE_TOKENS.danger} value={exceptions.filter((x) => x.type === "BLOCK").length} label={t("availability.blockedWindows")} />
        <StatTile icon={UsersThree} tone={HUE_TOKENS.info} value="—" label={t("availability.studentsWaiting")} />
      </div>

      <FilterTabs
        options={[
          { value: "RULES" as Tab, label: t("availability.rules") },
          { value: "EXCEPTIONS" as Tab, label: t("availability.exceptions") },
          { value: "WAITLIST" as Tab, label: t("nav.myWaitlist") },
        ]}
        value={tab}
        onChange={setTab}
      />

      {tab === "RULES" && <RulesTab key={scope} rules={rules} onSave={availability.saveRule} onDelete={availability.deleteRule}
        pending={disabled} error={availability.error} defaultDate={defaultDate} minDate={semester?.startDate} maxDate={semester?.endDate} />}
      {tab === "EXCEPTIONS" && <ExceptionsTab key={scope} exceptions={exceptions} onCreate={availability.createException} onDelete={availability.deleteException}
        pending={disabled} error={availability.error} defaultDate={defaultDate} minDate={semester?.startDate} maxDate={semester?.endDate} />}
      {tab === "WAITLIST" && <LecturerWaitlistQueue key={scope} lecturerId={lecturerId} semesterId={availability.semesterId} />}
    </div>
  );
}
