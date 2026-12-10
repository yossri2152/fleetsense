
import { PageShell } from "@/components/page-shell";
import LiveMap from "./live-map";

export const metadata = {
  title: "Flotte en direct | FleetSense",
  description:
    "Suivi GPS et surveillance en temps réel de votre flotte de véhicules.",
};

export default function MapPage() {
  return (
    <PageShell title="Flotte en direct">
      <div className="space-y-6">
        <div>
          <h2 className="text-2xl font-bold tracking-tight">
            Suivi de la flotte
          </h2>
          <p className="mt-1 text-sm text-muted">
            Visualisez les positions GPS et les données de vos véhicules
            en temps réel.
          </p>
        </div>

        <section className="space-y-4">
          <LiveMap />
        </section>
      </div>
    </PageShell>
  );
}
