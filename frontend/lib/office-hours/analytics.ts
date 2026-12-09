import type { AllocationPolicyName, ArrivalPattern } from "./types";
export interface ActivityPoint { key: string; label: string; value: number }
export interface DashboardSummary {
  weekStart: string; weekEnd: string; activeUsers: number; bookingsThisWeek: number; pendingBookings: number;
  confirmedBookings: number; completedBookings: number; waitlistEntries: number; unreadNotifications: number; utilizationPct: number;
}
export interface AdvisorLoad {
  lecturerId: string; lecturerName: string; department: string | null; bookings: number; pending: number;
  confirmed: number; completed: number; noShow: number; hours: number; studentAccesses: number;
}
export interface NoShowReport {
  completed: number; noShow: number; ratePct: number;
  byLecturer: { key: string; label: string; completed: number; noShow: number; ratePct: number }[];
  byDepartment: { key: string; label: string; completed: number; noShow: number; ratePct: number }[];
}
export interface EquityReport {
  populationSize: number; grantCount: number; giniSlotsPerStudent: number; giniLecturerAccess: number;
  pctStudentsWithSlot: number; maxMinRatio: number; includesOverrides: boolean;
  lorenzCurve: { cumulativeStudentsPct: number; cumulativeSlotsPct: number }[];
}
export interface ObservedPolicy {
  policyName: AllocationPolicyName; active: boolean; runs: number; slots: number; offers: number; accepted: number;
  rejected: number; pending: number; filledSlots: number; giniSlotsPerStudent: number; giniLecturerAccess: number;
  utilizationPct: number | null; avgWaitMinutes: number | null;
}
export interface LiveDemand {
  id: string; seed: number; popularitySkew: number; arrivalPattern: ArrivalPattern; numStudents: number;
  numLecturers: number; generatedAt: string; datasetHash: string; modelVersion: string; eventCount: number; candidateCount: number;
}
export interface ResearchMetrics {
  policyName: AllocationPolicyName; populationSize: number; slotCount: number; filledSlots: number; offers: number; rejectedOffers: number;
  giniSlotsPerStudent: number; giniLecturerAccess: number; maxMinRatio: number; pctStudentsWithSlot: number;
  slotUtilizationPct: number; avgTimeToFillSeconds: number; offerRejectionRatePct: number; avgWaitTimeSeconds: number; waitTimeVariance: number;
}
export interface LiveExperiment {
  id: string; demandRunId: string; seed: number; runAt: string; engineVersion: string; datasetHash: string;
  metricsDefinition: Record<string, string>; policyNames: AllocationPolicyName[];
  results: { id: string; policyName: AllocationPolicyName; config: Record<string, number>; metrics: ResearchMetrics; attemptCount: number; policyVersion: number }[];
}
