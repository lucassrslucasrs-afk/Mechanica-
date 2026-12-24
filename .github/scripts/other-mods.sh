#!/usr/bin/env bash
# Baixa do Modrinth a versao mais nova de cada mod para NeoForge 1.21.1. Uso: other-mods.sh <pasta mods> <mod>...
set -euo pipefail
folder=$1
shift
mkdir -p "$folder"
for mod in "$@"; do
  file=$(curl -fsSL -A 'mechanica-ci' -G "https://api.modrinth.com/v2/project/$mod/version" --data-urlencode 'loaders=["neoforge"]' --data-urlencode 'game_versions=["1.21.1"]' \
    | jq -r '[.[] | select(.version_type == "release")] + . | .[0].files | (map(select(.primary)) + .)[0] | .url + " " + .filename')
  curl -fsSL -A 'mechanica-ci' -o "$folder/${file#* }" "${file%% *}"
  echo "outro mod: ${file#* }"
done
