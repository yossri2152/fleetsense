select shipment_id, delay_minutes
from {{ ref('fact_shipment') }}
where delay_minutes < 0