"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { officeHoursFetch, requestError } from "./api";
import type { ScheduleBlock, ScheduleImportHistoryEntry, ScheduleBatchPayload, ScheduleBatchResult, Semester } from "./types";

export function useTimetable(ownerId?: string, enabled = true) {
  const [semesters, setSemesters] = useState<Semester[]>([]);
  const [semesterId, setSemesterId] = useState("");
  const [entries, setEntries] = useState<ScheduleBlock[]>([]);
  const [history, setHistory] = useState<ScheduleImportHistoryEntry[]>([]);
  const [loading, setLoading] = useState(true);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const root = ownerId ? `/users/${encodeURIComponent(ownerId)}` : "/users/me";
  const activeScope = useRef("");
  const scope = `${root}:${semesterId}:${enabled}`;

  useEffect(() => {
    let current = true;
    officeHoursFetch<Semester[]>("/semesters").then((rows) => {
      if (!current) return;
      setSemesters(rows);
      setSemesterId(rows.find((row) => row.active)?.id ?? rows[0]?.id ?? "");
      if (!rows.length) setLoading(false);
    }).catch((reason: unknown) => { if (current) { setError(requestError(reason)); setLoading(false); } });
    return () => { current = false; };
  }, []);

  const fetchData = useCallback(async () => {
    const query = `?semesterId=${encodeURIComponent(semesterId)}`;
    return Promise.all([
      officeHoursFetch<ScheduleBlock[]>(`${root}/schedule-entries${query}`),
      officeHoursFetch<ScheduleImportHistoryEntry[]>(`${root}/schedule-imports${query}`),
    ]);
  }, [root, semesterId]);

  useEffect(() => {
    let current = true;
    activeScope.current = scope;
    setEntries([]); setHistory([]);
    if (!enabled || !semesterId) { setLoading(false); return; }
    setLoading(true); setError(null);
    fetchData().then(([blocks, imports]) => { if (current) { setEntries(blocks); setHistory(imports); } })
      .catch((reason: unknown) => { if (current) setError(requestError(reason)); })
      .finally(() => { if (current) setLoading(false); });
    return () => { current = false; };
  }, [enabled, semesterId, fetchData, scope]);

  async function mutate<T>(operation: () => Promise<T>): Promise<T> {
    if (!enabled || !semesterId) throw new Error("Select a user and semester first.");
    setPending(true); setError(null);
    try {
      const result = await operation();
      try {
        const [blocks, imports] = await fetchData();
        if (activeScope.current === scope) { setEntries(blocks); setHistory(imports); }
      } catch (reason) {
        if (activeScope.current === scope) setError(`Changes were saved, but the timetable could not be refreshed. Reload this page. ${requestError(reason)}`);
      }
      return result;
    } catch (reason) { setError(requestError(reason)); throw reason; }
    finally { setPending(false); }
  }

  function saveEntry(body: Record<string, unknown>, id?: string) {
    return mutate(() => officeHoursFetch<ScheduleBlock>(id ? `/schedule-entries/${id}` : `${root}/schedule-entries`, {
      method: id ? "PATCH" : "POST", body: id ? body : { ...body, semesterId },
    }));
  }

  function importBatch(payload: Omit<ScheduleBatchPayload, "semesterId">) {
    return mutate(() => officeHoursFetch<ScheduleBatchResult>(`${root}/schedule-entries/batch`, {
      method: "POST", body: { ...payload, semesterId },
    }));
  }

  function removeEntry(id: string) {
    return mutate(() => officeHoursFetch<void>(`/schedule-entries/${id}`, { method: "DELETE" }));
  }

  function clearImported() {
    return mutate(() => officeHoursFetch<{ deletedCount: number }>(`${root}/schedule-entries/imported?semesterId=${semesterId}`, { method: "DELETE" }));
  }

  return { semesters, semesterId, setSemesterId, entries, history, loading, pending, error, saveEntry, removeEntry, importBatch, clearImported };
}
