# Tableau de bord Metabase : Coûts et retards

Base : `FleetSense analytics`, utilisateur en lecture seule `metabase_ro`, schéma `analytics` uniquement.
Données de démonstration fictives (`data/sql/006_demo_analytics.sql`).

## Questions

1. **Coût au km par type de camion** (histogramme) : `analytics.mart_cost_per_km`
2. **Retards par camion** (histogramme) : `analytics.fact_shipment`
3. **Causes des retards** (camembert, dimension `Cause`, mesure `Nombre`) : `analytics.fact_shipment`
4. **Camions les plus coûteux** (table) : `analytics.mart_vehicle_total_cost`

![Tableau de bord](../../docs/img/dashboard-couts-retards.png)

## Rafraîchir les données

    docker run --rm --network fleetsense_default -v ${PWD}\analytics:/usr/app -w /usr/app `
      -e DBT_PROFILES_DIR=/usr/app -e DBT_PWD=$env:DBT_PWD `
      -e DBT_TARGET_PATH=/tmp/target -e DBT_LOG_PATH=/tmp/logs `
      ghcr.io/dbt-labs/dbt-postgres:1.8.2 build