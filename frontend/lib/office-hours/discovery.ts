import type { PublicSlot } from "./types";

export interface Lecturer {
  id: string; slug: string; name: string; department: string | null;
  photoUrl: string | null; blurb: string | null;
}
export interface DiscoverySlot {
  id: string; lecturerId: string; startAt: string; endAt: string;
  available: boolean; conflict: boolean; waitlistAvailable?: boolean;
}
export interface SlotDetail extends DiscoverySlot {
  status: "OPEN" | "FULL" | "CLOSED"; capacity: number; waitlistCount: number; waitlistAvailable: boolean;
}
export interface AdminSlot extends Omit<SlotDetail, "waitlistAvailable"> { lecturerName: string; department: string | null; published: boolean }
export interface SuggestedSlot {
  id: string; lecturerId: string; lecturerName: string; department: string | null;
  photoUrl: string | null; startAt: string; endAt: string; dayOfWeek: number;
  dayLabel: string; formattedTime: string; specialtyTag: string | null; blurb: string | null;
  isConflictFree: boolean;
}
export interface TodaySlot extends PublicSlot { lecturerId: string }

export const SCHOOL_ZONE = "Asia/Ho_Chi_Minh";
export function schoolDate(iso: string) {
  const parts = new Intl.DateTimeFormat("en-US", { timeZone: SCHOOL_ZONE, year: "numeric", month: "2-digit", day: "2-digit" }).formatToParts(new Date(iso));
  const value = (name: string) => parts.find((part) => part.type === name)?.value;
  return `${value("year")}-${value("month")}-${value("day")}`;
}
export function schoolTime(iso: string) {
  return new Intl.DateTimeFormat("en-GB", { timeZone: SCHOOL_ZONE, hour: "2-digit", minute: "2-digit" }).format(new Date(iso));
}
export function weekRange(offset: number) {
  const monday = new Date(`${schoolDate(new Date().toISOString())}T00:00:00Z`);
  monday.setUTCDate(monday.getUTCDate() - (monday.getUTCDay() + 6) % 7 + offset * 7);
  const sunday = new Date(monday); sunday.setUTCDate(sunday.getUTCDate() + 6);
  return { from: monday.toISOString().slice(0, 10), to: sunday.toISOString().slice(0, 10) };
}
export function weekOffsetFor(iso: string) {
  const start = new Date(`${weekRange(0).from}T00:00:00Z`).getTime();
  return Math.max(0, Math.floor((new Date(`${schoolDate(iso)}T00:00:00Z`).getTime() - start) / (7 * 86400000)));
}
