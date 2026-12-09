"use client";
import { useDiscovery } from "@/lib/office-hours/use-discovery";
import type { TodaySlot } from "@/lib/office-hours/discovery";
import { SuggestedSlotsCard } from "./SuggestedSlotsCard";
import { TodaysAvailabilityCard } from "./TodaysAvailabilityCard";
import { DiscoveryFeedback } from "./DiscoveryFeedback";
export function StudentDiscovery() {
  const today = useDiscovery<TodaySlot[]>("/users/me/available-slots/today?size=6");
  return <div className="flex flex-col gap-5"><SuggestedSlotsCard /><h2 className="font-semibold">Available today · Vietnam time</h2><DiscoveryFeedback {...today} />{today.data && <TodaysAvailabilityCard slots={today.data} />}</div>;
}
