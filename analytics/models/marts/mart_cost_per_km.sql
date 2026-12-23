-- cout au km par type de camion et par mois
with cost as (
    select vehicle_id, date_trunc('month', day)::date as month, sum(amount_tnd) as cost_tnd
    from {{ ref('fact_cost') }}
    group by 1, 2
),
km as (
    select vehicle_id, date_trunc('month', day)::date as month, sum(km) as km
    from {{ ref('fact_km_daily') }}
    group by 1, 2
)
select
    v.truck_type,
    cost.month,
    sum(cost.cost_tnd)                                         as cost_tnd,
    sum(km.km)                                                 as km,
    round(sum(cost.cost_tnd) / nullif(sum(km.km), 0), 3)       as cost_per_km_tnd
from cost
left join km using (vehicle_id, month)
join {{ ref('dim_vehicle') }} v using (vehicle_id)
group by v.truck_type, cost.month