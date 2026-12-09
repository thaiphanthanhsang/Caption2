"use client";

import { useEffect, useState } from "react";
import { CalendarCheck, ShieldAlert, Trash2, UserX } from "lucide-react";
import { ConfirmModal } from "@/components/ConfirmModal";
import { Card } from "@/components/dashboard/Card";
import { FilterTabs } from "@/components/dashboard/FilterTabs";
import { FormField, TextInput } from "@/components/dashboard/FormField";
import { SectionHeader } from "@/components/dashboard/SectionHeader";
import { officeHoursFetch, loadAllPages, requestError } from "@/lib/office-hours/api";
import type { AdminUserRow, Semester } from "@/lib/office-hours/types";
import type { UserRole } from "@/lib/auth/types";
import { useI18n } from "@/i18n/provider";
import { SelectField } from "@/components/ui/select-field";
import { Button } from "@/components/ui/button";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { SortButton } from "@/components/dashboard/SortButton";
import { Badge } from "@/components/ui/badge";

type Tab = "USERS" | "SEMESTERS";
type RoleFilter = UserRole | "ALL";

const dateFormatter = new Intl.DateTimeFormat("en-US", { month: "short", day: "numeric", year: "numeric" });

function formatDate(iso: string): string {
  return dateFormatter.format(new Date(`${iso}T00:00:00`));
}

function StatusPill({ active }: { active: boolean }) {
  return active ? (
    <Badge variant="success">Active</Badge>
  ) : (
    <Badge variant="neutral">Inactive</Badge>
  );
}

function UserEditRow({
  user,
  onSave,
  onCancel,
}: {
  user: AdminUserRow;
  onSave: (role: UserRole, department: string) => void;
  onCancel: () => void;
}) {
  const [role, setRole] = useState<UserRole>(user.role);
  const [department, setDepartment] = useState(user.department ?? "");

  return (
    <TableRow className="border-b border-[var(--paper-100)] bg-[var(--brand-50)]">
      <TableCell className="px-5 py-3.5" colSpan={5}>
        <div className="flex flex-wrap items-end gap-3">
          <FormField label="Role">
            <SelectField
              value={role}
              onChange={(e) => setRole(e.target.value as UserRole)}
              className="w-auto"
            >
              <option value="STUDENT">Student</option>
              <option value="LECTURER">Lecturer</option>
              <option value="ADMIN">Admin</option>
            </SelectField>
          </FormField>
          <FormField label="Department">
            <TextInput
              value={department}
              onChange={(e) => setDepartment(e.target.value)}
              placeholder="e.g. Computer Science"
              className="w-56"
            />
          </FormField>
          <div className="flex items-center gap-2 pb-0.5">
            <Button
              type="button"
              onClick={() => onSave(role, department)}
            >
              Save
            </Button>
            <Button variant="link-muted"
              type="button"
              onClick={onCancel}
            >
              Cancel
            </Button>
          </div>
        </div>
      </TableCell>
    </TableRow>
  );
}

function UsersTab({ users, setUsers }: { users: AdminUserRow[]; setUsers: React.Dispatch<React.SetStateAction<AdminUserRow[]>> }) {
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [query, setQuery] = useState("");
  const [roleFilter, setRoleFilter] = useState<RoleFilter>("ALL");
  const [sortAscending, setSortAscending] = useState(true);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [pendingDeactivateId, setPendingDeactivateId] = useState<string | null>(null);

  const q = query.trim().toLowerCase();
  const filtered = users
    .filter((u) => roleFilter === "ALL" || u.role === roleFilter)
    .filter((u) => !q || `${u.fullName} ${u.email}`.toLowerCase().includes(q))
    .sort((a, b) => (sortAscending ? a.fullName.localeCompare(b.fullName) : b.fullName.localeCompare(a.fullName)));

  return (
    <fieldset disabled={pending} className="flex min-w-0 flex-col gap-4">
      {error && <p role="alert" className="text-sm text-[var(--danger-700)]">{error}</p>}
      {pending && <p role="status" className="text-sm text-[var(--ink-500)]">Saving account…</p>}
      <div className="flex flex-col sm:flex-row sm:items-end gap-3">
        <FormField label="Search">
          <TextInput
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Name or email…"
            className="sm:w-72"
          />
        </FormField>
        <FilterTabs
          options={[
            { value: "ALL" as RoleFilter, label: "All roles" },
            { value: "STUDENT" as RoleFilter, label: "Student" },
            { value: "LECTURER" as RoleFilter, label: "Lecturer" },
            { value: "ADMIN" as RoleFilter, label: "Admin" },
          ]}
          value={roleFilter}
          onChange={setRoleFilter}
        />
      </div>

      {filtered.length === 0 ? (
        <Card className="text-center py-10">
          <p className="text-sm text-[var(--ink-500)]">No users match your search.</p>
        </Card>
      ) : (
        <Card className="p-0 overflow-hidden overflow-x-auto">
          <Table className="w-full text-sm">
            <TableHeader>
              <TableRow className="border-b border-[var(--paper-200)]">
                <TableHead className="text-left px-5 py-3">
                  <SortButton label="Name" active onClick={() => setSortAscending((v) => !v)} />
                </TableHead>
                <TableHead className="text-left px-5 py-3 hidden sm:table-cell">Role</TableHead>
                <TableHead className="text-left px-5 py-3 hidden sm:table-cell">Department</TableHead>
                <TableHead className="text-left px-5 py-3">Status</TableHead>
                <TableHead className="text-right px-5 py-3">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {filtered.map((u) =>
                editingId === u.id ? (
                  <UserEditRow
                    key={u.id}
                    user={u}
                    onCancel={() => setEditingId(null)}
                    onSave={async (role, department) => {
                      if (pending) return;
                      setPending(true); setError(null);
                      try {
                        const updated = await officeHoursFetch<AdminUserRow>(`/users/${u.id}`, {
                          method: "PATCH", body: { role, department: department.trim() || null },
                        });
                        setUsers((list) => list.map((row) => row.id === u.id ? updated : row));
                        setEditingId(null);
                      } catch (reason) { setError(requestError(reason)); }
                      finally { setPending(false); }
                    }}
                  />
                ) : (
                  <TableRow key={u.id}
                  className="border-b border-[var(--paper-100)] last:border-0 hover:bg-[var(--paper-50)] transition-colors">
                    <TableCell className="px-5 py-3.5">
                      <p className="font-semibold text-[var(--ink-900)]">{u.fullName}</p>
                      <p className="text-[12px] text-[var(--ink-500)]">{u.email}</p>
                    </TableCell>
                    <TableCell className="px-5 py-3.5 text-[var(--ink-700)] hidden sm:table-cell">{u.role}</TableCell>
                    <TableCell className="px-5 py-3.5 text-[var(--ink-700)] hidden sm:table-cell">{u.department ?? "—"}</TableCell>
                    <TableCell className="px-5 py-3.5">
                      <StatusPill active={u.active} />
                    </TableCell>
                    <TableCell className="px-5 py-3.5 text-right whitespace-nowrap">
                      <Button variant="link-brand"
                        type="button"
                        onClick={() => setEditingId(u.id)} className="mr-3"
                      >
                        Edit
                      </Button>
                      {u.active && (
                        <Button variant="link-danger"
                          type="button"
                          onClick={() => setPendingDeactivateId(u.id)}
                        >
                          Deactivate
                        </Button>
                      )}
                    </TableCell>
                  </TableRow>
                )
              )}
            </TableBody>
          </Table>
        </Card>
      )}

      <ConfirmModal
        open={pendingDeactivateId !== null}
        icon={UserX}
        title="Deactivate this user?"
        description={error ?? "They will lose access immediately. Their scheduling history will be retained."}
        confirmLabel="Deactivate"
        cancelLabel="Never mind"
        onCancel={() => setPendingDeactivateId(null)}
        onConfirm={async () => {
          if (!pendingDeactivateId || pending) return;
          setPending(true); setError(null);
          try {
            await officeHoursFetch<void>(`/users/${pendingDeactivateId}`, { method: "DELETE" });
            setUsers((list) => list.map((row) => row.id === pendingDeactivateId ? { ...row, active: false } : row));
            setPendingDeactivateId(null);
          } catch (reason) { setError(requestError(reason)); }
          finally { setPending(false); }
        }}
      />
    </fieldset>
  );
}

function SemesterCard({
  semester,
  onActivate,
  onDelete,
  onEdit,
}: {
  semester: Semester;
  onActivate: () => void;
  onDelete: () => void;
  onEdit: () => void;
}) {
  return (
    <Card className="flex items-start justify-between gap-3">
      <div>
        <div className="flex items-center gap-2 mb-1">
          <p className="font-semibold text-[var(--ink-900)]">{semester.name}</p>
          {semester.active && (
            <span className="px-2.5 py-1 rounded-full text-[11.5px] font-semibold bg-[var(--success-100)] text-[var(--success-700)]">
              Active
            </span>
          )}
        </div>
        <p className="text-[13px] text-[var(--ink-600)] tabular-nums">
          {formatDate(semester.startDate)} – {formatDate(semester.endDate)}
        </p>
      </div>
      <div className="flex items-center gap-1 shrink-0">
        <Button type="button" variant="link-muted" onClick={onEdit}>Edit</Button>
        {!semester.active && (
          <Button variant="ghost-success" size="icon-md"
            type="button"
            onClick={onActivate}
            title="Activate"
          >
            <CalendarCheck className="w-3.5 h-3.5" strokeWidth={2} />
          </Button>
        )}
        <Button variant="ghost-danger" size="icon-md"
          type="button"
          onClick={onDelete}
          title="Delete"
        >
          <Trash2 className="w-3.5 h-3.5" strokeWidth={2} />
        </Button>
      </div>
    </Card>
  );
}

function SemestersTab({ semesters, setSemesters }: { semesters: Semester[]; setSemesters: React.Dispatch<React.SetStateAction<Semester[]>> }) {
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [name, setName] = useState("");
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [pendingDeleteId, setPendingDeleteId] = useState<string | null>(null);

  const sorted = [...semesters].sort((a, b) => a.startDate.localeCompare(b.startDate));

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!name.trim() || !startDate || !endDate || pending) return;
    setPending(true); setError(null);
    try {
      const saved = await officeHoursFetch<Semester>(editingId ? `/semesters/${editingId}` : "/semesters", {
        method: editingId ? "PATCH" : "POST", body: { name: name.trim(), startDate, endDate },
      });
      setSemesters((list) => editingId ? list.map((row) => row.id === saved.id ? saved : row) : [...list, saved]);
      setEditingId(null); setName(""); setStartDate(""); setEndDate("");
    } catch (reason) { setError(requestError(reason)); }
    finally { setPending(false); }
  }

  async function activate(id: string) {
    if (pending) return;
    setPending(true); setError(null);
    try {
      await officeHoursFetch<Semester>(`/semesters/${id}/activate`, { method: "POST" });
      setSemesters(await officeHoursFetch<Semester[]>("/semesters"));
    } catch (reason) { setError(requestError(reason)); }
    finally { setPending(false); }
  }

  return (
    <fieldset disabled={pending} className="flex min-w-0 flex-col gap-6">
      {error && <p role="alert" className="text-sm text-[var(--danger-700)]">{error}</p>}
      {pending && <p role="status" className="text-sm text-[var(--ink-500)]">Saving semester…</p>}
      <Card>
        <SectionHeader title={editingId ? "Edit semester" : "Add a semester"} />
        <form onSubmit={handleSubmit}
        className="flex flex-wrap items-end gap-4">
          <FormField label="Name">
            <TextInput value={name} onChange={(e) => setName(e.target.value)} placeholder="e.g. Spring 2027" className="w-48" />
          </FormField>
          <FormField label="Start date">
            <TextInput type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} />
          </FormField>
          <FormField label="End date">
            <TextInput type="date" value={endDate} onChange={(e) => setEndDate(e.target.value)} />
          </FormField>
          <Button
            type="submit"
          >
            {editingId ? "Save changes" : "Add semester"}
          </Button>
          {editingId && <Button type="button" variant="ghost" onClick={() => {
            setEditingId(null); setName(""); setStartDate(""); setEndDate("");
          }}>Cancel edit</Button>}
        </form>
      </Card>

      <div>
        <SectionHeader title="Semesters" />
        <div className="flex flex-col gap-3">
          {sorted.map((s) => (
            <SemesterCard
              key={s.id}
              semester={s}
              onActivate={() => { void activate(s.id); }}
              onEdit={() => { setEditingId(s.id); setName(s.name); setStartDate(s.startDate); setEndDate(s.endDate); setError(null); }}
              onDelete={() => setPendingDeleteId(s.id)}
            />
          ))}
        </div>
      </div>

      <ConfirmModal
        open={pendingDeleteId !== null}
        icon={ShieldAlert}
        title="Delete this semester?"
        description={error ?? "Only an empty semester can be deleted. A semester with timetable, import history or bookings will be kept."}
        confirmLabel="Delete semester"
        cancelLabel="Never mind"
        onCancel={() => setPendingDeleteId(null)}
        onConfirm={async () => {
          if (!pendingDeleteId || pending) return;
          setPending(true); setError(null);
          try {
            await officeHoursFetch<void>(`/semesters/${pendingDeleteId}`, { method: "DELETE" });
            setSemesters((list) => list.filter((row) => row.id !== pendingDeleteId));
            setPendingDeleteId(null);
          } catch (reason) { setError(requestError(reason)); }
          finally { setPending(false); }
        }}
      />
    </fieldset>
  );
}

export default function AdminUsersPage() {
  const { t } = useI18n();
  const [tab, setTab] = useState<Tab>("USERS");
  const [users, setUsers] = useState<AdminUserRow[]>([]);
  const [semesters, setSemesters] = useState<Semester[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let current = true;
    Promise.all([loadAllPages<AdminUserRow>("/users"), officeHoursFetch<Semester[]>("/semesters")])
      .then(([accounts, terms]) => { if (current) { setUsers(accounts); setSemesters(terms); } })
      .catch((reason: unknown) => { if (current) setError(requestError(reason)); })
      .finally(() => { if (current) setLoading(false); });
    return () => { current = false; };
  }, []);


  return (
    <div className="flex flex-col gap-6">
      <div>
        <h1 className="text-2xl font-bold text-[var(--ink-900)] mb-1">{t("admin.usersTitle")}</h1>
        <p className="text-sm text-[var(--ink-600)]">Manage platform accounts and academic terms.</p>
      </div>

      <FilterTabs
        options={[
          { value: "USERS" as Tab, label: t("admin.users") },
          { value: "SEMESTERS" as Tab, label: t("admin.semesters") },
        ]}
        value={tab}
        onChange={setTab}
      />

      {loading && <p role="status" className="text-sm text-[var(--ink-500)]">Loading accounts and semesters…</p>}
      {error && <p role="alert" className="text-sm text-[var(--danger-700)]">{error}</p>}
      {!loading && !error && (tab === "USERS" ? (
        <UsersTab users={users} setUsers={setUsers} />
      ) : (
        <SemestersTab semesters={semesters} setSemesters={setSemesters} />
      ))}
    </div>
  );
}
