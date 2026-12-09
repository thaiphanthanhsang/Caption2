import { createHash } from "node:crypto";
import { NextResponse } from "next/server";
import { apiFetch, ApiError } from "@/lib/api-server";
import { clearSessionCookies, getAccessToken, getRefreshToken, setSessionCookies } from "./session";
import type { ProblemDetail, RefreshResponse } from "./types";
import { env } from "@/lib/env";

// One Node BFF process for the pilot. Share only the upstream promise, never
// cookies()/request context. A short handover covers requests with the old cookie
// already in flight when rotation completes. No tokens are exposed to browser JS.
const state = globalThis as typeof globalThis & {
  officeHoursRefreshes?: Map<string, Promise<RefreshResponse>>;
};
const refreshes = state.officeHoursRefreshes ??= new Map<string, Promise<RefreshResponse>>();

export async function rotateSession(): Promise<RefreshResponse> {
  const token = await getRefreshToken();
  if (!token) {
    await clearSessionCookies();
    throw unauthenticated();
  }
  const key = createHash("sha256").update(token).digest("hex");
  let pending = refreshes.get(key);
  if (!pending) {
    const rotation = apiFetch<RefreshResponse>("/auth/refresh", {
      method: "POST", body: { refreshToken: token }, signal: AbortSignal.timeout(10_000),
    });
    pending = rotation.then((result) => {
      const timer = setTimeout(() => {
        if (refreshes.get(key) === pending) refreshes.delete(key);
      }, 3_000);
      timer.unref();
      return result;
    }, (error: unknown) => {
      refreshes.delete(key);
      throw error;
    });
    refreshes.set(key, pending);
  }
  try {
    const result = await pending;
    // Each caller updates its own response cookies outside the shared promise.
    await setSessionCookies(result);
    return result;
  } catch (error) {
    if (error instanceof ApiError && (error.status === 401 || error.status === 403)) await clearSessionCookies();
    throw error;
  }
}

export async function authenticatedFetch<T>(path: string, options: { method?: string; body?: unknown; headers?: Record<string, string> } = {}): Promise<T> {
  let accessToken = await getAccessToken();
  if (accessToken) {
    try {
      return await apiFetch<T>(path, { ...options, accessToken, signal: AbortSignal.timeout(15_000) });
    } catch (error) {
      if (!(error instanceof ApiError) || error.status !== 401) throw error;
    }
  }
  const refreshed = await rotateSession();
  accessToken = refreshed.accessToken;
  try {
    return await apiFetch<T>(path, { ...options, accessToken, signal: AbortSignal.timeout(15_000) });
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) await clearSessionCookies();
    throw error;
  }
}

function unauthenticated(): ApiError {
  return new ApiError(401, { status: 401, code: 3001, error: "UNAUTHENTICATED", message: "Please sign in again." }, "Please sign in again.");
}

/** Only this fixed upstream endpoint may stream. The token stays in server headers. */
export async function authenticatedNotificationStream(request: Request, after: string | null, locale: string): Promise<Response> {
  const query = new URLSearchParams();
  if (after !== null) query.set("after", after);
  const lastId = request.headers.get("Last-Event-ID");
  const signal = AbortSignal.any([request.signal, AbortSignal.timeout(55_000)]);
  async function send(token: string) {
    return fetch(`${env.apiBaseUrl}/notifications/stream?${query}`, {
      cache: "no-store", signal,
      headers: { Authorization: `Bearer ${token}`, Accept: "text/event-stream", "Accept-Language": locale, ...(lastId ? { "Last-Event-ID": lastId } : {}) },
    });
  }
  let token = await getAccessToken();
  let response = token ? await send(token) : null;
  if (!response || response.status === 401) {
    if (response?.body) await response.body.cancel();
    token = (await rotateSession()).accessToken;
    response = await send(token);
  }
  if (!response.ok) {
    if (response.status === 401) await clearSessionCookies();
    const problem = await response.json().catch(() => null) as ProblemDetail | null;
    throw new ApiError(response.status, problem, "Unable to connect to notifications.");
  }
  return response;
}

export function authErrorResponse(error: unknown, fallback: string): NextResponse {
  let problem: ProblemDetail;
  if (error instanceof ApiError) {
    problem = error.problem ?? { status: error.status, code: 2002, error: "UPSTREAM_ERROR", message: error.message };
  } else if (error instanceof SyntaxError) {
    problem = { status: 400, code: 1105, error: "MALFORMED_REQUEST", message: "The request could not be read." };
  } else {
    problem = { status: 502, code: 2001, error: "BACKEND_UNAVAILABLE", message: fallback };
  }
  return NextResponse.json(problem, { status: problem.status, headers: { "Cache-Control": "no-store" } });
}

/** Fixed research export endpoint; response body streams without exposing bearer tokens. */
export async function authenticatedResearchExport(request: Request, id: string, format: "json" | "csv"): Promise<Response> {
  const signal = AbortSignal.any([request.signal, AbortSignal.timeout(30_000)]);
  async function send(token: string) {
    return fetch(`${env.apiBaseUrl}/research/experiments/${id}/export?format=${format}`, {
      cache: "no-store", signal, headers: { Authorization: `Bearer ${token}`, Accept: format === "csv" ? "text/csv" : "application/json" },
    });
  }
  let token = await getAccessToken(); let response = token ? await send(token) : null;
  if (!response || response.status === 401) {
    if (response?.body) await response.body.cancel();
    token = (await rotateSession()).accessToken; response = await send(token);
  }
  if (!response.ok) {
    if (response.status === 401) await clearSessionCookies();
    throw new ApiError(response.status, await response.json().catch(() => null) as ProblemDetail | null, "Unable to export this experiment.");
  }
  return response;
}
