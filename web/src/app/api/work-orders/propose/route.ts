import { cookies } from "next/headers";
import { GATEWAY_URL, SESSION_COOKIE } from "@/lib/auth";

export async function POST(req: Request) {
  const token = (await cookies()).get(SESSION_COOKIE)?.value;
  if (!token) return new Response("unauthorized", { status: 401 });

  const body = await req.json().catch(() => ({}));
  const vehicle_id = typeof body.vehicle_id === "string" ? body.vehicle_id : "";
  if (!/^[A-Za-z0-9-]{1,20}$/.test(vehicle_id)) return new Response("bad request", { status: 400 });

  const r = await fetch(`${GATEWAY_URL}/api/assistant/propose-work-order`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
    body: JSON.stringify({ vehicle_id }),
    cache: "no-store",
    signal: AbortSignal.timeout(240_000),
  }).catch(() => null);
  if (!r) return new Response("indisponible", { status: 502 });
  return new Response(r.ok ? await r.text() : null, {
    status: r.status,
    headers: { "Content-Type": "application/json" },
  });
}