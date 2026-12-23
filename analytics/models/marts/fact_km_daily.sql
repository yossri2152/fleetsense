-- km par camion et par jour (max pour eviter de compter plusieurs fois la meme valeur)
select vehicle_id, day, max(km) as km
from {{ source('fleet', 'cost_entry') }}
group by vehicle_id, day