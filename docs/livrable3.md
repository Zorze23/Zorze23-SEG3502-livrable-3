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

Ce rapport explique comment on a construit l'infrastructure de CAR-HMS pour le livrable 3 : le frontend Angular, l'API REST, la base de données PostgreSQL, la sécurité, les services externes, le planificateur et Docker Compose, par-dessus le domaine et la couche application du livrable 2. C'est pour les correcteurs du cours et pour l'équipe qui va maintenir le système.

## 2. Description de l'équipe et des rôles

| Membre | Tâches pour ce livrable | Part (%) | Heures |
|---|---|---|---|
| Tristan Rémillard | Rapport | 50 | 5 |
| Jorge Guetchom | Code | 50 | 5 |

## 3. Hypothèses

Ce qu'on a changé dans le domaine et la couche application (aucune règle ni aucun contrat changé, les 18 scénarios passent encore) :

- On a ajouté des lectures dans les façades (`allHikers`, `allHikes`, `dueForClosing`, `dueForReminder`, `hikingTrails`, `findRoster`) et `HikerRepository.findAll`. On en avait besoin pour les formulaires et le planificateur. L'ébauche de test a été mise à jour.
- On a ajouté des interfaces : `GenerateTrailUsageReport` (ce cas n'était pas dans le livrable 1), `RunScheduledTasks` (fermer les randonnées et envoyer les rappels), et `ListTrails`, `ViewHikers` et `ManageHikes` pour que les contrôleurs ne touchent jamais aux dépôts.

Nos hypothèses pour l'infrastructure :

- Se connecter et Se déconnecter sont faits avec Spring Security. Il n'y a pas d'interface pour ça dans la couche application, comme au livrable 1.
- La gestion des adhésions est hors portée, donc le compte admin et les codes d'invitation sont créés au premier démarrage.
- Les sentiers viennent d'une copie locale de 16 sentiers des données ouvertes de la CCN. Les coordonnées sont approximatives. La copie est rechargée à chaque démarrage.
- Pour la météo on utilise Open-Meteo : s'il y a de la pluie ou de la neige prévue, le rappel contient un avertissement. Les courriels passent par SMTP (Mailpit).
- Le planificateur roule chaque minute. En mode démo, l'admin peut avancer l'horloge pour tester la fermeture et les rappels sans attendre.
- On n'a pas fait le bonus (la carte).

## 4. Justification architecturale

On a suivi l'architecture propre. Le domaine et la couche application sont en Kotlin pur, sans Spring. L'infrastructure implémente leurs ports (dépôts JPA, `Session`, `PasswordHasher`, `EmailService`, `WeatherService`) et `ApplicationConfig` les injecte dans les cas d'utilisation. Les contrôleurs REST appellent juste les commandes de la couche application. Tous les diagrammes sont faits en Mermaid (les sources sont dans `docs/diagrams`).

![Architecture propre de CAR-HMS](images/mermaid-architecture.png)

### 4.1 Attributs de qualité

| Attribut de qualité | Mécanisme |
|---|---|
| Authentification et autorisation | Avec Spring Security, seulement la consultation des randonnées (et l'inscription avec un code) est publique. Les rôles sont checkés par URL (`/api/admin/**` demande ADMINISTRATOR), puis le domaine vérifie le reste (le bon organisateur, sa propre inscription, etc.). Sans session on reçoit 401, avec le mauvais rôle 403. |
| Confidentialité des informations des randonneurs | Les mots de passe sont hachés avec BCrypt. Les infos personnelles sont chiffrées en AES-256-GCM avec une clé qui vient de l'environnement. PostgreSQL n'a pas de port publié. La session est un cookie HttpOnly et SameSite=Strict. |
| Indisponibilité des services externes | Météo : si ça répond pas en 3 s, le rappel part quand même, juste sans avertissement. Courriel : si l'envoi plante, c'est écrit dans les logs et le cas d'utilisation continue. Sentiers : copie locale, donc on dépend pas de la CCN quand l'app roule. On a testé ça dans la CI avec la météo coupée. |

### 4.2 Concurrence et déploiement

On a choisi une application monopage (client riche) en Angular qui appelle une API REST en JSON. Le navigateur charge l'app une seule fois, après c'est juste des données qui passent, et REST suffit pour nos commandes. Côté serveur, chaque requête est une transaction dans son propre thread, et le verrouillage optimiste empêche que deux personnes prennent la dernière place. nginx sert l'app et redirige `/api` vers le backend, donc le frontend et l'API sont sur la même origine.

![Diagramme de déploiement](images/mermaid-deploiement.png)

## 5. Conception de l'expérience utilisateur

### 5.1 Maquette filaire

C'est l'écran principal (Parcourir les randonnées) avec ses composants Angular. Ils se parlent avec `@Input` et `@Output` comme au lab 3.

![Maquette filaire](images/mermaid-wireframe.png)

### 5.2 Storyboards

![Storyboard Se connecter](images/mermaid-storyboard-connexion.png)

![Storyboard Se déconnecter](images/mermaid-storyboard-deconnexion.png)

![Storyboard Créer une randonnée](images/mermaid-storyboard-creer-randonnee.png)

![Storyboard S'inscrire à une randonnée](images/mermaid-storyboard-inscription.png)

## 6. Déclaration relative à l'IA générative

| Élément | Détail |
|---|---|
| Outil | Claude (Anthropic), modèle Claude Opus 5.5, dans claude.ai en mode agent, 13 décembre 2026. |
| Parties concernées | Le code de l'infrastructure (`src/main/kotlin/infrastructure`), les ajouts dans la couche application, le frontend Angular, Docker Compose, le README, la CI et les tests de bout en bout, les sources Mermaid, et le premier brouillon du rapport. |
| Tâches | Lire l'énoncé et nos livrables 1 et 2, puis écrire le code et les tests. Aider à debug et fixer le code quand il marchait pas. Générer les diagrammes en Mermaid, avec plusieurs allers-retours pour les ajuster. Écrire le brouillon du rapport, le réécrire dans un style plus simple et vérifier son format. |
| Vérification | On a check les changements apportés par l'IA à chaque fois, que ce soit sur les boards ou le code. En plus, GitHub Actions roule à chaque push : les 18 contrats Cucumber, le build, puis docker compose up avec la météo coupée et un test de bout en bout de tous les cas d'utilisation. |

## 7. Démonstration

Vidéo de démo : *[lien à ajouter]*

## 8. Références


1. K. Kalala, CAR-HMS, Document des exigences initiales (CAR-Req-01), Université d'Ottawa, 2026.
2. K. Kalala, SEG 3502, Livrable 3 : Infrastructure et système complet, Université d'Ottawa, 2026.
3. T. Rémillard et J. Guetchom, Livrable 2 : Domaine, <https://github.com/TRemillardUO/SEG3502-livrable-2>.
4. SEG3102-Fall2026, Système d'enchères (exemple), <https://github.com/SEG3102-Fall2026/auction-system-spring-mvc>.
5. Commission de la capitale nationale, Sentiers et sentiers polyvalents de la CCN, <https://ncc-hub-ncc-ccn.hub.arcgis.com/datasets/c0b7abc0c9a74a0285807ea257ae4e00_1/about>.
6. LLM Guidelines, Declare usage, <https://llm-guidelines.org/guidelines/declare-usage/>.
7. Documentation de Spring, Angular, Open-Meteo, Docker Compose et Mermaid : <https://docs.spring.io/>, <https://angular.dev/>, <https://open-meteo.com/en/docs>, <https://docs.docker.com/compose/>, <https://mermaid.js.org/>.
