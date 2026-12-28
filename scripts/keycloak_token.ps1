# Fonctions communes : jeton Keycloak (mot de passe demande a la console) et lecture du "sub".
function Get-Token([string]$User) {
  $sec = Read-Host "Mot de passe de $User" -AsSecureString
  $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
  try { $pw = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr) } finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
  $r = Invoke-RestMethod -Method Post -Uri "http://localhost:8180/realms/fleetsense/protocol/openid-connect/token" -Body @{ grant_type = "password"; client_id = "fleetsense-mobile"; username = $User; password = $pw }
  $pw = $null
  return $r.access_token
}
function Get-Sub([string]$Jwt) {
  $p = $Jwt.Split(".")[1].Replace("-", "+").Replace("_", "/")
  while ($p.Length % 4 -ne 0) { $p += "=" }
  $json = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($p))
  return ($json | ConvertFrom-Json).sub
}