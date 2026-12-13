# Livrable 3 : Infrastructure et système complet

Équipe : Groupe 6

Produit : CAR-HMS, Système de gestion des événements de randonnée du Cairn

Cours : SEG 3502, automne 2026

Professeur : Kalonji Kalala

Date : 13 décembre 2026

Livrable : 3

Dépôt : <https://github.com/Zorze23/Zorze23-SEG3502-livrable-3>

| Membre | Utilisateur GitHub | Numéro d'étudiant |
|---|---|---|
| Tristan Rémillard | TRemillardUO | 300438053 |
| Jorge Guetchom | Zorze23 | 300354044 |

## Table des matières

1. [Résumé](#1-résumé)
2. [Description de l'équipe et des rôles](#2-description-de-léquipe-et-des-rôles)
3. [Hypothèses](#3-hypothèses)
4. [Justification architecturale](#4-justification-architecturale)
5. [Conception de l'expérience utilisateur](#5-conception-de-lexpérience-utilisateur)
6. [Déclaration relative à l'IA générative](#6-déclaration-relative-à-lia-générative)
7. [Démonstration](#7-démonstration)
8. [Références](#8-références)

## 1. Résumé

Ce document justifie l'infrastructure qui complète CAR-HMS : l'interface Angular, l'API REST, la persistance PostgreSQL, la sécurité, les services externes, le planificateur et le déploiement Docker Compose, construits autour du domaine et de la couche application du livrable 2. Il s'adresse au professeur et aux correcteurs de SEG 3502, ainsi qu'à l'équipe de Rio Valden qui maintiendra le système. En bref, chaque cas d'utilisation s'exécute de l'interface à la base de données, et l'architecture propre garde le domaine indépendant de Spring.

## 2. Description de l'équipe et des rôles

| Membre | Tâches pour ce livrable | Part du travail | Heures |
|---|---|---|---|
| Tristan Rémillard | _[à compléter par l'équipe]_ | _[à compléter]_ | _[à compléter]_ |
| Jorge Guetchom | Consultations et commandes ajoutées à la couche application (section 3.1).<br>Infrastructure Spring Boot : persistance JPA et chiffrement, sécurité, API REST, services météo et courriel, planificateur, données initiales.<br>Frontend Angular (tous les écrans).<br>Docker Compose, README, intégration continue et test de bout en bout.<br>Maquette, storyboards, diagrammes et rédaction du rapport. | _[à compléter]_ | _[à compléter]_ |

_[Si la répartition est inégale, expliquer brièvement pourquoi ici.]_

## 3. Hypothèses

### 3.1 Modifications du domaine et de la couche application

On n'a modifié aucun fichier `.feature`, aucun DTO de requête des livrables 1 et 2 ni aucune règle métier. Les ajouts sont des consultations en lecture seule et des commandes dont l'infrastructure a besoin. Les 18 scénarios des contrats passent toujours avec `./gradlew test`.

1. `HikerRepository.findAll()` et `HikersFacade.allHikers()`. L'administrateur doit choisir un randonneur pour changer son adhésion ou l'approuver comme organisateur (Mettre à jour un randonneur). L'ébauche `InMemoryHikerRepository` des contrats implémente la nouvelle méthode.
2. `HikingFacade.allHikes()`, `dueForClosing()` et `dueForReminder()`. Le planificateur doit savoir quelles randonnées sont échues. Ces règles (date limite atteinte, début dans les 24 heures, randonnée non annulée) relèvent du domaine, pas de l'infrastructure.
3. `TrailsFacade.hikingTrails()`. Le formulaire Créer une randonnée ne propose que les sentiers de la CCN où la randonnée est permise.
4. `RegistrationFacade.findRoster()`. Les consultations n'ont pas à lever d'exception pour une randonnée sans liste de participants.
5. `ReportingFacade.trailUsage` refuse une période dont la fin précède le début.
6. Nouvelles interfaces dans `application.usecases`, chacune avec sa réalisation et ses DTO de résultat (`application.dtos.results.Results.kt`) :
   - `GenerateTrailUsageReport` : cas Générer un rapport d'utilisation des sentiers, réservé aux administrateurs. Il n'existait pas au livrable 1.
   - `RunScheduledTasks` : ferme les randonnées échues et envoie les rappels en appelant les commandes `CloseHike` et `SendHikeReminder`. Le planificateur et le bouton de déclenchement manuel l'appellent tous les deux.
   - `ListTrails`, `ViewHikers` (profil, inscriptions du membre, liste des randonneurs) et `ManageHikes` (randonnées de l'organisateur ou de l'administrateur, avec l'historique du cycle de vie). Ce sont des consultations qui alimentent les formulaires, puisque les contrôleurs ne doivent jamais lire les dépôts eux-mêmes.

### 3.2 Hypothèses de l'infrastructure

7. Se connecter et Se déconnecter n'ont pas d'interface dans `application.usecases`, comme au livrable 1. Ils sont réalisés dans l'infrastructure par Spring Security : `AuthController` pour la connexion et le filtre de déconnexion de Spring. La couche application lit l'utilisateur courant à travers le port `Session`.
8. Selon les exigences, la gestion des adhésions et le processus d'invitation sont hors de la portée du système. Le compte administrateur et dix codes d'invitation sont donc créés par `DataSeeder` au premier démarrage (voir le README). Un nouveau mot de passe doit compter au moins 8 caractères.
9. Les sentiers viennent d'une réplique locale d'un sous-ensemble des données ouvertes de la CCN (`ncc-trails.csv`, 16 sentiers du parc de la Gatineau, de la Ceinture de verdure et des terres urbaines). Elle est rechargée dans la table `trails` à chaque démarrage. On n'a pas pu valider un accès automatisé stable à l'API ArcGIS de la CCN. Une copie locale répond aussi à l'attribut de qualité sur les services externes, comme l'annonçait l'hypothèse 11 du livrable 2. Les coordonnées des points de départ sont approximatives. Mettre à jour le catalogue revient à remplacer ce fichier, sans toucher au code.
10. Le service météo est Open-Meteo (gratuit, sans clé). Un cumul de neige ou de pluie supérieur à zéro le jour de la randonnée déclenche l'avertissement. Le délai d'attente est de 3 secondes.
11. Les courriels passent par SMTP. Avec Docker Compose, le serveur est Mailpit, qui les affiche sans les livrer. Un échec d'envoi est journalisé et ne bloque jamais le cas d'utilisation.
12. Le planificateur s'exécute chaque minute, donc une randonnée est fermée au plus une minute après sa date limite. Le rappel part dès que la randonnée commence dans les 24 heures, une seule fois par inscription confirmée (`reminderSent` du livrable 2).
13. Pour tester sans attendre, l'horloge injectée dans le domaine (`AdjustableClock`) peut être avancée par un administrateur en mode démonstration (`CARHMS_DEMO=true`). Ce mode est à désactiver en production.
14. L'organisateur voit et annule ses propres randonnées. L'administrateur voit toutes les randonnées et peut aussi déclencher manuellement Fermer une randonnée ou Envoyer un rappel pour une randonnée donnée. Le domaine refuse toujours de fermer une randonnée avant sa date limite.
15. Le fuseau horaire du système est America/Toronto. L'API échange des dates ISO 8601 avec décalage.
16. La fonctionnalité bonus (carte de randonnée) n'est pas réalisée.

## 4. Justification architecturale

### 4.1 Architecture propre

![Architecture propre de CAR-HMS](images/architecture.png)

La structure du code suit la conception en couches des livrables précédents :

- `domain` et `application` sont du Kotlin pur. Aucune classe de ces paquetages n'importe Spring, JPA ou Jackson.
- `infrastructure` contient tout ce qui dépend d'un cadriciel : `web`, `security`, `persistence`, `services`, `scheduling`, `seed` et `config`.

Les dépendances sont inversées. Le domaine déclare les ports `HikeRepository`, `HikeRosterRepository`, `HikerRepository`, `AccountRepository`, `TrailRepository`, `InvitationCodeRepository`, les fabriques et `DomainEventEmitter`. La couche application déclare `Session`, `PasswordHasher`, `EmailService` et `WeatherService`. L'infrastructure les réalise :

| Port | Adaptateur (infrastructure) |
|---|---|
| Dépôts et fabriques du domaine | `persistence/Adapters.kt` : `JpaHikeRepository`, `JpaHikeRosterRepository`, `UuidHikeFactory`, … (entités JPA dans `Entities.kt`) |
| `Session` | `SpringSecuritySession` (contexte de Spring Security) |
| `PasswordHasher` | `BCryptPasswordHasher` |
| `EmailService` | `SmtpEmailService` |
| `WeatherService` | `OpenMeteoWeatherService` |
| `DomainEventEmitter` | `SpringDomainEventEmitter` (journal et événements Spring) |

Les dépendances sont injectées. `config/ApplicationConfig.kt` est la racine de composition : il construit les façades du domaine et les réalisations des cas d'utilisation avec les adaptateurs que Spring trouve, et les expose comme beans typés par leurs interfaces (`BrowseHikes`, `SignUpForHike`, …). Les ébauches du livrable 2 restent dans `src/test/kotlin/stubs` et servent toujours aux contrats. On remplace donc l'infrastructure sans toucher au domaine.

Les contrôleurs (`web/Controllers.kt`) reçoivent seulement des interfaces de `application.usecases`. Ils traduisent la requête HTTP en DTO de requête, appellent la commande et renvoient le DTO de résultat. Ils n'accèdent jamais aux dépôts ni aux façades. Chaque requête est une transaction (`@Transactional`), et `ApiExceptionHandler` traduit les refus du domaine en codes HTTP : 422 pour une règle métier, 403 pour un rôle insuffisant, 401 sans connexion, 409 pour un conflit de mise à jour.

| Cas d'utilisation | Point d'accès de l'API REST |
|---|---|
| Parcourir les randonnées | `GET /api/hikes?trailName=&date=&difficulty=` (public) |
| Enregistrer un randonneur | `POST /api/hikers/register` (public) |
| Se connecter / Se déconnecter | `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me` |
| S'inscrire à une randonnée | `POST /api/hikes/{id}/registrations` |
| Annuler une inscription | `GET /api/me/registrations`, `DELETE /api/registrations/{id}` |
| Mettre à jour un randonneur | `GET` et `PUT /api/me/profile`; `PUT /api/admin/hikers/{id}/membership`; `POST /api/admin/hikers/{id}/certification` |
| Créer une randonnée | `GET /api/trails`, `POST /api/hikes` |
| Annuler une randonnée | `GET /api/hikes/managed`, `POST /api/hikes/{id}/cancel` |
| Fermer une randonnée / Envoyer un rappel | planificateur; `POST /api/admin/scheduler/run`, `POST /api/admin/hikes/{id}/close`, `POST /api/admin/hikes/{id}/reminder` |
| Générer un rapport d'utilisation des sentiers | `GET /api/admin/reports/trail-usage?trailId=&from=&to=` |

### 4.2 Attributs de qualité

| Attribut de qualité (CAR-Req-01, section 2.2) | Mécanisme de l'architecture |
|---|---|
| Tout accès autre que la consultation des randonnées ouvertes exige une authentification et une autorisation. | `SecurityConfig` : seuls `GET /api/hikes`, l'enregistrement par code d'invitation et la connexion sont publics; tout le reste exige une session. Les rôles sont vérifiés deux fois. Spring Security filtre par URL (`/api/admin/**` exige `ADMINISTRATOR`, les inscriptions exigent `HIKER`). Les cas d'utilisation vérifient ensuite les règles fines du domaine (organisateur responsable, propriétaire de l'inscription, certification valide). Le frontend cache les écrans hors rôle (`roleGuard`), mais la décision reste sur le serveur. Une requête sans session reçoit 401, une requête hors rôle reçoit 403. |
| Toutes les informations sur les randonneurs sont stockées de façon sécuritaire. | Les mots de passe sont hachés avec BCrypt (sel aléatoire) par `BCryptPasswordHasher`. Le mot de passe en clair n'entre jamais dans le domaine ni dans la base. Les renseignements personnels (nom, téléphone, adresse, date de naissance, personne-ressource, tuteur) sont chiffrés en AES-256-GCM par `EncryptedStringConverter`, avec une clé tirée de la variable d'environnement `CARHMS_DATA_KEY` et jamais stockée en base. PostgreSQL exige un mot de passe et ne publie aucun port : seul le backend le joint, sur le réseau Docker `data`. La session est un témoin `HttpOnly` et `SameSite=Strict`, et l'identifiant de session change à la connexion. Un randonneur ne lit que son propre profil, et seul un administrateur lit la liste des randonneurs. |
| L'indisponibilité des services externes n'empêche pas le système de fonctionner. | Météo : `OpenMeteoWeatherService` a un délai de 3 secondes et lève `WeatherUnavailableException` en cas d'échec. `SendHikeReminderImpl` (livrable 2) l'intercepte et envoie le rappel sans avertissement. Courriel : `SmtpEmailService` journalise l'échec sans interrompre l'inscription, l'annulation ou le rappel. Sentiers de la CCN : le système lit sa réplique locale et ne dépend jamais du service de la CCN à l'exécution. Le test de bout en bout de l'intégration continue démarre le système avec `WEATHER_URL=http://meteo.invalid` et vérifie que le rappel arrive sans avertissement. |

Deux exigences fonctionnelles ont aussi orienté l'infrastructure :

- Capacité et concurrence : deux membres peuvent prendre la dernière place en même temps. `HikeRosterEntity` porte une version JPA (`@Version`, verrouillage optimiste). La seconde transaction échoue, sans état modifié, et reçoit 409 avec un message l'invitant à réessayer. Une place n'est donc jamais attribuée deux fois.
- Traçabilité du cycle de vie : l'historique `StatusChange(status, by, at)` du domaine est persisté dans `hike_status_history`. L'écran Gérer les randonnées affiche l'auteur de chaque étape : le courriel du compte, ou « Système » pour la fermeture automatique.

### 4.3 Concurrence et déploiement

Style choisi : une application monopage (client riche) Angular, qui appelle une API REST JSON.

- Le navigateur télécharge une seule fois l'application, puis n'échange que des données. L'interface reste réactive et le serveur ne produit aucune page.
- L'API REST est le contrat entre les deux tiers. Elle est simple à tester avec `curl` (test de bout en bout) et suffit à nos cas d'utilisation, qui sont des requêtes et des commandes isolées. On n'a pas besoin du MoM ni de GraphQL.
- La pile Angular/TypeScript et Kotlin/Spring Boot est une contrainte technique du cahier des charges.
- Côté serveur, Tomcat traite chaque requête dans son propre fil, à l'intérieur d'une transaction. Le planificateur s'exécute dans un fil séparé (`@Scheduled`) et passe par les mêmes cas d'utilisation. Le verrouillage optimiste règle les conflits entre ces fils.
- nginx sert les fichiers de l'application et relaie `/api` au backend. Le frontend et l'API ont ainsi la même origine : pas de CORS, et le témoin de session `SameSite=Strict` n'est jamais envoyé par un autre site. C'est pourquoi on a désactivé le jeton CSRF de Spring pour cette API JSON.

![Diagramme de déploiement](images/deploiement.png)

```mermaid
flowchart LR
    U["Navigateur<br/>(application Angular)"] -- "HTTP :4200" --> F
    subgraph Hote["Hôte Docker : docker compose up"]
        F["frontend<br/>nginx:1.27-alpine<br/>fichiers statiques + mandataire /api"]
        B["backend<br/>eclipse-temurin:21-jre<br/>Spring Boot, port 8080"]
        D[("db<br/>postgres:17-alpine<br/>volume db-data")]
        M["mail<br/>axllent/mailpit<br/>SMTP 1025, Web 8025"]
        F -- "HTTP /api (réseau web)" --> B
        B -- "JDBC (réseau data)" --> D
        B -- "SMTP (réseau data)" --> M
    end
    B -. "HTTPS, délai 3 s" .-> W["Open-Meteo<br/>(Internet)"]
```

| Conteneur | Image | Rôle | Ports publiés |
|---|---|---|---|
| `frontend` | construite depuis `frontend/Dockerfile` (Node 22 pour `ng build`, puis nginx) | Sert l'application Angular et relaie `/api` | 4200 |
| `backend` | construite depuis `Dockerfile` (Gradle et JDK 21, puis JRE 21, utilisateur non privilégié) | API REST, sécurité, persistance, planificateur | 8080 (débogage) |
| `db` | `postgres:17-alpine` | Base de données, volume persistant `db-data` | aucun |
| `mail` | `axllent/mailpit` | Serveur SMTP de démonstration et lecture des courriels | 8025 |

## 5. Conception de l'expérience utilisateur

### 5.1 Maquette filaire

L'écran principal est celui de Parcourir les randonnées. Il est public et sert aussi de point d'entrée pour s'inscrire. La maquette montre la disposition et les composants Angular. Comme au laboratoire 3, les composants enfants communiquent par `@Input` et `@Output`. Les formulaires sont pilotés par les gabarits (`ngModel`), et l'état chargé du serveur est gardé dans des signaux.

![Maquette filaire](images/wireframe.png)

La barre de navigation change selon le rôle :

- visiteur : Randonnées, Devenir randonneur, Se connecter ;
- randonneur : en plus, Mes inscriptions et Mon profil ;
- organisateur : en plus, Créer une randonnée et Gérer les randonnées ;
- administrateur : Gérer les randonnées, Randonneurs, Rapport et Planificateur.

### 5.2 Storyboards

**Se connecter.** Un lien de connexion est toujours visible. Après la connexion, l'utilisateur revient à la page qu'il demandait (paramètre `retour`, posé par `roleGuard`).

![Storyboard Se connecter](images/storyboard-connexion.png)

**Se déconnecter.** La déconnexion invalide la session sur le serveur. Le retour à la page de connexion confirme qu'elle a réussi.

![Storyboard Se déconnecter](images/storyboard-deconnexion.png)

**Créer une randonnée.** Le formulaire ne propose que des sentiers de la CCN où la randonnée est permise, avec leur saison et leur difficulté. Les règles (certification, saison, date limite) restent vérifiées par le domaine, dont le message s'affiche tel quel.

![Storyboard Créer une randonnée](images/storyboard-creer-randonnee.png)

**S'inscrire à une randonnée.** Les randonnées du niveau du membre sont mises en évidence, et le bouton est désactivé au-delà de son niveau. Quand la randonnée est complète, le bouton devient « Rejoindre la liste d'attente ».

![Storyboard S'inscrire à une randonnée](images/storyboard-inscription.png)

## 6. Déclaration relative à l'IA générative

Suivant les lignes directrices de llm-guidelines.org [7], on déclare l'utilisation suivante.

| Élément | Détail |
|---|---|
| Outil | Claude (Anthropic), modèle Claude Opus 5.5, dans l'application claude.ai en mode agent (avec accès à un terminal, à GitHub et au navigateur), le 13 décembre 2026. |
| Parties concernées | Code de l'infrastructure (`src/main/kotlin/infrastructure`), consultations ajoutées à la couche application (section 3.1), frontend Angular (`frontend/`), `Dockerfile`, `docker-compose.yml`, `README.md`, workflow `ci.yml` et `scripts/smoke-test.sh`, catalogue `ncc-trails.csv`, maquette, storyboards et diagrammes (`docs/images`), première version de ce rapport. |
| Tâches | L'outil a lu l'énoncé, les exigences et le code des livrables 1 et 2, proposé l'architecture de l'infrastructure, écrit le code et les tests, généré les figures et rédigé le rapport. Le domaine et les contrats du livrable 2 ont été repris sans changement de règle. |
| Vérification | L'intégration continue (GitHub Actions) exécute à chaque poussée : les 18 scénarios des contrats (`./gradlew test`); la compilation du backend et de l'interface (`ng build`); `docker compose up` avec le service météo injoignable, suivi d'un test de bout en bout qui passe par l'API tous les cas d'utilisation, les refus d'accès, la liste d'attente, le planificateur et le rappel sans avertissement météo. _[À compléter par l'équipe : relecture du code et du rapport, essais manuels dans le navigateur, corrections faites.]_ |

## 7. Démonstration

Vidéo de démonstration (environ 10 minutes) : _[lien à ajouter]_

Plan suggéré pour la vidéo :

1. `docker compose up --build`, puis l'application et Mailpit.
2. Parcourir et filtrer les randonnées en visiteur.
3. Enregistrer un randonneur avec un code d'invitation (et le cas d'un mineur avec tuteur).
4. Se connecter, s'inscrire, voir la liste d'attente, annuler et voir la promotion du premier en attente, avec les courriels dans Mailpit.
5. Mettre à jour son profil, puis en administrateur l'adhésion et la certification d'organisateur.
6. Créer une randonnée en organisateur (un refus et un succès), puis l'annuler avec un motif.
7. Fermer et rappeler avec le planificateur (horloge avancée), puis le rapport d'utilisation des sentiers.
8. Service météo injoignable (`WEATHER_URL=http://meteo.invalid`) : le rappel part sans avertissement.
9. Se déconnecter.

## 8. Références

1. K. Kalala, Système de gestion des événements de randonnée du Cairn (CAR-HMS), Document des exigences initiales (CAR-Req-01), SEG 3102/3502, Université d'Ottawa, automne 2026.
2. K. Kalala, SEG 3502, Projet de l'automne 2026, Livrable 3 : Infrastructure et système complet, Université d'Ottawa, 2026.
3. T. Rémillard et J. Guetchom, Livrable 2 : Domaine, <https://github.com/TRemillardUO/SEG3502-livrable-2>, 2026.
4. SEG3102-Fall2026, Exemple de système d'enchères (infrastructure, persistance et sécurité), <https://github.com/SEG3102-Fall2026/auction-system-spring-mvc>.
5. S. Somé, SEG 3502, Laboratoire 3 : Angular – Composants, Université d'Ottawa.
6. Commission de la capitale nationale, Sentiers et sentiers polyvalents de la CCN (données ouvertes), <https://ncc-hub-ncc-ccn.hub.arcgis.com/datasets/c0b7abc0c9a74a0285807ea257ae4e00_1/about>.
7. LLM Guidelines, Declare usage, <https://llm-guidelines.org/guidelines/declare-usage/>.
8. Spring, documentation de Spring Boot, Spring Security et Spring Data JPA, <https://docs.spring.io/>.
9. Angular, documentation, <https://angular.dev/>.
10. Open-Meteo, Weather Forecast API, <https://open-meteo.com/en/docs>.
11. Docker, documentation de Docker Compose, <https://docs.docker.com/compose/>.
12. Mailpit, <https://mailpit.axllent.org/>.
13. Mermaid, documentation, <https://mermaid.js.org/>.
