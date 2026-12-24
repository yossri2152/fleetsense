-- Echoue si une table de faits est vide : un dbt "vert" sur des tables vides n'a aucune valeur.
select 'fact_shipment' as table_name where (select count(*) from {{ ref('fact_shipment') }}) = 0
union all
select 'fact_cost' where (select count(*) from {{ ref('fact_cost') }}) = 0
union all
select 'fact_maintenance' where (select count(*) from {{ ref('fact_maintenance') }}) = 0