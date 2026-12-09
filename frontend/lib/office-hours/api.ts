import type { ProblemDetail } from "@/lib/auth/types";

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
}

export class OfficeHoursApiError extends Error {
  constructor(public status: number, public problem: ProblemDetail | null) {
    super(problem?.message ?? `Request failed (${status}).`);
    this.name = "OfficeHoursApiError";
  }
}

/** Browser calls BFF only; access/refresh tokens remain in httpOnly cookies. */
export async function officeHoursFetch<T>(path: string, options: { method?: string; body?: unknown; signal?: AbortSignal; idempotencyKey?: string; locale?: string } = {}): Promise<T> {
  const response = await fetch(`/api/auth/office-hours${path}`, {
    method: options.method ?? "GET", signal: options.signal, cache: "no-store", credentials: "same-origin",
    headers: { "Content-Type": "application/json", ...(options.idempotencyKey ? { "Idempotency-Key": options.idempotencyKey } : {}), ...(options.locale ? { "Accept-Language": options.locale } : {}) },
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  });
  if (!response.ok) {
    const problem = await response.json().catch(() => null) as ProblemDetail | null;
    const error = new OfficeHoursApiError(response.status, problem);
    const details = problem?.details as { unresolvedEmails?: string[]; errors?: { rowIndex?: number; field?: string; message?: string }[] } | undefined;
    if (Array.isArray(details?.unresolvedEmails)) error.message += " " + details.unresolvedEmails.join(", ");
    if (Array.isArray(details?.errors)) {
      error.message += " " + details.errors.slice(0, 6).map((item) =>
        `${item.rowIndex === undefined ? "" : `Row ${item.rowIndex + 1}, `}${item.field ?? ""}: ${item.message ?? "Invalid value"}`
      ).join("; ");
    }
    throw error;
  }
  if (response.status === 204) return undefined as T;
  return response.json() as Promise<T>;
}

export function requestError(error: unknown): string {
  return error instanceof Error ? error.message : "Unable to complete this request.";
}

// Load every page explicitly for owner pickers; do not silently hide accounts beyond page 1.
export async function loadAllPages<T>(path: string): Promise<T[]> {
  const separator = path.includes("?") ? "&" : "?";
  const rows: T[] = [];
  let page = 0;
  let totalPages = 1;
  while (page < totalPages) {
    const result = await officeHoursFetch<PageResponse<T>>(`${path}${separator}page=${page}&size=100`);
    rows.push(...result.content);
    totalPages = result.totalPages;
    page++;
  }
  return rows;
}
