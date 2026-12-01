INSERT INTO truck_type (code, label, has_reefer_unit, service_interval_km) VALUES
 ('REEFER_RIGID', 'Porteur frigorifique',          TRUE,  15000),
 ('REEFER_SEMI',  'Semi-remorque frigorifique',    TRUE,  20000),
 ('REEFER_VAN',   'Fourgon frigorifique',          TRUE,  10000),
 ('DRY',          'Camion sec',                    FALSE, 15000);

-- Plages FICTIVES : le service qualité de la société fournit les vraies
INSERT INTO product_profile (name, temp_min, temp_max, max_minutes_out_of_range) VALUES
 ('Tomates',   2.0,  8.0, 60),
 ('Fraises',   0.0,  4.0, 30),
 ('Agrumes',   3.0,  8.0, 90),
 ('Poivrons',  2.0,  6.0, 45),
 ('Légumes',   2.0,  6.0, 60);

INSERT INTO vehicle (vehicle_id, truck_type_id, model, year, odometer_km) VALUES
 ('TN-4521', 1, 'Renault Master', 2020, 87000),
 ('TN-3307', 1, 'Peugeot Boxer',  2019, 112000),
 ('TN-2218', 4, 'Fiat Ducato',    2018, 96000);