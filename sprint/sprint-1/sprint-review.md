# Sprint Review - sprint-1 : Gestion et suivi des colis

- Date : 2026-12-18 (fin du sprint-1)
- Animation : scrum-master. Comptes rendus de dev-api, dev-tests et dev-qualite relayés par l'orchestrateur.
- Références : `sprint/sprint-1/sprint-backlog.md`, `sprint/sprint-1/daily-log.md`, `backlog/product-backlog.json`.

## 1. Objectif du sprint et comparaison

> À la fin du sprint-1, un opérateur logistique peut, via l'API REST, **créer un colis** auquel le serveur attribue un **numéro de suivi unique** (`^MT[0-9]{10}$`), **le consulter**, **faire évoluer son statut** selon les 7 transitions autorisées (toutes les autres transitions étant refusées en 409) et **consulter son historique de suivi**.

**Verdict : objectif ATTEINT.**

| N° | Critère de vérification (section 1 du sprint-backlog) | Résultat | Justification |
|---|---|---|---|
| 1 | US-01 à US-06 au statut `DONE` via `update_story_status` | Atteint | Passages en `DONE` effectués par l'orchestrateur via le serveur `backlog-mcp`, acceptés depuis `IN_REVIEW` avec `criteriaVerified` égal au nombre de critères et une preuve. `sprint_summary(sprint-1)` : 6/6 DONE, 18/18 points, 100 %. |
| 2 | `mvn clean test` sans échec ni test désactivé | Atteint | 278 tests, 0 échec, 0 erreur, 0 ignoré (dev-tests, T-FIN-1) ; vérification indépendante de l'orchestrateur : 278 tests, 0 échec, aucun `@Disabled`. |
| 3 | Chaque critère couvert par au moins un test identifié | Atteint | Matrice T-FIN-1 : 29/29 critères couverts (section 5). |
| 4 | Revue dev-qualite sur tout le code du sprint, sans anomalie bloquante ouverte | Atteint | T-QA-1 (socle, US-01 à US-03) et T-QA-2 (US-04 à US-06) réalisées ; aucun point bloquant. Le problème MAJEUR de concurrence (section 7) est hors critères d'acceptation et classé non bloquant. |

Exemple de bout en bout vérifié par dev-api : création d'un colis, consultation, passage CREATED -> IN_TRANSIT, refus 409 IN_TRANSIT -> DELIVERED, historique à 2 événements.

## 2. User Stories terminées et non terminées

| US | Titre | Priorité | Points | Statut | Critères couverts |
|---|---|---|---|---|---|
| US-01 | Créer un colis | HIGH | 3 | DONE | 5/5 |
| US-02 | Générer un numéro de suivi | HIGH | 2 | DONE | 5/5 |
| US-03 | Consulter les informations d'un colis | HIGH | 2 | DONE | 4/4 |
| US-04 | Consulter l'historique de suivi | MEDIUM | 3 | DONE | 5/5 |
| US-05 | Modifier le statut d'un colis | HIGH | 5 | DONE | 6/6 |
| US-06 | Refuser les transitions de statuts interdites | HIGH | 3 | DONE | 4/4 |
| **Total** | | | **18** | **6/6 DONE** | **29/29** |

User Stories non terminées : **aucune**. Aucune US ne retourne au Product Backlog.

Tâches : 26/26 `DONE` (détail dans `sprint/sprint-1/sprint-backlog.md`, section 4).

## 3. Fonctionnalités livrées (présentation dev-api)

### 3.1 Endpoints (`/api/parcels`)

| Méthode et chemin | US | Codes de réponse |
|---|---|---|
| `POST /api/parcels` | US-01, US-02 | 201 (avec en-tête `Location`), 400, 415, 500 (échec de génération du numéro après 5 collisions) |
| `GET /api/parcels/{trackingNumber}` | US-03 | 200, 400 (format du numéro), 404 (« Colis introuvable : {trackingNumber} ») |
| `PATCH /api/parcels/{trackingNumber}/status` | US-05, US-06 | 200, 400 (format du numéro, puis corps), 404, 409 (« Transition interdite : X -> Y ») |
| `GET /api/parcels/{trackingNumber}/history` | US-04 | 200, 400, 404 |

### 3.2 Modèle et règles

- Entités `Parcel` et `TrackingEvent` ; enum `ParcelStatus` à 7 statuts (CREATED, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, DELIVERY_FAILED, RETURNED, CANCELLED), dont 3 terminaux (DELIVERED, RETURNED, CANCELLED).
- 7 transitions autorisées, définies à un seul endroit : `ParcelStatus.ALLOWED_TRANSITIONS`.
- Numéro de suivi `^MT[0-9]{10}$` généré par le serveur, unique (contrainte en base), immuable, au plus 5 tentatives en cas de collision.
- Historique trié par `occurredAt` croissant puis par ordre d'enregistrement.
- Horloge injectée (`Clock`, fuseau `Europe/Paris`).

### 3.3 Format d'erreur

`ApiError { status, error, message, path, fieldErrors }`, appliqué de façon homogène, y compris par le gestionnaire générique (décision (d)) : 404 route inconnue, 405 avec en-tête `Allow`, 415, 409 « Conflit de données », 500 « Erreur interne du serveur », `TypeMismatch` -> 400, autres 4xx du framework -> « Requête refusée » ; 406 sans corps.

## 4. Résultats des tests (dev-tests)

- `mvn clean test` final (T-FIN-1) : **278 tests, 0 échec, 0 erreur, 0 ignoré**.
- Vérification indépendante de l'orchestrateur : 278 tests, 0 échec, aucun `@Disabled`.
- Évolution : 81 tests au Daily n° 1, 278 en fin de sprint.
- Test paramétré des 49 couples de statuts : 7 acceptés, 42 refusés.
- T-FIN-1 : 4 tests ajoutés sur les branches non couvertes du gestionnaire générique ; `FixedClockTestConfig` passé en `Europe/Paris`, sans effet sur les résultats.
- Anomalies : 0. Cycles de correction : 0.

## 5. Matrice critère d'acceptation -> tests (T-FIN-1)

Cette matrice est la preuve citée lors des passages en `DONE` dans le Product Backlog. Notation : `Classe$Imbriquée#méthode` ; `#méthode` seul renvoie à la dernière classe citée sur la même ligne.

### US-01 - Créer un colis (5/5)

| Critère | Tests |
|---|---|
| C1 | `ParcelControllerTest$Create#create_validRequest_returns201`, `ParcelServiceTest$Create#create_validRequest_savesParcelWithCreatedStatusAndClockInstant`, `ParcelApiIntegrationTest#create_valid_persistsParcelAndEvent` |
| C2 | `ParcelControllerTest$Create#create_invalidWeight_returns400`, `ParcelApiIntegrationTest#create_invalidWeight_nothingPersisted`, `ParcelWeightDecimalsIntegrationTest`, `MaxDecimalsValidatorTest` |
| C3 | `ParcelControllerTest$Create#create_invalidTextField_returns400`, `ParcelApiIntegrationTest#create_blankSender_nothingPersisted` |
| C4 | `ParcelControllerTest$Create#create_invalidDate_returns400`, `ParcelServiceTest$Create#create_expectedDeliveryDateYesterday_throwsInvalidFieldAndSavesNothing`, `ParcelServiceParisZoneTest`, `ParcelApiIntegrationTest#create_today_returns201` |
| C5 | `ParcelControllerTest$Create#create_withStatusAndTrackingNumber_fieldsIgnored`, `TrackingNumberCollisionIntegrationTest#create_clientTrackingNumberAndStatus_ignored` |

### US-02 - Générer un numéro de suivi (5/5)

| Critère | Tests |
|---|---|
| C1 | `RandomTrackingNumberGeneratorTest#generate_respectsFormat` |
| C2 | `RandomTrackingNumberGeneratorTest#generate_thousandNumbers_allDistinct`, `ParcelApiIntegrationTest#create_thousandParcels_allTrackingNumbersDistinct`, `ParcelRepositoryTest#save_duplicateTrackingNumber_violatesUniqueConstraint` |
| C3 | `ParcelServiceTest$TrackingNumberAllocation#create_collisions_retriesUntilFreeNumber`, `TrackingNumberCollisionIntegrationTest#create_collisionWithExistingParcel_usesNextFreeNumber` |
| C4 | `ParcelStatusIntegrationTest$ImmutableTrackingNumber#trackingNumber_unchangedAfterGetAndStatusChange`, `ParcelStatusIntegrationTest$ImmutableTrackingNumber#trackingNumber_unchangedAfterRefusedChange` |
| C5 | `ParcelServiceTest$TrackingNumberAllocation#create_fiveCollisions_throwsAndSavesNothing`, `TrackingNumberCollisionIntegrationTest#create_fiveCollisions_returns500AndNothingPersisted` |

### US-03 - Consulter les informations d'un colis (4/4)

| Critère | Tests |
|---|---|
| C1 et C4 | `ParcelControllerTest$GetByTrackingNumber#get_existing_returns200WithExactlyNineFields`, `ParcelApiIntegrationTest#get_createdParcel_returnsNineFields` |
| C2 | `ParcelControllerTest$GetByTrackingNumber#get_unknown_returns404WithExactMessage`, `ParcelApiIntegrationTest#get_unknown_returns404` |
| C3 | `ParcelControllerTest$GetByTrackingNumber#get_invalidFormat_returns400`, `ParcelApiIntegrationTest#get_invalidFormat_returns400` |

### US-04 - Consulter l'historique de suivi (5/5)

| Critère | Tests |
|---|---|
| C1 | `ParcelStatusIntegrationTest$History#history_newParcel_returnsSingleCreatedEvent` |
| C2 | `ParcelStatusIntegrationTest$History#history_severalChanges_oneEventEachSortedWithTies`, `TrackingEventRepositoryTest#findByParcel_sortsByOccurredAtThenId`, `ParcelServiceChangeStatusTest$Accepted#changeStatus_withoutComment_eventCommentIsNull` |
| C3 | `ParcelStatusIntegrationTest$History#history_afterRefusals_noEventAdded` |
| C4 | `ParcelStatusIntegrationTest$History#history_unknown_returns404`, `ParcelServiceHistoryTest#getHistory_unknown_throwsNotFound` |
| C5 | `ParcelStatusIntegrationTest$History#history_malformedTrackingNumber_returns400`, `ParcelControllerStatusTest$History#history_invalidTrackingNumber_returns400` |

### US-05 - Modifier le statut d'un colis (6/6)

| Critère | Tests |
|---|---|
| C1 | `ParcelStatusTest#values_areExactlyTheSevenStatuses`, `ParcelStatusTest#isTerminal_onlyDeliveredReturnedCancelled` |
| C2 | `ParcelStatusTest#canTransitionTo_acceptsExactlyTheSevenTransitions`, `ParcelServiceChangeStatusTest$AllCouples` |
| C3 | `ParcelStatusIntegrationTest$ChangeStatus#patch_createdToInTransit_updatesParcelAndAddsEvent` |
| C4 | `ParcelStatusIntegrationTest$ChangeStatus#patch_invalidBody_returns400AndParcelUnchanged`, `ParcelControllerStatusTest$ChangeStatus#patch_invalidBody_returns400AndServiceNotCalled` |
| C5 | `ParcelStatusIntegrationTest$ChangeStatus#patch_unknown_returns404` |
| C6 | `ParcelStatusIntegrationTest$ChangeStatus#patch_malformedTrackingNumber_returns400` |

### US-06 - Refuser les transitions de statuts interdites (4/4)

| Critère | Tests |
|---|---|
| C1 | `ParcelStatusIntegrationTest$ForbiddenTransitions#patch_createdToDelivered_returns409AndNoSideEffect` |
| C2 | `ParcelStatusIntegrationTest$ForbiddenTransitions#patch_fromTerminal_returns409AndNoSideEffect` |
| C3 | `ParcelStatusIntegrationTest$ForbiddenTransitions#patch_sameStatus_returns409AndNoEvent` |
| C4 | `ParcelServiceChangeStatusTest$AllCouples#changeStatus_eachCouple_acceptedOnlyIfAllowed` (49 cas), `ParcelServiceChangeStatusTest$AllCouples#changeStatus_allCouples_sevenAcceptedFortyTwoRefused` |

## 6. Résultats des revues (dev-qualite)

| Revue | Périmètre | Résultat |
|---|---|---|
| T-QA-1 | Socle, US-01, US-02, US-03 | Aucun point bloquant. 4 refactorings sans changement de comportement. 4 arbitrages (a) à (d) remontés, tranchés par l'utilisateur et appliqués. |
| T-QA-2 | US-04, US-05, US-06 | Aucun fichier modifié, aucun point bloquant. Transitions définies à un seul endroit (reformulation n° 7) : **OK**. Ordre des contrôles, absence d'effet de bord en cas de refus, transactions : conformes. `BusinessRuleViolationException` désormais utilisée. |

## 7. Problèmes restants

Aucun n'est bloquant ni ne remet en cause un critère d'acceptation. Les sujets nouveaux (1, 5, 7) relèvent du périmètre : ils sont à transmettre au product-owner pour une éventuelle User Story ou un critère au sprint-2 ; le scrum-master ne crée pas de User Story.

| N° | Sévérité | Problème | Source | Proposition de traitement |
|---|---|---|---|---|
| 1 | MAJEUR (hors critères) | Aucune protection contre les accès concurrents dans `changeStatus` (ni `@Version` ni verrou) : deux PATCH simultanés peuvent produire deux événements incohérents. | dev-qualite, dev-api | **À arbitrer par l'utilisateur** (option `@Version` + 409, ou verrou en écriture), puis US ou critère à rédiger par le product-owner ; candidat prioritaire pour le sprint-2. |
| 2 | Tranché | Libellés du gestionnaire générique choisis par dev-api (« Ressource introuvable », « Méthode HTTP non autorisée pour cette ressource », « Type de contenu non supporté (application/json attendu) », « Conflit de données », « Requête refusée », « Erreur interne du serveur ») et 406 sans corps. | dev-api | **Validé par l'utilisateur le 2026-12-18** (libellés et 406 sans corps conservés tels quels). |
| 3 | MINEUR | `String.format` sans `Locale.ROOT` dans `RandomTrackingNumberGenerator` (chiffres non ASCII possibles avec certaines locales). | dev-qualite | Sprint-2 : correction dev-api + test sous une locale non latine. |
| 4 | MINEUR | Filet de sécurité de `GlobalExceptionHandler` à refactorer en `@ExceptionHandler` dédiés (branches désormais testées) ; la branche `TypeMismatch` est inaccessible par HTTP aujourd'hui. | dev-qualite | Sprint-2 : refactoring dev-qualite sans changement de comportement ; décider du maintien ou du retrait de la branche `TypeMismatch`. |
| 5 | MINEUR | Un `comment` vide ou composé d'espaces est accepté par `PATCH /status`. | dev-qualite | **À arbitrer** (règle métier) : product-owner pour préciser le critère ; sinon comportement actuel conservé. |
| 6 | MINEUR | Duplication du générateur de données `terminalToOtherStatus` dans deux classes de test. | dev-qualite | Sprint-2 : factorisation par dev-tests, nombre de cas inchangé. |
| 7 | Documentation | Pas de documentation technique de l'API. | dev-qualite | Sprint-2 : page proposée par dev-qualite (endpoints, `ApiError`, transitions), sous réserve d'accord de l'utilisateur. |
| 8 | Décision retenue par défaut | Quand le numéro de suivi ET le corps sont invalides, seul le code 400 est garanti, pas le contenu de `fieldErrors`. | utilisateur | Retenu par défaut ; **à confirmer** par l'utilisateur. |

## 8. Décisions prises pendant le sprint

| Réf. | Décision | Date | Origine |
|---|---|---|---|
| D-1 | Spring Boot 4.2.1 conservé | 2026-12-18 | Sprint Planning |
| D-2 | Dépendances web, data-jpa, validation, H2 et modules de test Spring Boot 4 ; retrait de Spring AI de l'application | 2026-12-18 | Sprint Planning |
| D-3 | Package `com.meridiatrack`, artifact `meridia-track`, classe `MeridiaTrackApplication` | 2026-12-18 | Sprint Planning |
| Reformulations 1 à 7 | Acceptées et appliquées au Product Backlog (500 après 5 collisions, `expectedDeliveryDate`, `updatedAt` = `createdAt`, 9 champs sans `id`, 400 sur numéro mal formé, `comment` null, transitions à un seul endroit confiées à la revue et message 409 imposé) | 2026-12-18 | Sprint Planning |
| (a) | `@MaxDecimals(2)` à la place de `@Digits` sur `weightKg` | 2026-12-18 | Revue T-QA-1 |
| (b) | `Random` à graine injectable dans `RandomTrackingNumberGenerator` (test déterministe) | 2026-12-18 | Revue T-QA-1 |
| (c) | Horloge en `Europe/Paris` | 2026-12-18 | Revue T-QA-1 |
| (d) | Gestionnaire d'erreurs générique au format `ApiError` | 2026-12-18 | Revue T-QA-1 |
| Suppression | Suppression de l'ancienne classe `com.example.taskmcpapp` | 2026-12-18 | Confirmation de l'utilisateur (Daily n° 1) |
| Point 8 | Numéro et corps invalides : seul le 400 est garanti | 2026-12-18 | Retenu par défaut, à confirmer |

## 9. Validation

Décisions attendues de l'utilisateur :

1. Valider la présente Sprint Review et le verdict « objectif atteint ».
2. Arbitrer la protection contre les accès concurrents (problème 1) : `@Version` + 409 ou verrou en écriture.
3. Valider ou corriger les libellés du gestionnaire générique et le 406 sans corps (problème 2).
4. Confirmer la décision par défaut du problème 8.
5. Indiquer si les problèmes 3 à 7 sont à planifier au sprint-2 (et transmettre au product-owner les sujets de périmètre 1, 5 et 7).
6. Autoriser ou non le commit du travail du sprint-1 (aucun commit, push ou déploiement n'a été fait).

**Sprint validé par l'utilisateur le 2026-12-18.**
