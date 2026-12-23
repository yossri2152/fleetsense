-- camions les plus couteux : couts d'exploitation + interventions
with ops as (
    select vehicle_id, sum(amount_tnd) as operating_cost_tnd
    from {{ ref('fact_cost') }} group by 1
),
maint as (
    select vehicle_id, sum(coalesce(cost_tnd, 0)) as maintenance_cost_tnd, count(*) as work_orders
    from {{ ref('fact_maintenance') }} group by 1
)
select
    v.vehicle_id,
    v.truck_type,
    coalesce(ops.operating_cost_tnd, 0)   as operating_cost_tnd,
    coalesce(maint.maintenance_cost_tnd, 0) as maintenance_cost_tnd,
    coalesce(maint.work_orders, 0)        as work_orders,
    coalesce(ops.operating_cost_tnd, 0) + coalesce(maint.maintenance_cost_tnd, 0) as total_cost_tnd
from {{ ref('dim_vehicle') }} v
left join ops using (vehicle_id)
left join maint using (vehicle_id)