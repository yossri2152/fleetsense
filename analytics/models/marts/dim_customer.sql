select customer_id, name, country, delivery_window
from {{ source('fleet', 'customer') }}