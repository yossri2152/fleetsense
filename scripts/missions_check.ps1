# Controles de l'API missions via le gateway (8080) avec le compte karim (DRIVER).
param([string]$Token)
. "$PSScriptRoot\keycloak_token.ps1"
if (-not $Token) { $Token = Get-Token "karim" }
$gw = "http://localhost:8080"
$h = @{ Authorization = "Bearer $Token" }
$script:ok = 0
$script:ko = 0
function Check([string]$name, [int]$expected, [scriptblock]$call) {
  $code = 200
  try { $null = & $call } catch {
    $code = -1
    if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode }
  }
  if ($code -eq $expected) { Write-Host "OK  $name ($code)"; $script:ok++ } else { Write-Host "KO  $name : attendu $expected, obtenu $code"; $script:ko++ }
}
Check "sans jeton refuse" 401 { Invoke-RestMethod "$gw/api/missions" }
Check "karim liste ses missions" 200 { Invoke-RestMethod "$gw/api/missions" -Headers $h }
Check "karim detail mission 1" 200 { Invoke-RestMethod "$gw/api/missions/1" -Headers $h }
Check "mission d'un autre conducteur (9) invisible" 404 { Invoke-RestMethod "$gw/api/missions/9" -Headers $h }
Check "karim ne lit pas /api/shipments" 403 { Invoke-RestMethod "$gw/api/shipments" -Headers $h }
Check "karim ne lit pas /api/alerts" 403 { Invoke-RestMethod "$gw/api/alerts" -Headers $h }
Check "karim ne modifie plus /api/shipments" 403 { Invoke-RestMethod -Method Patch "$gw/api/shipments/2/status" -Headers $h -ContentType "application/json" -Body '{"status":"DELIVERED"}' }
Check "transition interdite IN_TRANSIT -> PREPARED" 409 { Invoke-RestMethod -Method Patch "$gw/api/missions/2/status" -Headers $h -ContentType "application/json" -Body '{"status":"PREPARED"}' }
Check "statut d'une mission d'autrui (9)" 404 { Invoke-RestMethod -Method Patch "$gw/api/missions/9/status" -Headers $h -ContentType "application/json" -Body '{"status":"INCIDENT"}' }
$m = Invoke-RestMethod "$gw/api/missions" -Headers $h
Write-Host ("missions actives de karim : " + ($m | Measure-Object).Count + " (attendu 2)")
Check "transition valide IN_TRANSIT -> AT_PORT_BORDER" 200 { Invoke-RestMethod -Method Patch "$gw/api/missions/2/status" -Headers $h -ContentType "application/json" -Body '{"status":"AT_PORT_BORDER"}' }
docker exec fs-postgres psql -U fleetsense -d fleetsense -q -c "UPDATE shipment SET status='IN_TRANSIT', delivered_at=NULL WHERE shipment_id=2"
Write-Host "livraison 2 remise a IN_TRANSIT"
Write-Host ("Resultat : " + $script:ok + " OK, " + $script:ko + " KO")
if ($script:ko -gt 0) { exit 1 }