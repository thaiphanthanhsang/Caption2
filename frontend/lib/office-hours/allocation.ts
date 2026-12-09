import type { AllocationDecision, AllocationPolicyName } from "./types";
export interface LiveAllocationPolicy {
  id: string; name: AllocationPolicyName; config: Record<string, number>; active: boolean; version: number;
}
export interface LiveAllocationEvent {
  id: string; runId: string | null; slotId: string; slotLabel: string; studentName: string; studentId: string;
  decision: AllocationDecision; policyId: string | null; policyName: AllocationPolicyName | null;
  computedScore: number | null; randomSeed: number | null; allocatedAt: string;
  overriddenBy: string | null; overriddenByName: string | null; overrideReason: string | null;
  reason: string | null; offerVersion: number | null; inputSnapshot: unknown;
}
export interface LiveAllocationRun {
  id: string; slotId: string; actorId: string | null; triggerType: string;
  policyId: string | null; policyName: AllocationPolicyName | null; policyVersion: number | null;
  policyConfig: Record<string, number> | null; engineVersion: string; randomSeed: number | null;
  allocatedAt: string; slotSnapshot: unknown; candidateSnapshot: unknown[]; resultSnapshot: unknown[];
  winnerEntryId: string | null; offerVersion: number | null; outcome: "OFFERED" | "NO_ELIGIBLE" | "OVERRIDDEN";
}
export interface AllocationReplay {
  runId: string; matches: boolean; storedWinnerId: string | null; replayedWinnerId: string | null; candidates: unknown[];
}
