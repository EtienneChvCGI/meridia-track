# Sprint Backlog - sprint-2 : Livreurs, tournées, capacité, retards et accès concurrents

- Date du Sprint Planning : 2026-12-18
- Périmètre arbitré par l'utilisateur le 2026-12-18 : US-07, US-08, US-09, US-10, US-11 et US-13 (19 points). US-12 est reportée au sprint-3.
- Critères d'acceptation de référence : `sprint/sprint-2/criteres-proposes.md` (critères gelés C1, C2... proposés par le product-owner).
- Product Backlog : `backlog/product-backlog.json` **pas encore à jour** (backlog-mcp non connecté à la session). La mise à jour est la tâche T-PB-1, à faire après validation et reconnexion (section 5).
- Proposition de périmètre et critères : product-owner. Analyse, décomposition et objectif : scrum-master.
- Statut du Sprint Backlog : **Validé par l'utilisateur le 2026-12-18**.
- Dernière mise à jour des statuts : Daily n° 2 du 2026-12-18 (voir `sprint/sprint-2/daily-log.md`).

## Décisions de validation (2026-12-18)

| N° | Décision |
|---|---|
| P-1 | Sprint Planning validé : 6 US (US-13, US-07, US-08, US-09, US-10, US-11), 19 points, critères gelés de `sprint/sprint-2/criteres-proposes.md`, tâches et lots tels que décrits en section 4, US-13 en lot 1. |
| P-2 | A-3, A-4 (branche `TypeMismatch` conservée) et A-6 retenus dans le lot 6, qui reste facultatif selon la charge. A-5 (documentation API, T-TA-5-1) reporté : il dépend de l'action n° 6 de la rétrospective, non appliquée. |
| P-3 | Les 11 choix non spécifiés du product-owner (`criteres-proposes.md`) sont acceptés tels quels. |
| P-6 | US-13 C4 : adapter la **préparation** des mocks des tests existants (par exemple `saveAndFlush`) est autorisé. Modifier ou affaiblir une assertion existante reste interdit. |
| P-4 | Action n° 1 (reconnexion de backlog-mcp) toujours en attente. Action n° 6 non appliquée. |
| P-7 | Push sur `origin/main` autorisé par l'utilisateur **au cas par cas** (lot 1, commit 4d62a12 ; code de US-07, commit 3dc8130). La règle « commit local sans push » de la section 4.9 reste la règle par défaut : chaque push demande un accord explicite. |

## Décisions issues des revues de conception (2026-12-18, détail dans `sprint/sprint-2/revue-conception.md`)

| N° | Décision |
|---|---|
| Q1-1 (P-5) | Libellé 409 de repli, pour un conflit de version détecté sans contexte : « Modification concurrente, veuillez réessayer ». |
| Q1-2 | Pas de test HTTP de bout en bout pour US-13 C2. |
| Q1-3 | Changement de statut simultané à une affectation du même colis : hors périmètre, limite connue à signaler en Sprint Review. |
| Q2-1 | Contrôle « `routeDate` antérieure à la date du jour » (US-08) par une contrainte `@NotBeforeToday`. |
| Q2-2 | Colis à la fois déjà affecté et de statut incompatible : message « déjà affecté » prioritaire. |
| Q2-3 | Erreurs de liste (taille > 50, doublons, éléments mal formés) cumulées dans `fieldErrors`. |
| Q2-4 | Les `null` sont ignorés par `@NoDuplicates` (seules les erreurs `trackingNumbers[i]` sont produites). |

P-5 est soldé par Q1-1.

## 1. Objectif du sprint

> À la fin du sprint-2, un responsable d'exploitation peut, via l'API REST, **créer des livreurs et leurs tournées**, **affecter des colis à une tournée** en tout-ou-rien sans jamais dépasser la **capacité en poids du livreur**, **lister les colis en retard** (date du jour à Paris), et **deux modifications simultanées d'un même colis ou d'une même tournée ne peuvent plus être acceptées toutes les deux** (409).

Critères de vérification de l'objectif :

1. US-07, US-08, US-09, US-10, US-11 et US-13 au statut `DONE` dans le Product Backlog, via `update_story_status`.
2. `mvn clean test` passe, sans échec ni test désactivé. Les tests du sprint-1 passent sans assertion modifiée (US-13 C4).
3. Chaque critère d'acceptation, **cité par identifiant**, est couvert par au moins un test identifié dans la matrice de dev-tests (T-FIN-1).
4. Revues de conception (T-QA-C1 à T-QA-C3) faites avant le code des US à risque. Revues de code (T-QA-1, T-QA-2) faites, sans anomalie bloquante ouverte.

## 2. User Stories sélectionnées

| US | Titre | Priorité | Complexité | Critères gelés | Statut |
|---|---|---|---|---|---|
| US-13 | Protéger le changement de statut d'un colis contre les accès concurrents (nouvelle) | HIGH | 3 | C1, C2, C3, C4 | IN_REVIEW (code et tests faits, critères C1 à C4 couverts, revue de code T-QA-1 à faire) |
| US-07 | Créer un livreur | HIGH | 2 | C1, C2, C3, C4, C5 | IN_REVIEW (code et tests faits, critères C1 à C5 couverts, 355 tests verts, revue de code T-QA-1 à faire) |
| US-08 | Créer une tournée | HIGH | 3 | C1, C2, C3, C4, C5, C6 | TODO |
| US-09 | Affecter des colis à une tournée | HIGH | 5 | C1, C2, C3, C4, C5, C6, C7 (C8 hors périmètre) | TODO |
| US-10 | Vérifier la capacité en poids du livreur | HIGH | 3 | C1, C2, C3, C4, C5, C6, C7 | TODO |
| US-11 | Identifier les colis en retard | MEDIUM | 3 | C1, C2, C3, C4, C5, C6 | TODO |
| **Total** | | | **19 points** | | |

Statuts tenus dans ce document uniquement : le Product Backlog sera aligné par T-PB-1 / T-PB-2 après reconnexion de backlog-mcp.

Vélocité du sprint-1 : 18 points. Le sprint-2 porte 19 points, auxquels s'ajoutent les tâches techniques facultatives A-3 à A-6 (lot 6). Elles ne démarrent que si les lots 1 à 5 sont terminés.

Arbitrages de l'utilisateur appliqués (2026-12-18) :

- A-1 : verrouillage optimiste `@Version` et réponse 409, sur le colis (US-13) et sur la tournée (US-10 C7).
- A-2 : statu quo. Un commentaire vide ou composé d'espaces reste accepté ; pas d'US-14.
- US-09 C8 (tournée à date passée) : hors périmètre.

## 3. Analyse de complexité et des dépendances techniques

### 3.1 Dépendances entre User Stories

```
US-07 (Courier) -> US-08 (DeliveryRoute, unicité livreur + date)
                -> US-09 (affectation tout-ou-rien, colis dans une seule tournée)
                -> US-10 (capacité, @Version de la tournée, 409 concurrent)
US-13 (@Version du colis, 409 concurrent) --- gestionnaire 409 partagé ---> US-10 C7
US-11 (colis en retard) : indépendante (package parcel/, Clock en Europe/Paris)
```

- **US-13** (3 points, risque élevé) : indépendante fonctionnellement, mais elle **crée le mécanisme commun** de traduction de `ObjectOptimisticLockingFailureException` en 409. Ce mécanisme est réutilisé par US-10 C7. Elle passe donc **en premier**, ce qui solde aussi au plus tôt le point MAJEUR du sprint-1 (A-1).
- **US-07** (2 points) : nouveau package `courier/`. Elle introduit les premiers identifiants numériques dans le chemin, ce qui rend la branche `TypeMismatch` du gestionnaire générique atteignable (C5).
- **US-08** (3 points) : nouveau package `route/`. Dépend de US-07 (404 livreur). Elle fixe le modèle tournée-colis, qui doit être décidé dès maintenant pour US-09 (revue T-QA-C2). Points d'attention : contrôle de la date avant la recherche du livreur (C4 : 400 prioritaire sur 404), contrainte d'unicité (livreur, date) en base (C5), Clock en `Europe/Paris` (C3).
- **US-09** (5 points, complexité la plus forte) : dépend de US-08 et de `parcel/` (recherche par numéro, statuts). Points d'attention : ordre des contrôles imposé (C6), tout-ou-rien transactionnel (C5), contrainte « un colis dans une seule tournée » en base (C7), validation d'une liste avec erreurs indexées `trackingNumbers[i]` (C2).
- **US-10** (3 points) : s'insère à la **dernière** étape des contrôles de US-09 (C6). Elle est développée dans le même lot que US-09, car le même service `assignParcels` porte les deux. Points d'attention : calcul en `BigDecimal` (C4), format du message indépendant de la locale (C5), `@Version` de la tournée (C7).
- **US-11** (3 points) : n'utilise que `parcel/`, le `Clock` et la liste des statuts terminaux, à prendre dans `ParcelStatus` (source unique). Point d'attention : `GET /api/parcels/late` ne doit pas être capté par `/{trackingNumber}` avec son contrôle de format (C5).

### 3.2 Ordre des contrôles de l'affectation (US-09 C6, US-10 C6)

1. 400 sur le corps : liste absente, vide, de plus de 50 éléments, avec doublons ou éléments mal formés.
2. 404 si la tournée est introuvable.
3. 404 si un colis est introuvable (le premier dans l'ordre de la liste).
4. 409 si un colis est déjà affecté ou dans un statut incompatible (le premier colis fautif dans l'ordre de la liste).
5. 409 si la capacité est dépassée.
6. Écriture, puis 409 en cas de conflit de concurrence (`@Version` de la tournée) ou de contrainte en base.

Aucune modification avant la fin des étapes 1 à 5. Le tout est dans une seule transaction (tout-ou-rien).

### 3.3 Points techniques confiés aux revues de conception (action n° 4)

- **Message 409 de concurrence avec identifiant** (US-13 C2, US-10 C7) : `ObjectOptimisticLockingFailureException` est levée à l'écriture, souvent au commit, après la sortie du service. Pour produire « Modification concurrente du colis {tn}... » et « ... de la tournée {id}... », il faut décider où se fait la traduction. Options : écriture forcée (`saveAndFlush`) dans le service et exception métier, ou gestionnaire dédié dans `GlobalExceptionHandler`. Il faut aussi décider du comportement de repli si l'exception arrive sans contexte. Aujourd'hui, elle tombe dans le gestionnaire générique et donne un 500.
- **Incrément de version de la tournée lors d'une affectation** (US-10 C7) : si la relation est portée par le colis (clé étrangère côté `Parcel`), affecter un colis ne modifie pas la ligne de la tournée, et `@Version` ne détecte rien. Il faut un mécanisme explicite, par exemple `OPTIMISTIC_FORCE_INCREMENT` ou une mise à jour de `totalWeightKg` stocké.
- **Modèle tournée-colis** (US-08 C1 et C6, US-09 C7) : clé étrangère côté colis (unicité naturelle) ou table de jointure avec une contrainte unique sur le colis. Calcul de `totalWeightKg` stocké ou dérivé.
- **Transaction tout-ou-rien** (US-09 C5, US-13 C3) : aucun événement ni aucune affectation persistés en cas de refus, y compris un refus au commit.
- **Fuseau et horloge** (US-08 C3, US-11 C1 et C3) : toujours `LocalDate.now(clock)` avec le `Clock` en `Europe/Paris`, jamais `now()` sans horloge.

## 4. Tâches

Règles applicables à toutes les tâches :

- **Critères cités par identifiant** (action n° 3) : la colonne « Critères » liste les critères gelés de `sprint/sprint-2/criteres-proposes.md`, jamais un total.
- **Rapport de fin de tâche obligatoire** (action n° 5). Chaque rapport comporte une section **« Choix non spécifiés »**, soumise à l'utilisateur au Daily suivant. Aucune tâche ne passe en `IN_REVIEW` sans rapport.
- **Un seul build Maven à la fois** : un seul agent exécute `mvn` à un instant donné (`target/` partagé). Aucune cérémonie (`/daily`, `/sprint-review`) n'est lancée pendant qu'un lot est en cours.
- **Libellés** : les messages d'erreur sont ceux des critères gelés. Tout nouveau libellé, par exemple un repli générique, est validé par l'utilisateur **avant** d'être écrit dans un test (action n° 4).
- **Chaque tâche dev-tests** exécute `mvn clean test` et produit un tableau « critère -> test(s) ».
- **Refactorings** de code ou de test : ils sont vérifiés par `git diff`, et le diff est cité dans le rapport (action n° 2). Tant que dev-qualite n'a pas Bash, le diff lui est fourni par dev-tests ou par l'orchestrateur.

### 4.0 Revues de conception (avant le code, action n° 4)

| ID tâche | US | Description | Agent responsable | Statut | Dépendances | Critères |
|---|---|---|---|---|---|---|
| T-QA-C1 | US-13, US-10 | Revue de conception de la concurrence. Placement de `@Version` sur `Parcel` sans exposition dans `ParcelResponse`. Traduction de `ObjectOptimisticLockingFailureException` en 409 avec message contextualisé (écriture forcée dans le service ou gestionnaire dédié) et repli si le contexte manque (libellé à soumettre à l'utilisateur). Rollback garantissant qu'aucun `TrackingEvent` n'est ajouté. Mécanisme réutilisable pour la tournée. Stratégie de test de la concurrence simulée (deux chargements à la même version). Impact sur les tests du sprint-1 (préparation des mocks sans changer d'assertion). Chaque question ouverte devient un arbitrage pour l'utilisateur ou un critère via le product-owner. | dev-qualite | DONE | Validation du Sprint Planning | US-13 C1, C2, C3, C4 ; US-10 C7 |
| T-QA-C2 | US-08, US-09, US-10 | Revue de conception de l'affectation et de la capacité. Modèle tournée-colis et contrainte « un colis dans une seule tournée ». Contrainte d'unicité (livreur, date). `totalWeightKg` stocké ou dérivé. Ordre des contrôles (section 3.2) et contrôle de la date avant la recherche du livreur. Transaction tout-ou-rien. Incrément de version de la tournée lors d'une affectation. Calcul et formatage `BigDecimal` indépendants de la locale. Validation de la liste : doublons, éléments indexés `trackingNumbers[i]`, cumul des erreurs. | dev-qualite | DONE | Validation du Sprint Planning | US-08 C4, C5 ; US-09 C2, C5, C6, C7 ; US-10 C1, C4, C5, C6, C7 |
| T-QA-C3 | US-11 | Revue de conception des retards. Date du jour à Paris par `LocalDate.now(clock)`. Statuts terminaux pris dans `ParcelStatus`. Requête ou filtrage. Tri (`daysLate` décroissant, puis `trackingNumber` croissant). Priorité de `/late` sur `/{trackingNumber}`. | dev-qualite | DONE | Validation du Sprint Planning | US-11 C1, C3, C4, C5 |

### 4.1 Lot 1 : US-13 (concurrence sur le colis, gestionnaire 409 commun)

| ID tâche | US | Description | Agent responsable | Statut | Dépendances | Critères |
|---|---|---|---|---|---|---|
| T-13-1 | US-13 | Ajouter `@Version` sur `Parcel`, sans l'exposer : `ParcelResponse` garde ses 9 champs. Traduire le conflit de version en 409 « Modification concurrente du colis {tn}, veuillez réessayer », selon le mécanisme décidé en T-QA-C1, avec un gestionnaire 409 réutilisable par la tournée. Aucune modification ni aucun événement persisté en cas de refus. Comportements de US-05 et US-06 inchangés. | dev-api | DONE | T-QA-C1 | C1, C2, C3, C4 |
| T-13-2 | US-13 | Tests : version incrémentée et absente du JSON (C1). Concurrence simulée : deux mises à jour fondées sur la même version, 409 avec message exact, statut de la première (C2). Historique sans événement de la requête refusée (C3). Suite complète du sprint-1 au vert, assertions inchangées, vérifiées par `git diff` sur `src/test/` (C4). | dev-tests | DONE | T-13-1 | C1, C2, C3, C4 |

### 4.2 Lot 2 : US-07 (livreur)

| ID tâche | US | Description | Agent responsable | Statut | Dépendances | Critères |
|---|---|---|---|---|---|---|
| T-07-1 | US-07 | Package `courier/`. Entité `Courier` (id numérique généré, `firstName`, `lastName`, `maxCapacityKg` en `BigDecimal`) et `CourierRepository`. DTO `CreateCourierRequest` : `@NotBlank` et `@Size(max = 50)` sur les noms, capacité obligatoire, > 0, <= 1000, `@MaxDecimals(2)`, messages exacts de C2 et C3. DTO `CourierResponse` (4 champs). `CourierService` (création, lecture, exception 404 « Livreur introuvable : {id} »). `CourierController` : `POST /api/couriers` (201 et `Location`) et `GET /api/couriers/{id}` (id `Long`, 400 si non numérique). | dev-api | DONE | Lot 1 validé | C1, C2, C3, C4, C5 |
| T-07-2 | US-07 | Tests : bornes 0.01 et 1000 acceptées, JSON exact et `Location` (C1). Noms absents, vides, composés d'espaces ou de 51 caractères, avec messages exacts (C2). Capacité absente, nulle, négative, à 1000.01, à 3 décimales ou non numérique (C3). Plusieurs champs invalides (C4). Aucun livreur enregistré en cas de 400 (C2, C3, C4). GET 200, 404 et 400 non numérique (C5). | dev-tests | DONE | T-07-1 | C1, C2, C3, C4, C5 |

### 4.3 Lot 3 : US-08 (tournée)

| ID tâche | US | Description | Agent responsable | Statut | Dépendances | Critères |
|---|---|---|---|---|---|---|
| T-08-1 | US-08 | Package `route/`. Entité `DeliveryRoute` (id, livreur, `routeDate`, contrainte unique (livreur, date)) et modèle tournée-colis retenu en T-QA-C2. `DeliveryRouteRepository`. DTO `CreateRouteRequest` (messages exacts de C2) et `RouteResponse` (5 champs, `trackingNumbers` triés, `totalWeightKg`). `RouteService.create` : date >= `LocalDate.now(clock)` (400 avant le 404 du livreur), puis 404 livreur, puis 409 « Une tournée existe déjà pour le livreur {id} à la date {AAAA-MM-JJ} ». Une violation de contrainte donne 409 « Conflit de données » (gestionnaire existant). `RouteController` : `POST /api/routes` (201 et `Location`) et `GET /api/routes/{id}`. | dev-api | TODO | Lot 2 validé, T-QA-C2 | C1, C2, C3, C4, C5, C6 |
| T-08-2 | US-08 | Tests : création nominale à la date du jour (C1). Corps invalide, date mal formée ou passée (C2). `Clock.fixed(2027-03-09T23:30:00Z)` : 201 au 2027-03-10, 400 au 2027-03-09 (C3). Livreur inconnu, et date invalide avec livreur inconnu qui donne 400 (C4). Doublon en 409 avec message exact et contrainte en `@DataJpaTest` (C5). GET 200, 404 et 400 non numérique (C6). | dev-tests | TODO | T-08-1 | C1, C2, C3, C4, C5, C6 |

### 4.4 Lot 4 : US-09 et US-10 (affectation et capacité)

| ID tâche | US | Description | Agent responsable | Statut | Dépendances | Critères |
|---|---|---|---|---|---|---|
| T-09-1 | US-09 | DTO `AssignParcelsRequest` : liste obligatoire, non vide, 50 éléments au plus, sans doublons, éléments au format MT + 10 chiffres. Erreurs sur `trackingNumbers` ou `trackingNumbers[i]`, avec les messages exacts de C2. Contrainte en base « un colis dans une seule tournée ». | dev-api | TODO | Lot 3 validé, T-QA-C2 | C2, C7 |
| T-09-2 | US-09 | `RouteService.assignParcels`, transactionnel, et `POST /api/routes/{routeId}/parcels` (200, format de US-08 C6). Ordre des contrôles de la section 3.2 : 404 tournée, 404 premier colis inconnu, 409 « Colis déjà affecté à une tournée : {tn} » ou « Statut incompatible avec une affectation : {tn} ({STATUT}) ». Tout-ou-rien. Statut des colis inchangé et aucun événement ajouté. Violation de contrainte lors d'affectations simultanées en 409. | dev-api | TODO | T-09-1 | C1, C3, C4, C5, C6, C7 |
| T-10-1 | US-10 | Contrôle de capacité en dernière étape : somme déjà affectée + somme demandée <= `maxCapacityKg`, en `BigDecimal`. Message 409 « Capacité dépassée : {total} kg pour une capacité de {max} kg », sans exposant, avec un point décimal et sans zéro non significatif, quelle que soit la locale. `@Version` sur `DeliveryRoute`, avec un incrément garanti à chaque affectation (mécanisme T-QA-C2). 409 « Modification concurrente de la tournée {id}, veuillez réessayer » via le gestionnaire du lot 1, sans aucun colis affecté. | dev-api | TODO | T-09-2, T-13-1 | C1, C2, C3, C4, C5, C6, C7 |
| T-09-3 | US-09 | Tests : affectation nominale, statut et historique inchangés (C1). Liste absente, vide, de 50 et 51 éléments, doublons, élément null, vide ou mal formé (C2). 404 tournée, 404 premier colis inconnu, 400 routeId non numérique (C3). 409 déjà affecté (même tournée ou autre) et statut incompatible (C4). Tout-ou-rien vérifié par GET (C5). Ordre des contrôles, dont la liste « inconnu + déjà affecté » qui donne 404 (C6). Contrainte en `@DataJpaTest` et 409 en cas de violation (C7). | dev-tests | TODO | T-09-2, T-10-1 | C1, C2, C3, C4, C5, C6, C7 |
| T-10-2 | US-10 | Tests : règle de capacité (C1). 80 + 20 = 100 accepté (C2). 80 + 20.01 refusé avec message exact, aucun colis affecté et total à 80 (C3). 0.1 + 0.2 pour une capacité de 0.3 (C4). Format sous `Locale.FRANCE`, 100.00 donne « 100 kg » et 150.50 donne « 150.5 kg » (C5). Erreur de US-09 prioritaire sur la capacité (C6). Version périmée de la tournée, avec 409 et message exact (C7). | dev-tests | TODO | T-10-1 | C1, C2, C3, C4, C5, C6, C7 |

### 4.5 Lot 5 : US-11 (colis en retard)

| ID tâche | US | Description | Agent responsable | Statut | Dépendances | Critères |
|---|---|---|---|---|---|---|
| T-11-1 | US-11 | `ParcelService.findLateParcels` : `expectedDeliveryDate` < `LocalDate.now(clock)` et statut non terminal (source : `ParcelStatus`). `daysLate` calculé par `ChronoUnit.DAYS`. Tri : `daysLate` décroissant, puis `trackingNumber` croissant. DTO `LateParcelResponse` (4 champs exacts). `GET /api/parcels/late` (200, liste éventuellement vide), sans interférence avec la validation de `/{trackingNumber}`. | dev-api | TODO | Lot 4 validé, T-QA-C3 | C1, C5, C6 |
| T-11-2 | US-11 | Tests : règle de retard (C1). Quatre cas au 2027-03-10, dont `daysLate` = 69 (C2). Bascule de fuseau à 23:30Z et 22:30Z (C3). Test paramétré sur les 7 statuts (C4). JSON exact, tri, et `/late` qui ne donne pas de 400 de format (C5). Liste vide (C6). | dev-tests | TODO | T-11-1 | C1, C2, C3, C4, C5, C6 |

### 4.6 Lot 6 : tâches techniques sans US (facultatives, soumises à la validation de l'utilisateur)

Ces tâches ne sont planifiées que si l'utilisateur les valide **et** si les lots 1 à 5 sont terminés. Elles ne modifient aucune règle métier.

| ID tâche | Arbitrage | Description | Agent responsable | Statut | Dépendances | Critères |
|---|---|---|---|---|---|---|
| T-TA-3-1 | A-3 | `Locale.ROOT` dans le formatage de `RandomTrackingNumberGenerator`. | dev-api | TODO | Lot 5 validé, validation A-3 | Sans objet (non-régression US-02) |
| T-TA-3-2 | A-3 | Test sous une locale aux chiffres non latins, avec un numéro au format `^MT[0-9]{10}$`. | dev-tests | TODO | T-TA-3-1 | Sans objet |
| T-TA-4-1 | A-4 | Proposition de refactoring de `GlobalExceptionHandler` en `@ExceptionHandler` dédiés, **sans changement de comportement**. La branche `TypeMismatch` est **conservée** : elle est désormais atteignable (US-07 C5, US-08 C6, US-09 C3). | dev-qualite | TODO | Lot 5 validé, validation A-4 | Sans objet |
| T-TA-4-2 | A-4 | Application du refactoring proposé en T-TA-4-1. | dev-api | TODO | T-TA-4-1 | Sans objet |
| T-TA-4-3 | A-4 | Non-régression : `mvn clean test` au vert, sans assertion modifiée. Diff fourni à dev-qualite. | dev-tests | TODO | T-TA-4-2 | Sans objet (US-07 C5, US-08 C6, US-09 C3 toujours couverts) |
| T-TA-6-1 | A-6 | Factorisation du générateur `terminalToOtherStatus` dupliqué dans deux classes de test. Nombre de cas inchangé, vérifié par `git diff` et par le décompte des tests. | dev-tests | TODO | Lot 5 validé, validation A-6 | Sans objet |
| T-TA-5-1 | A-5 | Documentation de l'API sous `docs/` : endpoints, format `ApiError`, transitions, affectation, capacité, retards. | dev-qualite | TODO | **Action n° 6 appliquée** (`Write` de dev-qualite limité à `docs/`), validation A-5, T-QA-2 | Sans objet |

### 4.7 Revues de code et clôture

| ID tâche | US | Description | Agent responsable | Statut | Dépendances | Critères |
|---|---|---|---|---|---|---|
| T-QA-1 | US-13, US-07, US-08 | Revue de code : architecture par fonctionnalité (`courier/`, `route/`), DTO, injection par constructeur, `Clock`, gestionnaire 409 de concurrence, messages exacts, absence de code mort, données fictives. Refactorings proposés, vérifiés par diff. Point à examiner (Daily n° 1) : la cause technique de `OptimisticLockingFailureException` n'est pas conservée lors de la traduction en `ParcelConcurrentUpdateException` et n'apparaît dans aucun log. | dev-qualite | TODO | T-13-2, T-07-2, T-08-2 | Revue : US-13 C1 à C4, US-07 C1 à C5, US-08 C1 à C6 |
| T-QA-2 | US-09, US-10, US-11 (et lot 6 si réalisé) | Revue de code : ordre des contrôles, tout-ou-rien, contraintes en base, `@Version` de la tournée, `BigDecimal` et locale, fuseau, statuts terminaux à un seul endroit. Conformité aux décisions T-QA-C1 à T-QA-C3. | dev-qualite | TODO | T-09-3, T-10-2, T-11-2 (et lot 6 si réalisé) | Revue : US-09 C1 à C7, US-10 C1 à C7, US-11 C1 à C6 |
| T-FIN-1 | Toutes | `mvn clean test` final après les revues. Matrice critère -> test(s) **par identifiant** pour US-13, US-07, US-08, US-09, US-10 et US-11. C'est la preuve utilisée pour le passage en `DONE`. | dev-tests | TODO | T-QA-1, T-QA-2 | Tous les critères gelés, listés un par un |

### 4.8 Tâches hors équipe de développement (backlog-mcp)

| ID tâche | Objet | Responsable | Statut | Dépendances |
|---|---|---|---|---|
| T-PB-1 | Mise à jour du Product Backlog **via backlog-mcp**. Critères reformulés et ajoutés pour US-07 à US-11 ; US-09 C8 marqué hors périmètre. Création de US-13 (HIGH, 3 points, sprint-2, critères C1 à C4). US-12 repassée en sprint-3. | product-owner (`create_story` et critères) ; scrum-master (relecture par `list_stories` et `sprint_summary(sprint-2)`) | BLOCKED (backlog-mcp non connecté à la session (action n° 1 de la rétrospective) ; aucune édition manuelle du backlog) | Validation du Sprint Planning, **action n° 1** (backlog-mcp reconnecté) |
| T-PB-2 | Suivi des statuts des US via `update_story_status` (`IN_PROGRESS`, `IN_REVIEW`, puis `DONE` avec `criteriaVerified` et la preuve T-FIN-1). À rattraper après reconnexion : US-13 et US-07 en `IN_REVIEW`. | scrum-master | TODO | T-PB-1 ; T-FIN-1 pour les passages en `DONE` |

Aucune édition manuelle de `backlog/product-backlog.json` pendant le sprint-2 (critère de réussite de l'action n° 1). Si backlog-mcp reste indisponible, le scrum-master s'arrête et demande une décision à l'utilisateur.

### 4.9 Lots, ordre d'exécution et points de commit

| Étape | Contenu | Fin d'étape |
|---|---|---|
| Lot 0 | Validation du Sprint Planning. T-PB-1 (après reconnexion). Revues de conception T-QA-C1, T-QA-C2 et T-QA-C3 : sans build, elles peuvent être faites ensemble. Arbitrages et libellés qui en sortent, validés par l'utilisateur. | Commit local de référence (sprint-backlog validé), sans push, après accord de l'utilisateur |
| Lot 1 | T-13-1 -> T-13-2 | Validation du lot, puis commit local sans push après accord |
| Lot 2 | T-07-1 -> T-07-2 | Validation du lot, puis commit local sans push après accord |
| Lot 3 | T-08-1 -> T-08-2 -> T-QA-1 | Validation du lot, puis commit local sans push après accord |
| Lot 4 | T-09-1 -> T-09-2 -> T-10-1 -> T-09-3 -> T-10-2 | Validation du lot, puis commit local sans push après accord |
| Lot 5 | T-11-1 -> T-11-2 | Validation du lot, puis commit local sans push après accord |
| Lot 6 (facultatif) | T-TA-3-1 -> T-TA-3-2 -> T-TA-4-1 -> T-TA-4-2 -> T-TA-4-3 -> T-TA-6-1 ; T-TA-5-1 si l'action n° 6 est appliquée | Un commit local par refactoring, sans push, après accord ; diff cité dans le rapport |
| Clôture | T-QA-2 -> T-FIN-1 -> T-PB-2 -> Sprint Review | Validation de la Sprint Review par l'utilisateur |

- Les lots sont **séquentiels** : un seul build Maven à la fois, et pas de cérémonie pendant un lot en cours.
- Chaque commit est un **commit local de référence**, fait par l'orchestrateur après accord explicite de l'utilisateur. Aucun push, aucune publication ni aucun déploiement n'est fait sans autorisation distincte.
- Le diff d'un lot sert de référence pour vérifier les refactorings suivants (action n° 2).
- Suivi des commits (Daily n° 2) : lot 1 commité (4d62a12) et poussé sur `origin/main` ; code de US-07 commité (3dc8130) et poussé sur `origin/main`, après compilation et 291 tests verts. Tests de US-07 (`src/test/java/com/meridiatrack/courier/`) non commités : en attente d'accord. Pushs faits à la demande explicite de l'utilisateur (décision P-7).

Règle de passage en `DONE` d'une US : tâches dev-api et dev-tests terminées avec leur rapport (y compris « Choix non spécifiés »). Tous les critères couverts, cités par identifiant dans T-FIN-1. `mvn clean test` au vert. Revue dev-qualite correspondante faite. Passage par `update_story_status` depuis `IN_REVIEW`.

## 5. Actions issues de la rétrospective du sprint-1

| N° | Action | Prise en compte dans ce sprint | État |
|---|---|---|---|
| 1 | Remettre en service backlog-mcp | Préalable à T-PB-1 et T-PB-2. Nécessite un redémarrage de la session Claude Code et l'approbation du serveur déclaré dans `.mcp.json` par l'utilisateur. | **En attente** (utilisateur) |
| 2 | Commit local par lot validé, refactorings vérifiés par diff | Point de commit à chaque fin de lot (section 4.9). Diff exigé pour T-13-2 C4, T-QA-1, T-TA-4-x et T-TA-6-1. Push autorisé au cas par cas par l'utilisateur (P-7). | Appliquée (lot 1 : 4d62a12 ; code US-07 : 3dc8130) |
| 3 | Critères gelés et cités par identifiant | Colonne « Critères » de chaque tâche. Matrice T-FIN-1 par identifiant. | Appliquée |
| 4 | Revue de conception avant le code des US à risque | T-QA-C1 (US-13 et US-10 C7), T-QA-C2 (US-08, US-09, US-10), T-QA-C3 (US-11). Libellés validés avant d'être figés dans les tests. | Appliquée (T-QA-C1 à T-QA-C3 faites le 2026-12-18, avant le code) |
| 5 | Section « Choix non spécifiés » dans chaque rapport | Règle commune de la section 4. Contrôle au Daily. | Appliquée |
| 6 | Ajustements de configuration et d'orchestration (`Write` de dev-qualite sur `docs/`, hook de compilation, cadre de `spring-boot:run`, un seul build à la fois) | La règle « un seul build Maven à la fois » est appliquée dès ce sprint comme pratique d'orchestration. Les changements de configuration sont à soumettre à l'utilisateur et appliqués par l'orchestrateur, pas par le scrum-master. T-TA-5-1 en dépend. | **En attente** (accord utilisateur) |

## 6. Points en attente de décision de l'utilisateur

| N° | Sujet | Proposition |
|---|---|---|
| P-1 | Validation du Sprint Planning (périmètre de 19 points, décomposition, ordre des lots avec US-13 en premier) | À valider |
| P-2 | Tâches techniques A-3, A-4, A-5 et A-6 (lot 6 facultatif) | À valider une par une. A-4 sans retrait de la branche `TypeMismatch`. A-5 conditionnée à l'action n° 6. |
| P-3 | Choix non spécifiés 1 à 11 du product-owner (`criteres-proposes.md`) | À valider avant T-PB-1 |
| P-4 | Actions n° 1 et n° 6 | Redémarrage et approbation de backlog-mcp ; accord sur les ajustements de configuration |
| P-5 | Libellé de repli pour un conflit de version sans contexte, si T-QA-C1 en retient un | À valider avant tout test qui le fige |
| P-6 | US-13 C4 : les tests unitaires existants de `changeStatus` peuvent nécessiter une adaptation de la **préparation** des mocks (par exemple si le service passe par `saveAndFlush`) sans modifier les assertions | À confirmer que c'est compatible avec C4, sinon le mécanisme doit l'éviter |
| P-8 | Choix non spécifiés de T-07-1 (Daily n° 2) : (1) champs inconnus ignorés ; (2) prénom et nom stockés tels quels, sans suppression des espaces ; (3) capacité renvoyée à 2 décimales (1000.00), zéros finaux en trop acceptés (1.500 -> 1.50) ; (4) id négatif ou nul -> 404, id hors plage `Long` -> 400 ; (5) pas de `fieldErrors` sur l'id non numérique ; (6) pas de `GET /api/couriers` (liste) | À valider (un refus sur un point qui touche le périmètre est transmis au product-owner) |
| P-9 | Commit et push des tests de US-07 (`src/test/java/com/meridiatrack/courier/`) | Accord demandé |

Les décisions prises le 2026-12-18 sur P-1, P-2, P-3, P-4 et P-6 figurent dans la section « Décisions de validation (2026-12-18) » en tête de document. P-5 est soldé par la décision Q1-1 (section « Décisions issues des revues de conception »).

## 7. Risques identifiés

| Risque | Impact | Mesure proposée |
|---|---|---|
| Charge de 19 points, au-dessus de la vélocité du sprint-1 (18) | Débordement possible | US-11 (MEDIUM) en dernier lot fonctionnel. Lot 6 facultatif. Arrêt et décision humaine après deux cycles de correction sans succès. |
| `ObjectOptimisticLockingFailureException` levée au commit, hors du service | 500 au lieu de 409, ou message sans identifiant | T-QA-C1 avant T-13-1. Gestionnaire commun créé au lot 1 et réutilisé en T-10-1. |
| `@Version` de la tournée non incrémentée par une affectation portée par le colis | US-10 C7 non détectable | Mécanisme d'incrément explicite décidé en T-QA-C2 |
| Simulation de la concurrence en test | Tests non déterministes ou fragiles | Simulation par deux chargements à la même version, sans threads. Stratégie fixée en T-QA-C1. |
| US-13 C4 : régression des tests du sprint-1 | Assertions à modifier, ce qui est interdit sans validation | `git diff` sur `src/test/` en T-13-2 et point P-6 |
| Ordre des contrôles de l'affectation (5 niveaux) et tout-ou-rien | Mauvais code renvoyé ou affectation partielle | Ordre figé (section 3.2), revue T-QA-C2 avant le code, tests US-09 C5, C6 et US-10 C6 |
| Fuseau horaire (US-08 C3, US-11 C3) | Date du jour fausse autour de minuit UTC | `Clock` en `Europe/Paris` existant. Tests `Clock.fixed` à 22:30Z et 23:30Z. |
| Format du message de capacité dépendant de la locale | Message « 100,01 » ou « 1E+2 » | Formatage `toPlainString` sans zéro non significatif. Test sous `Locale.FRANCE` (US-10 C5). |
| `/api/parcels/late` capté par `/{trackingNumber}` | 400 de format au lieu de 200 | Test dédié (US-11 C5) |
| Refactoring A-4 qui retire la branche `TypeMismatch` | 500 sur id non numérique (US-07 C5, US-08 C6, US-09 C3) | Interdiction explicite dans T-TA-4-1. Non-régression T-TA-4-3. |
| backlog-mcp toujours indisponible | Product Backlog non à jour, passages en `DONE` impossibles par l'outil | Action n° 1 préalable. Pas d'édition manuelle ; décision humaine si le blocage persiste. |
| Builds Maven concurrents dans `target/` | Résultats de tests faux | Lots séquentiels. Un seul build à la fois. Pas de cérémonie pendant un lot. |
| Changement de statut simultané à l'affectation du même colis (Q1-3) | Non détecté par la conception retenue | Hors périmètre (décision Q1-3) ; limite connue à signaler en Sprint Review. |
| Code poussé sur `origin/main` avant la revue de code (T-QA-1) et sans ses tests (3dc8130) | Branche distante contenant du code non revu | Pushs au cas par cas sur décision de l'utilisateur (P-7) ; commit des tests de US-07 proposé (P-9) ; revue T-QA-1 après le lot 3. |

## 8. Choix non spécifiés du scrum-master (soumis à l'utilisateur)

1. **US-13 en premier lot** (avant US-07) : elle crée le gestionnaire 409 réutilisé par US-10 C7 et solde au plus tôt le point MAJEUR du sprint-1.
2. **US-09 et US-10 dans un même lot** : un seul service `assignParcels` porte les deux.
3. **`@Version` de la tournée posée en T-10-1** et non à la création de l'entité en T-08-1. Le but est de rattacher la tâche au critère US-10 C7.
4. **Trois revues de conception séparées** (T-QA-C1 à T-QA-C3), menées ensemble au lot 0 car elles ne nécessitent pas de build.
5. **A-4 en trois tâches** : proposition par dev-qualite, application par dev-api, non-régression par dev-tests. C'est la règle « je propose, je n'applique pas » de dev-qualite.
6. **T-PB-1 et T-PB-2 hors du tableau des agents de développement**, car ils relèvent du product-owner et du scrum-master.
7. **Lot 6 après le lot 5**, pour que le refactoring A-4 porte aussi sur les gestionnaires ajoutés pendant le sprint.

---

**Validé par l'utilisateur le 2026-12-18**
