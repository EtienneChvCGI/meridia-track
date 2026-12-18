# CLAUDE.md - MéridiaTrack

API REST de suivi de colis et de gestion de tournées de livraison, développée par une équipe Scrum de sous-agents Claude Code.

Spécification du workflow : [docs/design/workflow-spec.md](docs/design/workflow-spec.md).

## Décisions techniques (validées le 2026-12-18)

- Spring Boot **4.2.1** (et non 3 comme prévu initialement par la spec).
- Application : artifact `meridia-track`, package racine `com.meridiatrack`, classe principale `MeridiaTrackApplication`.
- Dépendances : `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `h2` (runtime) et les modules de test Spring Boot 4. Le starter Spring AI MCP server n'appartient pas à l'application : il est dans `backlog-mcp/`.
- Toute autre modification du `pom.xml` passe par une validation humaine.

## Commandes

```bash
mvn -q compile        # compilation (aussi lancée par le hook PostToolUse)
mvn clean test        # tous les tests, obligatoire avant la Sprint Review
mvn test -Dtest=NomDuTest
mvn spring-boot:run   # lancer l'application

mvn -f backlog-mcp/pom.xml clean package   # construire le serveur MCP backlog-mcp (à relancer après toute modification)
```

## Serveur MCP backlog-mcp

- Sous-projet Maven indépendant dans `backlog-mcp/` (Spring AI MCP server, transport stdio), déclaré dans `.mcp.json`.
- Stockage : `backlog/product-backlog.json` (`{ "project": ..., "stories": [...] }`), écriture atomique.
- Outils : `list_stories`, `create_story` (product-owner), `update_story_status` (scrum-master), `sprint_summary`. La restriction par agent est faite par la liste `tools` de chaque agent.
- Règles imposées par le serveur : identifiants `US-xx` uniques, statuts et priorités dans les listes autorisées, complexité dans 1/2/3/5/8/13, `DONE` seulement depuis `IN_REVIEW` avec tous les critères vérifiés et une preuve, commentaire obligatoire pour `BLOCKED` et pour rouvrir une story `DONE`.
- Le backlog se modifie via ces outils, pas à la main, sauf si le serveur est indisponible.

## Stack

- Java 17+, Maven.
- Spring Boot 4.2.1, base H2 en mémoire.
- Spring Boot 4 : les slices de test (`@WebMvcTest`, `@DataJpaTest`) sont dans des modules de test dédiés, et les mocks de beans se déclarent avec `@MockitoBean` (et non `@MockBean`).
- Tests : JUnit 5, Mockito, `@WebMvcTest` pour les contrôleurs.

## Architecture

Organisation par fonctionnalité, puis par couche :

```
<package racine>/
  parcel/      Parcel, ParcelStatus, TrackingEvent, ParcelController, ParcelService, ParcelRepository, dto/
  courier/     Courier, ...
  route/       DeliveryRoute, ...
  kpi/         indicateurs de performance
  common/      gestion des erreurs, configuration (Clock...)
```

- **Controller** : mapping HTTP, validation des entrées (`@Valid`), conversion DTO. Aucune logique métier.
- **Service** : toutes les règles métier (transitions de statut, capacité en poids, retards, indicateurs).
- **Repository** : Spring Data JPA, pas de logique.
- Les entités JPA ne sont jamais exposées par l'API : utiliser des DTO (records Java) en entrée et en sortie.
- Erreurs gérées dans un `@RestControllerAdvice` unique, avec des réponses JSON homogènes : 400 si la saisie est invalide, 404 si la ressource est introuvable, 409 si une règle métier est violée (transition interdite, capacité dépassée). Un gestionnaire générique garde ce format pour les erreurs du framework (405, 415...) et pour les 500 imprévues, avec un message neutre et sans stack trace (décision du 2026-12-18).

## Conventions de code

- Injection par constructeur uniquement (pas de `@Autowired` sur les champs).
- Tout calcul dépendant de la date ou de l'heure utilise un `java.time.Clock` injecté, exposé par un bean de configuration. Jamais de `now()` sans `Clock`. Le fuseau applicatif est `Europe/Paris` : la « date du jour » est celle de Paris (décision du 2026-12-18).
- Nombre de décimales d'un `BigDecimal` (poids, capacité) : contrainte `@MaxDecimals(n)`, et non `@Digits`, afin que la borne maximale et le nombre de décimales produisent des messages distincts.
- Code (classes, méthodes, variables) en anglais ; commentaires, messages d'erreur et documentation en français.
- Les statuts et types fermés sont des `enum`. Les transitions autorisées sont définies à un seul endroit, dans la couche Service ou dans l'enum.
- Pas de code mort, pas de `System.out.println`, pas de secret en dur.
- Données exclusivement fictives (noms, adresses, numéros).

## Conventions de test

- Chaque fonctionnalité a ses tests unitaires. Chaque critère d'acceptation est couvert par au moins un test.
- Services : `@ExtendWith(MockitoExtension.class)`, repositories mockés.
- Contrôleurs : `@WebMvcTest`, service mocké, vérification des codes HTTP et du JSON.
- Structure Given / When / Then, avec un nom explicite ou un `@DisplayName` en français.
- Les tests temporels utilisent `Clock.fixed(...)` et doivent être déterministes.
- On ne désactive pas un test et on n'affaiblit pas une assertion sans validation humaine.

## Workflow Scrum

- Agents (`.claude/agents/`) : `product-owner`, `scrum-master`, `dev-api`, `dev-tests`, `dev-qualite`. Chacun reste dans son rôle :
  - dev-api ne modifie pas `src/test/` ;
  - dev-tests ne modifie pas `src/main/` ;
  - dev-qualite ne change pas les règles métier.
- Fichiers de suivi :
  - Product Backlog : `backlog/product-backlog.json`.
  - Dossier du sprint : `sprint/<sprint-id>/`, qui contient `sprint-backlog.md`, `daily-log.md`, `sprint-review.md` et `retrospective.md`.
- Statuts autorisés : `TODO`, `IN_PROGRESS`, `IN_REVIEW`, `DONE`, `BLOCKED`.
- Une User Story ne passe en `DONE` que si :
  - tous ses critères d'acceptation sont couverts ;
  - `mvn clean test` passe ;
  - la revue qualité a été faite.
- Après deux cycles de correction sans succès, la boucle s'arrête et une décision humaine est demandée.

## Validations humaines obligatoires

- Avant tout développement : validation du Sprint Planning.
- Avant de considérer un sprint comme livré : validation de la Sprint Review.
- Avant tout `git commit`, `git push`, suppression de fichiers, publication ou déploiement.
- Avant tout ajout ou changement de dépendance dans `pom.xml`.
- Avant toute modification du périmètre d'une User Story.
