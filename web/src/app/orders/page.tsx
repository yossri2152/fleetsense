import { Suspense } from "react";
import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { GATEWAY_URL, SESSION_COOKIE } from "@/lib/auth";
import { PageShell } from "@/components/page-shell";

type Order = {
  orderId: number;
  reference: string;
  quantityKg: number;
  dueAt: string;
};

type Shipment = {
  shipmentId: number;
  orderId: number;
  vehicleId: string;
  status: string;
  currentEta: string | null;
  delayMinutes: number;
};

const STATUS_LABEL: Record<string, string> = {
  CREATED: "Creee",
  PREPARED: "Preparee",
  LOADED: "Chargee",
  IN_TRANSIT: "En route",
  AT_PORT_BORDER: "Au port ou a la frontiere",
  DELIVERED: "Livree",
  INCIDENT: "Incident",
};

export default function OrdersPage() {
  return (
    <PageShell title="Suivi des commandes">
      <Suspense fallback={<p>Chargement des commandes...</p>}>
        <OrderList />
      </Suspense>
    </PageShell>
  );
}

async function get<T>(
  path: string,
  token: string,
): Promise<{ status: number; data: T | null }> {
  const r = await fetch(`${GATEWAY_URL}${path}`, {
    headers: { Authorization: `Bearer ${token}` },
    cache: "no-store",
  });
  return { status: r.status, data: r.ok ? ((await r.json()) as T) : null };
}

async function OrderList() {
  const token = (await cookies()).get(SESSION_COOKIE)?.value;
  if (!token) redirect("/login");

  const [o, s] = await Promise.all([
    get<Order[]>("/api/orders", token),
    get<Shipment[]>("/api/shipments", token),
  ]);
  if (o.status === 401 || s.status === 401) redirect("/login");
  if (o.status === 403) return <p>Acces refuse pour votre role.</p>;
  if (!o.data || !s.data) return <p>Erreur du service des commandes.</p>;

  const shipments = s.data;
  if (o.data.length === 0) return <p>Aucune commande.</p>;

  return (
    <ul className="space-y-3">
      {o.data.map((order) => {
        const ship = shipments.find((x) => x.orderId === order.orderId);
        const late = ship && ship.delayMinutes > 0;
        return (
          <li key={order.orderId} className="rounded-lg border border-line bg-card p-4 shadow-sm">
            <div className="flex items-center justify-between">
              <strong>{order.reference}</strong>
              <span className="rounded-full border border-primary px-2 py-0.5 text-xs font-medium text-primary">
                {ship ? (STATUS_LABEL[ship.status] ?? ship.status) : "Sans expedition"}
              </span>
            </div>
            <div className="mt-1 text-sm">{order.quantityKg} kg</div>
            <div className="text-xs text-muted">
              Arrivee prevue :{" "}
              {ship?.currentEta
                ? new Date(ship.currentEta).toLocaleString("fr-FR")
                : "inconnue"}
              {late ? ` (retard ${ship.delayMinutes} min)` : ""}
            </div>
          </li>
        );
      })}
    </ul>
  );
}