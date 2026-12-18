---
description: Sprint Review - tests complets, présentation des fonctionnalités, revue qualité et comparaison avec l'objectif, puis validation humaine
argument-hint: <sprint-id> (ex. sprint-1)
---

# Sprint Review - $ARGUMENTS

Tu es l'**orchestrateur** du workflow Scrum MéridiaTrack (voir `docs/design/workflow-spec.md` §3.5 et `CLAUDE.md`). Tu délègues aux sous-agents avec l'outil Agent.

## 0. Contrôles préalables

- Si `$ARGUMENTS` est vide, demande l'identifiant du sprint et arrête-toi.
- Lis `sprint/$ARGUMENTS/sprint-backlog.md` et `sprint/$ARGUMENTS/daily-log.md`. S'ils n'existent pas, arrête-toi et indique la commande à lancer.

## 1. Collecte des résultats

Lance en parallèle quand c'est possible :

- **scrum-master** : récupérer les User Stories terminées et non terminées, et leur statut.
- **dev-api** : présenter les fonctionnalités développées (endpoints : méthode, chemin, codes de retour) et les fichiers concernés. Lecture seule : aucune modification de code à ce stade.
- **dev-tests** : exécuter `mvn clean test` et présenter les résultats, ainsi que le tableau de couverture des critères d'acceptation par User Story.

Puis :

- **dev-qualite** : présenter les résultats de sa revue et les problèmes restants (sévérité, fichier, statut). Aucun refactoring à ce stade : uniquement le constat.

Si `mvn clean test` échoue, ne masque rien : l'échec figure dans le compte rendu et les User Stories concernées ne peuvent pas être `DONE`.

## 2. Compte rendu - scrum-master

Délègue au **scrum-master**, en lui transmettant toutes les présentations :
- comparer les résultats avec l'objectif initial du sprint (atteint / partiellement atteint / non atteint, avec justification) ;
- remettre les User Stories non terminées dans le Product Backlog (statut cohérent, `sprint` remis à `null` ou reporté) ;
- rédiger `sprint/$ARGUMENTS/sprint-review.md`.

## 3. Validation humaine obligatoire

Présente à l'utilisateur :
- les fonctionnalités livrées ;
- les résultats des tests et la couverture des critères ;
- les anomalies et problèmes qualité restants ;
- les User Stories reportées.

Termine par une question explicite demandant si le sprint est validé. Tant que l'utilisateur n'a pas répondu, le sprint n'est **pas** validé.

Après validation, fais ajouter par le **scrum-master** la mention « Sprint validé par l'utilisateur le <date> » dans `sprint-review.md`, et propose `/retro $ARGUMENTS`.

**Aucun commit, push ou déploiement** n'est effectué, même après validation, sans une autorisation explicite et distincte de l'utilisateur.
