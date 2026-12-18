# Sprint Backlog - sprint-1 : Gestion et suivi des colis

- Date du Sprint Planning : 2026-12-18
- Product Backlog de référence : `backlog/product-backlog.json` (validé par l'utilisateur le 2026-12-18, reformulations du product-owner appliquées)
- Proposition de périmètre : product-owner. Analyse, décomposition et objectif : scrum-master.
- Statut du Sprint Backlog : **validé par l'utilisateur le 2026-12-18** (décisions D-1 à D-3 et reformulations 1 à 7 tranchées, voir section 6).
- Dernière mise à jour des statuts : Daily n° 2 du 2026-12-18, fin de sprint (voir `sprint/sprint-1/daily-log.md` et `sprint/sprint-1/sprint-review.md`).

## 1. Objectif du sprint

> À la fin du sprint-1, un opérateur logistique peut, via l'API REST, **créer un colis** auquel le serveur attribue un **numéro de suivi unique** (`^MT[0-9]{10}$`), **le consulter**, **faire évoluer son statut** selon les 7 transitions autorisées (toutes les autres transitions étant refusées en 409) et **consulter son historique de suivi**.

Critères de vérification de l'objectif :

1. US-01 à US-06 au statut `DONE` dans le Product Backlog (via `update_story_status`).
2. `mvn clean test` passe sans échec ni test désactivé.
3. Chaque critère d'acceptation de chaque US est couvert par au moins un test identifié dans le rapport de dev-tests (matrice critère -> test).
4. Revue dev-qualite réalisée sur l'ensemble du code du sprint, sans anomalie bloquante ouverte.

## 2. User Stories sélectionnées

| US | Titre | Priorité | Complexité | Statut | Commentaire (Daily n° 2, 2026-12-18) |
|---|---|---|---|---|---|
| US-01 | Créer un colis | HIGH | 3 | DONE | 5/5 critères couverts (T-FIN-1), arbitrage (a) appliqué (`@MaxDecimals(2)`), revue T-QA-1 faite. |
| US-02 | Générer un numéro de suivi | HIGH | 2 | DONE | 5/5 critères couverts (critère 4 par T-02-3), arbitrage (b) appliqué (graine fixe en test). |
| US-03 | Consulter les informations d'un colis | HIGH | 2 | DONE | 4/4 critères couverts, revue T-QA-1 faite. |
| US-04 | Consulter l'historique de suivi | MEDIUM | 3 | DONE | 5/5 critères couverts (T-04-3, T-FIN-1), revue T-QA-2 faite. |
| US-05 | Modifier le statut d'un colis | HIGH | 5 | DONE | 6/6 critères couverts (T-05-5, T-FIN-1), revue T-QA-2 faite (transitions à un seul endroit : OK). |
| US-06 | Refuser les transitions de statuts interdites | HIGH | 3 | DONE | 4/4 critères couverts, dont le test paramétré des 49 couples (7 acceptés, 42 refusés). |
| **Total** | | | **18 points (18 DONE)** | | |

Passages en `DONE` effectués par l'orchestrateur via le serveur `backlog-mcp` (`update_story_status`, depuis `IN_REVIEW`, `criteriaVerified` égal au nombre de critères, preuve renvoyant à la matrice de `sprint/sprint-1/sprint-review.md`). `sprint_summary(sprint-1)` : 6/6 DONE, 18/18 points, 100 %.

US-04 (MEDIUM) est conservée dans le sprint : US-05 (critère 3) et US-06 (critères 1 et 3) exigent l'existence des événements de suivi, et US-04 réutilise directement l'entité `TrackingEvent` créée dès US-01.

## 3. Analyse de complexité et des dépendances techniques

### 3.1 Socle technique (prérequis bloquant)

Le `pom.xml` actuel (Spring Boot 4.2.1, artifact `task-mcp-app`, package `com.example.taskmcpapp`) ne contient que le starter Spring AI MCP server et `spring-boot-starter-test`. Il manque `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation` et H2. Décision D-1 : Spring Boot 4.2.1 est conservé (spec et CLAUDE.md alignés par l'orchestrateur). Aucune US ne peut être développée ni testée sans ce socle : la tâche T-00-1 est placée en premier et toutes les autres tâches en dépendent.

### 3.2 Dépendances entre User Stories

```
T-00 (socle) -> US-01 + US-02 (Parcel, TrackingEvent, ParcelStatus, création, numéro de suivi)
             -> US-03 (consultation, 404 / 400 sur le numéro de suivi)
             -> US-05 (table des transitions, PATCH status, événement ajouté)
             -> US-06 (refus 409, aucun effet de bord)
             -> US-04 (lecture de l'historique, tri)
```

- **US-01 / US-02** : indissociables (la création attribue le numéro). L'entité `TrackingEvent` et l'enum `ParcelStatus` (7 statuts) sont créées dès ce lot, car la création enregistre l'événement `CREATED` (« Colis créé »).
- **US-03** : dépend de la création ; introduit l'exception « colis introuvable » (404) et la validation du format du numéro (400), réutilisées par US-04 et US-05.
- **US-05** : complexité la plus forte (5). Dépend de US-03 (recherche par numéro, 404) et de l'enum ; introduit la table des transitions, unique source de vérité.
- **US-06** : dépend de la table des transitions de US-05 ; porte l'exception métier traduite en 409 et la garantie « aucune modification, aucun événement » en cas de refus.
- **US-04** : la lecture de l'historique ne dépend que de US-01/US-03, mais ses critères 2 et 3 ne sont testables qu'après US-05 et US-06.
- **Dépendance croisée à noter** : le critère 4 de US-02 (numéro immuable lors d'un changement de statut) n'est testable qu'après US-05. US-02 ne pourra donc passer `DONE` qu'après la livraison de US-05.

### 3.3 Ordre des contrôles pour PATCH /status (US-05 / US-06)

Ordre retenu, proposé par le product-owner : (1) format du numéro de suivi -> 400 ; (2) corps de la requête -> 400 ; (3) existence du colis -> 404 ; (4) transition autorisée -> 409. Toute vérification est faite **avant** la moindre modification du colis ou l'ajout d'un événement.

## 4. Tâches

Statuts mis à jour au Daily n° 2 (2026-12-18) : **26 tâches `DONE` sur 26**. Chaque tâche dev-tests inclut l'exécution de `mvn clean test` et un rapport critère -> test(s).

### 4.0 Socle technique

| ID tâche | US | Description | Agent responsable | Statut | Dépendances |
|---|---|---|---|---|---|
| T-00-1 | Socle | **Mise en place technique - validation humaine préalable obtenue le 2026-12-18 (D-1, D-2, D-3).** (a) **Version** : Spring Boot 4.2.1 conservé (parent inchangé). (b) **Dépendances** (versions gérées par le parent Spring Boot uniquement, aucune version explicite) : `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `com.h2database:h2` (scope `runtime`), plus les modules de test Spring Boot 4 nécessaires aux slices `@WebMvcTest` et `@DataJpaTest` (scope `test`), en complément de `spring-boot-starter-test`. (c) **Retraits** : le starter `spring-ai-starter-mcp-server-webmvc` et le BOM `spring-ai` sont supprimés du `pom.xml` de l'application (le serveur MCP vit dans `backlog-mcp/`). (d) **Renommage** : artifactId `meridia-track`, name `meridia-track`, package `com.meridiatrack`, classe principale `MeridiaTrackApplication` ; migration des classes et fichiers de `com.example.taskmcpapp` (main et test) ; `spring.application.name=meridia-track` ; suppression des propriétés `spring.ai.mcp.*` de `application.properties`. (e) Configuration H2 en mémoire (`application.properties`) ; bean `java.time.Clock` dans `common/` ; `@RestControllerAdvice` unique avec format JSON d'erreur homogène (400 : validation du corps `MethodArgumentNotValidException`, validation des paramètres de chemin, JSON illisible / valeur d'enum inconnue / date mal formée `HttpMessageNotReadableException` ; 404 ; 409 ; 500 pour l'échec de génération du numéro de suivi) ; création des packages `com.meridiatrack.parcel` et `com.meridiatrack.common`. | dev-api | DONE | Validation humaine (obtenue le 2026-12-18) |
| T-00-2 | Socle | Vérifier que le socle compile et que `mvn clean test` passe (test de chargement de contexte de `MeridiaTrackApplication`, test du bean `Clock` remplaçable par `Clock.fixed`, absence de toute référence à `com.example.taskmcpapp` et à Spring AI). | dev-tests | DONE | T-00-1 |

### 4.1 US-01 et US-02 (lot 1)

| ID tâche | US | Description | Agent responsable | Statut | Dépendances |
|---|---|---|---|---|---|
| T-01-1 | US-01 | Modèle de données : enum `ParcelStatus` (7 statuts : CREATED, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, DELIVERY_FAILED, RETURNED, CANCELLED), entité `Parcel` (id technique, trackingNumber unique et non modifiable, champs métier, `weightKg` en `BigDecimal`, status, createdAt, updatedAt), entité `TrackingEvent` (parcel, status, occurredAt, comment), `ParcelRepository`, `TrackingEventRepository`. | dev-api | DONE | T-00-1 |
| T-02-1 | US-02 | Générateur de numéro de suivi injectable (`^MT[0-9]{10}$`) et logique d'attribution dans le service : vérification d'existence, nouvelle génération en cas de collision, au plus 5 tentatives. Après 5 collisions : réponse 500, aucun colis enregistré (reformulation n° 1 acceptée). | dev-api | DONE | T-01-1 |
| T-01-2 | US-01 | DTO (records) : `CreateParcelRequest` avec Bean Validation (`@NotBlank`, `@Size` 100/255, `weightKg` > 0 et <= 30 avec 2 décimales max, `expectedDeliveryDate` obligatoire) sans champs `status` ni `trackingNumber` (valeurs ignorées si envoyées) ; `ParcelResponse` sans id technique. | dev-api | DONE | T-01-1 |
| T-01-3 | US-01 | `ParcelService.create` (transactionnel) : contrôle `expectedDeliveryDate >= LocalDate.now(clock)` (400 sinon, champ `expectedDeliveryDate`), statut forcé à CREATED, numéro de suivi via T-02-1, `createdAt` / `updatedAt` issus de l'horloge injectée, enregistrement de l'événement CREATED « Colis créé ». | dev-api | DONE | T-01-2, T-02-1 |
| T-01-4 | US-01 | `ParcelController` : `POST /api/parcels` avec `@Valid` -> 201 + `ParcelResponse`. | dev-api | DONE | T-01-3 |
| T-01-5 | US-01 | Tests couvrant les **5 critères** de US-01 : service (Mockito, `Clock.fixed`, vérification qu'aucun `save` n'a lieu en cas de 400) et contrôleur (`@WebMvcTest`, codes HTTP, nom du champ en erreur, `status`/`trackingNumber` ignorés, date du jour acceptée, veille refusée). | dev-tests | DONE | T-01-4 |
| T-02-2 | US-02 | Tests couvrant les **critères 1, 2 et 3** de US-02 : format du numéro, 1 000 numéros distincts, contrainte d'unicité en base sur `trackingNumber`, collision simulée par repository mocké puis numéro libre retenu (au plus 5 tentatives). Critère 5 (500 après 5 collisions, reformulation n° 1) également couvert. | dev-tests | DONE | T-01-4 |
| T-02-3 | US-02 | Tests couvrant le **critère 4** de US-02 : `trackingNumber` inchangé après consultation et après changement de statut. | dev-tests | DONE | T-03-2, T-05-4 |

### 4.2 US-03 (lot 2)

| ID tâche | US | Description | Agent responsable | Statut | Dépendances |
|---|---|---|---|---|---|
| T-03-1 | US-03 | `ParcelService.getByTrackingNumber` + exception métier « colis introuvable » traduite en 404 avec le message « Colis introuvable : {trackingNumber} » ; mapping entité -> `ParcelResponse` (9 champs, ni id technique ni entité JPA). | dev-api | DONE | T-01-3 |
| T-03-2 | US-03 | `GET /api/parcels/{trackingNumber}` -> 200 ; validation du format `^MT[0-9]{10}$` du paramètre de chemin -> 400 (mécanisme réutilisé par US-04 et US-05). | dev-api | DONE | T-03-1 |
| T-03-3 | US-03 | Tests couvrant les **4 critères** de US-03 : 200 et JSON complet, 404 avec message exact, 400 sur format invalide, absence de l'id technique dans le JSON. | dev-tests | DONE | T-03-2 |

### 4.3 US-05 (lot 3)

| ID tâche | US | Description | Agent responsable | Statut | Dépendances |
|---|---|---|---|---|---|
| T-05-1 | US-05 | Table des 7 transitions autorisées et des statuts terminaux (DELIVERED, RETURNED, CANCELLED) définie **à un seul endroit** (enum `ParcelStatus` ou service), avec une méthode de contrôle de transition. | dev-api | DONE | T-01-1 |
| T-05-2 | US-05 | DTO `UpdateStatusRequest` (record) : `status` obligatoire, `comment` facultatif de 255 caractères max ; statut hors liste -> 400 (via le gestionnaire d'erreurs de T-00-1). | dev-api | DONE | T-00-1, T-01-1 |
| T-05-3 | US-05 | `ParcelService.changeStatus` (transactionnel) : recherche (404), contrôle de transition (exception métier), puis mise à jour du statut, `updatedAt` = instant de l'horloge injectée, ajout d'un `TrackingEvent` (status, occurredAt, comment). Aucune modification avant la fin des contrôles. | dev-api | DONE | T-05-1, T-05-2, T-03-1 |
| T-05-4 | US-05 | `PATCH /api/parcels/{trackingNumber}/status` -> 200 + `ParcelResponse`, en respectant l'ordre des contrôles 400 (format) -> 400 (corps) -> 404 -> 409. | dev-api | DONE | T-05-3, T-03-2 |
| T-05-5 | US-05 | Tests couvrant les **5 critères** de US-05 : liste exacte des statuts et terminaux, 7 transitions autorisées, cas nominal CREATED -> IN_TRANSIT (200, updatedAt, événement ajouté), 400 (status absent, inconnu, comment > 255 ; colis inchangé), 404. | dev-tests | DONE | T-05-4 |

### 4.4 US-06 (lot 4)

| ID tâche | US | Description | Agent responsable | Statut | Dépendances |
|---|---|---|---|---|---|
| T-06-1 | US-06 | Exception métier de transition interdite traduite en 409 dans le `@RestControllerAdvice` avec le message « Transition interdite : X -> Y » ; garantie qu'un refus ne modifie ni le statut ni `updatedAt` et n'ajoute aucun événement (y compris transition vers le même statut et depuis un statut terminal). | dev-api | DONE | T-05-3 |
| T-06-2 | US-06 | Tests couvrant les **4 critères** de US-06 : CREATED -> DELIVERED (409, message exact, statut inchangé, aucun événement), statuts terminaux, même statut, **test paramétré des 49 couples** (7 acceptés, 42 refusés). | dev-tests | DONE | T-06-1, T-05-4 |

### 4.5 US-04 (lot 5)

| ID tâche | US | Description | Agent responsable | Statut | Dépendances |
|---|---|---|---|---|---|
| T-04-1 | US-04 | `ParcelService.getHistory` : 404 si colis inconnu, événements triés par `occurredAt` croissant puis ordre d'enregistrement (id croissant) ; DTO `TrackingEventResponse` (status, occurredAt, comment). | dev-api | DONE | T-01-3, T-03-1 |
| T-04-2 | US-04 | `GET /api/parcels/{trackingNumber}/history` -> 200 (validation du format comme T-03-2). | dev-api | DONE | T-04-1, T-03-2 |
| T-04-3 | US-04 | Tests couvrant les **4 critères** de US-04 : événement unique après création (CREATED, occurredAt = horloge, « Colis créé »), un événement par changement accepté et tri avec égalité d'`occurredAt`, aucun événement après refus 400 / 404 / 409, 404 sur numéro inconnu. | dev-tests | DONE | T-04-2, T-05-4, T-06-1 |

### 4.6 Revues qualité et clôture

| ID tâche | US | Description | Agent responsable | Statut | Dépendances |
|---|---|---|---|---|---|
| T-QA-1 | Socle, US-01, US-02, US-03 | Revue de code groupée : respect de l'architecture (Controller / Service / Repository, DTO), injection par constructeur, usage systématique du `Clock`, gestion d'erreurs centralisée et homogène, absence de code mort, données fictives. Refactorings sans changement de règle métier. | dev-qualite | DONE | T-00-2, T-01-5, T-02-2, T-03-3 |
| T-QA-2 | US-04, US-05, US-06 | Revue de code groupée : transitions définies à un seul endroit (point confié à la revue, reformulation n° 7), ordre des contrôles, absence d'effet de bord en cas de refus, transactions, tri de l'historique, cohérence des messages d'erreur. | dev-qualite | DONE | T-04-3, T-05-5, T-06-2 |
| T-FIN-1 | Toutes | Exécution finale de `mvn clean test` après les revues et rapport de couverture : matrice critère d'acceptation -> test(s) pour US-01 à US-06 (preuve utilisée pour le passage en `DONE`). | dev-tests | DONE | T-QA-1, T-QA-2, T-02-3 |

Ordre d'exécution prévu : T-00-1 -> T-00-2 -> lot 1 (US-01 / US-02) -> lot 2 (US-03) -> T-QA-1 -> lot 3 (US-05) -> lot 4 (US-06) -> lot 5 (US-04) -> T-02-3 -> T-QA-2 -> T-FIN-1.

Règle de passage en `DONE` d'une US : tâches dev-api et dev-tests terminées, tous les critères couverts (rapport de dev-tests), `mvn clean test` au vert, revue dev-qualite correspondante réalisée. US-02 attend en plus T-02-3.

Note : les tâches dev-tests doivent couvrir les critères d'acceptation **tels que reformulés** dans `backlog/product-backlog.json` (reformulations 1 à 7 appliquées) ; le nombre de critères par US est à relire dans le backlog au moment de l'exécution. Rappel au Daily n° 1 : le backlog compte 6 critères pour US-05 et 5 critères pour US-04 (reformulation n° 5), alors que les descriptions de T-05-5 et T-04-3 en mentionnent 5 et 4. **Écart soldé au Daily n° 2** : la matrice T-FIN-1 couvre 6/6 critères pour US-05 et 5/5 pour US-04 (29/29 critères au total).

Travaux complémentaires réalisés hors des 26 tâches, sur décision de l'utilisateur (arbitrages (a) à (d) de la revue T-QA-1) : `@MaxDecimals(2)` sur `weightKg`, `Random` à graine injectable dans `RandomTrackingNumberGenerator`, `Clock` en `Europe/Paris`, gestionnaire d'erreurs générique au format `ApiError` ; tests associés par dev-tests. Détail dans `sprint/sprint-1/daily-log.md` (Daily n° 2).

## 5. Actions issues de la rétrospective précédente

Aucune : sprint-1 est le premier sprint, il n'existe pas de rétrospective précédente.

## 6. Points en attente de décision

Tous les points ci-dessous ont été **tranchés par l'utilisateur le 2026-12-18**. Les points remontés par la revue T-QA-1 (arbitrages (a) à (d)) ont été tranchés et appliqués (voir `sprint/sprint-1/daily-log.md`, Daily n° 2). Les points restants de fin de sprint sont listés dans `sprint/sprint-1/sprint-review.md`.

### 6.1 Décisions techniques (T-00-1)

| N° | Sujet | Question posée à l'utilisateur | Décision (2026-12-18) |
|---|---|---|---|
| D-1 | Version de Spring Boot | Conserver Spring Boot 4.2.1 (pom actuel) ou passer à Spring Boot 3.x (spec) ? | **Tranché** : Spring Boot 4.2.1 conservé. La spec et CLAUDE.md sont corrigés par l'orchestrateur. Points d'attention Spring Boot 4 : modules de test dédiés aux slices, `@MockitoBean` à la place de `@MockBean`. |
| D-2 | Dépendances | Valider les dépendances ; conserver ou non le starter Spring AI MCP server ? | **Tranché** : ajout de `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `com.h2database:h2` (runtime) et des modules de test Spring Boot 4 nécessaires à `@WebMvcTest` et `@DataJpaTest`, versions gérées par le parent. `spring-ai-starter-mcp-server-webmvc` et le BOM `spring-ai` sont **retirés** de l'application (le serveur MCP vit dans `backlog-mcp/`). |
| D-3 | Package et artifact | Conserver `com.example.taskmcpapp` / `task-mcp-app` ou renommer ? | **Tranché** : package `com.meridiatrack`, classe principale `MeridiaTrackApplication`, artifactId et name `meridia-track`. Migration des classes et fichiers `com.example.taskmcpapp`, `spring.application.name` mis à jour, propriétés `spring.ai.mcp.*` supprimées de `application.properties`. |

### 6.2 Reformulations de critères proposées par le product-owner

Les 7 reformulations sont **acceptées par l'utilisateur et appliquées au Product Backlog** (`backlog/product-backlog.json`).

| N° | US | Proposition du product-owner | Tâches impactées | Décision (2026-12-18) |
|---|---|---|---|---|
| 1 | US-02 | Après 5 collisions du numéro de suivi : réponse 500, aucun colis enregistré. | T-02-1, T-02-2 | **Tranché** : acceptée et appliquée |
| 2 | US-01 | Une `expectedDeliveryDate` absente, mal formée ou passée renvoie 400 avec `expectedDeliveryDate` en erreur. | T-00-1, T-01-2, T-01-3, T-01-5 | **Tranché** : acceptée et appliquée |
| 3 | US-03 | `updatedAt` est égal à `createdAt` pour un colis jamais modifié. | T-01-3, T-03-3 | **Tranché** : acceptée et appliquée |
| 4 | US-03 | Le JSON contient exactement les 9 champs et aucun champ `id`. | T-03-1, T-03-3 | **Tranché** : acceptée et appliquée |
| 5 | US-04 / US-05 | Un numéro de suivi mal formé renvoie 400 (sur `/history` et `/status`). | T-04-2, T-04-3, T-05-4, T-05-5 | **Tranché** : acceptée et appliquée |
| 6 | US-04 | `comment` vaut `null` s'il est absent. | T-04-1, T-04-3 | **Tranché** : acceptée et appliquée |
| 7 | US-05 / US-06 | Le critère 2 de US-05 (« transitions définies à un seul endroit ») est retiré des critères et confié à la revue dev-qualite ; pour US-06, le message « Transition interdite : X -> Y » est imposé pour tous les refus 409. | T-05-5, T-06-1, T-06-2, T-QA-2, T-FIN-1 | **Tranché** : acceptée et appliquée |

## 7. Risques identifiés

| Risque | Impact | Mesure proposée |
|---|---|---|
| Socle technique (D-1 à D-3) | Aucune tâche ne peut démarrer sans socle | Décisions prises le 2026-12-18 ; T-00-2 valide le socle avant les US |
| Spring Boot 4 (choix D-1) | API de test différente (modules de test, `@MockitoBean`), risque d'erreurs de compilation des tests | Modules de test listés en T-00-1 ; T-00-2 valide le socle avant les US |
| Critère 4 de US-02 dépendant de US-05 | US-02 ne peut passer `DONE` qu'en fin de sprint | Tâche T-02-3 isolée ; suivi au Daily |
| Reformulations appliquées au backlog | Écart possible entre la décomposition et le nombre de critères reformulés | Les tâches dev-tests se réfèrent aux critères du backlog à jour ; contrôle au Daily |
| Critère 2 de US-02 (contrainte d'unicité en base) | Vérification difficile avec seulement des tests Mockito / `@WebMvcTest` | Test JPA sur H2 (`@DataJpaTest`, module de test validé en D-2) en T-02-2 |
| Erreurs 400 hors Bean Validation (valeur d'enum inconnue, paramètre de chemin, date mal formée) | Réponses 500 ou format d'erreur hétérogène | Traitement centralisé dans le `@RestControllerAdvice` dès T-00-1 |
| Tri de l'historique à `occurredAt` égal (horloge fixe en test) | Ordre non déterministe | Tri secondaire sur l'ordre d'enregistrement (id), testé en T-04-3 |
| Charge : 18 points + socle technique pour un premier sprint | Débordement possible | Ordre par lots ; US-04 (MEDIUM) en dernier lot ; arrêt et décision humaine après deux cycles de correction sans succès |

---

Validé par l'utilisateur le 2026-12-18
