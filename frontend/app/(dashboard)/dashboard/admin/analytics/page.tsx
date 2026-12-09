"use client";
import Link from "next/link";
import { useState } from "react";
import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { useAuth } from "@/lib/auth/auth-context";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import { schoolDate } from "@/lib/office-hours/discovery";
import type { AdvisorLoad, NoShowReport, EquityReport, ObservedPolicy } from "@/lib/office-hours/analytics";
import { Card } from "@/components/dashboard/Card";
import { ActivityChart } from "@/components/dashboard/ActivityChart";
import { DiscoveryFeedback } from "@/components/dashboard/DiscoveryFeedback";
import { FormField, TextInput } from "@/components/dashboard/FormField";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { ExportPdfButton } from "@/components/dashboard/ExportPdfButton";

export default function AnalyticsPage() {
  const { user } = useAuth();
  if (!user) return <p role="status">Loading…</p>;
  if (user.role !== "ADMIN") return <p>Administrator access is required.</p>;
  return <AnalyticsReports key={user.id} />;
}
function AnalyticsReports() {
  // The default 30-day range is fixed when the page opens.
  const [{ today, initialFrom }] = useState(() => ({ today: schoolDate(new Date().toISOString()), initialFrom: schoolDate(new Date(Date.now() - 29 * 86400000).toISOString()) }));
  const [from, setFrom] = useState(initialFrom); const [to, setTo] = useState(today); const [department, setDepartment] = useState(""); const [includeOverrides, setIncludeOverrides] = useState(false);
  const [query, setQuery] = useState(`from=${initialFrom}&to=${today}`); const [revision, setRevision] = useState(0);
  const load = useDiscovery<AdvisorLoad[]>(`/admin/analytics/advisor-load?${query}`, { revision });
  const noShow = useDiscovery<NoShowReport>(`/admin/analytics/no-show-rate?${query}`, { revision });
  const equity = useDiscovery<EquityReport>(`/admin/analytics/equity?${query}`, { revision });
  const comparison = useDiscovery<ObservedPolicy[]>(`/admin/analytics/policy-comparison?${query}`, { revision });
  const range = new URLSearchParams(query);
  return <div id="analytics-report" className="flex max-w-6xl flex-col gap-6"><div className="flex flex-wrap items-start justify-between gap-3"><div><h1 className="text-3xl font-bold">Analytics</h1><p className="mt-2 text-sm text-[var(--ink-500)]">Live booking, attendance and allocation reports. Dates use Vietnam time.</p></div><ExportPdfButton targetId="analytics-report" title={`Analytics · ${range.get("from")} – ${range.get("to")}${range.get("department") ? ` · ${range.get("department")}` : ""}`} /></div>
    <div data-print-hide><Card><form className="flex flex-wrap items-end gap-3" onSubmit={(event) => { event.preventDefault(); const params = new URLSearchParams({ from, to, includeOverrides: String(includeOverrides) }); if (department.trim()) params.set("department", department.trim()); setQuery(params.toString()); setRevision((value) => value + 1); }}>
      <FormField label="From"><TextInput required type="date" value={from} onChange={(event) => setFrom(event.target.value)} /></FormField><FormField label="To (up to 366 days)"><TextInput required type="date" min={from} value={to} onChange={(event) => setTo(event.target.value)} /></FormField><FormField label="Lecturer department (optional)"><TextInput maxLength={150} value={department} onChange={(event) => setDepartment(event.target.value)} /></FormField><label className="text-sm"><input type="checkbox" checked={includeOverrides} onChange={(event) => setIncludeOverrides(event.target.checked)} /> Include administrator assignments in equity</label><Button type="submit">Apply report range</Button>
    </form></Card></div>
    <section className="flex flex-col gap-3"><h2 className="text-lg font-semibold">Advisor load</h2><DiscoveryFeedback {...load} />
      {load.data && <><ActivityChart title="Bookings per lecturer" data={load.data.map((row) => ({ key: row.lecturerId, label: row.lecturerName, value: row.bookings }))} accent="coral" />
      <Card><div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead><tr><th>Lecturer</th><th>Requests</th><th>Pending</th><th>Confirmed</th><th>Completed</th><th>No-show</th><th>Hours</th><th>Student accesses</th></tr></thead><tbody>{load.data.map((row) => <tr key={row.lecturerId} className="border-t border-[var(--paper-100)]"><td className="py-3">{row.lecturerName}<span className="block text-xs text-[var(--ink-500)]">{row.department}</span></td><td>{row.bookings}</td><td>{row.pending}</td><td>{row.confirmed}</td><td>{row.completed}</td><td>{row.noShow}</td><td>{row.hours.toFixed(2)}</td><td>{row.studentAccesses}</td></tr>)}</tbody></table></div></Card></>}
    </section>
    <section className="flex flex-col gap-3"><h2 className="text-lg font-semibold">No-show rate</h2><p className="text-sm text-[var(--ink-500)]">No-show ÷ (completed + no-show). Pending, cancelled and uncompleted confirmed bookings are excluded.</p><DiscoveryFeedback {...noShow} />
      {noShow.data && <><Card><p className="text-2xl font-semibold">{noShow.data.ratePct.toFixed(1)}%</p><p className="text-sm">{noShow.data.completed} completed · {noShow.data.noShow} no-show</p>{noShow.data.completed + noShow.data.noShow === 0 && <p className="text-sm text-[var(--ink-500)]">No terminal meetings in this range.</p>}</Card><ActivityChart title="No-show rate by department" data={noShow.data.byDepartment.map((row) => ({ key: row.key, label: row.label, value: row.ratePct }))} accent="rose" valueLabel="Percent" formatValue={(value) => `${value.toFixed(1)}%`} /></>}
    </section>
    <section className="flex flex-col gap-3"><h2 className="text-lg font-semibold">Access equity</h2><p className="text-sm text-[var(--ink-500)]">All student accounts created before the range ends, including inactive students and students with zero access. Confirmed, completed and no-show appointments count as access grants; group members count once each.</p><DiscoveryFeedback {...equity} />
      {equity.data && <><div className="grid gap-3 sm:grid-cols-3"><Card><p className="text-sm">Gini · slots per student</p><strong className="text-2xl">{equity.data.giniSlotsPerStudent.toFixed(4)}</strong></Card><Card><p className="text-sm">Gini · lecturer access</p><strong className="text-2xl">{equity.data.giniLecturerAccess.toFixed(4)}</strong></Card><Card><p className="text-sm">Students with access</p><strong className="text-2xl">{equity.data.pctStudentsWithSlot.toFixed(1)}%</strong><p className="text-xs">{equity.data.populationSize} students · {equity.data.grantCount} grants</p></Card></div>
        <Card><h3 className="mb-3 font-semibold">Lorenz curve · slots per student</h3>{equity.data.lorenzCurve.length ? <div className="h-64"><ResponsiveContainer width="100%" height="100%"><LineChart data={equity.data.lorenzCurve}><CartesianGrid stroke="var(--paper-200)" /><XAxis dataKey="cumulativeStudentsPct" type="number" domain={[0, 100]} /><YAxis domain={[0, 100]} /><Tooltip /><Line dataKey="cumulativeSlotsPct" stroke="var(--brand-500)" dot={false} isAnimationActive={false} /></LineChart></ResponsiveContainer></div> : <p className="text-sm text-[var(--ink-500)]">No access grants in this range.</p>}</Card>
      </>}
    </section>
    <section className="flex flex-col gap-3"><div className="flex flex-wrap items-center justify-between gap-3"><h2 className="text-lg font-semibold">Observed policy cohorts</h2><Link data-print-hide className="text-sm font-semibold text-[var(--brand-600)]" href="/dashboard/admin/research">Open controlled experiments</Link></div><p className="text-sm text-[var(--ink-500)]">Grouped by allocation time. Traffic and configurations can differ between policies. Administrator overrides are excluded. Use controlled experiments to replay the same demand.</p><DiscoveryFeedback {...comparison} />
      {comparison.data && <Card><div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead><tr><th>Policy</th><th>Runs / slots</th><th>Offers</th><th>Accepted / rejected / unresolved</th><th>Filled slots</th><th>Utilization</th><th>Avg wait (min)</th><th>Gini access</th></tr></thead><tbody>{comparison.data.map((row) => <tr key={row.policyName} className="border-t border-[var(--paper-100)]"><td className="py-3">{row.policyName} {row.active && <Badge variant="success">Active</Badge>}</td><td>{row.runs} / {row.slots}</td><td>{row.offers}</td><td>{row.accepted} / {row.rejected} / {row.pending}</td><td>{row.filledSlots}</td><td>{row.utilizationPct === null ? "—" : `${row.utilizationPct.toFixed(1)}%`}</td><td>{row.avgWaitMinutes === null ? "—" : row.avgWaitMinutes.toFixed(1)}</td><td>{row.filledSlots ? row.giniSlotsPerStudent.toFixed(4) : "No grants"}</td></tr>)}</tbody></table></div></Card>}
    </section>
  </div>;
}
