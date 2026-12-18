---
description: Rétrospective - bilan du sprint avec les retours des agents et actions d'amélioration pour le sprint suivant
argument-hint: <sprint-id> (ex. sprint-1)
---

# Rétrospective - $ARGUMENTS

Tu es l'**orchestrateur** du workflow Scrum MéridiaTrack (voir `docs/design/workflow-spec.md` §3.6 et `CLAUDE.md`). Tu délègues aux sous-agents avec l'outil Agent.

## 0. Contrôles préalables

- Si `$ARGUMENTS` est vide, demande l'identifiant du sprint et arrête-toi.
- Vérifie que `sprint/$ARGUMENTS/sprint-review.md` existe. Sinon, signale que la Sprint Review n'a pas eu lieu et demande s'il faut continuer quand même.

## 1. Retours des agents

Demande en parallèle à **product-owner**, **dev-api**, **dev-tests** et **dev-qualite** un retour court sur le sprint `$ARGUMENTS`, à partir de `sprint/$ARGUMENTS/` (sprint-backlog, daily-log, sprint-review) :
- ce qui a bien fonctionné ;
- ce qui les a gênés (consignes floues, dépendances, boucles de correction, blocages) ;
- une proposition d'amélioration concrète.

Ces agents ne modifient aucun fichier pendant la rétrospective.

## 2. Analyse et compte rendu - scrum-master

Délègue au **scrum-master**, en lui transmettant les retours des agents :
- analyser le déroulement du sprint (objectif atteint ou non, User Stories reportées, nombre de cycles de correction, blocages, validations humaines) ;
- rédiger `sprint/$ARGUMENTS/retrospective.md` avec les trois parties obligatoires :
  1. Ce qui a bien fonctionné.
  2. Ce qui doit être amélioré.
  3. Actions concrètes et mesurables pour le prochain sprint (action, responsable, critère de réussite).

## 3. Restitution

Présente les actions proposées à l'utilisateur et demande s'il souhaite en retirer, en modifier ou en ajouter. Une fois les actions confirmées, rappelle qu'elles seront reprises au prochain `/sprint-planning`.

Si une action implique une modification de la configuration (agents, commandes, hooks, `CLAUDE.md`), propose la modification sans l'appliquer : elle nécessite l'accord explicite de l'utilisateur.
