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

const EMPTY_RULES: AvailabilityRule[] = [];
const EMPTY_EXCEPTIONS: AvailabilityException[] = [];

export function useAvailability(lecturerId: string) {
  const [semesters, setSemesters] = useState<Semester[]>([]);
  const [semesterId, setSemesterId] = useState("");
  const [semestersSettled, setSemestersSettled] = useState(false);
  const [semestersError, setSemestersError] = useState<string | null>(null);
  // Loaded data, errors and the regeneration summary are tagged with the lecturer/semester scope they
  // belong to, so switching scope shows an empty, loading view without resetting state inside an effect.
  const [data, setData] = useState<{ scope: string; rules: AvailabilityRule[]; exceptions: AvailabilityException[] } | null>(null);
  const [failure, setFailure] = useState<{ scope: string; message: string } | null>(null);
  const [note, setNote] = useState<{ scope: string; message: string } | null>(null);
  const [pending, setPending] = useState(false);
  const root = `/lecturers/${encodeURIComponent(lecturerId)}`;
  const scope = `${root}:${semesterId}`;
  const activeScope = useRef("");
  const current = data?.scope === scope ? data : null;
  const error = failure?.scope === scope ? failure.message : semestersError;
  const summary = note?.scope === scope ? note.message : null;
  const rules = current?.rules ?? EMPTY_RULES;
  const exceptions = current?.exceptions ?? EMPTY_EXCEPTIONS;
  const loading = !semestersSettled || (!!lecturerId && !!semesterId && !current && !error);
  const setError = (message: string | null) => setFailure(message === null ? null : { scope, message });
  const setSummary = (message: string | null) => setNote(message === null ? null : { scope, message });

  useEffect(() => {
    let live = true;
    officeHoursFetch<Semester[]>("/semesters").then((rows) => {
      if (!live) return;
      setSemesters(rows); setSemesterId(rows.find((term) => term.active)?.id ?? rows[0]?.id ?? "");
      setSemestersSettled(true);
    }).catch((reason: unknown) => { if (live) { setSemestersError(requestError(reason)); setSemestersSettled(true); } });
    return () => { live = false; };
  }, []);

  const fetchData = useCallback(() => Promise.all([
    officeHoursFetch<AvailabilityRule[]>(`${root}/availability-rules?semesterId=${semesterId}`),
    officeHoursFetch<AvailabilityException[]>(`${root}/availability-exceptions?semesterId=${semesterId}`),
  ]), [root, semesterId]);

  useEffect(() => {
    activeScope.current = scope;
    if (!lecturerId || !semesterId) return;
    let live = true;
    fetchData().then(([weekly, dated]) => { if (live) setData({ scope, rules: weekly, exceptions: dated }); })
      .catch((reason: unknown) => { if (live) setFailure({ scope, message: requestError(reason) }); });
    return () => { live = false; };
  }, [fetchData, lecturerId, semesterId, scope]);

  async function mutate<T>(operation: () => Promise<T>): Promise<T> {
    if (!lecturerId || !semesterId) throw new Error("Select a lecturer and semester first.");
    setPending(true); setError(null); setSummary(null);
    try {
      const result = await operation();
      try {
        const [weekly, dated] = await fetchData();
        if (activeScope.current === scope) setData({ scope, rules: weekly, exceptions: dated });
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
