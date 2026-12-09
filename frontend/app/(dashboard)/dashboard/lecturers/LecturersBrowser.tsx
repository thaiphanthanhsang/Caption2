"use client";
import { useState } from "react";
import { useSearchParams } from "next/navigation";
import { Button } from "@/components/ui/button";
import { FormField, TextInput } from "@/components/dashboard/FormField";
import { FilterTabs } from "@/components/dashboard/FilterTabs";
import { LecturerCard } from "@/components/dashboard/LecturerCard";
import { SuggestedSlotsCard } from "@/components/dashboard/SuggestedSlotsCard";
import { DiscoveryFeedback } from "@/components/dashboard/DiscoveryFeedback";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import type { PageResponse } from "@/lib/office-hours/api";
import type { Lecturer } from "@/lib/office-hours/discovery";

export default function LecturersBrowser() {
  const params = useSearchParams();
  const [query, setQuery] = useState(params.get("q") ?? "");
  const [department, setDepartment] = useState("");
  const [day, setDay] = useState("ALL");
  const [availability, setAvailability] = useState("ALL");
  const [page, setPage] = useState(0);
  const search = new URLSearchParams({ q: query, department, availableOnly: String(availability === "AVAILABLE"), page: String(page), size: "12" });
  if (day !== "ALL") search.set("dayOfWeek", day);
  const result = useDiscovery<PageResponse<Lecturer>>(`/lecturers?${search}`);
  return <div className="flex flex-col gap-6">
    <SuggestedSlotsCard showBrowseLink={false} />
    <div><h1 className="text-2xl font-bold">Find a Lecturer</h1><p className="text-sm text-[var(--ink-500)]">Availability uses your timetable and Vietnam time.</p></div>
    <div className="flex flex-wrap gap-3">
      <FormField label="Search"><TextInput value={query} onChange={(event) => { setQuery(event.target.value); setPage(0); }} placeholder="Name or department" /></FormField>
      <FormField label="Department (exact name)"><TextInput value={department} onChange={(event) => { setDepartment(event.target.value); setPage(0); }} /></FormField>
    </div>
    <FilterTabs options={[{ value: "ALL", label: "Any day" }, ...["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"].map((label, index) => ({ value: String(index + 1), label }))]} value={day} onChange={(value) => { setDay(value); setPage(0); }} />
    <FilterTabs options={[{ value: "ALL", label: "All lecturers" }, { value: "AVAILABLE", label: "Available this week" }]} value={availability} onChange={(value) => { setAvailability(value); setPage(0); }} />
    <DiscoveryFeedback {...result} />
    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">{result.data?.content.map((lecturer) => <LecturerCard key={lecturer.id} lecturer={lecturer} />)}</div>
    {result.data && !result.data.content.length && <p>No lecturers match these filters.</p>}
    <div className="flex items-center gap-3"><Button variant="outline" disabled={page === 0 || result.loading} onClick={() => setPage(page - 1)}>Previous</Button><span>Page {page + 1}</span><Button variant="outline" disabled={!result.data || page + 1 >= result.data.totalPages} onClick={() => setPage(page + 1)}>Next</Button></div>
  </div>;
}
