import { NextResponse } from "next/server";
import { apiFetch } from "@/lib/api-server";
import { authErrorResponse } from "@/lib/auth/bff";
import { clearSessionCookies } from "@/lib/auth/session";
import type { ResetPasswordPayload } from "@/lib/auth/types";
export async function POST(request: Request) {
  try {
    const body = await request.json() as ResetPasswordPayload;
    await apiFetch<void>("/auth/reset-password", { method: "POST", body, signal: AbortSignal.timeout(15_000) });
    await clearSessionCookies();
    return NextResponse.json({ ok: true });
  } catch (error) { return authErrorResponse(error, "Password reset failed. Please try again."); }
}
