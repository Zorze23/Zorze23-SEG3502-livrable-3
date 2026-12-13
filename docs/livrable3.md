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

## 1. Résumé

Ce document justifie l'infrastructure qui complète CAR-HMS (interface Angular, API REST, persistance PostgreSQL, sécurité, services externes, planificateur, Docker Compose) autour du domaine et de la couche application du livrable 2. Il s'adresse aux correcteurs de SEG 3502 et à l'équipe qui maintiendra le système.

## 2. Description de l'équipe et des rôles

| Membre | Tâches pour ce livrable | Part | Heures |
|---|---|---|---|
| Tristan Rémillard | *[à compléter]* | *[à compléter]* | *[à compléter]* |
| Jorge Guetchom | Infrastructure Spring Boot, frontend Angular, Docker Compose, tests de bout en bout, diagrammes et rapport | *[à compléter]* | *[à compléter]* |

## 3. Hypothèses

Modifications du domaine et de la couche application (aucune règle ni contrat modifié; les 18 scénarios passent toujours) :

- Lectures ajoutées aux façades : `allHikers`, `allHikes`, `dueForClosing`, `dueForReminder`, `hikingTrails`, `findRoster`, et `HikerRepository.findAll` (ébauche de test mise à jour). Elles servent aux formulaires et au planificateur.
- Nouvelles interfaces : `GenerateTrailUsageReport` (cas absent du livrable 1), `RunScheduledTasks` (fermeture et rappels), et les consultations `ListTrails`, `ViewHikers` et `ManageHikes`, pour que les contrôleurs n'accèdent jamais aux dépôts.

Hypothèses de l'infrastructure :

- Se connecter et Se déconnecter sont réalisés par Spring Security, sans interface dans la couche application (comme au livrable 1).
- La gestion des adhésions étant hors portée, le compte administrateur et les codes d'invitation sont créés au premier démarrage.
- Les sentiers viennent d'une réplique locale de 16 sentiers des données ouvertes de la CCN (coordonnées approximatives), rechargée au démarrage.
- La météo vient d'Open-Meteo : un avertissement est ajouté si de la pluie ou de la neige est prévue. Les courriels passent par SMTP (Mailpit).
- Le planificateur s'exécute chaque minute. En mode démonstration, un administrateur peut avancer l'horloge pour déclencher la fermeture et les rappels sans attendre.
- La fonctionnalité bonus (carte) n'est pas réalisée.

## 4. Justification architecturale

Le code suit l'architecture propre. `domain` et `application` sont du Kotlin pur, sans Spring. L'infrastructure réalise leurs ports (dépôts JPA, `Session`, `PasswordHasher`, `EmailService`, `WeatherService`), et `ApplicationConfig` les injecte dans les cas d'utilisation. Les contrôleurs REST appellent seulement les commandes de la couche application. Les figures sont écrites en Mermaid (sources dans `docs/diagrams`).

![Architecture propre de CAR-HMS](images/mermaid-architecture.png)

### 4.1 Attributs de qualité

| Attribut de qualité | Mécanisme |
|---|---|
| Authentification et autorisation | Spring Security : seule la consultation des randonnées (et l'enregistrement par code) est publique. Rôles vérifiés par URL (`/api/admin/**` exige ADMINISTRATOR), puis par le domaine (organisateur responsable, propriétaire de l'inscription). Réponses 401 sans session, 403 hors rôle. |
| Confidentialité des informations des randonneurs | Mots de passe hachés avec BCrypt. Renseignements personnels chiffrés en AES-256-GCM avec une clé fournie par l'environnement. PostgreSQL sans port publié. Session en témoin HttpOnly, SameSite=Strict. |
| Indisponibilité des services externes | Météo : délai de 3 s, puis rappel envoyé sans avertissement. Courriel : échec journalisé sans bloquer le cas d'utilisation. Sentiers : réplique locale, aucune dépendance à la CCN à l'exécution. Testé en CI avec un service météo injoignable. |

### 4.2 Concurrence et déploiement

Style : application monopage (client riche) Angular qui appelle une API REST JSON. Le navigateur charge l'application une fois puis n'échange que des données, et l'API REST suffit à nos commandes isolées. Côté serveur, chaque requête est une transaction dans son propre fil, et le verrouillage optimiste empêche d'attribuer deux fois la dernière place. nginx sert l'application et relaie `/api`, donc le frontend et l'API partagent la même origine.

![Diagramme de déploiement](images/mermaid-deploiement.png)

## 5. Conception de l'expérience utilisateur

### 5.1 Maquette filaire

Écran principal (Parcourir les randonnées) et ses composants Angular, qui communiquent par `@Input` et `@Output` comme au laboratoire 3.

![Maquette filaire](images/mermaid-wireframe.png)

### 5.2 Storyboards

![Storyboard Se connecter](images/mermaid-storyboard-connexion.png)

![Storyboard Se déconnecter](images/mermaid-storyboard-deconnexion.png)

![Storyboard Créer une randonnée](images/mermaid-storyboard-creer-randonnee.png)

![Storyboard S'inscrire à une randonnée](images/mermaid-storyboard-inscription.png)

## 6. Déclaration relative à l'IA générative

| Élément | Détail |
|---|---|
| Outil | Claude (Anthropic), modèle Claude Opus 5.5, application claude.ai en mode agent, 13 décembre 2026. |
| Parties concernées | Infrastructure (`src/main/kotlin/infrastructure`), ajouts de la couche application, frontend Angular, Docker Compose, README, CI, sources Mermaid et première version de ce rapport. |
| Tâches | Lecture de l'énoncé et des livrables précédents, conception de l'infrastructure, écriture du code, des tests, des diagrammes et du rapport. |
| Vérification | GitHub Actions à chaque poussée : 18 contrats Cucumber, compilation, puis `docker compose up` avec la météo injoignable et un test de bout en bout de tous les cas d'utilisation (API et navigateur). *[À compléter par l'équipe : relecture et essais manuels.]* |

## 7. Démonstration

Vidéo de démonstration : *[lien à ajouter]*

## 8. Références

1. K. Kalala, CAR-HMS, Document des exigences initiales (CAR-Req-01), Université d'Ottawa, 2026.
2. K. Kalala, SEG 3502, Livrable 3 : Infrastructure et système complet, Université d'Ottawa, 2026.
3. T. Rémillard et J. Guetchom, Livrable 2 : Domaine, <https://github.com/TRemillardUO/SEG3502-livrable-2>.
4. SEG3102-Fall2026, Système d'enchères (exemple), <https://github.com/SEG3102-Fall2026/auction-system-spring-mvc>.
5. Commission de la capitale nationale, Sentiers et sentiers polyvalents de la CCN, <https://ncc-hub-ncc-ccn.hub.arcgis.com/datasets/c0b7abc0c9a74a0285807ea257ae4e00_1/about>.
6. LLM Guidelines, Declare usage, <https://llm-guidelines.org/guidelines/declare-usage/>.
7. Documentation de Spring, Angular, Open-Meteo, Docker Compose et Mermaid : <https://docs.spring.io/>, <https://angular.dev/>, <https://open-meteo.com/en/docs>, <https://docs.docker.com/compose/>, <https://mermaid.js.org/>.
