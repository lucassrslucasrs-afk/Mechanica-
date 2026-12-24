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
printf 'online-mode=false\nlevel-seed=mechanica\n' > server.properties

fail() {
  echo "FALHOU: $1"
  tail -n 80 "$log" || true
  kill "$server" 2>/dev/null || true
  exit 1
}

# Espera uma linha nova no registro e a mostra.
answer() {
  for _ in $(seq 120); do
    if line=$(tail -n "+$((seen + 1))" "$log" | grep -E "$1" | head -1) && [ -n "$line" ]; then echo "$line"; return 0; fi
    sleep 1
  done
  return 1
}

# Num mundo normal: cada jazida existe, longe da outra, e nasce com minerio.
lodes() {
  for kind in coal copper iron; do
    seen=$(wc -l < "$log")
    echo "locate structure mechanica:${kind}_lode" >&3
    found=$(answer 'nearest|Could not find|Incorrect') || fail "sem resposta sobre a jazida de $kind"
    place=$(echo "$found" | grep -oE '\[-?[0-9]+, [^,]*, -?[0-9]+\]' | tail -1) || fail "nenhuma jazida de $kind: $found"
    x=$(echo "$place" | grep -oE '\-?[0-9]+' | head -1); z=$(echo "$place" | grep -oE '\-?[0-9]+' | tail -1)
    echo "forceload add $((x - 16)) $((z - 16)) $((x + 32)) $((z + 32))" >&3
    sleep 8
    seen=$(wc -l < "$log")
    total=0
    for low in 40 70 100 130 160 190; do
      for dx in 0 16; do for dz in 0 16; do
        echo "fill $((x + dx - 8)) $low $((z + dz - 8)) $((x + dx + 7)) $((low + 29)) $((z + dz + 7)) minecraft:air replace mechanica:${kind}_lode" >&3
      done; done
    done
    sleep 3
    total=$(tail -n "+$((seen + 1))" "$log" | grep -oE 'filled [0-9]+ block' | grep -oE '[0-9]+' | paste -sd+ | bc)
    [ "${total:-0}" -ge 20 ] || fail "a jazida de $kind em $x $z so tem ${total:-0} blocos de minerio"
    echo "jazida de $kind em x $x, z $z: $total blocos de minerio"
  done
}

# O quadro de contratos acha vilas de verdade, a mais de 300 blocos.
board() {
  echo "forceload add 0 0" >&3
  sleep 5
  echo "setblock 0 250 0 mechanica:contract_board" >&3
  sleep 1
  seen=$(wc -l < "$log")
  begin=$(date +%s%N)
  echo "mechanica board 0 250 0" >&3
  found=$(answer 'known village|no contract board|Incorrect|not loaded') || fail "o quadro nao respondeu"
  echo "$found (em $(( ($(date +%s%N) - begin) / 1000000 )) ms, com ate 1 s de espera do proprio teste)"
  echo "$found" | grep -qE 'Board: [12] known' || fail "o quadro nao achou vila"
  echo "setblock 0 250 0 minecraft:air" >&3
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
  [ "$round" = 2 ] || { lodes; board; }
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
