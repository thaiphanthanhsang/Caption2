"use client";
import { useRef, useState } from "react";
import { useAuth } from "@/lib/auth/auth-context";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import { officeHoursFetch, requestError, type PageResponse } from "@/lib/office-hours/api";
import type { LiveBooking } from "@/lib/office-hours/bookings";
import { BookingsTable } from "@/components/dashboard/BookingsTable";
import { DiscoveryFeedback } from "@/components/dashboard/DiscoveryFeedback";
import { FilterTabs } from "@/components/dashboard/FilterTabs";
import { FormField, TextInput } from "@/components/dashboard/FormField";
import { ConfirmModal } from "@/components/ConfirmModal";
import { Button } from "@/components/ui/button";
import { ExportPdfButton } from "@/components/dashboard/ExportPdfButton";

export default function BookingsPage() {
  const { user } = useAuth();
  return user ? <BookingList key={`${user.id}:${user.role}`} role={user.role} actorId={user.id} /> : null;
}
function BookingList({ role, actorId }: { role: "STUDENT" | "LECTURER" | "ADMIN"; actorId: string }) {
  const [filter, setFilter] = useState(role === "LECTURER" ? "PENDING" : "ALL");
  const [page, setPage] = useState(0);
  const [selected, setSelected] = useState<Set<string>>(new Set());
  const [cancelTarget, setCancelTarget] = useState<LiveBooking | null>(null);
  const [bulkDecline, setBulkDecline] = useState(false);
  const [reason, setReason] = useState("");
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string>();
  const [notice, setNotice] = useState<string>();
  const [search, setSearch] = useState({ q: "", lecturerId: "", studentId: "", from: "", to: "" });
  const [applied, setApplied] = useState(search);
  const busy = useRef(false);
  const query = new URLSearchParams({ page: String(page), size: "20", sort: "startAt,desc" });
  if (filter !== "ALL") query.set("status", filter);
  for (const [key, value] of Object.entries(applied)) if (value.trim()) query.set(key, value.trim());
  const result = useDiscovery<PageResponse<LiveBooking>>(`/bookings?${query}`);
  const statuses: { value: string; label: string }[] = ["ALL", "PENDING", "CONFIRMED", "DECLINED", "CANCELLED", "COMPLETED", "NO_SHOW"].map((value) => ({ value, label: value.replaceAll("_", " ") }));
  async function update(action: "confirm" | "decline" | "cancel", ids: string[]) {
    if (busy.current) return; busy.current = true; setPending(true); setError(undefined); setNotice(undefined);
    let completed = 0; const failures: string[] = [];
    try {
      // Individual API operations: report partial results honestly if one row changed meanwhile.
      for (const id of ids) {
        try { await officeHoursFetch<LiveBooking>(`/bookings/${id}/${action}`, { method: "POST", body: { reason: reason.trim() || null } }); completed++; }
        catch (failure) { failures.push(requestError(failure)); }
      }
      result.retry(); setSelected(new Set());
      if (bulkDecline) setBulkDecline(false);
      if (failures.length) setError(`${completed} updated; ${failures.length} failed. ${failures.join("; ")}`);
      else { setNotice(`${completed} booking${completed === 1 ? "" : "s"} updated.`); setCancelTarget(null); setBulkDecline(false); }
    } finally { busy.current = false; setPending(false); }
  }
  const title = role === "ADMIN" ? "All bookings" : role === "LECTURER" ? "Bookings to review" : "My bookings";
  return <div id="bookings-report" className="flex flex-col gap-5">
    <div className="flex flex-wrap items-center justify-between gap-3"><h1 className="text-2xl font-bold">{title}</h1>{result.data && <ExportPdfButton targetId="bookings-report" title={`${title} · ${filter.replaceAll("_", " ")} · Page ${page + 1}`} />}</div>
    <div data-print-hide><FilterTabs variant="compact" options={statuses} value={filter} onChange={(value) => { setFilter(value); setPage(0); setSelected(new Set()); }} /></div>
    <form data-print-hide className="flex flex-wrap gap-3 items-end" onSubmit={(event) => { event.preventDefault(); setApplied(search); setPage(0); setSelected(new Set()); }}>
      <FormField label="Search"><TextInput value={search.q} onChange={(event) => setSearch({ ...search, q: event.target.value })} /></FormField>
      {role === "ADMIN" && <><FormField label="Lecturer UUID"><TextInput value={search.lecturerId} onChange={(event) => setSearch({ ...search, lecturerId: event.target.value })} /></FormField><FormField label="Student UUID"><TextInput value={search.studentId} onChange={(event) => setSearch({ ...search, studentId: event.target.value })} /></FormField></>}
      <FormField label="From"><TextInput type="date" value={search.from} onChange={(event) => setSearch({ ...search, from: event.target.value })} /></FormField><FormField label="To"><TextInput type="date" value={search.to} onChange={(event) => setSearch({ ...search, to: event.target.value })} /></FormField><Button type="submit">Search</Button>
    </form>
    {role !== "STUDENT" && <div data-print-hide><FormField label="Reason (optional; required for administrator notice override)"><TextInput maxLength={255} value={reason} disabled={pending} onChange={(event) => setReason(event.target.value)} /></FormField></div>}
    {role === "LECTURER" && selected.size > 0 && <div data-print-hide className="flex gap-2"><Button disabled={pending} onClick={() => void update("confirm", [...selected])}>Confirm selected ({selected.size})</Button><Button variant="outline-danger" disabled={pending} onClick={() => { setError(undefined); setBulkDecline(true); }}>Decline selected</Button></div>}
    {notice && <p role="status" className="text-sm text-[var(--brand-700)]">{notice}</p>}{error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error}</p>}
    <DiscoveryFeedback {...result} />
    {result.data && <BookingsTable bookings={result.data.content} getRowHref={(booking) => `/dashboard/bookings/${booking.id}`} perspective={role === "ADMIN" ? "admin" : role === "LECTURER" ? "lecturer" : "student"}
      isCancellable={(booking) => !pending && (booking.status === "PENDING" || booking.status === "CONFIRMED") && (role !== "STUDENT" || booking.studentId === actorId)}
      onCancelBooking={(booking) => { setError(undefined); setCancelTarget(booking); }}
      isSelectable={(booking) => !pending && booking.status === "PENDING"} selectedIds={selected}
      onToggleSelect={role === "LECTURER" ? (id) => setSelected((previous) => { const next = new Set(previous); if (next.has(id)) next.delete(id); else next.add(id); return next; }) : undefined}
      onToggleSelectAll={role === "LECTURER" ? (ids) => setSelected(new Set(ids)) : undefined} />}
    {result.data && <div className="flex gap-3 items-center"><Button data-print-hide variant="outline" disabled={pending || page === 0} onClick={() => { setPage(page - 1); setSelected(new Set()); }}>Previous</Button><span>Page {page + 1} · {result.data.totalElements} bookings</span><Button data-print-hide variant="outline" disabled={pending || page + 1 >= result.data.totalPages} onClick={() => { setPage(page + 1); setSelected(new Set()); }}>Next</Button></div>}
    <ConfirmModal open={!!cancelTarget || bulkDecline} title={bulkDecline ? "Decline selected requests?" : "Cancel this booking?"} description="The server validates permissions, current status and the cancellation notice period." pending={pending} error={error}
      onCancel={() => { setCancelTarget(null); setBulkDecline(false); }} onConfirm={() => void update(bulkDecline ? "decline" : "cancel", bulkDecline ? [...selected] : cancelTarget ? [cancelTarget.id] : [])} />
  </div>;
}
