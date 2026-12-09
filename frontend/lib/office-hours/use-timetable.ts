"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { officeHoursFetch, requestError } from "./api";
import type { ScheduleBlock, ScheduleImportHistoryEntry, ScheduleBatchPayload, ScheduleBatchResult, Semester } from "./types";

const EMPTY_ENTRIES: ScheduleBlock[] = [];
const EMPTY_HISTORY: ScheduleImportHistoryEntry[] = [];

export function useTimetable(ownerId?: string, enabled = true) {
  const [semesters, setSemesters] = useState<Semester[]>([]);
  const [semesterId, setSemesterId] = useState("");
  const [semestersSettled, setSemestersSettled] = useState(false);
  const [semestersError, setSemestersError] = useState<string | null>(null);
  // Loaded data and errors are tagged with the scope they belong to, so switching user or semester
  // shows an empty, loading timetable without resetting state inside an effect.
  const [data, setData] = useState<{ scope: string; entries: ScheduleBlock[]; history: ScheduleImportHistoryEntry[] } | null>(null);
  const [failure, setFailure] = useState<{ scope: string; message: string } | null>(null);
  const [pending, setPending] = useState(false);
  const root = ownerId ? `/users/${encodeURIComponent(ownerId)}` : "/users/me";
  const activeScope = useRef("");
  const scope = `${root}:${semesterId}:${enabled}`;
  const current = data?.scope === scope ? data : null;
  const error = failure?.scope === scope ? failure.message : semestersError;
  const entries = current?.entries ?? EMPTY_ENTRIES;
  const history = current?.history ?? EMPTY_HISTORY;
  const loading = !semestersSettled || (enabled && !!semesterId && !current && !error);
  const setError = (message: string | null) => setFailure(message === null ? null : { scope, message });

  useEffect(() => {
    let live = true;
    officeHoursFetch<Semester[]>("/semesters").then((rows) => {
      if (!live) return;
      setSemesters(rows);
      setSemesterId(rows.find((row) => row.active)?.id ?? rows[0]?.id ?? "");
      setSemestersSettled(true);
    }).catch((reason: unknown) => { if (live) { setSemestersError(requestError(reason)); setSemestersSettled(true); } });
    return () => { live = false; };
  }, []);

  const fetchData = useCallback(async () => {
    const query = `?semesterId=${encodeURIComponent(semesterId)}`;
    return Promise.all([
      officeHoursFetch<ScheduleBlock[]>(`${root}/schedule-entries${query}`),
      officeHoursFetch<ScheduleImportHistoryEntry[]>(`${root}/schedule-imports${query}`),
    ]);
  }, [root, semesterId]);

  useEffect(() => {
    activeScope.current = scope;
    if (!enabled || !semesterId) return;
    let live = true;
    fetchData().then(([blocks, imports]) => { if (live) setData({ scope, entries: blocks, history: imports }); })
      .catch((reason: unknown) => { if (live) setFailure({ scope, message: requestError(reason) }); });
    return () => { live = false; };
  }, [enabled, semesterId, fetchData, scope]);

  async function mutate<T>(operation: () => Promise<T>): Promise<T> {
    if (!enabled || !semesterId) throw new Error("Select a user and semester first.");
    setPending(true); setError(null);
    try {
      const result = await operation();
      try {
        const [blocks, imports] = await fetchData();
        if (activeScope.current === scope) setData({ scope, entries: blocks, history: imports });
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
