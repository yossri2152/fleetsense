$ErrorActionPreference = "Stop"
$tokenUrl = "http://localhost:8180/realms/fleetsense/protocol/openid-connect/token"
function Tok($u) { (Invoke-RestMethod -Method Post -Uri $tokenUrl -Body @{client_id="fleetsense-web";grant_type="password";username=$u;password="Test1234!"}).access_token }
function Code($url, $tok) {
  try { $h = @{}; if ($tok) { $h.Authorization = "Bearer $tok" }; [int](Invoke-WebRequest -Uri $url -Headers $h -UseBasicParsing).StatusCode }
  catch { [int]$_.Exception.Response.StatusCode }
}
$salma = Tok "salma"; $nadia = Tok "nadia"
$fail = 0
function Expect($name, $actual, $ok) { if ($ok) { Write-Host "OK     $name -> $actual" } else { Write-Host "ECHEC  $name -> $actual"; $script:fail++ } }

foreach ($path in "/positions", "/cold-chain/1") {
  $d = "http://localhost:8083$path"
  Expect "direct $path sans jeton"      (Code $d $null)   ((Code $d $null) -eq 401)
  Expect "direct $path nadia (non gestionnaire)" (Code $d $nadia) ((Code $d $nadia) -eq 403)
  $c = Code $d $salma
  Expect "direct $path salma (gestionnaire)" $c ($c -in 200,404)
}
Expect "direct /actuator/health ouvert" (Code "http://localhost:8083/actuator/health" $null) ((Code "http://localhost:8083/actuator/health" $null) -eq 200)

$g = Code "http://localhost:8080/api/positions" $salma
Expect "gateway /api/positions salma" $g ($g -in 200,404)
Expect "gateway /api/positions sans jeton" (Code "http://localhost:8080/api/positions" $null) ((Code "http://localhost:8080/api/positions" $null) -eq 401)

if ($fail -eq 0) { Write-Host "`nOK : telemetry-service est protege" } else { Write-Host "`n$fail echec(s)"; exit 1 }