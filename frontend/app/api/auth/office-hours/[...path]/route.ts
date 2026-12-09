import { NextResponse } from "next/server";
import { authenticatedFetch, authErrorResponse } from "@/lib/auth/bff";
import { isSameOriginRequest } from "@/lib/auth/request-origin";

type Context = { params: Promise<{ path: string[] }> };
const uuid = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";
const owner = `(?:me|${uuid})`;
const routes: Record<string, RegExp[]> = {
  GET: [/^\/semesters(?:\/active)?$/, new RegExp(`^/users(?:/${uuid})?$`),
    /^\/users\/me\/dashboard-summary$/, /^\/admin\/analytics\/(?:advisor-load|no-show-rate|equity|policy-comparison)$/,
    new RegExp(`^/research/(?:synthetic-demand|experiments)(?:/${uuid})?$`),
    new RegExp(`^/bookings/recurring(?:/${uuid})?$`),
    /^\/allocation-policies$/, new RegExp(`^/allocation-events(?:/${uuid})?$`), new RegExp(`^/allocation-runs/${uuid}$`),
    /^\/waitlist\/me$/, new RegExp(`^/slots/${uuid}/waitlist$`), new RegExp(`^/lecturers/${owner}/slot-waitlist$`),
    /^\/notifications$/,
    new RegExp(`^/bookings(?:/${uuid}(?:/(?:timeline|meeting-record))?)?$`),
    /^\/lecturers$/, new RegExp(`^/lecturers/${uuid}(?:/slots)?$`),
    new RegExp(`^/slots(?:/${uuid})?$`), /^\/users\/me\/(?:suggested-slots|available-slots\/today)$/,
    new RegExp(`^/lecturers/${uuid}/availability-(?:rules|exceptions)$`),
    new RegExp(`^/users/${owner}/(?:schedule-entries|schedule-imports)$`), /^\/(?:schedule-entries|schedule-imports)$/],
  POST: [/^\/semesters$/, new RegExp(`^/semesters/${uuid}/activate$`),
    /^\/research\/(?:synthetic-demand|experiments)$/, new RegExp(`^/research/experiments/${uuid}/replay$`),
    /^\/bookings\/(?:group|recurring)$/, new RegExp(`^/bookings/${uuid}/participants$`),
    /^\/allocation-policies$/, new RegExp(`^/allocation-policies/${uuid}/activate$`), new RegExp(`^/slots/${uuid}/(?:run-allocation|override)$`), new RegExp(`^/allocation-runs/${uuid}/replay$`),
    new RegExp(`^/slots/${uuid}/waitlist(?:/offer-next)?$`), new RegExp(`^/waitlist/${uuid}/(?:accept|decline)$`),
    /^\/notifications\/read-all$/, new RegExp(`^/notifications/${uuid}/read$`),
    /^\/bookings$/, new RegExp(`^/bookings/${uuid}/(?:confirm|decline|cancel|reschedule|complete|no-show)$`),
    new RegExp(`^/lecturers/${uuid}/availability-(?:rules(?:/regenerate)?|exceptions)$`),
    new RegExp(`^/users/${owner}/schedule-entries(?:/batch)?$`)],
  PATCH: [new RegExp(`^/allocation-policies/${uuid}$`), new RegExp(`^/bookings/${uuid}(?:/meeting-record)?$`), new RegExp(`^/semesters/${uuid}$`), new RegExp(`^/users/${uuid}$`), new RegExp(`^/schedule-entries/${uuid}$`), new RegExp(`^/availability-rules/${uuid}$`)],
  DELETE: [new RegExp(`^/semesters/${uuid}$`), new RegExp(`^/users/${uuid}$`),
    new RegExp(`^/bookings/recurring/${uuid}$`), new RegExp(`^/bookings/${uuid}/participants/${uuid}$`),
    new RegExp(`^/waitlist/${uuid}$`),
    new RegExp(`^/availability-(?:rules|exceptions)/${uuid}$`),
    new RegExp(`^/schedule-entries/${uuid}$`), new RegExp(`^/users/${owner}/schedule-entries/imported$`)],
};

// This route is under /api/auth so it receives the refresh cookie scoped to that path.
// Limit forwarding to the implemented endpoints; the backend still checks every role/owner.
async function forward(request: Request, context: Context) {
  const { path: segments } = await context.params;
  const path = `/${segments.map(encodeURIComponent).join("/")}`;
  if (!routes[request.method]?.some((pattern) => pattern.test(path))) {
    return NextResponse.json({ status: 404, code: 1002, error: "RESOURCE_NOT_FOUND", message: "Unknown endpoint." }, { status: 404 });
  }
  try {
    const url = new URL(request.url);
    if (request.method !== "GET") {
      if (!isSameOriginRequest(request)) {
        return NextResponse.json({ status: 403, code: 3003, error: "ACCESS_DENIED", message: "Invalid request origin." }, { status: 403 });
      }
    }
    let body: unknown;
    if (request.method === "POST" || request.method === "PATCH") {
      const reader = request.body?.getReader();
      const chunks: Uint8Array[] = [];
      let length = 0;
      if (reader) {
        try {
          while (true) {
            const chunk = await reader.read();
            if (chunk.done) break;
            length += chunk.value.byteLength;
            if (length > 1024 * 1024) {
              await reader.cancel();
              return NextResponse.json({ status: 413, code: 6102, error: "IMPORT_TOO_LARGE", message: "Request exceeds 1 MiB." }, { status: 413 });
            }
            chunks.push(chunk.value);
          }
        } finally { reader.releaseLock(); }
      }
      if (length) {
        const bytes = new Uint8Array(length);
        let offset = 0;
        for (const chunk of chunks) { bytes.set(chunk, offset); offset += chunk.byteLength; }
        body = JSON.parse(new TextDecoder().decode(bytes));
      }
    }
    const idempotencyKey = request.headers.get("Idempotency-Key");
    const headers: Record<string, string> = {};
    if (idempotencyKey && request.method === "POST" && (["/bookings", "/bookings/group", "/bookings/recurring"].includes(path) || path.endsWith("/reschedule"))) headers["Idempotency-Key"] = idempotencyKey;
    const language = request.headers.get("Accept-Language");
    if (language && path === "/notifications") headers["Accept-Language"] = language;
    const result = await authenticatedFetch<unknown>(path + url.search, { method: request.method, body, headers });
    if (result === undefined) return new NextResponse(null, { status: 204, headers: { "Cache-Control": "no-store" } });
    const status = request.method === "POST" && (["/bookings/group", "/bookings/recurring"].includes(path) || (!path.startsWith("/waitlist/") && !/\/(?:offer-next|run-allocation|override|replay)$/.test(path) && !path.startsWith("/bookings/") && !path.endsWith("/activate") && !path.endsWith("/regenerate"))) ? 201 : 200;
    return NextResponse.json(result, { status, headers: { "Cache-Control": "no-store" } });
  } catch (error) {
    return authErrorResponse(error, "Unable to complete this request. Please try again.");
  }
}

export const GET = forward;
export const POST = forward;
export const PATCH = forward;
export const DELETE = forward;
