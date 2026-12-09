export type WaitlistStatus = "WAITING" | "OFFERED" | "FULFILLED" | "EXPIRED" | "CANCELLED";
export interface LiveWaitlistEntry {
  id: string; slotId: string; lecturerId: string; lecturerName: string; department: string | null;
  desiredSlotLabel: string; position: number | null; status: WaitlistStatus;
  startAt: string; endAt: string; requestedAt: string; offeredStartAt: string | null;
  offeredExpiresAt: string | null; offerVersion: number; bookingId: string | null; offerExpired: boolean;
}
export interface WaitlistQueueEntry {
  id: string; studentId: string; studentName: string; studentEmail: string; requestedAt: string;
  position: number | null; status: WaitlistStatus; offerVersion: number; offerExpiresAt: string | null; offerExpired: boolean;
}
export interface SlotWaitlist {
  slotId: string; lecturerName: string; department: string | null; startAt: string; endAt: string;
  rankingMode: "ACTIVE_POLICY"; queue: WaitlistQueueEntry[];
}
