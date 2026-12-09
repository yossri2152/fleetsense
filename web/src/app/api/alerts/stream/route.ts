import { cookies } from "next/headers";
import { GATEWAY_URL, SESSION_COOKIE } from "@/lib/auth";

type AlertLite = { alertId: number; status: string };

export async function GET(req: Request) {
  const token = (await cookies()).get(SESSION_COOKIE)?.value;
  if (!token) return new Response("unauthorized", { status: 401 });

  const encoder = new TextEncoder();
  let closed = false;

  const stream = new ReadableStream({
    async start(controller) {
      const send = (event: string, data: string) => {
        if (!closed) controller.enqueue(encoder.encode(`event: ${event}\ndata: ${data}\n\n`));
      };
      const close = () => {
        if (closed) return;
        closed = true;
        try { controller.close(); } catch {}
      };
      req.signal.addEventListener("abort", close);

      send("ready", "ok");
      let last: string | null = null;

      while (!closed) {
        try {
          const r = await fetch(`${GATEWAY_URL}/api/alerts`, {
            headers: { Authorization: `Bearer ${token}` },
            cache: "no-store",
            signal: req.signal,
          });
          if (r.status === 401) {
            send("unauthorized", "1");
            break;
          }
          if (r.ok) {
            const alerts: AlertLite[] = await r.json();
            const fp = alerts.map((a) => `${a.alertId}:${a.status}`).join(",");
            if (last !== null && fp !== last) send("change", String(alerts.length));
            last = fp;
          }
        } catch {
          if (closed) break;
        }
        await new Promise((res) => setTimeout(res, 2000));
      }
      close();
    },
    cancel() {
      closed = true;
    },
  });

  return new Response(stream, {
    headers: {
      "Content-Type": "text/event-stream",
      "Cache-Control": "no-cache, no-transform",
      Connection: "keep-alive",
    },
  });
}