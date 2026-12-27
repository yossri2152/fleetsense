-- ============ Référentiels ============
CREATE TABLE truck_type (
  truck_type_id   SERIAL PRIMARY KEY,
  code            TEXT UNIQUE NOT NULL,          -- REEFER_RIGID, REEFER_SEMI, REEFER_VAN, DRY
  label           TEXT NOT NULL,
  has_reefer_unit BOOLEAN NOT NULL DEFAULT FALSE,
  service_interval_km INT NOT NULL DEFAULT 15000
);

CREATE TABLE vehicle (
  vehicle_id    TEXT PRIMARY KEY,                -- ex. TN-4521
  truck_type_id INT NOT NULL REFERENCES truck_type,
  model         TEXT NOT NULL,
  year          INT,
  odometer_km   INT NOT NULL DEFAULT 0,
  status        TEXT NOT NULL DEFAULT 'IN_SERVICE'
                CHECK (status IN ('IN_SERVICE','MAINTENANCE','OUT_OF_SERVICE'))
);

CREATE TABLE driver (
  driver_id   SERIAL PRIMARY KEY,
  user_ref    TEXT UNIQUE,                       -- identifiant Keycloak (sub)
  full_name   TEXT NOT NULL,
  phone       TEXT
);

CREATE TABLE customer (
  customer_id SERIAL PRIMARY KEY,
  name        TEXT NOT NULL,
  country     TEXT,
  contact     TEXT,
  delivery_window TEXT
);

CREATE TABLE product_profile (
  product_id SERIAL PRIMARY KEY,
  name       TEXT UNIQUE NOT NULL,
  temp_min   NUMERIC(4,1) NOT NULL,              -- fournies par le service qualité
  temp_max   NUMERIC(4,1) NOT NULL,
  max_minutes_out_of_range INT NOT NULL,
  CHECK (temp_min < temp_max)
);

-- ============ Commandes et expéditions ============
CREATE TABLE customer_order (
  order_id    SERIAL PRIMARY KEY,
  reference   TEXT UNIQUE NOT NULL,              -- ex. CMD-2422
  customer_id INT NOT NULL REFERENCES customer,
  product_id  INT NOT NULL REFERENCES product_profile,
  quantity_kg NUMERIC(10,1) NOT NULL,
  due_at      TIMESTAMPTZ NOT NULL,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE shipment (
  shipment_id SERIAL PRIMARY KEY,
  order_id    INT NOT NULL REFERENCES customer_order,
  vehicle_id  TEXT NOT NULL REFERENCES vehicle,
  driver_id   INT REFERENCES driver,
  status      TEXT NOT NULL DEFAULT 'CREATED'
              CHECK (status IN ('CREATED','PREPARED','LOADED','IN_TRANSIT','AT_PORT_BORDER','DELIVERED','INCIDENT')),
  planned_eta TIMESTAMPTZ,
  current_eta TIMESTAMPTZ,
  delay_minutes INT NOT NULL DEFAULT 0,
  delay_cause TEXT CHECK (delay_cause IN ('LOADING_WAIT','PORT_BORDER','TRAFFIC','BREAKDOWN','OTHER')),
  delivered_at TIMESTAMPTZ,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_shipment_vehicle ON shipment(vehicle_id);
CREATE INDEX idx_shipment_status  ON shipment(status);

CREATE TABLE delivery_proof (
  shipment_id   INT PRIMARY KEY REFERENCES shipment,
  photo_url     TEXT,
  signature_url TEXT,
  delivered_at  TIMESTAMPTZ NOT NULL,
  temp_at_delivery_c NUMERIC(4,1)
);

-- ============ Télémétrie ============
CREATE TABLE telemetry (
  id            BIGSERIAL PRIMARY KEY,
  vehicle_id    TEXT NOT NULL REFERENCES vehicle,
  ts            TIMESTAMPTZ NOT NULL,
  lat           DOUBLE PRECISION,
  lng           DOUBLE PRECISION,
  speed_kmh     NUMERIC(5,1),
  engine_temp_c NUMERIC(5,1),
  fuel_pct      NUMERIC(5,1),
  tire_pressure_bar NUMERIC(3,1),
  battery_v     NUMERIC(4,1),
  error_codes   TEXT[] DEFAULT '{}',
  trailer_temp_c NUMERIC(4,1),
  setpoint_c    NUMERIC(4,1),
  humidity_pct  NUMERIC(4,1),
  door_open     BOOLEAN,
  reefer_status TEXT
);
CREATE INDEX idx_telemetry_vehicle_ts ON telemetry(vehicle_id, ts DESC);

-- Journal froid en ajout seul, empreintes chaînées (anti-falsification)
CREATE TABLE cold_chain_log (
  id          BIGSERIAL PRIMARY KEY,
  shipment_id INT NOT NULL REFERENCES shipment,
  ts          TIMESTAMPTZ NOT NULL DEFAULT now(),
  event_type  TEXT NOT NULL,                     -- OUT_OF_RANGE, DOOR_OPEN, BACK_IN_RANGE...
  temp_c      NUMERIC(4,1),
  details     TEXT,
  prev_hash   TEXT,
  hash        TEXT NOT NULL
);
CREATE INDEX idx_coldlog_shipment ON cold_chain_log(shipment_id, id);

-- Interdire UPDATE et DELETE sur le journal
CREATE OR REPLACE FUNCTION forbid_modification() RETURNS trigger AS $$
BEGIN
  RAISE EXCEPTION 'Table % en ajout seul : % interdit', TG_TABLE_NAME, TG_OP;
END; $$ LANGUAGE plpgsql;

CREATE TRIGGER trg_cold_chain_log_immutable
  BEFORE UPDATE OR DELETE ON cold_chain_log
  FOR EACH ROW EXECUTE FUNCTION forbid_modification();

-- ============ Alertes et maintenance ============
CREATE TABLE alert (
  alert_id    SERIAL PRIMARY KEY,
  vehicle_id  TEXT REFERENCES vehicle,
  shipment_id INT REFERENCES shipment,
  type        TEXT NOT NULL,                     -- OVERHEAT, LOW_TIRE, LOW_BATTERY, COLD_DRIFT, DELAY...
  severity    TEXT NOT NULL CHECK (severity IN ('INFO','WARNING','CRITICAL')),
  message     TEXT,
  status      TEXT NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','ACKNOWLEDGED','RESOLVED')),
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  acked_at    TIMESTAMPTZ,
  acked_by    TEXT
);
CREATE INDEX idx_alert_status ON alert(status, severity);

CREATE TABLE work_order (
  work_order_id SERIAL PRIMARY KEY,
  vehicle_id  TEXT NOT NULL REFERENCES vehicle,
  alert_id    INT REFERENCES alert,
  garage      TEXT,
  priority    TEXT NOT NULL CHECK (priority IN ('LOW','MEDIUM','HIGH')),
  status      TEXT NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED','STARTED','DONE')),
  created_by  TEXT NOT NULL,                     -- utilisateur ou agent IA (tracé)
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
  started_at  TIMESTAMPTZ,
  finished_at TIMESTAMPTZ,
  cost_tnd    NUMERIC(10,2),
  reason      TEXT
);

-- ============ Coûts ============
CREATE TABLE cost_entry (
  cost_id    SERIAL PRIMARY KEY,
  vehicle_id TEXT NOT NULL REFERENCES vehicle,
  shipment_id INT REFERENCES shipment,
  day        DATE NOT NULL,
  category   TEXT NOT NULL CHECK (category IN ('FUEL','MAINTENANCE','TIRES','TOLLS_PORT','LOSS','OTHER')),
  amount_tnd NUMERIC(10,2) NOT NULL,
  km         NUMERIC(8,1)
);
CREATE INDEX idx_cost_vehicle_day ON cost_entry(vehicle_id, day);

-- ============ Audit ============
CREATE TABLE audit_event (
  id         BIGSERIAL PRIMARY KEY,
  ts         TIMESTAMPTZ NOT NULL DEFAULT now(),
  actor      TEXT NOT NULL,
  action     TEXT NOT NULL,
  resource   TEXT,
  source_ip  TEXT,
  details    JSONB
);