-- une ligne par camion, jour et categorie de cout
select
    vehicle_id,
    day,
    category,
    sum(amount_tnd) as amount_tnd
from {{ source('fleet', 'cost_entry') }}
group by vehicle_id, day, category