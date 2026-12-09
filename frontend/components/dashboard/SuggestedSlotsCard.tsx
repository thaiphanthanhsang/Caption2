"use client";
import { useState } from "react";
import Link from "next/link";
import { useAuth } from "@/lib/auth/auth-context";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import { weekOffsetFor, type SuggestedSlot } from "@/lib/office-hours/discovery";
import type { PageResponse } from "@/lib/office-hours/api";
import { Card } from "./Card";
import { FilterTabs } from "./FilterTabs";
import { DiscoveryFeedback } from "./DiscoveryFeedback";

export function SuggestedSlotsCard({ showBrowseLink = true }: { showBrowseLink?: boolean }) {
  const { user } = useAuth();
  const [category, setCategory] = useState("ALL");
  const result = useDiscovery<PageResponse<SuggestedSlot>>(user?.role === "STUDENT" ? `/users/me/suggested-slots?size=6&category=${category}` : null);
  if (user?.role !== "STUDENT") return null;
  return <Card className="flex flex-col gap-4">
    <h2 className="font-semibold text-[var(--ink-900)]">Suggested slots</h2>
    <FilterTabs options={[{ value: "ALL", label: "All" }, { value: "CS", label: "Computer science" }, { value: "MATH", label: "Math & sciences" }, { value: "SOON", label: "Next 48 hours" }]} value={category} onChange={setCategory} />
    <DiscoveryFeedback {...result} />
    {result.data?.content.map((slot) => <div key={slot.id} className="flex justify-between items-center gap-3 border-b border-[var(--paper-200)] py-3">
      <div><p className="font-semibold">{slot.lecturerName}</p><p className="text-sm text-[var(--ink-500)]">{slot.dayLabel} · {slot.formattedTime} (Vietnam time) · {slot.department}</p></div>
      <Link className="text-sm font-semibold text-[var(--brand-600)]" href={`/dashboard/lecturers/${slot.lecturerId}/slots?weekOffset=${weekOffsetFor(slot.startAt)}&slot=${encodeURIComponent(slot.id)}`}>View slot</Link>
    </div>)}
    {result.data && !result.data.content.length && <p className="text-sm text-[var(--ink-500)]">No matching slots without a schedule conflict.</p>}
    {showBrowseLink && <Link className="text-sm font-semibold text-[var(--brand-600)]" href="/dashboard/lecturers">Browse lecturers →</Link>}
  </Card>;
}
