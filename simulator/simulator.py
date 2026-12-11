"""Simulateur de flotte FleetSense : publie 1 mesure/s par camion dans Kafka (telemetry.raw).
Telemetrie SIMULEE. Graine fixe => scenarios reproductibles."""
import argparse
import json
import random
import time
from datetime import datetime, timezone

from confluent_kafka import Producer

TOPIC = "telemetry.raw"

# Trajet Sousse -> Tunis (points approximatifs, interpolation lineaire)
ROUTE = [(35.8256, 10.6369), (36.0, 10.5), (36.45, 10.12), (36.8065, 10.1815)]


class Truck:
    def __init__(self, vehicle_id, rng, scenario=None):
        self.id = vehicle_id
        self.rng = rng
        self.scenario = scenario
        self.t = 0
        self.progress = rng.random() * 0.2
        self.engine = 88.0
        self.trailer = 4.0
        self.setpoint = 4.0
        self.fuel = 60.0

    def position(self):
        n = len(ROUTE) - 1
        x = min(self.progress, 0.999) * n
        i = int(x)
        f = x - i
        (la1, lo1), (la2, lo2) = ROUTE[i], ROUTE[i + 1]
        return la1 + (la2 - la1) * f, lo1 + (lo2 - lo1) * f

    def step(self):
        self.t += 1
        speed = max(0.0, self.rng.gauss(80, 4))
        self.progress = (self.progress + speed / 3600 / 140) % 1.0  # ~140 km de trajet
        self.fuel = max(0.0, self.fuel - 0.002)

        # Moteur : retour vers 90 C, sauf en scenario de surchauffe (la panne s'aggrave)
        if self.scenario == "overheat" and self.t > 10:
            self.engine += self.rng.gauss(0, 0.2) + 0.25   # +0.25 C/s
        else:
            self.engine += self.rng.gauss(0, 0.2) + (90 - self.engine) * 0.02

        # Remorque : retour vers la consigne, sauf en scenario de panne froid
        if self.scenario in ("door_open", "reefer_fail") and self.t > 10:
            self.trailer += self.rng.gauss(0, 0.05)   # pas de rappel : la panne s'aggrave
        else:
            self.trailer += self.rng.gauss(0, 0.05) + (self.setpoint - self.trailer) * 0.05

        door_open = False
        reefer = "RUNNING"

        if self.scenario == "door_open" and 10 < self.t < 400:
            door_open = True
            self.trailer += 0.03
        if self.scenario == "reefer_fail" and self.t > 10:
            reefer = "STOPPED"
            self.trailer += 0.04

        lat, lng = self.position()
        return {
            "vehicleId": self.id,
            "timestamp": datetime.now(timezone.utc).isoformat(timespec="seconds").replace("+00:00", "Z"),
            "lat": round(lat, 5),
            "lng": round(lng, 5),
            "speedKmh": round(speed, 1),
            "engineTempC": round(self.engine, 1),
            "fuelPct": round(self.fuel, 1),
            "errorCodes": [],
            "trailerTempC": round(self.trailer, 1),
            "setpointC": self.setpoint,
            "humidityPct": round(self.rng.gauss(88, 1), 1),
            "doorOpen": door_open,
            "reeferStatus": reefer,
        }


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--vehicles", type=int, default=3)
    p.add_argument("--seed", type=int, default=42)
    p.add_argument("--scenario", choices=["overheat", "door_open", "reefer_fail"], default=None,
                   help="applique a TN-4521 uniquement")
    p.add_argument("--duration", type=int, default=0, help="secondes (0 = infini)")
    p.add_argument("--bootstrap", default="localhost:9092")
    args = p.parse_args()

    ids = ["TN-4521", "TN-3307", "TN-2218"] + [f"TN-{9000 + i}" for i in range(max(0, args.vehicles - 3))]
    trucks = [
        Truck(v, random.Random(args.seed + i), args.scenario if v == "TN-4521" else None)
        for i, v in enumerate(ids[: args.vehicles])
    ]
    producer = Producer({"bootstrap.servers": args.bootstrap})

    print(f"Simulation: {len(trucks)} vehicules, seed={args.seed}, scenario={args.scenario}")
    start = time.time()
    try:
        while args.duration == 0 or time.time() - start < args.duration:
            tick = time.time()
            for tr in trucks:
                msg = tr.step()
                producer.produce(TOPIC, key=tr.id, value=json.dumps(msg))
            producer.poll(0)
            time.sleep(max(0.0, 1.0 - (time.time() - tick)))
    except KeyboardInterrupt:
        pass
    finally:
        producer.flush(5)
        print("Arret du simulateur.")


if __name__ == "__main__":
    main()