import { NextResponse } from "next/server";
import { ApiError } from "@/lib/api-server";
import { authenticatedFetch, authErrorResponse } from "@/lib/auth/bff";
import { clearSessionCookies } from "@/lib/auth/session";
import type { UserProfile, UpdateProfilePayload } from "@/lib/auth/types";

export async function GET() {
  try {
    const user = await authenticatedFetch<UserProfile>("/users/me");
    return NextResponse.json({ user }, { headers: { "Cache-Control": "no-store" } });
  } catch (error) {
    if (error instanceof ApiError && (error.status === 401 || error.status === 403)) {
      await clearSessionCookies();
      return NextResponse.json({ user: null }, { headers: { "Cache-Control": "no-store" } });
    }
    return authErrorResponse(error, "Unable to load your account. Please try again.");
  }
}

export async function PATCH(request: Request) {
  try {
    const body = await request.json() as UpdateProfilePayload;
    const user = await authenticatedFetch<UserProfile>("/users/me", { method: "PATCH", body });
    return NextResponse.json({ user });
  } catch (error) {
    return authErrorResponse(error, "Unable to save your profile.");
  }
}
