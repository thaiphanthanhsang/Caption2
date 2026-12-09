import { NextResponse } from "next/server";
import { authenticatedFetch } from "@/lib/auth/bff";
import { clearSessionCookies } from "@/lib/auth/session";
export async function POST() {
  try { await authenticatedFetch<void>("/auth/logout", { method: "POST" }); }
  catch { /* Always clear local cookies, even during a backend outage. */ }
  await clearSessionCookies();
  return NextResponse.json({ ok: true });
}
