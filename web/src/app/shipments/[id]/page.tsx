import { Suspense } from "react";
import { cookies } from "next/headers";
import { notFound, redirect } from "next/navigation";
import { GATEWAY_URL, SESSION_COOKIE } from "@/lib/auth";
import { PageShell } from "@/components/page-shell";

type ColdChain = {
  shipmentId: number;
  vehicleId: string;
  reference: string;
  product: string;
  tempMin: number;
  tempMax: number;
  maxMinutesOut: number;
  chainValid: boolean;
  events: { ts: string; eventType: string; tempC: number; details: string }[];
  series: { ts: string; temp: number }[];
};

export default function ShipmentPage({ params }: { params: Promise<{ id: string }> }) {
  return (
    <PageShell title="Chaine du froid">
      <Suspense fallback={<p>Chargement...</p>}>
        <Detail params={params} />
      </Suspense>
    </PageShell>
  );
}

async function Detail({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d+$/.test(id)) notFound();

  const token = (await cookies()).get(SESSION_COOKIE)?.value;
  if (!token) redirect("/login");

  const res = await fetch(`${GATEWAY_URL}/api/cold-chain/${id}`, {
    headers: { Authorization: `Bearer ${token}` },
    cache: "no-store",
  });
  if (res.status === 401) redirect("/login");
  if (res.status === 403) return <p>Acces refuse pour votre role.</p>;
  if (res.status === 404) notFound();
  if (!res.ok) return <p>Erreur du service ({res.status}).</p>;

  const d: ColdChain = await res.json();
  return (
    <div className="space-y-6">
      <div className="rounded-lg border border-line bg-card p-4">
        <strong>{d.reference}</strong> · {d.product} · camion {d.vehicleId}
        <div className="text-sm text-muted">
          Plage autorisee : {d.tempMin} a {d.tempMax} °C · duree maximale hors plage : {d.maxMinutesOut} min
          (valeurs d&apos;exemple, a fournir par le service qualite)
        </div>
        <div className="mt-2 text-sm">
          Integrite du journal :{" "}
          <strong className={d.chainValid ? "text-success" : "text-danger"}>
            {d.chainValid ? "OK (chaine intacte)" : "ALTERE"}
          </strong>
        </div>
      </div>

      <Chart series={d.series} min={d.tempMin} max={d.tempMax} />

      <section>
        <h2 className="mb-2 font-bold">Journal</h2>
        {d.events.length === 0 ? (
          <p className="text-sm text-muted">Aucun evenement : temperature toujours dans la plage.</p>
        ) : (
          <ul className="space-y-2">
            {d.events.map((e, i) => (
              <li key={i} className="rounded border border-line bg-card p-3 text-sm">
                <strong>{e.eventType}</strong> · {e.tempC} °C ·{" "}
                {new Date(e.ts).toLocaleTimeString("fr-FR")}
                <div className="text-muted">{e.details}</div>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}

function Chart({ series, min, max }: { series: { ts: string; temp: number }[]; min: number; max: number }) {
  if (series.length < 2) return <p className="text-sm text-muted">Pas assez de mesures.</p>;
  const W = 640, H = 200, P = 28;
  const temps = series.map((s) => s.temp);
  const lo = Math.min(min, ...temps) - 1;
  const hi = Math.max(max, ...temps) + 1;
  const x = (i: number) => P + (i / (series.length - 1)) * (W - 2 * P);
  const y = (t: number) => H - P - ((t - lo) / (hi - lo)) * (H - 2 * P);
  const points = series.map((s, i) => `${x(i)},${y(s.temp)}`).join(" ");
  return (
    <svg viewBox={`0 0 ${W} ${H}`} role="img"
         aria-label={`Temperature de la remorque, plage ${min} a ${max} degres`}
         className="w-full rounded-lg border border-line bg-card">
      <rect x={P} y={y(max)} width={W - 2 * P} height={y(min) - y(max)} fill="#16a34a" opacity="0.15" />
      <text x={P + 4} y={y(max) - 4} fontSize="11" fill="currentColor">max {max} °C</text>
      <text x={P + 4} y={y(min) + 12} fontSize="11" fill="currentColor">min {min} °C</text>
      <polyline points={points} fill="none" stroke="#0f766e" strokeWidth="2" />
    </svg>
  );
}