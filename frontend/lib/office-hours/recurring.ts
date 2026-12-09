import type { BookingStatus } from "./types";
export interface LiveRecurringSeries {
  id: string; studentId: string; lecturerId: string; lecturerName: string; department: string | null;
  semesterId: string; semester: string; dayOfWeek: number; startTime: string; endTime: string;
  status: "ACTIVE" | "CANCELLED" | "ENDED"; createdAt: string;
  occurrences: { id: string; startAt: string; endAt: string; status: BookingStatus }[];
  skipped: { date: string; reason: string }[];
}
