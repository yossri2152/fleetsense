# Scénario de démonstration (5 minutes)

Objectif : montrer la chaîne du froid de bout en bout, de la télémétrie simulée à l'alerte, puis l'analyse des coûts.

## Préparation (avant la démo)

1. Dans la fenêtre PowerShell qui lancera les services, activer le profil de démo. Il règle l'alerte de chaîne du froid à 30 secondes hors plage (sans ce profil, ce seuil est désactivé) :

   ```powershell
   $env:SPRING_PROFILES_ACTIVE = "demo"
   .\scripts\dev-up.ps1
   Remove-Item Env:SPRING_PROFILES_ACTIVE
   ```

   Les fenêtres ouvertes par le script héritent de la variable, vous pouvez donc la retirer ensuite dans la fenêtre de départ.

2. Démarrer `ai-service`, puis l'interface web (voir le README, étapes 3 et 4).
3. Ouvrir <http://localhost:3000> et se connecter avec un compte **MANAGER** de démonstration (le compte `salma` du realm Keycloak ; son mot de passe de développement figure dans l'import du realm).

## Déroulé

1. **Flotte en marche (1 min)** : lancer le simulateur normal, montrer les 3 camions, leurs positions et leurs températures.

   ```powershell
   cd simulator
   .\.venv\Scripts\Activate.ps1
   python simulator.py --vehicles 3
   ```

2. **Incident de chaîne du froid (2 min)** : arrêter le simulateur (Ctrl+C) puis relancer avec une panne de groupe froid. Après environ 30 secondes hors plage, l'alerte apparaît :

   ```powershell
   python simulator.py --vehicles 3 --scenario overheat --duration 180
   ```

   Montrer l'alerte et l'action proposée. Autres scénarios : `door_open`, `reefer_fail`.

3. **Sécurité (30 s)** : montrer qu'un utilisateur sans rôle MANAGER (compte `nadia`) reçoit un refus, avec `.\scripts\telemetry_auth_check.ps1` (9 contrôles).

4. **Assistant IA (30 s)** : poser une question sur une procédure de maintenance ou de chaîne du froid depuis l'interface.

5. **Coûts et retards (1 min)** :

   ```powershell
   docker compose --profile analytics up -d metabase
   ```

   Ouvrir <http://localhost:3001>, tableau de bord **Coûts et retards** : coût au km par type de camion, retards par camion, causes des retards, camions les plus coûteux. Ces chiffres viennent de données fictives.

## Après la démo

Arrêter les fenêtres des services, puis :

```powershell
docker compose --profile analytics down
```

N'ajoutez jamais `-v` : cela supprimerait les volumes (base de données et Kafka).