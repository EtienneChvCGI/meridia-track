# Daily log - sprint-2

Ajout en fin de fichier à chaque Daily, sans réécriture des entrées précédentes.

---

## Daily n° 1 - 2026-12-18

Contexte : lot 0 (revues de conception) et lot 1 (US-13) terminés. backlog-mcp toujours non connecté : statuts tenus dans `sprint/sprint-2/sprint-backlog.md` uniquement, aucune édition manuelle de `backlog/product-backlog.json`.

### dev-qualite

- Terminé : T-QA-C1, T-QA-C2, T-QA-C3 (revues de conception consignées dans `sprint/sprint-2/revue-conception.md`).
- En cours : aucune tâche.
- Prochaines : T-QA-1 (revue de code US-13, US-07, US-08), après le lot 3.
- Blocages : aucun.
- Décisions de l'utilisateur issues des revues :
  - Q1-1 (solde P-5) : libellé 409 de repli « Modification concurrente, veuillez réessayer ».
  - Q1-2 : pas de test HTTP de bout en bout pour US-13 C2.
  - Q1-3 : changement de statut simultané à une affectation du même colis hors périmètre ; limite connue à signaler en Sprint Review.
  - Q2-1 : contrainte `@NotBeforeToday` pour la date de tournée (US-08).
  - Q2-2 : « déjà affecté » prioritaire sur « statut incompatible ».
  - Q2-3 : erreurs de liste cumulées dans `fieldErrors`.
  - Q2-4 : `null` ignorés par `@NoDuplicates`.

### dev-api

- Terminé : T-13-1. `@Version Long` sur `Parcel` (non exposé dans `ParcelResponse`) ; `ParcelConcurrentUpdateException` (409 « Modification concurrente du colis {tn}, veuillez réessayer ») ; `ParcelService.changeStatus` : save puis flush dans un try/catch `OptimisticLockingFailureException`, événement ajouté après le flush ; repli 409 dans `GlobalExceptionHandler`.
- En cours : aucune tâche.
- Prochaines : T-07-1 (lot 2, US-07), après le commit local du lot 1.
- Blocages : aucun.
- Choix non spécifié signalé : la cause technique n'est pas conservée lors de la traduction (`BusinessRuleViolationException` n'a qu'un constructeur `(String)`), elle n'apparaît donc dans aucun log. Point transmis à la revue T-QA-1.

### dev-tests

- Terminé : T-13-2. 13 tests ajoutés dans 4 nouvelles classes : `ParcelServiceConcurrencyTest` (4), `ParcelControllerConcurrencyTest` (2), `ParcelConcurrencyIntegrationTest` (4), `ParcelVersionRepositoryTest` (3). Couverture : US-13 C1, C2, C3, C4 couverts. Aucune assertion existante modifiée, aucune adaptation de mock (P-6 non utilisé). Partie « tournée » de T1 reportée à US-10.
- `mvn clean test` : 291 tests, 0 échec, 0 erreur, 0 ignoré (aucun `@Disabled` ni `assume`), confirmé indépendamment par l'orchestrateur.
- En cours : aucune tâche.
- Prochaines : T-07-2 (lot 2), après T-07-1.
- Blocages : aucun.

### product-owner / scrum-master

- T-PB-1 : reste BLOCKED (backlog-mcp non connecté, action n° 1).
- T-PB-2 : TODO ; à rattraper après reconnexion (US-13 en `IN_REVIEW`).

### Statuts mis à jour (sprint-backlog.md)

| Élément | Ancien statut | Nouveau statut |
|---|---|---|
| T-QA-C1 | TODO | DONE |
| T-QA-C2 | TODO | DONE |
| T-QA-C3 | TODO | DONE |
| T-13-1 | TODO | DONE |
| T-13-2 | TODO | DONE |
| US-13 | TODO | IN_REVIEW (critères C1 à C4 couverts, tests verts ; revue de code T-QA-1 non faite, donc pas DONE) |
| T-PB-1 | BLOCKED | BLOCKED (inchangé) |

Autres mises à jour : P-5 soldé par Q1-1 ; action n° 4 de la rétrospective passée à « Appliquée » ; point « cause technique non journalisée » ajouté à la description de T-QA-1 ; risque Q1-3 ajouté à la section 7.

### Actions sur les blocages

- backlog-mcp (T-PB-1, T-PB-2) : action n° 1 toujours en attente de l'utilisateur (redémarrage de session et approbation du serveur de `.mcp.json`). Aucune édition manuelle du backlog.

### Prochaines étapes

1. Commit local du lot 1, sans push, après accord de l'utilisateur.
2. Lot 2 : T-07-1 puis T-07-2.

### Décisions attendues de l'utilisateur

- Accord pour le commit local du lot 1.
- Action n° 1 : reconnexion de backlog-mcp.

---

## Daily n° 2 - 2026-12-18

Contexte : lot 2 (US-07) terminé. backlog-mcp toujours non connecté : statuts tenus dans `sprint/sprint-2/sprint-backlog.md` uniquement, aucune édition manuelle de `backlog/product-backlog.json`.

Commits (faits par l'orchestrateur avec l'autorisation de l'utilisateur) :

- Lot 1 commité (4d62a12) et poussé sur `origin/main` à la demande de l'utilisateur.
- Code de US-07 commité (3dc8130) et poussé sur `origin/main` à la demande de l'utilisateur, après vérification de la compilation et des 291 tests.
- Tests de US-07 (`src/test/java/com/meridiatrack/courier/`) pas encore commités.
- Écart par rapport à l'action n° 2 (« commit local sans push ») : l'utilisateur l'a élargie au cas par cas en autorisant les pushs (décision P-7). Par défaut, chaque push demande toujours un accord explicite.

### dev-api

- Terminé : T-07-1. Package `courier/` : `POST /api/couriers` (201 et `Location` ; 400), `GET /api/couriers/{id}` (200 ; 404 « Livreur introuvable : {id} » ; 400 si l'id n'est pas numérique).
- En cours : aucune tâche.
- Prochaines : T-08-1 (lot 3, US-08).
- Blocages : aucun.
- Choix non spécifiés, à valider par l'utilisateur (P-8) :
  1. Champs inconnus ignorés (`@JsonIgnoreProperties`).
  2. Prénom et nom stockés tels quels, sans suppression des espaces.
  3. Capacité renvoyée à 2 décimales (1000.00) ; zéros finaux en trop acceptés (1.500 -> 1.50).
  4. Id négatif ou nul -> 404 ; id hors de la plage `Long` -> 400.
  5. Pas de `fieldErrors` quand l'id n'est pas numérique.
  6. Pas de `GET /api/couriers` (liste).

### dev-tests

- Terminé : T-07-2. 64 tests ajoutés : `CourierServiceTest` (8), `CourierControllerTest` (37), `CourierApiIntegrationTest` (19). Couverture : US-07 C1, C2, C3, C4, C5 couverts. Aucune anomalie.
- `mvn clean test` : 355 tests, 0 échec, 0 erreur, 0 ignoré (aucun `@Disabled` ni `assume`), confirmé indépendamment par l'orchestrateur.
- Choix non spécifiés notables :
  - Un `null` explicite est traité comme un champ absent.
  - Le cumul C4 n'est testé qu'avec des erreurs de validation : une capacité non numérique arrête la lecture JSON avant la validation et ne produit qu'une entrée.
  - Les choix n° 1 (homonymes) et n° 2 (id du corps ignoré) du product-owner sont testés en plus.
- En cours : aucune tâche.
- Prochaines : T-08-2 (lot 3), après T-08-1.
- Blocages : aucun.

### dev-qualite

- Terminé : aucune nouvelle tâche.
- En cours : aucune tâche.
- Prochaines : T-QA-1 (revue de code de US-13, US-07, US-08), après le lot 3.
- Blocages : aucun.

### product-owner / scrum-master

- T-PB-1 : reste BLOCKED (backlog-mcp non connecté, action n° 1).
- T-PB-2 : TODO ; à rattraper après reconnexion (US-13 et US-07 en `IN_REVIEW`).

### Statuts mis à jour (sprint-backlog.md)

| Élément | Ancien statut | Nouveau statut |
|---|---|---|
| T-07-1 | TODO | DONE |
| T-07-2 | TODO | DONE |
| US-07 | TODO | IN_REVIEW (critères C1 à C5 couverts, 355 tests verts ; revue de code T-QA-1 non faite, donc pas DONE) |
| US-13 | IN_REVIEW | IN_REVIEW (inchangé, en attente de T-QA-1) |
| T-PB-1 | BLOCKED | BLOCKED (inchangé) |

Autres mises à jour : décision P-7 (push au cas par cas) ajoutée ; action n° 2 passée à « Appliquée » ; points P-8 (choix non spécifiés de T-07-1) et P-9 (commit des tests de US-07) ajoutés à la section 6 ; suivi des commits ajouté à la section 4.9 ; risque « code poussé avant la revue et sans ses tests » ajouté à la section 7.

### Actions sur les blocages

- backlog-mcp (T-PB-1, T-PB-2) : action n° 1 toujours en attente de l'utilisateur. Aucune édition manuelle du backlog.

### Prochaines étapes

1. Commit (et push si l'utilisateur l'autorise) des tests de US-07.
2. Lot 3 : T-08-1 puis T-08-2.
3. T-QA-1 : revue de code de US-13, US-07 et US-08.

### Décisions attendues de l'utilisateur

- Accord pour le commit et le push des tests de US-07 (P-9).
- Validation des 6 choix non spécifiés de T-07-1 (P-8).
- Action n° 1 : reconnexion de backlog-mcp.
