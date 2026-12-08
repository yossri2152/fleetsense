# Demarre l'infrastructure Docker puis chaque service dans sa propre fenetre.
$root = "C:\dev\fleetsense"
Set-Location $root
docker compose up -d
Start-Sleep -Seconds 20

$services = "gateway","fleet-service","orders-service","telemetry-service","alert-service"
foreach ($s in $services) {
  Start-Process powershell -ArgumentList "-NoExit","-Command","cd '$root\services\$s'; `$host.UI.RawUI.WindowTitle='$s'; .\mvnw.cmd spring-boot:run"
}
Write-Host "Services lances. Attendez ~30 s puis testez http://localhost:8080/actuator/health"