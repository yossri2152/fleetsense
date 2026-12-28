# Donnees de demo : relie le compte Keycloak "karim" a un conducteur et lui affecte les livraisons 1 et 2.
# Un second conducteur fictif sert a tester l'isolation. Idempotent. Aucun mot de passe n'est ecrit.
param([string]$Token)
. "$PSScriptRoot\keycloak_token.ps1"
if (-not $Token) { $Token = Get-Token "karim" }
$sub = Get-Sub $Token
if ($sub -notmatch '^[0-9a-fA-F-]{36}$') { Write-Host "sub inattendu, arret"; exit 1 }
$sql = @"
INSERT INTO driver (user_ref, full_name, phone) VALUES ('$sub', 'Karim Chauffeur', '+216 20 000 001')
  ON CONFLICT (user_ref) DO UPDATE SET full_name = EXCLUDED.full_name;
INSERT INTO driver (user_ref, full_name, phone) VALUES ('demo-autre-conducteur', 'Sami Transporteur', '+216 20 000 002')
  ON CONFLICT (user_ref) DO NOTHING;
UPDATE shipment SET driver_id = (SELECT driver_id FROM driver WHERE user_ref = '$sub') WHERE shipment_id IN (1, 2);
UPDATE shipment SET driver_id = (SELECT driver_id FROM driver WHERE user_ref = 'demo-autre-conducteur') WHERE shipment_id IN (9, 10, 11);
"@
$sql | docker exec -i fs-postgres psql -U fleetsense -d fleetsense -q -v ON_ERROR_STOP=1
docker exec fs-postgres psql -U fleetsense -d fleetsense -c "select d.driver_id, d.full_name, count(s.shipment_id) as livraisons from driver d left join shipment s on s.driver_id = d.driver_id group by 1, 2 order by 1"