# FleetSense

Plateforme de supervision d'une flotte de camions frigorifiques (chaîne du froid, produits frais), pensée pour le contexte tunisien : suivi des positions et des températures, alertes, ordres de transport, maintenance, analyse des coûts et des retards, assistant IA.

> Projet de démonstration : les données (clients, commandes, coûts, retards) sont **fictives**.

## Architecture

```mermaid
flowchart LR
  SIM[Simulateur Python] -->|télémétrie| KAFKA[(Kafka)]
  KAFKA --> TEL[telemetry-service :8083]
  WEB[Web Next.js :3000] --> GW[gateway :8080]
  GW --> FLEET[fleet-service :8081]
  GW --> ORD[orders-service :8082]
  GW --> TEL
  GW --> ALERT[alert-service :8084]
  GW --> AI[ai-service FastAPI :8085]
  KC[Keycloak :8180] -. JWT .-> GW
  FLEET & ORD & TEL & ALERT & AI --> PG[(PostgreSQL + pgvector)]
  TEL --> REDIS[(Redis)]
  PG --> DBT[dbt] --> MB[Metabase :3001]
```

| Composant | Technologie | Port |
|---|---|---|
| gateway | Spring Boot | 8080 |
| fleet-service | Spring Boot | 8081 |
| orders-service | Spring Boot | 8082 |
| telemetry-service | Spring Boot | 8083 |
| alert-service | Spring Boot | 8084 |
| ai-service | FastAPI (Python) | 8085 |
| web | Next.js | 3000 |
| Keycloak (realm `fleetsense`) | authentification JWT | 8180 |
| Metabase (profil `analytics`) | tableaux de bord | 3001 |
| PostgreSQL, Redis, Kafka | Docker Compose | — |

## Prérequis

Windows 10/11 avec PowerShell, Docker Desktop, JDK 21 (ou version indiquée dans les `pom.xml`), Node.js 20+, Python 3.12.

## Démarrage

1. Créer le fichier d'environnement local (jamais commité) :

   ```powershell
   Copy-Item .env.example .env
   ```

   Renseignez-y vos propres valeurs (`POSTGRES_*`, `REDIS_PASSWORD`, `KEYCLOAK_ADMIN*`).

2. Infrastructure et services Java (une fenêtre par service) :

   ```powershell
   .\scripts\dev-up.ps1
   ```

   Attendre environ 30 s, puis vérifier : <http://localhost:8080/actuator/health>.

3. Interface web :

   ```powershell
   cd web
   npm ci
   npm run dev
   ```

4. Assistant IA (ai-service) :

   ```powershell
   cd services\ai-service
   python -m venv .venv
   .\.venv\Scripts\Activate.ps1
   pip install -r requirements.txt
   uvicorn app.main:app --port 8085
   ```

5. Simulateur de télémétrie :

   ```powershell
   cd simulator
   python -m venv .venv
   .\.venv\Scripts\Activate.ps1
   pip install -r requirements.txt
   python simulator.py --vehicles 3
   ```

   Options : `--scenario overheat|door_open|reefer_fail`, `--duration <secondes>` (0 = infini), `--seed`, `--bootstrap localhost:9092`.

Le scénario de démonstration complet est dans [docs/DEMO.md](docs/DEMO.md).

## Sécurité

- Authentification et rôles via Keycloak (JWT) ; chaque service Java et `ai-service` valident le jeton. Un utilisateur sans le rôle requis reçoit 403, sans jeton 401.
- Aucun secret dans le dépôt : `.env` et `web/.env.local` sont ignorés ; le mot de passe de la base se passe par la variable `DB_PASSWORD` (valeur par défaut réservée au développement local).
- Les comptes et mots de passe de développement sont ceux de l'import du realm Keycloak ; ils ne doivent jamais servir en production.
- Contrôle automatique (GitHub Actions, `security.yml`) : Gitleaks (secrets), Semgrep (SAST), Trivy (dépendances), avec images épinglées par empreinte. Dependabot suit les dépendances avec un délai de 7 jours avant toute proposition de mise à jour.
- Vérification locale de la sécurité de la télémétrie : `.\scripts\telemetry_auth_check.ps1`.

## Analyse des coûts et des retards (dbt + Metabase)

Le projet dbt se trouve dans `analytics/` (modèles, 13 tests de qualité). Metabase se lance avec le profil Compose `analytics` :

```powershell
docker compose --profile analytics up -d metabase
```

Détails dans [analytics/metabase/README.md](analytics/metabase/README.md).

![Tableau de bord Coûts et retards](docs/img/dashboard-couts-retards.png)

## Intégration continue

Le workflow `ci.yml` construit et teste chaque service Java, le simulateur, `ai-service` (pytest), le `web` et exécute `dbt build` sur une base éphémère. Le workflow `security.yml` lance les contrôles de sécurité.

## Limites connues

- Données de démonstration fictives.
- Metabase utilise sa base interne H2 (suffisant pour la démo, pas pour la production).
- Couverture Trivy partielle pour les versions Maven gérées par le parent Spring Boot.
- Les motifs d'ordres de travail ne sont pas encore stockés.
- Dossiers `mobile/`, `bi/` et `tests/` réservés pour la suite (application chauffeur, tests d'intégration).