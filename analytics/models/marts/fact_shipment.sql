select
    s.shipment_id,
    s.order_id,
    o.reference            as order_reference,
    o.customer_id,
    c.name                 as customer_name,
    c.country              as customer_country,
    p.name                 as product_name,
    o.quantity_kg,
    s.vehicle_id,
    s.driver_id,
    s.status,
    s.planned_eta,
    s.current_eta,
    s.delivered_at,
    coalesce(s.delay_minutes, 0)                      as delay_minutes,
    coalesce(s.delay_minutes, 0) > 0                  as is_late,
    coalesce(nullif(s.delay_cause, ''), 'non renseignee') as delay_cause,
    date_trunc('month', s.planned_eta)::date          as planned_month
from {{ source('fleet', 'shipment') }} s
left join {{ source('fleet', 'customer_order') }} o on o.order_id = s.order_id
left join {{ source('fleet', 'customer') }} c on c.customer_id = o.customer_id
left join {{ source('fleet', 'product_profile') }} p on p.product_id = o.product_id