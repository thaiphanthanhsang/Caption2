"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { officeHoursFetch, requestError } from "./api";
import type { AvailabilityRule, AvailabilityException, Semester } from "./types";

interface RegenerationResult {
  createdCount: number;
  updatedCount: number;
  deletedCount: number;
  withdrawnCount: number;
  retainedCount: number;
}

export function useAvailability(lecturerId: string) {
  const [semesters, setSemesters] = useState<Semester[]>([]);
  const [semesterId, setSemesterId] = useState("");
  const [rules, setRules] = useState<AvailabilityRule[]>([]);
  const [exceptions, setExceptions] = useState<AvailabilityException[]>([]);
  const [loading, setLoading] = useState(true);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [summary, setSummary] = useState<string | null>(null);
  const root = `/lecturers/${encodeURIComponent(lecturerId)}`;
  const scope = `${root}:${semesterId}`;
  const activeScope = useRef("");

  useEffect(() => {
    let current = true;
    officeHoursFetch<Semester[]>("/semesters").then((rows) => {
      if (!current) return;
      setSemesters(rows); setSemesterId(rows.find((term) => term.active)?.id ?? rows[0]?.id ?? "");
      if (!rows.length) setLoading(false);
    }).catch((reason: unknown) => { if (current) { setError(requestError(reason)); setLoading(false); } });
    return () => { current = false; };
  }, []);

  const fetchData = useCallback(() => Promise.all([
    officeHoursFetch<AvailabilityRule[]>(`${root}/availability-rules?semesterId=${semesterId}`),
    officeHoursFetch<AvailabilityException[]>(`${root}/availability-exceptions?semesterId=${semesterId}`),
  ]), [root, semesterId]);

  useEffect(() => {
    let current = true;
    activeScope.current = scope;
    setRules([]); setExceptions([]); setSummary(null);
    if (!lecturerId || !semesterId) { setLoading(false); return; }
    setLoading(true); setError(null);
    fetchData().then(([weekly, dated]) => { if (current) { setRules(weekly); setExceptions(dated); } })
      .catch((reason: unknown) => { if (current) setError(requestError(reason)); })
      .finally(() => { if (current) setLoading(false); });
    return () => { current = false; };
  }, [fetchData, lecturerId, semesterId, scope]);

  async function mutate<T>(operation: () => Promise<T>): Promise<T> {
    if (!lecturerId || !semesterId) throw new Error("Select a lecturer and semester first.");
    setPending(true); setError(null); setSummary(null);
    try {
      const result = await operation();
      try {
        const [weekly, dated] = await fetchData();
        if (activeScope.current === scope) { setRules(weekly); setExceptions(dated); }
      } catch (reason) {
        if (activeScope.current === scope) setError(`Changes were saved. Reload this page to refresh availability. ${requestError(reason)}`);
      }
      return result;
    } catch (reason) { if (activeScope.current === scope) setError(requestError(reason)); throw reason; }
    finally { setPending(false); }
  }

  function saveRule(body: Record<string, unknown>, id?: string) {
    return mutate(() => officeHoursFetch<AvailabilityRule>(id ? `/availability-rules/${id}` : `${root}/availability-rules`, {
      method: id ? "PATCH" : "POST", body: id ? body : { ...body, semesterId },
    }));
  }
  function deleteRule(id: string) {
    return mutate(() => officeHoursFetch<void>(`/availability-rules/${id}`, { method: "DELETE" }));
  }
  function createException(body: Record<string, unknown>) {
    return mutate(() => officeHoursFetch<AvailabilityException>(`${root}/availability-exceptions`, { method: "POST", body: { ...body, semesterId } }));
  }
  function deleteException(id: string) {
    return mutate(() => officeHoursFetch<void>(`/availability-exceptions/${id}`, { method: "DELETE" }));
  }
  async function regenerate() {
    const result = await mutate(() => officeHoursFetch<RegenerationResult>(`${root}/availability-rules/regenerate`, { method: "POST" }));
    if (activeScope.current === scope) setSummary(`Created ${result.createdCount}, updated ${result.updatedCount}, removed ${result.deletedCount}, withdrawn ${result.withdrawnCount}; kept ${result.retainedCount} existing slots.`);
  }
  return { semesters, semesterId, setSemesterId, rules, exceptions, loading, pending, error, summary, saveRule, deleteRule, createException, deleteException, regenerate };
}
