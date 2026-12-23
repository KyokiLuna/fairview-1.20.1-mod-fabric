#!/usr/bin/env bash
set -euo pipefail
mkdir -p build/story-probe
if [[ ! -e build/story-probe/saves/Studio ]]; then
 python3 scripts/world.py "${1:-../Fairmont-Avenue-II-Prism.zip}" build/story-probe/saves/Studio
fi
gamescope --backend headless -w 1080 -h 720 -W 1080 -H 720 -- env ALSOFT_DRIVERS=null ./gradlew --offline --console=plain --max-workers=3 -Pprobe runClient >build/client.log 2>&1
grep -E 'ROUTE|^BUILD|Caused by:' build/client.log | tail -45
grep -Eq 'ROUTE (COMPLETE|SAVE)' build/client.log
if grep -Eq 'CAMERA LOST|ROUTE timeout|ROUTE STUCK' build/client.log; then exit 1; fi
