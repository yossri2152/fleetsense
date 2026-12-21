import { cookies } from "next/headers";
import { GATEWAY_URL, SESSION_COOKIE } from "@/lib/auth";

// Appele uniquement apres un clic de confirmation. La Gateway et fleet-service revalident tout.
export async function POST(req: Request) {
  const token = (await cookies()).get(SESSION_COOKIE)?.value;
  if (!token) return new Response("unauthorized", { status: 401 });

  const b = await req.json().catch(() => ({}));
  const payload = {
    vehicleId: String(b.vehicleId ?? ""),
    garage: String(b.garage ?? ""),
    priority: String(b.priority ?? ""),
    reason: String(b.reason ?? "").slice(0, 200),
  };
  const r = await fetch(`${GATEWAY_URL}/api/work-orders`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
    body: JSON.stringify(payload),
    cache: "no-store",
  }).catch(() => null);
  if (!r) return new Response("indisponible", { status: 502 });
  return new Response(await r.text(), {
    status: r.status,
    headers: { "Content-Type": "application/json" },
  });
}