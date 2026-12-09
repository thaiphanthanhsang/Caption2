"use client";

import { Scale } from "lucide-react";
import { CalendarDots, ClockCountdown, TrendUp, UsersThree } from "@phosphor-icons/react";
import { useAuth } from "@/lib/auth/auth-context";
import Link from "next/link";
import type { AdvisorLoad, DashboardSummary } from "@/lib/office-hours/analytics";
import { useNotificationState } from "@/lib/office-hours/notification-provider";
import { Card } from "@/components/dashboard/Card";
import { ACCENT_TOKENS } from "@/lib/ui/accent-palette";
import { ActivityChart } from "@/components/dashboard/ActivityChart";
import { BookingsTable } from "@/components/dashboard/BookingsTable";
import { DashboardColumns } from "@/components/dashboard/DashboardColumns";
import { FeaturedActionCard } from "@/components/dashboard/FeaturedActionCard";
import { MiniCalendar } from "@/components/dashboard/MiniCalendar";
import { ProfileCard } from "@/components/dashboard/ProfileCard";
import { SectionHeader } from "@/components/dashboard/SectionHeader";
import { StudentDiscovery } from "@/components/dashboard/StudentDiscovery";
import { SlotsTodayList } from "@/components/dashboard/SlotsTodayList";
import { StaggerGroup, StaggerItem } from "@/components/dashboard/StaggerGroup";
import { StatTile } from "@/components/dashboard/StatTile";

import { DiscoveryFeedback } from "@/components/dashboard/DiscoveryFeedback";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import { schoolDate, weekRange, type DiscoverySlot } from "@/lib/office-hours/discovery";
import type { LiveBooking } from "@/lib/office-hours/bookings";
import type { PageResponse } from "@/lib/office-hours/api";
import type { AuthUser } from "@/lib/auth/types";
import { useI18n } from "@/i18n/provider";

function greeting(t: (key: import("@/i18n").MessageKey) => string): string {
  const hour = new Date().getHours();
  if (hour < 12) return t("dashboard.morning");
  if (hour < 18) return t("dashboard.afternoon");
  return t("dashboard.evening");
}

function subtitleFor(role: AuthUser["role"], t: (key: import("@/i18n").MessageKey) => string): string {
  switch (role) {
    case "STUDENT":
      return t("dashboard.studentSubtitle");
    case "LECTURER":
      return t("dashboard.lecturerSubtitle");
    case "ADMIN":
      return t("dashboard.adminSubtitle");
  }
}

function roleLabelFor(role: AuthUser["role"], t: (key: import("@/i18n").MessageKey) => string): string {
  switch (role) {
    case "STUDENT":
      return t("dashboard.studentWorkspace");
    case "LECTURER":
      return t("dashboard.lecturerWorkspace");
    case "ADMIN":
      return t("dashboard.adminWorkspace");
  }
}

export default function DashboardPage() {
  const { user } = useAuth();
  const { t } = useI18n();
  if (!user) return null; // (dashboard)/layout.tsx redirects before this ever renders unauthenticated

  const firstName = user.fullName.split(" ")[0];

  return (
    <div className="flex flex-col gap-7">
      <header className="flex flex-col gap-3 border-b border-[var(--paper-200)] pb-5 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <div className="mb-2 flex items-center gap-2">
            <span className="text-[10px] font-bold uppercase tracking-[0.18em] text-[var(--ink-400)]">
              {t("dashboard.overview")}
            </span>
            <span className="h-1 w-1 rounded-full bg-[var(--paper-300)]" />
            <span className="text-[11px] font-medium text-[var(--ink-500)]">
              {roleLabelFor(user.role, t)}
            </span>
          </div>

          <h1 className="text-2xl font-semibold tracking-[-0.02em] text-[var(--ink-900)] sm:text-[28px]">
            {greeting(t)}, {firstName}
          </h1>
          <p className="mt-1.5 text-sm leading-6 text-[var(--ink-500)]">{subtitleFor(user.role, t)}</p>
        </div>


      </header>

      {user.role !== "ADMIN" && <PersonalSummary />}
      {user.role === "STUDENT" && <StudentDashboard user={user} />}
      {user.role === "LECTURER" && <LecturerDashboard user={user} />}
      {user.role === "ADMIN" && <AdminDashboard user={user} />}
    </div>
  );
}

function StudentDashboard({ user }: { user: AuthUser }) {
  const result = useDiscovery<PageResponse<LiveBooking>>("/bookings?size=20&sort=startAt,desc");
  return <DashboardColumns rail={<ProfileCard user={user} />}>
    <div className="flex flex-col gap-5"><StudentDiscovery /><SectionHeader title="Your recent bookings" href="/dashboard/bookings" />
      <DiscoveryFeedback {...result} />{result.data && <BookingsTable bookings={result.data.content} getRowHref={(booking) => `/dashboard/bookings/${booking.id}`} perspective="student" />}
    </div>
  </DashboardColumns>;
}

function LecturerDashboard({ user }: { user: AuthUser }) {
  const result = useDiscovery<PageResponse<LiveBooking>>("/bookings?status=PENDING&size=20&sort=startAt,asc");
  const date = schoolDate(new Date().toISOString());
  const today = useDiscovery<DiscoverySlot[]>(`/lecturers/${user.id}/slots?from=${date}&to=${date}`);
  return <DashboardColumns rail={<div className="flex flex-col gap-5"><ProfileCard user={user} />
    <SectionHeader title="Open slots today · Vietnam time" href="/dashboard/availability" />
    <DiscoveryFeedback {...today} />{today.data && <SlotsTodayList slots={today.data.map((slot) => ({ lecturerName: user.fullName, department: user.department ?? null, startAt: slot.startAt, endAt: slot.endAt }))} />}
  </div>}>
    <div className="flex flex-col gap-5">
      <FeaturedActionCard icon={ClockCountdown} title="Bookings to review" description={result.data ? `${result.data.totalElements} pending requests` : "Review student requests and confirm or decline them."} href="/dashboard/bookings" actionLabel="Review requests" />
      <DiscoveryFeedback {...result} />{result.data && <BookingsTable bookings={result.data.content} getRowHref={(booking) => `/dashboard/bookings/${booking.id}`} perspective="lecturer" />}
    </div>
  </DashboardColumns>;
}

function PersonalSummary() {
  const { revision } = useNotificationState();
  const result = useDiscovery<DashboardSummary>("/users/me/dashboard-summary", { revision });
  return <div><DiscoveryFeedback {...result} />{result.data && <><p className="mb-2 text-xs text-[var(--ink-500)]">{result.data.weekStart}–{result.data.weekEnd} · Vietnam time</p><div className="grid gap-3 sm:grid-cols-3"><StatTile icon={CalendarDots} tone={ACCENT_TOKENS.coral} value={result.data.pendingBookings} label="Pending this week" /><StatTile icon={ClockCountdown} tone={ACCENT_TOKENS.rose} value={result.data.confirmedBookings} label="Confirmed this week" /><StatTile icon={UsersThree} tone={ACCENT_TOKENS.mint} value={result.data.waitlistEntries} label="Active waitlist entries" /></div></>}</div>;
}

function AdminDashboard({ user }: { user: AuthUser }) {
  const { revision } = useNotificationState();
  const summary = useDiscovery<DashboardSummary>("/users/me/dashboard-summary", { revision });
  const recentBookings = useDiscovery<PageResponse<LiveBooking>>("/bookings?size=10&sort=createdAt,desc", { revision });
  const week = weekRange(0);
  const load = useDiscovery<AdvisorLoad[]>(`/admin/analytics/advisor-load?from=${week.from}&to=${week.to}`, { revision });
  return <DashboardColumns rail={<div className="flex flex-col gap-5"><ProfileCard user={user} /><MiniCalendar /><Card><h2 className="mb-3 font-semibold">Administration</h2><div className="flex flex-col gap-2 text-sm text-[var(--brand-600)]"><Link href="/dashboard/admin/users">Users and semesters</Link><Link href="/dashboard/admin/schedule">Schedules and slots</Link><Link href="/dashboard/admin/allocation">Allocation policies and history</Link><Link href="/dashboard/admin/research">Research experiments</Link></div></Card></div>}>
    <div className="flex flex-col gap-5"><DiscoveryFeedback {...summary} />{summary.data && <><p className="text-xs text-[var(--ink-500)]">{summary.data.weekStart}–{summary.data.weekEnd} · Vietnam time</p><div className="grid gap-3 sm:grid-cols-3"><StatTile icon={UsersThree} tone={ACCENT_TOKENS.coral} value={summary.data.activeUsers} label="Active users" /><StatTile icon={CalendarDots} tone={ACCENT_TOKENS.rose} value={summary.data.bookingsThisWeek} label="Requests this week" /><StatTile icon={TrendUp} tone={ACCENT_TOKENS.mint} value={`${summary.data.utilizationPct.toFixed(1)}%`} label="Slot utilization" /></div></>}
      <FeaturedActionCard icon={Scale} title="Equity & allocation analytics" description="Inspect live access and attendance reports, or run controlled policy experiments." href="/dashboard/admin/analytics" actionLabel="View analytics" />
      <DiscoveryFeedback {...load} />{load.data && <ActivityChart title="Advisor load this week" data={load.data.map((row) => ({ key: row.lecturerId, label: row.lecturerName, value: row.bookings }))} accent="coral" />}
      <SectionHeader title="Recent bookings across lecturers" /><DiscoveryFeedback {...recentBookings} />{recentBookings.data && <BookingsTable bookings={recentBookings.data.content} getRowHref={(booking) => `/dashboard/bookings/${booking.id}`} perspective="admin" />}
    </div>
  </DashboardColumns>;
}
