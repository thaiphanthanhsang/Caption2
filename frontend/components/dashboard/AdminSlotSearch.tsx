"use client";
import { useState } from "react";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import { schoolDate, schoolTime, weekRange, type AdminSlot } from "@/lib/office-hours/discovery";
import type { PageResponse } from "@/lib/office-hours/api";
import { Card } from "./Card";
import { DiscoveryFeedback } from "./DiscoveryFeedback";
import { FormField, TextInput } from "./FormField";
import { Button } from "@/components/ui/button";
import { SelectField } from "@/components/ui/select-field";

export function AdminSlotSearch({ semesterId, onSelectSlot }: { semesterId: string; onSelectSlot?: (slot: AdminSlot) => void }) {
  const initial = weekRange(0);
  const [from, setFrom] = useState(initial.from);
  const [to, setTo] = useState(initial.to);
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState("");
  const [availableOnly, setAvailableOnly] = useState(false);
  const [page, setPage] = useState(0);
  const params = new URLSearchParams({ semesterId, from, to, q: query, availableOnly: String(availableOnly), page: String(page), size: "20" });
  if (status) params.set("status", status);
  const result = useDiscovery<PageResponse<AdminSlot>>(semesterId && from && to ? `/slots?${params}` : null);
  return <Card className="flex flex-col gap-4"><h2 className="font-semibold">Office-hour slots · Vietnam time</h2>
    <div className="flex flex-wrap gap-3"><FormField label="Search lecturer"><TextInput value={query} onChange={(event) => { setQuery(event.target.value); setPage(0); }} /></FormField>
      <FormField label="From"><TextInput type="date" value={from} onChange={(event) => { setFrom(event.target.value); setPage(0); }} /></FormField>
      <FormField label="To (maximum 31 days)"><TextInput type="date" value={to} onChange={(event) => { setTo(event.target.value); setPage(0); }} /></FormField>
      <FormField label="Status"><SelectField value={status} onChange={(event) => { setStatus(event.target.value); setPage(0); }}><option value="">All</option>{["OPEN", "FULL", "CLOSED"].map((value) => <option key={value}>{value}</option>)}</SelectField></FormField>
      <label className="flex items-center gap-2 text-sm"><input type="checkbox" checked={availableOnly} onChange={(event) => { setAvailableOnly(event.target.checked); setPage(0); }} />Available only</label>
    </div>
    {!semesterId && <p>Select a semester.</p>}
    <DiscoveryFeedback {...result} />
    {result.data && <div className="overflow-x-auto"><table className="w-full text-sm text-left"><thead><tr><th>Lecturer</th><th>Date / time</th><th>Status</th><th>Published</th><th>Available</th><th>Waitlist</th>{onSelectSlot && <th>Action</th>}</tr></thead><tbody>{result.data.content.map((slot) => <tr key={slot.id} className="border-b border-[var(--paper-200)]"><td className="py-3">{slot.lecturerName}<p className="text-xs text-[var(--ink-500)]">{slot.department}</p></td><td>{schoolDate(slot.startAt)} · {schoolTime(slot.startAt)}–{schoolTime(slot.endAt)}</td><td>{slot.status}</td><td>{slot.published ? "Yes" : "No"}</td><td>{slot.available ? "Yes" : "No"}</td><td>{slot.waitlistCount}</td>{onSelectSlot && <td><Button type="button" variant="outline" onClick={() => onSelectSlot(slot)}>Select</Button></td>}</tr>)}</tbody></table>{!result.data.content.length && <p className="py-4">No matching slots.</p>}</div>}
    <div className="flex items-center gap-3"><Button variant="outline" disabled={page === 0 || result.loading} onClick={() => setPage(page - 1)}>Previous</Button><span>Page {page + 1}</span><Button variant="outline" disabled={!result.data || page + 1 >= result.data.totalPages} onClick={() => setPage(page + 1)}>Next</Button></div>
  </Card>;
}
