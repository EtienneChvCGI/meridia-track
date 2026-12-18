#!/usr/bin/env bash
# Hook 1 - PostToolUse (Edit|Write) : compilation automatique après modification d'un fichier Java.
# Succès : exit 0. Échec de compilation : exit 2, erreurs renvoyées à Claude sur stderr.

input=$(cat)

# Extraction de tool_input.file_path (sans jq : JSON simple, chemin échappé).
file_path=$(printf '%s' "$input" | grep -oE '"file_path"[[:space:]]*:[[:space:]]*"([^"\\]|\\.)*"' | head -n 1 \
  | sed -E 's/^"file_path"[[:space:]]*:[[:space:]]*"//; s/"$//')

case "$file_path" in
  *.java) ;;
  *) exit 0 ;;
esac

project_dir="${CLAUDE_PROJECT_DIR:-.}"
cd "$project_dir" || exit 0

if ! command -v mvn >/dev/null 2>&1; then
  echo "Hook compile-java : mvn introuvable dans le PATH, compilation non vérifiée." >&2
  exit 0
fi

# Compile le projet Maven qui contient le fichier (racine ou sous-projet, ex. backlog-mcp/).
file_unix=$(printf '%s' "$file_path" | sed 's/\\\\/\//g')
module_dir=$(dirname "$file_unix")
while [ -n "$module_dir" ] && [ "$module_dir" != "." ] && [ "$module_dir" != "/" ] && [ ! -f "$module_dir/pom.xml" ]; do
  parent=$(dirname "$module_dir")
  [ "$parent" = "$module_dir" ] && break
  module_dir="$parent"
done
pom="pom.xml"
[ -f "$module_dir/pom.xml" ] && pom="$module_dir/pom.xml"

output=$(mvn -q -f "$pom" compile 2>&1)
status=$?

if [ $status -ne 0 ]; then
  {
    echo "Échec de compilation après modification de $file_path (mvn -q -f $pom compile, code $status)."
    echo "Erreurs :"
    printf '%s\n' "$output" | grep -E '\[ERROR\]|error:' | head -n 40
    [ -z "$(printf '%s\n' "$output" | grep -E '\[ERROR\]|error:')" ] && printf '%s\n' "$output" | tail -n 40
    echo "Corrige ces erreurs avant de continuer (rôle : dev-api)."
  } >&2
  exit 2
fi

exit 0
