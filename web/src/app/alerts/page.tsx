import { Suspense } from "react";
import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { GATEWAY_URL, SESSION_COOKIE } from "@/lib/auth";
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
    <main className="mx-auto max-w-3xl p-8">
      <div className="mb-6 flex items-center justify-between">
        <h1 className="text-2xl font-bold">Alertes</h1>
        <a href="/logout" className="text-sm underline">Deconnexion</a>
      </div>
      <LiveRefresh />
      <Suspense fallback={<p>Chargement des alertes...</p>}>
        <AlertList />
      </Suspense>
    </main>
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
        <li key={a.alertId} className="rounded border p-4">
          <div className="flex justify-between">
            <strong>{a.severity === "CRITICAL" ? "! CRITIQUE" : a.severity} · {a.type}</strong>
            <span className="text-sm">{a.status}</span>
          </div>
          <div>{a.vehicleId} : {a.message}</div>
          <div className="text-xs opacity-70">{new Date(a.createdAt).toLocaleString("fr-FR")}</div>
          {a.status === "OPEN" && (
            <form action={ackAlert} className="mt-3">
              <input type="hidden" name="id" value={a.alertId} />
              <button type="submit" className="rounded bg-teal-700 px-3 py-1 text-sm text-white">
                Prendre en charge
              </button>
            </form>
          )}
        </li>
      ))}
    </ul>
  );
}