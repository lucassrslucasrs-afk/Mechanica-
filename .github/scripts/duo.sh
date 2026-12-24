#!/usr/bin/env bash
# Dois jogadores de verdade: liga um servidor dedicado e dois jogos no mesmo computador, com teclas e mouse simulados.
# Nas etapas "rede_ruim" a "para_ruim" a rede ganha 40 ms de atraso, mais ou menos 15, em cada sentido.
set -uo pipefail
base="$PWD/run-duo"
mkdir -p "$base/server" "$base/Ana" "$base/Bia"
echo "eula=true" > "$base/server/eula.txt" # aceita o contrato do Minecraft para este servidor de teste
printf 'online-mode=false\nlevel-type=minecraft\\:flat\ngenerate-structures=false\ngamemode=creative\ndifficulty=peaceful\nspawn-monsters=false\nview-distance=8\nsimulation-distance=8\nspawn-protection=0\nmax-tick-time=-1\nenforce-secure-profile=false\n' > "$base/server/server.properties"
for p in Ana Bia; do
  printf 'lang:pt_br\nonboardAccessibility:false\nskipMultiplayerWarning:true\njoinedFirstServer:true\npauseOnLostFocus:false\nrenderDistance:7\nsimulationDistance:7\nguiScale:2\ntutorialStep:none\nnarrator:0\nsoundCategory_master:0.0\nmaxFps:%s\nenableVsync:false\n' "${FPS:-60}" > "$base/$p/options.txt"
done
if [ "${MODS:-}" = 1 ]; then # os mais comuns, para ver se convivem
  .github/scripts/other-mods.sh "$base/server/mods" create jei jade lithium ferrite-core modernfix open-parties-and-claims
  for p in Ana Bia; do mkdir -p "$base/$p/mods"; cp "$base/server/mods/"*.jar "$base/$p/mods/"; .github/scripts/other-mods.sh "$base/$p/mods" sodium; done
fi
gradle="./gradlew --no-daemon --no-configuration-cache -Dorg.gradle.jvmargs=-Xmx600m --stacktrace"
$gradle prepareDuoServerRun prepareDuoARun prepareDuoBRun classes showcaseClasses > "$base/prepara.log" 2>&1 || { tail -n 60 "$base/prepara.log"; exit 1; }
timeout 1500 $gradle runDuoServer > "$base/server.log" 2>&1 &
server=$!
until grep -q 'Done (' "$base/server.log"; do kill -0 $server 2>/dev/null || { tail -n 80 "$base/server.log"; exit 1; }; sleep 1; done
export LIBGL_ALWAYS_SOFTWARE=1
timeout 1400 xvfb-run -a -s '-screen 0 1024x640x24' $gradle runDuoA > "$base/Ana.log" 2>&1 &
sleep 5
timeout 1400 xvfb-run -a -s '-screen 0 1024x640x24' $gradle runDuoB > "$base/Bia.log" 2>&1 &
bad=0
while kill -0 $server 2>/dev/null; do
  step=$(cat "$base/step" 2>/dev/null)
  if [ "$step" = rede_ruim ] && [ $bad = 0 ]; then sudo tc qdisc add dev lo root netem delay 40ms 15ms && bad=1; fi
  if [ "$step" = rede_boa ] && [ $bad = 1 ]; then sudo tc qdisc del dev lo root && bad=0; fi
  sleep 0.3
done
sleep 20
grep -hF '[duo]' "$base/server.log" "$base/Ana.log" "$base/Bia.log" | sed -E 's/^.*\[duo\]/[duo]/'
echo "--- avisos"
for f in server Ana Bia; do grep -E '/(WARN|ERROR|FATAL)\]|Exception' "$base/$f.log" | grep -iE 'mechanica|exception|error|desync|moved' | grep -vE 'VanillaPack|OpenAL|flite|SoundEngine|arrator|gradle' | cut -c1-260 | sed -E 's/^\[[0-9:]+\] //' | sort | uniq -c | sort -rn | head -15; done
grep -q '\[duo\] fim' "$base/server.log" || { grep -v oshi "$base/server.log" | grep -v FileUtil | tail -n 40; grep -B2 -A12 "Unreported exception" "$base/Ana.log" "$base/Bia.log"; exit 1; }
