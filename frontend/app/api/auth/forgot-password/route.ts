import { NextResponse } from "next/server";
import { apiFetch } from "@/lib/api-server";
import { authErrorResponse } from "@/lib/auth/bff";
import type { ForgotPasswordPayload } from "@/lib/auth/types";
export async function POST(request: Request) {
  try {
    const body = await request.json() as ForgotPasswordPayload;
    await apiFetch<{ message: string }>("/auth/forgot-password", { method: "POST", body, signal: AbortSignal.timeout(15_000) });
    return NextResponse.json({ ok: true }, { status: 202 });
  } catch (error) { return authErrorResponse(error, "Unable to request a reset link. Please try again."); }
}
