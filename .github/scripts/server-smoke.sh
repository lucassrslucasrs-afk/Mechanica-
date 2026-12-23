#!/usr/bin/env bash
# Instalacao limpa: baixa um servidor NeoForge novo, poe so o JAR do mod, liga, desliga e liga de novo no mesmo mundo.
# Uso: server-smoke.sh <jar do mod> <versao do NeoForge> <pasta de trabalho>
# Escreve eula=true, ou seja, aceita o contrato do Minecraft (https://aka.ms/MinecraftEULA) para este servidor de teste.
set -euo pipefail

jar=$(realpath "$1")
version=$2
folder=$3
start_seconds=${START_SECONDS:-300}
stop_seconds=${STOP_SECONDS:-120}

mkdir -p "$folder/mods"
cp "$jar" "$folder/mods/"
cd "$folder"
if [ ! -f run.sh ]; then
  curl -fsSL -o installer.jar "https://maven.neoforged.net/releases/net/neoforged/neoforge/$version/neoforge-$version-installer.jar"
  java -jar installer.jar --installServer > installer.log
fi
echo "eula=true" > eula.txt
echo "online-mode=false" > server.properties

fail() {
  echo "FALHOU: $1"
  tail -n 80 "$log" || true
  kill "$server" 2>/dev/null || true
  exit 1
}

for round in 1 2; do
  log="server-$round.log"
  rm -f console
  mkfifo console
  bash run.sh nogui < console > "$log" 2>&1 &
  server=$!
  exec 3> console # mantem o console aberto
  waited=0
  until grep -q 'Done (' "$log"; do
    kill -0 "$server" 2>/dev/null || fail "o servidor caiu ao ligar (vez $round)"
    [ "$waited" -lt "$start_seconds" ] || fail "o servidor nao ligou em $start_seconds s (vez $round)"
    sleep 1
    waited=$((waited + 1))
  done
  echo "mechanica recipe mechanica:shaft" >&3
  echo "save-all flush" >&3
  sleep 5
  echo "stop" >&3
  exec 3>&-
  waited=0
  while kill -0 "$server" 2>/dev/null; do
    [ "$waited" -lt "$stop_seconds" ] || fail "o servidor nao desligou em $stop_seconds s (vez $round)"
    sleep 1
    waited=$((waited + 1))
  done
  wait "$server" || fail "o servidor terminou com erro (vez $round)"
  if grep -E '/(ERROR|FATAL)\]' "$log" | grep -qi mechanica; then
    grep -E '/(ERROR|FATAL)\]' "$log" | grep -i mechanica
    fail "o mod registrou erros (vez $round)"
  fi
  echo "vez $round: ligou, respondeu e desligou sem erro"
done
