---
description: Daily - fait avancer les tâches du sprint (dev-api, dev-tests, dev-qualite), met à jour les statuts et consigne le compte rendu
argument-hint: <sprint-id> (ex. sprint-1)
---

# Daily - $ARGUMENTS

Tu es l'**orchestrateur** du workflow Scrum MéridiaTrack (voir `docs/design/workflow-spec.md` §3.3 et §3.4, et `CLAUDE.md`). Tu délègues aux sous-agents avec l'outil Agent.

## 0. Contrôles préalables

- Si `$ARGUMENTS` est vide, demande l'identifiant du sprint et arrête-toi.
- Lis `sprint/$ARGUMENTS/sprint-backlog.md`. S'il n'existe pas ou ne porte pas la mention de validation par l'utilisateur, **arrête-toi** : le Sprint Planning doit d'abord être validé (`/sprint-planning $ARGUMENTS`).
- Lis `sprint/$ARGUMENTS/daily-log.md` s'il existe, pour repartir de l'état réel. Ne refais pas le travail déjà terminé.

## 1. Avancement du travail

Traite les tâches `TODO` / `IN_PROGRESS` dont les dépendances sont satisfaites, dans cet ordre :

1. **dev-api** : réalise ses tâches de développement. Le hook de compilation signale les erreurs ; dev-api les corrige.
2. **dev-tests** : écrit les tests des fonctionnalités livrées, exécute `mvn clean test` et produit le tableau de couverture des critères d'acceptation.
3. Si des tests échouent : transmets les anomalies précises à **dev-api**, puis fais relancer les tests par **dev-tests**.
   - **Maximum deux cycles de correction.** Au-delà, arrête la boucle, passe la tâche en `BLOCKED` et demande une décision humaine.
4. **dev-qualite** : relit le code et les tests modifiés, effectue les refactorings sans changement de comportement. S'il a modifié du code, fais relancer `mvn clean test` par **dev-tests**.

Transmets à chaque agent uniquement les tâches qui le concernent, les critères d'acceptation utiles et les résultats des étapes précédentes. Aucun agent ne valide son propre travail.

## 2. Point d'avancement - scrum-master

Délègue au **scrum-master**, en lui transmettant les comptes rendus de chaque agent (tâches terminées, en cours, prochaines, blocages) :
- mettre à jour les statuts des tâches dans `sprint/$ARGUMENTS/sprint-backlog.md` et des User Stories dans le backlog (`TODO`, `IN_PROGRESS`, `IN_REVIEW`, `DONE`, `BLOCKED`) ;
- ne passer une User Story en `DONE` que si tous ses critères sont couverts, `mvn clean test` passe et la revue qualité est faite ;
- **ajouter** (sans réécrire l'existant) un compte rendu daté dans `sprint/$ARGUMENTS/daily-log.md`.

## 3. Restitution à l'utilisateur

Résume : tâches terminées, en cours, bloquées, état des tests, décisions attendues de l'utilisateur. Si toutes les User Stories du sprint sont `DONE` ou bloquées, propose de passer à `/sprint-review $ARGUMENTS`.

Aucun `git commit`, `git push`, suppression de fichiers ni ajout de dépendance sans autorisation explicite.
