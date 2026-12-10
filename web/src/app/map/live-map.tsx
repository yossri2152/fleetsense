"use client";

import { useEffect, useRef, useState } from "react";
import * as maplibregl from "maplibre-gl";
import "maplibre-gl/dist/maplibre-gl.css";

type Position = {
  vehicleId: string;
  lat: number;
  lng: number;
  speedKmh: number;
  engineTempC: number;
  trailerTempC: number | null;
  ts?: string;
};

export default function LiveMap() {
  const container = useRef<HTMLDivElement>(null);

  const markers = useRef<Map<string, maplibregl.Marker>>(new Map());

  const [error, setError] = useState<string | null>(null);
  const [lastUpdate, setLastUpdate] = useState<string | null>(null);
  const [vehicleCount, setVehicleCount] = useState(0);

  useEffect(() => {
    if (!container.current) return;

    let stop = false;
    let fitted = false;
    let intervalId: ReturnType<typeof setInterval>;

    const map = new maplibregl.Map({
      container: container.current,
      style: {
        version: 8,
        sources: {
          osm: {
            type: "raster",
            tiles: [
              "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
            ],
            tileSize: 256,
            attribution: "© OpenStreetMap contributors",
          },
        },
        layers: [
          {
            id: "osm",
            type: "raster",
            source: "osm",
          },
        ],
      },
      center: [10.4, 36.2],
      zoom: 8,
    });

    map.addControl(new maplibregl.NavigationControl(), "top-right");

    async function refresh() {
      if (stop) return;

      try {
        const response = await fetch("/api/positions", {
          method: "GET",
          cache: "no-store",
        });

        if (response.status === 401) {
          stop = true;
          window.location.href = "/api/auth/refresh?next=/map";
          return;
        }

        if (response.status === 403) {
          setError("Acces refuse : votre role ne permet pas de consulter la flotte.");
          stop = true;
          return;
        }

        if (!response.ok) {
          setError(`Erreur serveur : HTTP ${response.status}`);
          return;
        }

        const list: Position[] = await response.json();

        if (stop) return;

        setError(null);
        setVehicleCount(list.length);
        setLastUpdate(new Date().toLocaleTimeString());

        const bounds = new maplibregl.LngLatBounds();

        for (const position of list) {
          const hot = position.engineTempC > 105;

          const label =
            `${position.vehicleId} · ` +
            `${position.speedKmh} km/h · ` +
            `Moteur ${position.engineTempC} °C`;

          let marker = markers.current.get(position.vehicleId);

          if (!marker) {
            const element = document.createElement("div");

            element.style.cssText = `
              width: 18px;
              height: 18px;
              border-radius: 50%;
              border: 3px solid white;
              box-shadow: 0 0 0 2px #0f172a;
              cursor: pointer;
            `;

            element.setAttribute("role", "img");

            marker = new maplibregl.Marker({
              element,
              anchor: "center",
            })
              .setLngLat([position.lng, position.lat])
              .setPopup(
                new maplibregl.Popup({
                  offset: 15,
                  closeButton: true,
                })
              )
              .addTo(map);

            markers.current.set(position.vehicleId, marker);
          }

          marker.setLngLat([position.lng, position.lat]);

          const element = marker.getElement();

          element.style.backgroundColor = hot
            ? "#dc2626"
            : "#0f766e";

          element.setAttribute(
            "aria-label",
            hot ? `${label} - SURCHAUFFE` : label
          );

          element.title = hot
            ? `${label} - SURCHAUFFE`
            : label;

          const popupContent = `
            <div style="min-width:180px;font-family:sans-serif">
              <strong>${position.vehicleId}</strong>
              ${hot ? '<span style="color:#dc2626;font-weight:bold"> SURCHAUFFE</span>' : ""}
              <hr style="margin:6px 0"/>
              <div>Vitesse : ${position.speedKmh} km/h</div>
              <div>Moteur : ${position.engineTempC} °C</div>
              <div>Remorque : ${position.trailerTempC ?? "N/A"} °C</div>
            </div>
          `;

          marker.getPopup()?.setHTML(popupContent);

          bounds.extend([position.lng, position.lat]);
        }

        if (!fitted && list.length > 0) {
          map.fitBounds(bounds, {
            padding: 80,
            maxZoom: 11,
            duration: 0,
          });

          fitted = true;
        }
      } catch (err) {
        if (!stop) {
          setError("Impossible de recuperer les positions. Nouvelle tentative...");
        }
      }
    }

    function startPolling() {
      refresh();

      intervalId = setInterval(() => {
        if (!stop) refresh();
      }, 2000);
    }

    if (map.loaded()) {
      startPolling();
    } else {
      map.once("load", startPolling);
    }

    return () => {
      stop = true;

      if (intervalId) {
        clearInterval(intervalId);
      }

      markers.current.forEach((marker) => marker.remove());
      markers.current.clear();

      map.remove();
    };
  }, []);

  return (
    <div className="space-y-4">

      {/* Dashboard information */}
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">

        <div className="rounded-lg border border-line p-4">
          <p className="text-sm text-muted">Vehicules connectes</p>
          <p className="mt-1 text-2xl font-bold">{vehicleCount}</p>
        </div>

        <div className="rounded-lg border border-line p-4">
          <p className="text-sm text-muted">Derniere actualisation</p>
          <p className="mt-1 text-lg font-semibold">
            {lastUpdate ?? "--:--:--"}
          </p>
        </div>

        <div className="rounded-lg border border-line p-4">
          <p className="text-sm text-muted">Actualisation</p>
          <p className="mt-1 text-lg font-semibold">Toutes les 2 secondes</p>
        </div>

      </div>

      {/* Error message */}
      {error && (
        <div className="rounded-lg border border-red-500 p-3 text-sm text-red-600">
          {error}
        </div>
      )}

      {/* Map */}
      <div
        ref={container}
        className="h-[480px] w-full overflow-hidden rounded-lg border border-line"
      />

      {/* Legend */}
      <div className="flex flex-wrap gap-5 text-sm">

        <div className="flex items-center gap-2">
          <span className="h-3 w-3 rounded-full bg-teal-700" />
          <span>Vehicule normal</span>
        </div>

        <div className="flex items-center gap-2">
          <span className="h-3 w-3 rounded-full bg-red-600" />
          <span>Surchauffe moteur (&gt; 105 °C)</span>
        </div>

      </div>

      <p className="text-xs text-muted">
        Cliquez sur un vehicule pour afficher ses informations.
        Les positions sont actualisees automatiquement.
      </p>

    </div>
  );
}