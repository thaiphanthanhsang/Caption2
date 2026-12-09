"use client";
import { useRef, useState } from "react";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { officeHoursFetch, requestError } from "@/lib/office-hours/api";
import type { LiveWaitlistEntry } from "@/lib/office-hours/waitlist";

export function JoinWaitlistButton({ slotId }: { slotId: string }) {
  const [pending, setPending] = useState(false);
  const [joined, setJoined] = useState(false);
  const [error, setError] = useState<string>();
  const busy = useRef(false);
  async function join() {
    if (busy.current) return;
    busy.current = true; setPending(true); setError(undefined);
    try { await officeHoursFetch<LiveWaitlistEntry>(`/slots/${slotId}/waitlist`, { method: "POST" }); setJoined(true); }
    catch (failure) { setError(requestError(failure)); }
    finally { busy.current = false; setPending(false); }
  }
  return <div className="flex flex-col gap-2">
    {joined ? <Link href="/dashboard/waitlist" className="font-semibold text-[var(--brand-600)]">View my waitlist</Link> : <Button type="button" variant="outline" disabled={pending} onClick={join}>{pending ? "Joining…" : "Join waitlist"}</Button>}
    {error && <p role="alert" className="text-sm text-[var(--coral-700)]">{error} <Link href="/dashboard/waitlist" className="underline">View my waitlist</Link></p>}
  </div>;
}
