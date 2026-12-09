import { NextResponse } from "next/server";
import { apiFetch } from "@/lib/api-server";
import { authErrorResponse } from "@/lib/auth/bff";
import type { AuthUser, RegisterPayload } from "@/lib/auth/types";
export async function POST(request: Request) {
  try {
    const body = await request.json() as RegisterPayload;
    const user = await apiFetch<AuthUser>("/auth/register", { method: "POST", body, signal: AbortSignal.timeout(15_000) });
    return NextResponse.json({ user }, { status: 201 });
  } catch (error) { return authErrorResponse(error, "Registration failed. Please try again."); }
}
