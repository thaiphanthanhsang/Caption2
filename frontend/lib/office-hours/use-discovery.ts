"use client";
import { useEffect, useState } from "react";
import { useAuth } from "@/lib/auth/auth-context";
import { OfficeHoursApiError, officeHoursFetch, requestError } from "./api";

export function useDiscovery<T>(path: string | null, options: { locale?: string; revision?: number } = {}) {
  const { user } = useAuth();
  const key = user && path ? `${user.id}:${user.role}:${path}:${options.locale ?? ""}:${options.revision ?? 0}` : null;
  const locale = options.locale;
  const [attempt, setAttempt] = useState(0);
  const [result, setResult] = useState<{ key: string; attempt: number; data?: T; error?: string; errorStatus?: number }>();
  useEffect(() => {
    if (!key || !path) return;
    const controller = new AbortController();
    officeHoursFetch<T>(path, { signal: controller.signal, locale }).then(
      (data) => { if (!controller.signal.aborted) setResult({ key, attempt, data }); },
      (error: unknown) => { if (!controller.signal.aborted) setResult({ key, attempt, error: requestError(error), errorStatus: error instanceof OfficeHoursApiError ? error.status : undefined }); },
    );
    return () => controller.abort();
  }, [key, path, attempt, locale]);
  const current = result?.key === key && result?.attempt === attempt ? result : undefined;
  return { data: current?.data, error: current?.error, errorStatus: current?.errorStatus, loading: !!key && !current, retry: () => setAttempt((value) => value + 1) };
}
