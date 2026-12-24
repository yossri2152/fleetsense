-- DONNEES DE DEMONSTRATION (fictives) pour les tableaux de bord. Ne pas utiliser en production.
-- Idempotent : ne cree que ce qui manque, fonctionne sur une base vide (CI) comme sur une base remplie.

-- 0. prerequis : un client, un produit, deux commandes
INSERT INTO customer (name, country, contact, delivery_window)
SELECT 'Client Demo', 'FR', 'demo@example.invalid', '08:00-12:00'
WHERE NOT EXISTS (SELECT 1 FROM customer);

INSERT INTO product_profile (name, temp_min, temp_max, max_minutes_out_of_range)
SELECT 'Produit Demo', 2.0, 8.0, 60
WHERE NOT EXISTS (SELECT 1 FROM product_profile);

INSERT INTO customer_order (reference, customer_id, product_id, quantity_kg, due_at, created_at)
SELECT 'DEMO-' || n,
       (SELECT min(customer_id) FROM customer),
       (SELECT min(product_id) FROM product_profile),
       1000, now() + interval '2 days', now()
FROM generate_series(1, 2) n
WHERE NOT EXISTS (SELECT 1 FROM customer_order)
ON CONFLICT (reference) DO NOTHING;

-- 1. couts d'exploitation : 59 jours par camion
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

-- 2. 24 expeditions livrees (uniquement s'il y a des commandes et des camions)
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
JOIN LATERAL (SELECT order_id FROM customer_order ORDER BY order_id
              OFFSET (t.n % greatest((SELECT count(*) FROM customer_order), 1)) LIMIT 1) o ON true
JOIN LATERAL (SELECT vehicle_id FROM vehicle ORDER BY vehicle_id
              OFFSET (t.n % greatest((SELECT count(*) FROM vehicle), 1)) LIMIT 1) v ON true
WHERE (SELECT count(*) FROM shipment) < 10;

-- 3. deux interventions de maintenance (si aucune)
INSERT INTO work_order (vehicle_id, garage, priority, status, created_by, created_at, started_at, finished_at, cost_tnd)
SELECT v.vehicle_id, 'Garage Sousse Nord',
       CASE v.rn WHEN 1 THEN 'MEDIUM' ELSE 'HIGH' END,
       'DONE', 'demo',
       now() - interval '10 days', now() - interval '9 days', now() - interval '8 days',
       150 + v.rn * 40
FROM (SELECT vehicle_id, row_number() OVER (ORDER BY vehicle_id) AS rn FROM vehicle) v
WHERE v.rn <= 2
  AND NOT EXISTS (SELECT 1 FROM work_order);

UPDATE work_order SET cost_tnd = 150 + work_order_id * 40 WHERE cost_tnd IS NULL;