#!/usr/bin/env bash
# Baixa do Modrinth a versao mais nova de cada mod para NeoForge 1.21.1, e o que ela exige. Uso: other-mods.sh <pasta mods> <mod>...
set -euo pipefail
folder=$1
shift
mkdir -p "$folder"
declare -A done=()
get() {
  [ -z "${done[$1]:-}" ] || return 0
  local info file
  info=$(curl -fsSL -A 'mechanica-ci' -G "https://api.modrinth.com/v2/project/$1/version" --data-urlencode 'loaders=["neoforge"]' --data-urlencode 'game_versions=["1.21.1"]' \
    | jq -c '[.[] | select(.version_type == "release")] + . | .[0]')
  done[$1]=1
  done[$(jq -r .project_id <<< "$info")]=1
  file=$(jq -r '.files | (map(select(.primary)) + .)[0] | .url + " " + .filename' <<< "$info")
  curl -fsSL -A 'mechanica-ci' -o "$folder/${file#* }" "${file%% *}"
  echo "outro mod: ${file#* }"
  for need in $(jq -r '.dependencies[] | select(.dependency_type == "required") | .project_id // empty' <<< "$info"); do get "$need"; done
}
for mod in "$@"; do get "$mod"; done
