#!/usr/bin/env bash
# Run from the repository root. Single process group, isolated build and save.
set -euo pipefail
mkdir -p local/wing-results
mkdir local/wing-sandbox
trap 'if [[ -d local/wing-sandbox && ! -L local/wing-sandbox ]]; then cp -f local/wing-sandbox/logs/latest.log local/wing-results/game.log 2>/dev/null || true; rm -rf --one-file-system local/wing-sandbox; fi' EXIT
printf '%s\n' 'onboardAccessibility:false' 'guiScale:2' 'renderDistance:2' 'simulationDistance:5' 'graphicsMode:0' 'enableVsync:false' 'maxFps:30' 'lang:pt_br' 'pauseOnLostFocus:false' 'soundCategory_master:0.0' > local/wing-sandbox/options.txt
export LIBGL_ALWAYS_SOFTWARE=1 LP_NUM_THREADS=2 ALSOFT_DRIVERS=null
xvfb-run -a -s '-screen 0 1280x800x24' ./gradlew --offline --project-cache-dir local/wing-cache --no-daemon --max-workers 2 -Dorg.gradle.jvmargs=-Xmx1100m -I tools/wings-lab.init.gradle runClient
grep -q 'WINGLAB PASS persistence' local/wing-sandbox/logs/latest.log
for stage in SERVER CROSSING PVP COLLECTION RESTRICTION; do
    grep -q "WINGLAB $stage PASS" local/wing-sandbox/logs/latest.log
done
grep -q 'WINGLAB PASS$' local/wing-sandbox/logs/latest.log
