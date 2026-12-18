#!/usr/bin/env bash
# Hook 2 - PreToolUse (Bash|PowerShell) : protection des actions sensibles.
# Les commandes sensibles (commit, push, suppression, publication, déploiement) ne sont jamais
# exécutées automatiquement : la décision est renvoyée à l'utilisateur ("ask").
# Les autres commandes suivent les permissions habituelles (sortie vide, exit 0).

input=$(cat)

# Extraction de tool_input.command (sans jq).
cmd=$(printf '%s' "$input" | grep -oE '"command"[[:space:]]*:[[:space:]]*"([^"\\]|\\.)*"' | head -n 1 \
  | sed -E 's/^"command"[[:space:]]*:[[:space:]]*"//; s/"$//')

[ -z "$cmd" ] && exit 0

# Début de commande : début de chaîne ou après un séparateur (; & | ( ` $( ou retour à la ligne échappé).
start='(^|[;&|(`]|\\n)[[:space:]]*'

reason=""
check() {
  if [ -z "$reason" ] && printf '%s' "$cmd" | grep -qiE "$1"; then
    reason="$2"
  fi
}

check "${start}(sudo[[:space:]]+)?git([[:space:]]+-[^[:space:]]+)*[[:space:]]+commit"       "git commit"
check "${start}(sudo[[:space:]]+)?git([[:space:]]+-[^[:space:]]+)*[[:space:]]+push"         "git push"
check "${start}git([[:space:]]+-[^[:space:]]+)*[[:space:]]+(reset[[:space:]]+--hard|clean|rm|tag|merge|rebase)" "opération git destructive ou de publication"
check "${start}(sudo[[:space:]]+)?(rm|rmdir|del|erase|rd|unlink|shred)([[:space:]]|$)"      "suppression de fichiers"
check "${start}(Remove-Item|ri)([[:space:]]|$)"                                             "suppression de fichiers (PowerShell)"
check "(^|[[:space:]])find[[:space:]].*-delete"                                             "suppression de fichiers (find -delete)"
check "${start}mvn([^;&|]*)[[:space:]](deploy|release:[a-z-]+)"                             "déploiement / publication Maven"
check "${start}(npm|yarn|pnpm)[[:space:]]+publish"                                          "publication de paquet"
check "${start}gh[[:space:]]+(pr[[:space:]]+(create|merge)|release|repo[[:space:]]+(create|delete))" "publication GitHub"
check "${start}(docker[[:space:]]+push|kubectl[[:space:]]+(apply|delete)|scp|rsync)"        "déploiement"

[ -z "$reason" ] && exit 0

# La commande est déjà échappée au format JSON ; on la tronque sans couper une séquence d'échappement.
shown=$(printf '%s' "$cmd" | cut -c1-200 | sed -E 's/(^|[^\\])((\\\\)*)\\$/\1\2/')

cat <<EOF
{"hookSpecificOutput":{"hookEventName":"PreToolUse","permissionDecision":"ask","permissionDecisionReason":"Action sensible détectée (${reason}) : validation humaine explicite requise avant exécution. Commande : ${shown}"}}
EOF
exit 0
