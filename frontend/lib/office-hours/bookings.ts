import type { BookingStatus } from "./types";
export interface LiveBooking {
  id: string; slotId: string; lecturerId: string; studentId: string; semesterId: string;
  lecturerName: string; studentName: string; department: string | null; topic: string | null;
  startAt: string; endAt: string; status: BookingStatus; meetingUrl: string | null;
  participants: { id: string; name: string; email: string }[]; group: boolean;
  declineReason: string | null; createdAt: string; confirmedAt: string | null; cancelledAt: string | null;
  recurringSeriesId?: string | null;
}
export interface LiveBookingEvent {
  id: string; label: string; at: string; status: BookingStatus; fromStatus: BookingStatus | null;
  actorId: string | null; reason: string | null; relatedBookingId: string | null;
}
export interface MeetingRecord {
  id: string; bookingId: string; attended: boolean; notes: string | null; recordedAt: string;
}

// Keep this key for the same submission after a network failure. A changed payload gets a new key.
export function submissionKey(previous: { body: string; key: string } | null, body: unknown) {
  const encoded = JSON.stringify(body);
  return previous?.body === encoded ? previous : { body: encoded, key: crypto.randomUUID() };
}
