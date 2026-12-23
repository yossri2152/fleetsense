-- Roles et schema pour la couche analytique (dev). Mots de passe passes par psql -v.
CREATE SCHEMA IF NOT EXISTS analytics;

DO $$ BEGIN
  IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'dbt_user') THEN CREATE ROLE dbt_user LOGIN; END IF;
  IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'metabase_ro') THEN CREATE ROLE metabase_ro LOGIN; END IF;
END $$;

ALTER ROLE dbt_user PASSWORD :'dbt_pwd';
ALTER ROLE metabase_ro PASSWORD :'mb_pwd';

GRANT CONNECT ON DATABASE fleetsense TO dbt_user, metabase_ro;

GRANT USAGE ON SCHEMA public TO dbt_user;
GRANT SELECT ON ALL TABLES IN SCHEMA public TO dbt_user;
REVOKE ALL ON audit_event FROM dbt_user;
GRANT ALL ON SCHEMA analytics TO dbt_user;

GRANT USAGE ON SCHEMA analytics TO metabase_ro;
GRANT SELECT ON ALL TABLES IN SCHEMA analytics TO metabase_ro;
ALTER DEFAULT PRIVILEGES FOR ROLE dbt_user IN SCHEMA analytics GRANT SELECT ON TABLES TO metabase_ro;
REVOKE ALL ON SCHEMA public FROM metabase_ro;