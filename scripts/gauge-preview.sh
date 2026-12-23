#!/usr/bin/env bash
set -euo pipefail
mkdir -p build/bench dist
javac -d build/bench src/main/java/fairmont/Liquid.java scripts/GaugePreview.java
s=src/main/resources/assets/fairmont/sounds
java -Djava.awt.headless=true -classpath build/bench fairmont.GaugePreview | ffmpeg -v error -y -f rawvideo -pix_fmt bgr24 -s 800x450 -r 30 -i pipe:0 -i "$s/gurgle.ogg" -i "$s/aerate.ogg" -filter_complex '[1:a]asplit[low1][low2];[2:a]asplit[hi1][hi2];[low1]adelay=1100:all=1[a];[low2]adelay=2800:all=1[b];[hi1]adelay=4500:all=1[c];[hi2]adelay=6170:all=1[d];[a][b][c][d]amix=inputs=4:normalize=0,volume=0.088,apad=whole_dur=10[fx]' -map 0:v -map '[fx]' -c:v libx264 -threads 3 -crf 15 -pix_fmt yuv420p -c:a aac -movflags +faststart dist/Fairmont-Instruments.mp4
