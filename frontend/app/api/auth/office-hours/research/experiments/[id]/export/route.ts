import { authenticatedResearchExport, authErrorResponse } from "@/lib/auth/bff";
export async function GET(request: Request, context: { params: Promise<{ id: string }> }) {
  const { id } = await context.params;
  const format = new URL(request.url).searchParams.get("format") ?? "json";
  if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(id) || (format !== "json" && format !== "csv")) return Response.json({ status: 400, error: "MALFORMED_REQUEST", message: "Use an experiment UUID and json or csv format." }, { status: 400 });
  try {
    const upstream = await authenticatedResearchExport(request, id, format);
    return new Response(upstream.body, { headers: {
      "Content-Type": format === "csv" ? "text/csv; charset=utf-8" : "application/json",
      "Content-Disposition": `attachment; filename="officehours-experiment-${id}.${format}"`,
      "Cache-Control": "no-store", "X-Content-Type-Options": "nosniff",
    } });
  } catch (failure) { return authErrorResponse(failure, "Unable to export this experiment."); }
}
