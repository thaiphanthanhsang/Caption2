"use client";
import { Button } from "@/components/ui/button";
export function DiscoveryFeedback({ loading, error, retry }: { loading: boolean; error?: string; retry: () => void }) {
  if (loading) return <p role="status" className="text-sm text-[var(--ink-500)] py-4">Loading…</p>;
  if (error) return <div role="alert" className="text-sm text-[var(--coral-700)] py-4"><p>{error}</p><Button variant="outline" onClick={retry}>Try again</Button></div>;
  return null;
}
