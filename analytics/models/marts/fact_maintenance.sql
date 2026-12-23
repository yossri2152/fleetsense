select
    w.work_order_id,
    w.vehicle_id,
    w.alert_id,
    w.garage,
    w.priority,
    w.status,
    w.created_at,
    w.started_at,
    w.finished_at,
    w.cost_tnd,
    extract(epoch from (w.finished_at - w.started_at)) / 3600.0 as repair_hours
from {{ source('fleet', 'work_order') }} w