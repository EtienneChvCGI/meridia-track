# Spécification technique - Workflow Scrum multi-agents MéridiaTrack

## 1. Objectif

Simuler une équipe Scrum complète composée de cinq agents spécialisés qui font évoluer l'application MéridiaTrack sprint après sprint.

L'objectif est de confier aux agents la gestion du backlog, la planification, le développement, les tests et le contrôle qualité, tout en conservant des points de validation humaine.

Le workflow doit permettre de :
- Construire et prioriser un Product Backlog.
- Organiser des sprints avec des objectifs clairement définis.
- Décomposer les User Stories en tâches techniques.
- Développer les fonctionnalités de l'application.
- Vérifier les critères d'acceptation et la qualité du code.
- Produire les comptes rendus des cérémonies Scrum.
- Capitaliser sur les rétrospectives pour améliorer les sprints suivants.

Deux sprints sont prévus pour réaliser le MVP de MéridiaTrack.

## 2. Agents

| Agent | Rôle | Entrée | Livrable | Outils autorisés | MCP |
|---|---|---|---|---|---|
| product-owner | Définir les besoins fonctionnels, rédiger les User Stories et prioriser le backlog | Besoins métier MéridiaTrack + fonctionnalités attendues | `backlog/product-backlog.json`, User Stories avec critères d'acceptation et priorités | Read, Write, Grep, Glob | backlog-mcp |
| scrum-master | Organiser les cérémonies Scrum, préparer les sprints, suivre l'avancement et identifier les blocages | Product Backlog + état du sprint | `sprint/<sprint-id>/sprint-backlog.md`, comptes rendus Daily, Review et Rétrospective | Read, Write, Grep, Glob | backlog-mcp |
| dev-api | Développer les endpoints REST et les règles métier de MéridiaTrack | User Stories validées + tâches du sprint | Code Java compilé, endpoints REST et liste des fichiers modifiés | Read, Grep, Glob, Edit, Write, Bash | aucun |
| dev-tests | Écrire et exécuter les tests unitaires et vérifier les critères d'acceptation | User Stories + critères d'acceptation + code développé | Tests JUnit 5, résultat de `mvn clean test`, tableau des critères couverts | Read, Grep, Glob, Edit, Write, Bash | aucun |
| dev-qualite | Relire le code, identifier les problèmes, effectuer les refactorings nécessaires et documenter | Code développé + résultats des tests | Rapport de revue, code refactorisé si nécessaire, documentation technique | Read, Edit, Grep, Glob | aucun |

### Règles communes

- product-owner est responsable du contenu fonctionnel du backlog. Il ne développe pas le code.
- scrum-master organise le travail et suit l'avancement. Il ne développe pas les fonctionnalités.
- dev-api est responsable du code de production. Il ne modifie pas les tests.
- dev-tests est responsable des tests. Il ne modifie pas la logique métier de production.
- dev-qualite intervient après le développement et les tests. Il peut refactoriser le code, mais ne modifie pas les règles métier sans validation.
- Aucun agent ne valide seul son propre travail.
- Les agents ne doivent pas modifier le périmètre d'une User Story sans accord du product-owner et, si nécessaire, validation humaine.

## 3. Orchestration

Le workflow est organisé autour de quatre commandes slash :

- `/sprint-planning` : préparation et validation du sprint.
- `/daily` : suivi quotidien de l'avancement.
- `/sprint-review` : vérification et présentation des fonctionnalités réalisées.
- `/retro` : bilan du sprint et définition des actions d'amélioration.

La conversation principale joue le rôle d'orchestrateur : elle délègue les différentes étapes aux sous-agents et contrôle le respect du workflow.

### 3.1 Initialisation du Product Backlog

- Le product-owner analyse les besoins fonctionnels de MéridiaTrack.
- Il identifie les fonctionnalités du MVP.
- Il rédige entre 8 et 12 User Stories.
- Chaque User Story contient :
  - Un identifiant unique (US-01, US-02...).
  - Un titre.
  - Une description au format « En tant que..., je souhaite..., afin de... ».
  - Des critères d'acceptation vérifiables.
  - Une priorité.
  - Une estimation de complexité indicative.
- Les User Stories sont enregistrées dans `backlog/product-backlog.json`.
- Le product-owner présente le backlog à l'utilisateur pour validation.

### 3.2 Sprint Planning - `/sprint-planning`

- Le product-owner propose les User Stories prioritaires à intégrer au sprint.
- Le scrum-master analyse leur complexité et les dépendances techniques.
- Le scrum-master décompose les User Stories en tâches techniques.
- Chaque tâche possède un identifiant, une description, un agent responsable et un statut.
- Le scrum-master définit un objectif de sprint.
- Le Sprint Backlog est enregistré dans `sprint/<sprint-id>/sprint-backlog.md`.

**Validation humaine obligatoire :** l'utilisateur vérifie l'objectif du sprint, les User Stories sélectionnées et les tâches proposées. Aucun développement ne commence avant son accord explicite.

### 3.3 Développement et suivi - `/daily`

Après validation du Sprint Planning :

- dev-api réalise les tâches de développement.
- dev-tests prépare et exécute les tests unitaires.
- dev-qualite intervient pour analyser le code et identifier les améliorations.
- Le scrum-master interroge les agents sur leur avancement.
- Chaque agent indique :
  - Les tâches terminées.
  - Les tâches en cours.
  - Les prochaines tâches.
  - Les éventuels blocages.
- Le scrum-master met à jour les statuts des tâches et les User Stories dans le backlog.
- Un compte rendu est ajouté dans `sprint/<sprint-id>/daily-log.md`.

Les statuts possibles sont : `TODO`, `IN_PROGRESS`, `IN_REVIEW`, `DONE`, `BLOCKED`.

Le Daily ne doit pas provoquer une réécriture systématique du travail déjà réalisé. Il sert à actualiser l'état réel du sprint et à traiter les blocages.

### 3.4 Contrôle qualité

Après chaque modification du code :

- Un hook déclenche une compilation automatique.
- En cas d'erreur, le hook retourne un code de sortie 2 pour signaler le problème à Claude.
- dev-api corrige les erreurs de compilation.
- dev-tests exécute les tests unitaires.
- dev-qualite analyse les modifications et effectue les refactorings nécessaires.
- En cas d'échec des tests, les anomalies sont transmises à dev-api.
- Après deux cycles de correction sans succès, l'orchestrateur arrête la boucle et demande une décision humaine.

### 3.5 Sprint Review - `/sprint-review`

À la fin du sprint :

- Le scrum-master récupère les User Stories terminées.
- dev-api présente les fonctionnalités développées.
- dev-tests présente les résultats des tests et la couverture des critères d'acceptation.
- dev-qualite présente les résultats de sa revue et les éventuels problèmes restants.
- Le scrum-master compare les résultats avec l'objectif initial du sprint.
- Les User Stories non terminées restent dans le Product Backlog.
- Un compte rendu est généré dans `sprint/<sprint-id>/sprint-review.md`.

**Validation humaine obligatoire :** l'utilisateur vérifie les fonctionnalités livrées, les résultats des tests et les anomalies restantes avant de considérer le sprint comme validé.

Aucun commit, push ou déploiement ne doit être effectué sans autorisation explicite.

### 3.6 Rétrospective - `/retro`

- Le scrum-master analyse le déroulement du sprint.
- Il collecte les retours des différents agents.
- Il identifie les points positifs.
- Il identifie les difficultés rencontrées.
- Il propose des actions d'amélioration concrètes et mesurables.
- Il rédige le compte rendu dans `sprint/<sprint-id>/retrospective.md`.

Le compte rendu contient trois parties :
- Ce qui a bien fonctionné.
- Ce qui doit être amélioré.
- Les actions concrètes à mettre en œuvre lors du prochain sprint.

Les actions retenues sont prises en compte lors du Sprint Planning suivant.

## 4. Serveur MCP

### backlog-mcp

Un serveur MCP personnalisé est développé pour permettre aux agents de manipuler le Product Backlog et les informations des sprints.

Le stockage repose initialement sur un fichier JSON. Une évolution vers SQLite reste possible.

Les outils exposés sont :

| Outil MCP | Description | Agents autorisés |
|---|---|---|
| `list_stories` | Lister les User Stories et leurs informations | Tous les agents |
| `create_story` | Créer une nouvelle User Story | product-owner |
| `update_story_status` | Modifier le statut d'une User Story | scrum-master |
| `sprint_summary` | Obtenir un résumé de l'avancement du sprint | scrum-master, product-owner |

### Règles de sécurité MCP

- Chaque agent dispose uniquement des outils MCP nécessaires à son rôle.
- Les paramètres reçus par les outils sont systématiquement validés.
- Les identifiants des User Stories doivent être uniques.
- Les statuts doivent appartenir à la liste des statuts autorisés.
- Une User Story terminée ne peut pas être déclarée `DONE` sans vérification des critères d'acceptation.
- Les outils MCP ne doivent pas exposer de secrets ni de données personnelles réelles.
- Toute écriture sur un système externe nécessite une validation humaine préalable.

Le serveur MCP ne doit pas permettre aux agents de contourner les règles de validation du workflow.

## 5. Hooks

Deux hooks sont configurés dans Claude Code.

### Hook 1 - Contrôle automatique de compilation

- Type : `PostToolUse`.
- Déclenchement : après chaque utilisation de `Edit` ou `Write` sur un fichier Java.
- Action : exécuter `mvn -q compile`.
- En cas de succès : laisser le workflow continuer.
- En cas d'échec : retourner le code de sortie 2 pour signaler l'erreur à Claude.

Les tests complets sont exécutés avant la Sprint Review.

### Hook 2 - Protection des actions sensibles

- Type : `PreToolUse`.
- Déclenchement : avant une commande Bash sensible.
- Actions surveillées : `git commit`, `git push`, suppression de fichiers et opérations de publication.
- Action : bloquer les opérations non autorisées.
- Une validation humaine explicite est nécessaire avant toute opération sensible.

Les hooks constituent une protection supplémentaire et ne remplacent pas les permissions des agents.

## 6. Conventions de développement

- Le langage utilisé est Java 17 ou supérieur.
- Le framework est Spring Boot 4.2.1 (initialement Spring Boot 3 ; changement validé par l'utilisateur le 2026-12-18).
- Le stockage repose sur H2.
- Les tests utilisent JUnit 5 et Mockito.
- Le projet utilise Maven.
- L'architecture applicative suit une séparation Controller / Service / Repository.
- Le code doit respecter les conventions définies dans `CLAUDE.md`.
- Les règles métier sont implémentées dans la couche Service.
- Les contrôleurs REST ne contiennent pas de logique métier.
- Chaque fonctionnalité doit disposer de tests unitaires adaptés.
- Toute nouvelle dépendance nécessite une validation humaine.
- Les données utilisées sont exclusivement fictives.
- Les calculs dépendant de la date ou de l'heure utilisent une horloge injectée (`java.time.Clock`) afin de garantir des tests déterministes.

## 7. Organisation des sprints

### Sprint 1 - Gestion et suivi des colis

Objectif : permettre la création des colis et le suivi de leur cycle de vie.

User Stories prévues :

- US-01 : Créer un colis.
- US-02 : Générer un numéro de suivi.
- US-03 : Consulter les informations d'un colis.
- US-04 : Consulter l'historique de suivi.
- US-05 : Modifier le statut d'un colis.
- US-06 : Refuser les transitions de statuts interdites.

Livrables :
- API REST de gestion des colis.
- Gestion du cycle de vie des colis.
- Historique des événements de suivi.
- Tests unitaires.
- Compte rendu de Sprint Review.
- Compte rendu de rétrospective.

### Sprint 2 - Gestion des tournées et indicateurs

Objectif : permettre l'organisation des livraisons et le suivi des performances.

User Stories prévues :

- US-07 : Créer un livreur.
- US-08 : Créer une tournée.
- US-09 : Affecter des colis à une tournée.
- US-10 : Vérifier la capacité en poids du livreur.
- US-11 : Identifier les colis en retard.
- US-12 : Calculer les indicateurs de performance.

Livrables :
- API REST de gestion des livreurs et des tournées.
- Contrôle de la capacité en poids.
- Détection des colis en retard.
- Calcul des indicateurs de performance.
- Tests unitaires.
- Compte rendu de Sprint Review.
- Compte rendu de rétrospective.

## 8. Critères de réussite du workflow

Le projet est considéré comme réussi si :

- Les cinq agents sont configurés avec des rôles et des permissions distincts.
- Le Product Backlog contient entre 8 et 12 User Stories documentées et priorisées.
- Les quatre commandes slash sont fonctionnelles.
- Les deux sprints sont planifiés et documentés.
- Les validations humaines sont respectées avant le développement et avant toute livraison.
- Le serveur MCP backlog-mcp est opérationnel et utilisé par les agents.
- Les hooks automatiques fonctionnent et signalent les erreurs.
- Chaque User Story terminée respecte ses critères d'acceptation.
- Les tests unitaires passent avec `mvn clean test`.
- Les revues de qualité sont réalisées avant la Sprint Review.
- Les comptes rendus de Daily, Sprint Review et Rétrospective sont disponibles.
- Aucune action sensible n'est exécutée sans validation humaine.
- Le code livré respecte les conventions définies dans `CLAUDE.md`.
