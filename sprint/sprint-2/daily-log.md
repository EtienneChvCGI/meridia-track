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
