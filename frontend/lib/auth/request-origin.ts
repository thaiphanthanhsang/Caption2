/** Compare with the public origin, even when standalone binds to 0.0.0.0. */
export function isSameOriginRequest(request: Request): boolean {
  const origin = request.headers.get("origin");
  if (!origin) return true; // Non-browser API clients may omit Origin.
  try {
    const target = new URL(request.url);
    const configured = process.env.APP_ORIGIN;
    // Host is the actual request destination. Do not trust forwarded host headers.
    if (!configured && request.headers.get("host")) target.host = request.headers.get("host")!;
    const expected = configured ? new URL(configured).origin : target.origin;
    return new URL(origin).origin === expected;
  } catch {
    return false;
  }
}
