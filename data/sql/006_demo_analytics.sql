-- DONNEES DE DEMONSTRATION (fictives) pour les tableaux de bord. Ne pas utiliser en production.

-- 1. couts d'exploitation : 60 jours par camion
INSERT INTO cost_entry (vehicle_id, day, category, amount_tnd, km)
SELECT v.vehicle_id, d::date, c.cat,
       round((CASE c.cat WHEN 'FUEL' THEN 120 + random()*80
                         WHEN 'TIRES' THEN 5 + random()*20
                         WHEN 'MAINTENANCE' THEN 10 + random()*40
                         ELSE 5 + random()*15 END)::numeric, 2),
       round((200 + random()*250)::numeric, 0)
FROM vehicle v
CROSS JOIN generate_series(current_date - 59, current_date - 1, interval '1 day') d
CROSS JOIN (VALUES ('FUEL'), ('TIRES'), ('MAINTENANCE'), ('OTHER')) c(cat)
WHERE NOT EXISTS (SELECT 1 FROM cost_entry);

-- 2. 24 expeditions livrees, reparties sur les commandes et camions existants
INSERT INTO shipment (order_id, vehicle_id, driver_id, status, planned_eta, current_eta, delay_minutes, delay_cause, delivered_at)
SELECT o.order_id, v.vehicle_id, (SELECT driver_id FROM driver ORDER BY driver_id LIMIT 1),
       'DELIVERED', t.planned, t.planned + (t.delay || ' minutes')::interval, t.delay,
       CASE WHEN t.delay = 0 THEN NULL
            ELSE (ARRAY['LOADING_WAIT','PORT_BORDER','TRAFFIC','BREAKDOWN'])[1 + (t.n % 4)] END,
       t.planned + (t.delay || ' minutes')::interval
FROM (
  SELECT n,
         now() - (n || ' days')::interval AS planned,
         CASE WHEN n % 3 = 0 THEN 20 + (n * 7) % 100 ELSE 0 END AS delay
  FROM generate_series(1, 24) n
) t
JOIN LATERAL (SELECT order_id FROM customer_order ORDER BY order_id OFFSET (t.n % (SELECT count(*) FROM customer_order)) LIMIT 1) o ON true
JOIN LATERAL (SELECT vehicle_id FROM vehicle ORDER BY vehicle_id OFFSET (t.n % (SELECT count(*) FROM vehicle)) LIMIT 1) v ON true
WHERE (SELECT count(*) FROM shipment) < 10;

-- 3. cout des interventions de maintenance
UPDATE work_order SET cost_tnd = 150 + work_order_id * 40 WHERE cost_tnd IS NULL;