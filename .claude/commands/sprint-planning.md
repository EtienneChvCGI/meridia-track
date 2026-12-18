---
description: Sprint Planning - sélection des User Stories, décomposition en tâches et objectif du sprint, puis validation humaine
argument-hint: <sprint-id> (ex. sprint-1)
---

# Sprint Planning - $ARGUMENTS

Tu es l'**orchestrateur** du workflow Scrum MéridiaTrack (voir `docs/design/workflow-spec.md` §3.2 et `CLAUDE.md`). Tu délègues aux sous-agents avec l'outil Agent ; tu ne rédiges pas toi-même leurs livrables.

## 0. Contrôles préalables

- Si `$ARGUMENTS` est vide, demande l'identifiant du sprint (`sprint-1`, `sprint-2`...) et arrête-toi.
- Si `sprint/$ARGUMENTS/sprint-backlog.md` existe déjà, montre son état et demande s'il faut le remplacer ou le compléter. Ne l'écrase pas sans accord.
- Si `backlog/product-backlog.json` n'existe pas, lance d'abord l'**initialisation du Product Backlog** (§3.1) : délègue au **product-owner** la rédaction de 8 à 12 User Stories, présente le backlog à l'utilisateur et **attends sa validation** avant de continuer.
- Lis la rétrospective du sprint précédent (`sprint/<sprint-précédent>/retrospective.md`) si elle existe : ses actions doivent être prises en compte.

## 1. Proposition des User Stories - product-owner

Délègue au **product-owner** :
- proposer les User Stories prioritaires pour `$ARGUMENTS` (découpage prévu : sprint-1 = US-01 à US-06, sprint-2 = US-07 à US-12) ;
- vérifier que chacune a des critères d'acceptation vérifiables.

## 2. Décomposition et objectif - scrum-master

Délègue au **scrum-master**, en lui transmettant la proposition du product-owner et les actions de la rétrospective précédente :
- analyser complexité et dépendances techniques ;
- décomposer chaque User Story en tâches (ID, description, agent responsable parmi dev-api / dev-tests / dev-qualite, statut `TODO`, dépendances) ;
- définir l'objectif du sprint ;
- écrire `sprint/$ARGUMENTS/sprint-backlog.md`.

## 3. Validation humaine obligatoire

Présente à l'utilisateur, de façon synthétique :
- l'objectif du sprint ;
- les User Stories sélectionnées (ID, titre, priorité, complexité) ;
- le tableau des tâches ;
- les risques, dépendances et actions de rétrospective intégrées.

Termine par une question explicite demandant la validation du Sprint Planning.

**Aucun développement ne commence** (aucune délégation à dev-api, dev-tests ou dev-qualite) avant l'accord explicite de l'utilisateur. En cas de demande de modification, fais corriger par l'agent concerné puis redemande la validation.

Une fois validé, fais passer par le **scrum-master** la mention « Validé par l'utilisateur le <date> » dans `sprint-backlog.md`, et indique que le développement se pilote avec `/daily $ARGUMENTS`.
