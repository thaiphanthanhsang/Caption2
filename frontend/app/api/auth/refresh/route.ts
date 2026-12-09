import { NextResponse } from "next/server";
import { rotateSession, authErrorResponse } from "@/lib/auth/bff";
export async function POST() {
  try {
    await rotateSession();
    return NextResponse.json({ ok: true });
  } catch (error) { return authErrorResponse(error, "Unable to refresh your session."); }
}
