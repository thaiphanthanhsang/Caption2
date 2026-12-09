import { authenticatedNotificationStream, authErrorResponse } from "@/lib/auth/bff";
import { getLocale } from "@/i18n/server";

export async function GET(request: Request) {
  try {
    const after = new URL(request.url).searchParams.get("after");
    if (after !== null && !/^\d{1,19}$/.test(after)) return Response.json({ status: 400, code: 14002, error: "INVALID_NOTIFICATION_CURSOR", message: "Invalid notification cursor." }, { status: 400, headers: { "Cache-Control": "no-store" } });
    const upstream = await authenticatedNotificationStream(request, after, await getLocale());
    // Forward the body as a stream. Cancellation/backpressure propagate to the fetch body.
    return new Response(upstream.body, { headers: {
      "Content-Type": "text/event-stream; charset=utf-8", "Cache-Control": "no-store, no-transform",
      "X-Accel-Buffering": "no", Connection: "keep-alive",
    } });
  } catch (error) { return authErrorResponse(error, "Unable to connect to notification updates."); }
}
