# Daily Log - sprint-1

Journal en ajout seul : chaque Daily est ajouté en fin de fichier, les entrées précédentes ne sont jamais réécrites.

---

## Daily n° 1 - 2026-12-18

Animation : scrum-master. Comptes rendus des agents relayés par l'orchestrateur.

### dev-api

- **Terminées** : T-00-1 (socle : pom Spring Boot 4.2.1 avec web, data-jpa, validation, H2 et les modules de test webmvc-test et data-jpa-test ; Spring AI retiré ; renommage `com.meridiatrack` / `meridia-track` ; bean `Clock` ; `GlobalExceptionHandler` au format `ApiError`), T-01-1, T-02-1, T-01-2, T-01-3, T-01-4, T-03-1, T-03-2.
  - Endpoints livrés : `POST /api/parcels` (201, 400, 500) et `GET /api/parcels/{trackingNumber}` (200, 400, 404).
  - L'ancienne classe `com.example.taskmcpapp` a été supprimée après confirmation de l'utilisateur.
- **En cours** : aucune.
- **Prochaines** : lot 3 (T-05-1 à T-05-4), puis T-06-1, T-04-1 et T-04-2.
- **Blocages** : aucun.

### dev-tests

- **Terminées** : T-00-2 (test migré vers `com.meridiatrack.MeridiaTrackApplicationTests`, ancien test supprimé), T-01-5 (5/5 critères de US-01), T-02-2 (critères 1, 2, 3 et 5 de US-02), T-03-3 (4/4 critères de US-03).
  - Après la revue : 2 cas `null` ajoutés (US-01 C3) et contrôle de la factorisation faite par dev-qualite (nombre de cas inchangé).
  - `mvn clean test` : 81 tests, 0 échec, 0 erreur, 0 ignoré. Passage précédent vérifié indépendamment par l'orchestrateur (79 tests, 0 échec).
  - Aucune anomalie transmise à dev-api : 0 cycle de correction.
- **En cours** : aucune.
- **Prochaines** : T-05-5, T-06-2, T-04-3, T-02-3 (US-02 C4, en attente de US-05), puis T-FIN-1.
- **Blocages** : aucun. T-02-3 attend T-05-4 (dépendance prévue, pas un blocage).

### dev-qualite

- **Terminées** : T-QA-1, aucun point bloquant.
  - 4 refactorings sans changement de comportement (`GlobalExceptionHandler`, `ParcelService`, `ParcelController`, `ParcelControllerTest`), validés ensuite par les 81 tests.
  - 4 points à arbitrer par l'utilisateur, (a) à (d), détaillés plus bas.
  - Points de suivi : `BusinessRuleViolationException` doit être utilisée par US-06 (à vérifier en T-QA-2) ; US-02 C4 reste à couvrir avec US-05.
- **En cours** : aucune.
- **Prochaines** : T-QA-2 (après T-04-3, T-05-5 et T-06-2).
- **Blocages** : aucun.

### Statuts mis à jour

Tâches (`sprint/sprint-1/sprint-backlog.md`) :

| Statut | Tâches |
|---|---|
| DONE (13) | T-00-1, T-00-2, T-01-1, T-01-2, T-01-3, T-01-4, T-01-5, T-02-1, T-02-2, T-03-1, T-03-2, T-03-3, T-QA-1 |
| TODO (13) | T-02-3, T-05-1, T-05-2, T-05-3, T-05-4, T-05-5, T-06-1, T-06-2, T-04-1, T-04-2, T-04-3, T-QA-2, T-FIN-1 |

User Stories (`backlog/product-backlog.json`) :

| US | Ancien statut | Nouveau statut | Raison |
|---|---|---|---|
| US-01 | TODO | IN_REVIEW | 5/5 critères couverts, tests au vert, revue T-QA-1 faite. Pas encore `DONE` : arbitrage (a) en attente et passage en `DONE` prévu via `update_story_status` avec preuve, à T-FIN-1. |
| US-02 | TODO | IN_PROGRESS | Critères 1, 2, 3 et 5 couverts ; critère 4 en attente de US-05 (T-02-3). |
| US-03 | TODO | IN_REVIEW | 4/4 critères couverts, tests au vert, revue T-QA-1 faite. Passage en `DONE` prévu à T-FIN-1. |
| US-04, US-05, US-06 | TODO | TODO | Non démarrées. |

Note de traçabilité : le serveur `backlog-mcp` n'étant pas connecté dans cette session, `update_story_status` était indisponible. Les 3 statuts ont été modifiés à la main dans `backlog/product-backlog.json`, sur consigne de l'orchestrateur : seuls le champ `status` et une entrée `history` (2026-12-18T16:00:00+01:00, « Daily 1 - ... ») ont changé. Aucun passage en `DONE` n'a été fait à la main ; les passages en `DONE` passeront par le serveur.

### Indicateurs

- Tâches : **13 / 26 terminées** (50 %).
- Tests : **81 tests au vert** (0 échec, 0 erreur, 0 ignoré).
- Cycles de correction : **0**.
- User Stories : 0 `DONE`, 2 `IN_REVIEW`, 1 `IN_PROGRESS`, 3 `TODO` (7 points sur 18 en `IN_REVIEW`).

### Décisions attendues de l'utilisateur

| N° | Gravité | Sujet | Options | Impact |
|---|---|---|---|---|
| (a) | MAJEUR | `@Digits(integer=2, fraction=2)` sur `weightKg` produit le message « au plus 2 décimales » pour un poids de 120 : le critère 2 de US-01 est respecté (400, champ `weightKg`), mais le message est trompeur. | Proposition de dev-qualite : contrainte maison `@MaxDecimals(2)`. Autre option : accepter le message actuel. | Bloque le passage en `DONE` de US-01 tant que non tranché. Si correction : nouvelle tâche dev-api + tests, pas de changement de périmètre. |
| (b) | MAJEUR | `RandomTrackingNumberGeneratorTest.generate_thousandNumbers_allDistinct` n'est pas déterministe (risque d'échec d'environ 5e-5). | A : supprimer le test ; B : `Random` avec graine injectée ; C : accepter le risque. | Touche la couverture du critère 2 de US-02. Avec l'option A, il faut confirmer qu'un autre test couvre « 1 000 numéros distincts ». |
| (c) | MINEUR | Fuseau de l'horloge : `systemDefaultZone` ou `Europe/Paris`. | `systemDefaultZone` (actuel) ou `Europe/Paris`. | Sans impact sur les critères actuels ; utile pour les calculs de date (US-11, US-12 au sprint-2). |
| (d) | MINEUR | Gestionnaire d'erreurs générique pour garder le format `ApiError` sur les erreurs 405, 415 et 500 imprévues. | Ajouter ou non. | Homogénéité des erreurs, hors critères d'acceptation. |

### Actions sur les blocages et points de suivi

- Aucun blocage ouvert.
- Arbitrages (a) à (d) remontés à l'utilisateur ; les corrections éventuelles seront planifiées comme tâches complémentaires après sa décision. En attendant, dev-api poursuit le lot 3 (sans lien avec (a) à (d)).
- T-QA-2 : vérifier l'usage de `BusinessRuleViolationException` par US-06.
- Écart de décompte à surveiller : le backlog compte 6 critères pour US-05 et 5 pour US-04 (reformulation n° 5), alors que les descriptions de T-05-5 et T-04-3 en mentionnent 5 et 4. dev-tests doit couvrir les critères du backlog à jour.

---

## Daily n° 2 - 2026-12-18 (fin de sprint)

Animation : scrum-master. Comptes rendus des agents relayés par l'orchestrateur.

### dev-api

- **Terminées** : T-05-1, T-05-2, T-05-3, T-05-4, T-06-1, T-04-1, T-04-2.
  - Table des transitions définie dans `ParcelStatus.ALLOWED_TRANSITIONS` (source unique).
  - Endpoints livrés : `PATCH /api/parcels/{trackingNumber}/status` (200, 400, 404, 409 « Transition interdite : X -> Y ») et `GET /api/parcels/{trackingNumber}/history` (200, 400, 404).
  - Décisions (a) à (d) de l'utilisateur sur la revue T-QA-1 appliquées (voir plus bas).
- **En cours** : aucune.
- **Prochaines** : aucune tâche restante dans le sprint-1 ; présentation en Sprint Review.
- **Blocages** : aucun.

### dev-tests

- **Terminées** : T-05-5, T-06-2 (test paramétré des 49 couples : 7 acceptés, 42 refusés), T-04-3, T-02-3 (US-02 C4), tests des décisions (a) à (d), T-FIN-1.
  - T-FIN-1 : 4 tests ajoutés sur les branches non couvertes du gestionnaire générique ; `FixedClockTestConfig` passé en `Europe/Paris`, sans effet sur les résultats.
  - Matrice critère -> tests : **29/29 critères couverts** (US-01 5/5, US-02 5/5, US-03 4/4, US-04 5/5, US-05 6/6, US-06 4/4). Détail dans `sprint/sprint-1/sprint-review.md`.
  - `mvn clean test` final : **278 tests, 0 échec, 0 erreur, 0 ignoré**. Vérifié indépendamment par l'orchestrateur : 278 tests, 0 échec, aucun `@Disabled`.
  - 0 anomalie transmise à dev-api, 0 cycle de correction.
- **En cours** : aucune.
- **Prochaines** : aucune tâche restante dans le sprint-1.
- **Blocages** : aucun.

### dev-qualite

- **Terminées** : T-QA-2, aucun fichier modifié, aucun point bloquant.
  - Transitions définies à un seul endroit (reformulation n° 7) : **OK**.
  - Conformes : ordre des contrôles (400 format -> 400 corps -> 404 -> 409), absence d'effet de bord en cas de refus, transactions ; `BusinessRuleViolationException` désormais utilisée (point de suivi du Daily n° 1 soldé).
  - Problèmes restants non bloquants remontés (concurrence sur `changeStatus`, `Locale.ROOT`, refactoring du gestionnaire générique, commentaire vide accepté, duplication en test, documentation d'API) : repris dans `sprint/sprint-1/sprint-review.md`.
- **En cours** : aucune.
- **Prochaines** : aucune tâche restante dans le sprint-1.
- **Blocages** : aucun.

### Décisions de l'utilisateur appliquées (arbitrages T-QA-1)

| N° | Décision | Mise en oeuvre (dev-api) | Tests (dev-tests) |
|---|---|---|---|
| (a) | Contrainte maison à la place de `@Digits` sur `weightKg` | `@MaxDecimals(2)` | `MaxDecimalsValidatorTest`, `ParcelWeightDecimalsIntegrationTest` |
| (b) | Option B : `Random` à graine injectée | Constructeur package-private acceptant un `Random` dans `RandomTrackingNumberGenerator` (graine fixe en test) | `RandomTrackingNumberGeneratorTest#generate_thousandNumbers_allDistinct` rendu déterministe |
| (c) | Fuseau `Europe/Paris` | Bean `Clock` en `Europe/Paris` | `ParcelServiceParisZoneTest` ; `FixedClockTestConfig` en `Europe/Paris` |
| (d) | Ajouter un gestionnaire générique au format `ApiError` | 404 route inconnue, 405 avec en-tête `Allow`, 415, 409 « Conflit de données », 500 « Erreur interne du serveur ». Ajouts de dev-api : 406 sans corps, `TypeMismatch` -> 400, autres 4xx du framework -> « Requête refusée ». | Tests des branches, dont 4 ajoutés en T-FIN-1 |

Les ajouts de dev-api au-delà de la décision (d) (406 sans corps, libellés des messages) restent à valider par l'utilisateur (voir Sprint Review).

### Statuts mis à jour

Tâches (`sprint/sprint-1/sprint-backlog.md`) :

| Statut | Tâches |
|---|---|
| DONE (26) | T-00-1, T-00-2, T-01-1, T-01-2, T-01-3, T-01-4, T-01-5, T-02-1, T-02-2, T-02-3, T-03-1, T-03-2, T-03-3, T-05-1, T-05-2, T-05-3, T-05-4, T-05-5, T-06-1, T-06-2, T-04-1, T-04-2, T-04-3, T-QA-1, T-QA-2, T-FIN-1 |
| TODO, IN_PROGRESS, IN_REVIEW, BLOCKED | aucune |

User Stories (`backlog/product-backlog.json`) : passages effectués par l'orchestrateur via le serveur `backlog-mcp` (`update_story_status`, depuis `IN_REVIEW`, `criteriaVerified` égal au nombre de critères, preuve = `mvn clean test` 278 tests au vert + matrice T-FIN-1). Le scrum-master n'a pas modifié le fichier.

| US | Nouveau statut | Critères vérifiés |
|---|---|---|
| US-01 | DONE | 5/5 |
| US-02 | DONE | 5/5 |
| US-03 | DONE | 4/4 |
| US-04 | DONE | 5/5 |
| US-05 | DONE | 6/6 |
| US-06 | DONE | 4/4 |

### Indicateurs

- Tâches : **26 / 26 terminées** (100 %).
- Tests : **278 tests au vert** (0 échec, 0 erreur, 0 ignoré, aucun `@Disabled`).
- Critères d'acceptation couverts : **29 / 29**.
- Cycles de correction : **0** ; anomalies : **0**.
- User Stories : **6 / 6 `DONE`**, 18 / 18 points (`sprint_summary(sprint-1)` : 100 %).

### Actions sur les blocages et points de suivi

- Aucun blocage ouvert ; aucune tâche `BLOCKED` au cours du sprint.
- Écart de décompte du Daily n° 1 soldé : US-05 couverte à 6/6 et US-04 à 5/5.
- Problèmes restants non bloquants (concurrence sur `changeStatus`, messages du gestionnaire générique, points mineurs, documentation) transmis à la Sprint Review pour arbitrage et préparation du sprint-2.
