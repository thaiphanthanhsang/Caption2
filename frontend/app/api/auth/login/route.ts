import { NextResponse } from "next/server";
import { apiFetch } from "@/lib/api-server";
import { authErrorResponse } from "@/lib/auth/bff";
import { setSessionCookies } from "@/lib/auth/session";
import type { LoginPayload, LoginResponse } from "@/lib/auth/types";
export async function POST(request: Request) {
  try {
    const body = await request.json() as LoginPayload;
    const data = await apiFetch<LoginResponse>("/auth/login", { method: "POST", body, signal: AbortSignal.timeout(15_000) });
    await setSessionCookies(data);
    return NextResponse.json({ user: data.user });
  } catch (error) { return authErrorResponse(error, "Login failed. Please try again."); }
}
