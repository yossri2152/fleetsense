import { cookies } from "next/headers";
import { GATEWAY_URL, SESSION_COOKIE } from "@/lib/auth";

export async function POST(req: Request) {
  const token = (await cookies()).get(SESSION_COOKIE)?.value;
  if (!token) return new Response("unauthorized", { status: 401 });

  let body: { question?: unknown; vehicle_id?: unknown };
  try {
    body = await req.json();
  } catch {
    return new Response("bad request", { status: 400 });
  }
  const question = typeof body.question === "string" ? body.question.trim() : "";
  if (question.length < 3 || question.length > 500) {
    return new Response("bad request", { status: 400 });
  }
  const vehicle_id =
    typeof body.vehicle_id === "string" && /^[A-Za-z0-9-]{1,20}$/.test(body.vehicle_id)
      ? body.vehicle_id
      : undefined;

  const r = await fetch(`${GATEWAY_URL}/api/assistant/ask`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
    body: JSON.stringify({ question, vehicle_id }),
    cache: "no-store",
    signal: AbortSignal.timeout(240_000),
  }).catch(() => null);

  if (!r) return new Response("assistant indisponible", { status: 502 });
  return new Response(r.ok ? await r.text() : null, {
    status: r.status,
    headers: { "Content-Type": "application/json" },
  });
}