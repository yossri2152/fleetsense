import { Suspense } from "react";
import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { GATEWAY_URL, SESSION_COOKIE } from "@/lib/auth";
import { PageShell } from "@/components/page-shell";
import { StatusBadge } from "@/components/status-badge";
import { ackAlert } from "./actions";
import LiveRefresh from "./live-refresh";

type Alert = {
  alertId: number;
  vehicleId: string | null;
  type: string;
  severity: string;
  message: string | null;
  status: string;
  createdAt: string;
};

export default function AlertsPage() {
  return (
    <PageShell title="Alertes">
      <LiveRefresh />
      <Suspense fallback={<p>Chargement des alertes...</p>}>
        <AlertList />
      </Suspense>
    </PageShell>
  );
}

async function AlertList() {
  const token = (await cookies()).get(SESSION_COOKIE)?.value;
  if (!token) redirect("/login");

  const res = await fetch(`${GATEWAY_URL}/api/alerts`, {
    headers: { Authorization: `Bearer ${token}` },
    cache: "no-store",
  });
  if (res.status === 401) redirect("/login");
  if (res.status === 403) return <p>Acces refuse pour votre role.</p>;
  if (!res.ok) return <p>Erreur du service d&apos;alertes ({res.status}).</p>;

  const alerts: Alert[] = await res.json();
  if (alerts.length === 0) return <p>Aucune alerte, la flotte est en bonne sante.</p>;

  return (
    <ul className="space-y-3">
      {alerts.map((a) => (
        <li key={a.alertId} className="rounded-lg border border-line bg-card p-4 shadow-sm">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <StatusBadge value={a.severity} />
              <strong>{a.type}</strong>
            </div>
            <StatusBadge value={a.status} />
          </div>
          <div className="mt-2">
            {a.vehicleId} : {a.message}
          </div>
          <div className="text-xs text-muted">
            {new Date(a.createdAt).toLocaleString("fr-FR")}
          </div>
          {a.status === "OPEN" && (
            <form action={ackAlert} className="mt-3">
              <input type="hidden" name="id" value={a.alertId} />
              <button type="submit" className="rounded bg-primary px-3 py-1 text-sm text-white">
                Prendre en charge
              </button>
            </form>
          )}
        </li>
      ))}
    </ul>
  );
}