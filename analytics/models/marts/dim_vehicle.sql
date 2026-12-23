select
    v.vehicle_id,
    v.model,
    v.year,
    v.odometer_km,
    v.status,
    t.code  as truck_type_code,
    t.label as truck_type,
    t.has_reefer_unit
from {{ source('fleet', 'vehicle') }} v
left join {{ source('fleet', 'truck_type') }} t using (truck_type_id)