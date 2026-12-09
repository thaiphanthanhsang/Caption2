import { NextResponse } from "next/server";
import { authenticatedFetch, authErrorResponse } from "@/lib/auth/bff";
import { clearSessionCookies } from "@/lib/auth/session";
export async function POST(request: Request) {
  try {
    const body = await request.json();
    await authenticatedFetch<void>("/users/me/change-password", { method: "POST", body });
    await clearSessionCookies();
    return NextResponse.json({ ok: true });
  } catch (error) { return authErrorResponse(error, "Unable to change your password."); }
}
