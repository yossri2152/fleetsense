"use client";

import { useState } from "react";

type Source = { n: number; source: string; section: string; score: number };
type Answer = { answer: string; sources: Source[] };

export default function Chat() {
  const [question, setQuestion] = useState("");
  const [vehicle, setVehicle] = useState("");
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState<Answer | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setLoading(true);
    setError(null);
    setResult(null);
    try {
      const r = await fetch("/api/assistant", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ question, vehicle_id: vehicle || undefined }),
      });
      if (r.status === 401) {
        window.location.href = "/api/auth/refresh?next=/alerts";
        return;
      }
      if (r.status === 403) setError("Acces refuse pour votre role.");
      else if (!r.ok) setError(`Erreur du service (${r.status}).`);
      else setResult(await r.json());
    } catch {
      setError("Reseau indisponible.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="space-y-4">
      <form onSubmit={submit} className="space-y-3 rounded-lg border border-line bg-card p-4">
        <label className="block text-sm">
          Vehicule (optionnel)
          <input
            value={vehicle}
            onChange={(e) => setVehicle(e.target.value)}
            placeholder="TN-4521"
            maxLength={20}
            className="mt-1 block w-full rounded border border-line bg-transparent p-2"
          />
        </label>
        <label className="block text-sm">
          Question
          <textarea
            value={question}
            onChange={(e) => setQuestion(e.target.value)}
            minLength={3}
            maxLength={500}
            required
            rows={3}
            className="mt-1 block w-full rounded border border-line bg-transparent p-2"
          />
        </label>
        <button
          type="submit"
          disabled={loading}
          className="rounded bg-primary px-3 py-1 text-sm text-white disabled:opacity-50"
        >
          {loading ? "Reflexion en cours (jusqu'a 1-2 min)..." : "Demander"}
        </button>
      </form>

      <div aria-live="polite">
        {error && <p className="text-danger">{error}</p>}
        {result && (
          <div className="space-y-3 rounded-lg border border-line bg-card p-4">
            <p className="whitespace-pre-wrap">{result.answer}</p>
            {result.sources.length > 0 ? (
              <ul className="text-xs text-muted">
                {result.sources.map((s) => (
                  <li key={s.n}>
                    [{s.n}] {s.source} / {s.section} (score {s.score})
                  </li>
                ))}
              </ul>
            ) : (
              <p className="text-xs text-muted">Aucune source.</p>
            )}
            <p className="text-xs text-muted">
              Suggestion generee par IA a partir des documents indexes : la decision reste humaine.
            </p>
          </div>
        )}
      </div>
    </div>
  );
}