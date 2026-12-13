# CAR-HMS : Système de gestion des événements de randonnée du Cairn

Projet de SEG 3502 (automne 2026), équipe 6 : Tristan Rémillard (TRemillardUO) et Jorge Guetchom (Zorze23).

- Livrable 1 (domaine initial et contrats) : <https://github.com/Zorze23/SEG3502-livrable-1>
- Livrable 2 (domaine et couche application) : <https://github.com/TRemillardUO/SEG3502-livrable-2>, rapport [`docs/livrable2.md`](docs/livrable2.md)
- Livrable 3 (infrastructure et système complet) : ce dépôt, rapport [`docs/livrable3.md`](docs/livrable3.md)

## Architecture

| Dossier | Contenu |
|---|---|
| `src/main/kotlin/domain` | Couche domaine (Kotlin pur, livrable 2) |
| `src/main/kotlin/application` | Couche application : cas d'utilisation, DTO, ports des services (Kotlin pur) |
| `src/main/kotlin/infrastructure` | Spring Boot : adaptateurs Web (REST), persistance (JPA), sécurité, services externes, planificateur |
| `src/test` | Contrats Cucumber (`src/test/resources/contracts`) et ébauches du livrable 2 (`src/test/kotlin/stubs`) |
| `frontend` | Application Angular (TypeScript) |
| `docker-compose.yml` | PostgreSQL, Mailpit (courriels), backend, frontend (nginx) |

## Exécuter avec Docker Compose (recommandé)

Prérequis : Docker Desktop (ou Docker Engine avec le plugin Compose).

```bash
docker compose up --build
```

| Service | Adresse |
|---|---|
| Application (frontend Angular) | <http://localhost:4200> |
| Courriels envoyés (Mailpit) | <http://localhost:8025> |
| API du backend | <http://localhost:8080/api/hikes> |

Pour repartir d'une base vide : `docker compose down -v`.

Variables facultatives (fichier `.env`, voir `.env.example`) : `DB_PASSWORD`, `CARHMS_DATA_KEY` (clé de chiffrement des renseignements personnels), `WEATHER_URL`, `CARHMS_DEMO`.

## Exécuter sans Docker (développement)

Prérequis : JDK 21 et Node.js 22.

```bash
./gradlew bootRun            # backend sur http://localhost:8080 (base H2 dans ./data, Open-Meteo pour la météo)
cd frontend && npm ci && npx ng serve   # frontend sur http://localhost:4200 (mandataire /api vers 8080)
```

Sans serveur SMTP local, les courriels ne partent pas : l'échec est journalisé et le système continue de fonctionner. Pour les voir, lancer Mailpit : `docker run -p 1025:1025 -p 8025:8025 axllent/mailpit`.

## Tests

```bash
./gradlew test               # contrats Cucumber (tous les cas d'utilisation)
./scripts/smoke-test.sh      # test de bout en bout, une fois docker compose démarré
```

Le workflow [`ci.yml`](.github/workflows/ci.yml) exécute les contrats, compile le frontend, démarre `docker compose up` puis lance le test de bout en bout à chaque poussée.

## Comptes de test

Créés au premier démarrage (base vide) par `infrastructure/seed/DataSeeder.kt`.

| Rôle | Courriel | Mot de passe |
|---|---|---|
| Administrateur | `admin@cairn-club.ca` | `Admin2026!` |
| Organisateur de randonnée (certification « très difficile ») | `organisateur@cairn-club.ca` | `Organisateur2026!` |
| Randonneur (intermédiaire) | `randonneur@cairn-club.ca` | `Randonneur2026!` |
| Randonneuse (débutante) | `randonneuse@cairn-club.ca` | `Randonneur2026!` |

Codes d'invitation pour Enregistrer un randonneur (chacun ne sert qu'une fois) : `CAIRN-2026-01` à `CAIRN-2026-10`.

Trois randonnées de démonstration sont aussi créées par l'organisateur (dans 3, 6 et 10 jours; la deuxième a une capacité de 2 pour montrer la liste d'attente).

## Fermer une randonnée et Envoyer un rappel sans attendre

Ces deux cas sont déclenchés par le planificateur `infrastructure/scheduling/HikeScheduler.kt`, toutes les minutes :

- **Fermer une randonnée** : chaque randonnée ouverte ou complète dont la date limite d'inscription est atteinte;
- **Envoyer un rappel** : chaque randonnée non annulée qui commence dans les prochaines 24 heures (un seul rappel par inscription confirmée).

Pour les déclencher sans attendre une vraie échéance, se connecter comme administrateur :

1. **Planificateur → « Exécuter le planificateur maintenant »** : exécute tout de suite ce que le planificateur ferait.
2. **Planificateur → « Avancer de N h et exécuter »** (mode démonstration, `CARHMS_DEMO=true`) : avance l'horloge du système de N heures puis exécute le planificateur. Par exemple, avancer de 24 h ferme la première randonnée de démonstration (date limite le lendemain) ; avancer encore de 24 h envoie son rappel. « Revenir à l'heure réelle » remet l'horloge à zéro.
3. **Gérer les randonnées → « Fermer maintenant » / « Envoyer le rappel »** : appelle directement le cas d'utilisation pour une randonnée. Le domaine refuse toujours de fermer une randonnée dont la date limite n'est pas atteinte.

Les mêmes actions existent dans l'API : `POST /api/admin/scheduler/run`, `POST /api/admin/clock/advance` (`{"hours": 24}`), `POST /api/admin/hikes/{id}/close`, `POST /api/admin/hikes/{id}/reminder`.

## Service météo indisponible

Le rappel utilise les prévisions d'Open-Meteo au point de départ du sentier. Pour démontrer une panne :

```bash
WEATHER_URL=http://meteo.invalid docker compose up -d backend
```

Le rappel est alors envoyé sans avertissement météo (voir Mailpit), et le journal du backend indique « Service météo indisponible ». De même, un serveur de courriel arrêté (`docker compose stop mail`) n'empêche aucun cas d'utilisation : l'échec d'envoi est journalisé.

## Données des sentiers de la CCN

`src/main/resources/ncc-trails.csv` est une réplique locale d'un sous-ensemble des sentiers publiés par la CCN (jeu de données « Sentiers et sentiers polyvalents de la CCN », <https://ncc-hub-ncc-ccn.hub.arcgis.com/datasets/c0b7abc0c9a74a0285807ea257ae4e00_1/about>). Elle est rechargée dans la table `trails` à chaque démarrage. Les coordonnées des points de départ sont approximatives. Pour mettre à jour le catalogue, remplacer ce fichier par une nouvelle extraction des données de la CCN (mêmes colonnes).
