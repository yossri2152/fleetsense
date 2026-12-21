"use client";

import { useState } from "react";

type Proposal = { vehicle_id: string; garage: string; priority: string; reason: string };
type Proposed = { proposal: Proposal; allowed_garages: string[] };

export default function WorkOrderBox() {
  const [vehicle, setVehicle] = useState("");
  const [data, setData] = useState<Proposed | null>(null);
  const [garage, setGarage] = useState("");
  const [msg, setMsg] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function propose(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true); setMsg(null); setData(null);
    try {
      const r = await fetch("/api/work-orders/propose", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ vehicle_id: vehicle }),
      });
      if (r.status === 404) setMsg("Vehicule inconnu.");
      else if (r.status === 403) setMsg("Acces refuse pour votre role.");
      else if (!r.ok) setMsg(`Erreur (${r.status}).`);
      else {
        const d: Proposed = await r.json();
        setData(d);
        setGarage(d.proposal.garage);
      }
    } catch { setMsg("Reseau indisponible."); }
    finally { setBusy(false); }
  }

  async function confirm() {
    if (!data) return;
    setBusy(true); setMsg(null);
    try {
      const r = await fetch("/api/work-orders", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          vehicleId: data.proposal.vehicle_id,
          garage,
          priority: data.proposal.priority,
          reason: data.proposal.reason,
        }),
      });
      if (r.status === 201) {
        const o = await r.json();
        setMsg(`Ordre n°${o.workOrderId} cree (${o.garage}, priorite ${o.priority}).`);
        setData(null);
      } else setMsg(`Creation refusee (${r.status}).`);
    } catch { setMsg("Reseau indisponible."); }
    finally { setBusy(false); }
  }

  return (
    <section className="space-y-3 rounded-lg border border-line bg-card p-4">
      <h2 className="font-bold">Proposer un ordre de maintenance</h2>
      <form onSubmit={propose} className="flex gap-2">
        <input value={vehicle} onChange={(e) => setVehicle(e.target.value)} placeholder="TN-4521"
               required maxLength={20} aria-label="Vehicule"
               className="rounded border border-line bg-transparent p-2" />
        <button disabled={busy} className="rounded bg-primary px-3 py-1 text-sm text-white disabled:opacity-50">
          {busy ? "..." : "Proposer"}
        </button>
      </form>

      {data && (
        <div className="space-y-2 text-sm">
          <p><strong>Vehicule :</strong> {data.proposal.vehicle_id}</p>
          <p><strong>Priorite (calculee) :</strong> {data.proposal.priority}</p>
          <label className="block">
            <strong>Garage :</strong>{" "}
            <select value={garage} onChange={(e) => setGarage(e.target.value)}
                    className="rounded border border-line bg-card p-1">
              {data.allowed_garages.map((g) => <option key={g}>{g}</option>)}
            </select>
          </label>
          <p><strong>Motif (genere par IA, a verifier) :</strong> {data.proposal.reason}</p>
          <p className="text-xs text-muted">Rien n&apos;est cree tant que vous ne confirmez pas.</p>
          <button onClick={confirm} disabled={busy}
                  className="rounded bg-primary px-3 py-1 text-white disabled:opacity-50">
            Confirmer et creer l&apos;ordre
          </button>
        </div>
      )}
      <div aria-live="polite">{msg && <p>{msg}</p>}</div>
    </section>
  );
}