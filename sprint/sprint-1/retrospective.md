# Rétrospective - sprint-1 : Gestion et suivi des colis

- Date : 2026-12-18
- Animation : scrum-master. Retours de product-owner, dev-api, dev-tests et dev-qualite, et observations de l'orchestrateur, relayés par l'orchestrateur.
- Références : `sprint/sprint-1/sprint-backlog.md`, `sprint/sprint-1/daily-log.md`, `sprint/sprint-1/sprint-review.md`.

## Contexte

- Objectif du sprint **atteint** : 6/6 User Stories `DONE`, 18/18 points, 0 US reportée au Product Backlog.
- `mvn clean test` : 278 tests, 0 échec, 0 ignoré ; 29/29 critères d'acceptation couverts par au moins un test identifié.
- 0 cycle de correction, 0 tâche `BLOCKED` ; Sprint Review validée par l'utilisateur le 2026-12-18.

## 1. Ce qui a bien fonctionné

- **Critères d'acceptation précis** : les critères reformulés et validés avant le développement ont permis 0 cycle de correction (product-owner, dev-api). Les 7 reformulations sont tracées dans le sprint-backlog et la Sprint Review.
- **Livraison sans blocage** (dev-api) : décisions (a) à (d) appliquées telles que tranchées ; règle « transitions définies à un seul endroit » (`ParcelStatus.ALLOWED_TRANSITIONS`) respectée et confirmée en revue T-QA-2.
- **Preuve de couverture réutilisable** (dev-tests) : la matrice critère -> tests de T-FIN-1 a servi directement de preuve pour les passages en `DONE` ; 278 tests, dont le test paramétré des 49 couples de statuts.
- **Double vérification** : l'orchestrateur a relancé `mvn clean test` de façon indépendante (278 tests, aucun `@Disabled`).
- **Rôle de dev-qualite respecté** : la règle « je propose, je n'applique pas » a tenu ; les 4 refactorings de T-QA-1 ont été vérifiés par les tests.
- **Validations humaines toutes respectées** : Product Backlog, Sprint Planning, décisions (a) à (d), suppressions de fichiers, Sprint Review. Le hook de protection a demandé confirmation à chaque suppression.
- **Contrôle du `DONE` par le serveur** : tous les passages en `DONE` sont passés par `update_story_status` (depuis `IN_REVIEW`, avec `criteriaVerified` et une preuve), aucun à la main.
- **Aucun commit, push ou déploiement** sans autorisation.

## 2. Ce qui doit être amélioré

### 2.1 Spécification

- **7 reformulations après la validation du backlog**, qui ont décalé le nombre de critères cité par certaines tâches (T-04-3 et T-05-5 mentionnaient 4 et 5 critères au lieu de 5 et 6) : écart repéré au Daily n° 1, sans impact final, mais source de confusion (product-owner, dev-tests).
- **5 comportements hors critères tranchés en cours de sprint** : messages d'erreur, fuseau horaire, ordre des `fieldErrors`, commentaire vide, accès concurrents (product-owner).
- **Décision (d) sans libellés précis** : dev-api a dû choisir seul les libellés du gestionnaire générique, validés seulement en Sprint Review (dev-api).
- **Libellés figés dans les tests avant leur validation** (dev-tests) : risque de réécriture des tests si l'utilisateur avait refusé les libellés.

### 2.2 Outillage et configuration

- **Serveur `backlog-mcp` jamais connecté à la session** : créé en cours de session, il exigeait un redémarrage de Claude Code et l'approbation du serveur déclaré dans `.mcp.json`. Conséquences : le scrum-master et le product-owner ont édité `backlog/product-backlog.json` à la main (statuts hors `DONE`, tracés dans le daily-log) ; les passages en `DONE` ont été faits par l'orchestrateur en pilotant le serveur en stdio. Un premier essai a échoué à cause d'un BOM UTF-8 ajouté par PowerShell 5.1, corrigé sans impact sur le backlog.
- **Hook de compilation** : erreurs transitoires (faux positifs) pendant les modifications en plusieurs étapes (dev-api).
- **Aucun cadre pour `spring-boot:run`** : pas de règle sur le lancement de l'application (port, arrêt, durée) (dev-api).
- **Permissions de dev-qualite** : sans `Write`, pas de documentation possible ; sans Bash, dépendance à dev-tests pour exécuter les tests (dev-qualite).

### 2.3 Traçabilité (git)

- **Aucun commit** : le dépôt n'a aucun historique. Impossible de vérifier par diff une factorisation de tests (dev-tests) ou l'étendue d'un refactoring (dev-qualite).

### 2.4 Moment des revues

- **Revues par lots trop tardives** : le point MAJEUR de concurrence dans `changeStatus` n'a été vu qu'en T-QA-2 et a été reporté au sprint-2 (dev-qualite).
- **Non-déterminisme détecté tard** : hasard du générateur de numéros et horloge en UTC, traités seulement par les décisions (b) et (c) en revue T-QA-1 (dev-tests).

### 2.5 Orchestration

- **`/daily` et `/sprint-review` relancés pendant que des agents travaillaient** : l'orchestrateur a dû sérialiser le travail pour éviter deux builds Maven dans le même `target/`. L'utilisateur a choisi de terminer le sprint avant la review.
- **Une fin de tâche sans rapport** de dev-api (dev-api).

## 3. Actions concrètes et mesurables pour le sprint-2

Actions classées par priorité. Fusions réalisées : le commit par lot (dev-tests et dev-qualite) est regroupé en une seule action (n° 2) ; les ajustements de configuration et d'orchestration sont regroupés dans l'action n° 6.

| N° | Action | Responsable | Critère de réussite | Nécessite accord utilisateur (oui/non) |
|---|---|---|---|---|
| 1 | Remettre en service `backlog-mcp` avant le Sprint Planning du sprint-2 : redémarrer la session Claude Code, approuver le serveur déclaré dans `.mcp.json`, puis faire relire le backlog par `list_stories` et `sprint_summary(sprint-1)`. Lancer les commandes depuis un shell qui n'ajoute pas de BOM UTF-8. | Utilisateur (redémarrage et approbation), scrum-master (relecture) | `list_stories` renvoie US-01 à US-06 en `DONE` et `sprint_summary(sprint-1)` 18/18 points ; 0 édition manuelle de `backlog/product-backlog.json` pendant le sprint-2. | oui |
| 2 | Commit local de référence (sans push) à chaque fin de lot validé, en commençant par l'état final du sprint-1 ; tout refactoring de code ou de test est vérifié par `git diff` (diff fourni à dev-qualite par dev-tests ou l'orchestrateur tant que dev-qualite n'a pas Bash). | Orchestrateur (commits après accord), dev-tests et dev-qualite (vérification par diff) | 1 commit par lot validé ; 100 % des refactorings de tests et de code vérifiés par diff et cités dans le rapport. | oui |
| 3 | Passer chaque US à la grille de 5 cas limites avant sa présentation (message exact, valeurs vides, fuseau et bornes de dates, concurrence, cumul d'erreurs) : chaque cas devient un critère ou est déclaré « hors périmètre ». Critères gelés avant la décomposition ; les tâches citent les critères par identifiant (C1, C2...) et non par total. | Product-owner (grille), scrum-master (tâches par identifiant de critère) | 0 reformulation après validation du backlog ; au plus 1 décision hors critères pendant le sprint (contre 5) ; 0 écart de décompte entre tâches et backlog. | non |
| 4 | Revue de conception courte avant le code de chaque US à risque (concurrence, transactions, règles ambiguës, non-déterminisme), sous forme de tâche dédiée au Sprint Backlog ; chaque question devient un critère (via le product-owner) ou un arbitrage soumis à l'utilisateur. Libellés et messages validés avant d'être figés dans les tests. | dev-qualite (revue), scrum-master (planification de la tâche) | 0 point MAJEUR découvert en revue finale sans signalement amont ; 0 libellé modifié après son écriture dans un test. | non |
| 5 | Section « Choix non spécifiés » obligatoire dans chaque rapport de fin de tâche, soumise à l'utilisateur au Daily suivant ; aucune tâche n'est passée en `IN_REVIEW` sans rapport. | dev-api (et tout agent de développement), scrum-master (contrôle au Daily) | 0 choix découvert pour la première fois en Sprint Review ; 0 rapport manquant. | non |
| 6 | Ajustements de configuration et d'orchestration : `Write` de dev-qualite limité à `docs/` ; hook de compilation ne signalant pas les états intermédiaires d'une modification en plusieurs étapes ; cadre d'usage de `spring-boot:run` ; règle « un seul build Maven à la fois, pas de cérémonie lancée pendant un lot en cours ». | Utilisateur (accord), orchestrateur (application) | 0 faux positif du hook rapporté ; 0 build Maven concurrent ; documentation de l'API produite par dev-qualite sous `docs/` sans intermédiaire. | oui |

Note : les actions 3, 4 et 5 sont des pratiques de travail appliquées sans modifier la configuration. Si l'utilisateur souhaite les inscrire durablement dans les définitions d'agents ou de commandes, elles passent à « oui ».

## 4. Arbitrages à porter au Sprint Planning du sprint-2

Ces sujets relèvent de l'utilisateur et, pour le périmètre, du product-owner ; le scrum-master ne crée pas de User Story.

| N° | Sujet | Options ou proposition | Source |
|---|---|---|---|
| A-1 | Accès concurrents dans `changeStatus` (MAJEUR, hors critères) | `@Version` (verrouillage optimiste) avec réponse 409, ou verrou en écriture ; puis US ou critère rédigé par le product-owner. Candidat prioritaire. | Sprint Review, problème 1 |
| A-2 | Règle du commentaire vide ou composé d'espaces sur `PATCH /status` | Refus en 400, normalisation en `null`, ou conservation du comportement actuel (accepté). | Sprint Review, problème 5 |
| A-3 | `Locale.ROOT` dans `RandomTrackingNumberGenerator` | Correction dev-api avec test sous une locale non latine. | Sprint Review, problème 3 |
| A-4 | Refactoring du gestionnaire générique (`GlobalExceptionHandler`) | Passage à des `@ExceptionHandler` dédiés sans changement de comportement ; maintien ou retrait de la branche `TypeMismatch`, inaccessible par HTTP. | Sprint Review, problème 4 |
| A-5 | Documentation technique de l'API | Page sous `docs/` (endpoints, `ApiError`, transitions) par dev-qualite ; dépend de l'action n° 6. | Sprint Review, problème 7 |
| A-6 | Duplication du générateur `terminalToOtherStatus` dans deux classes de test | Factorisation par dev-tests, nombre de cas inchangé, vérifiée par diff (action n° 2). | Sprint Review, problème 6 |

Décision par défaut du problème 8 de la Sprint Review (numéro et corps invalides : seul le 400 est garanti) : à confirmer explicitement si ce n'est pas déjà fait.

---

**Actions confirmées par l'utilisateur le 2026-12-18. Elles seront reprises au Sprint Planning du sprint-2.**
