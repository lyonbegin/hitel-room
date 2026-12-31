#!/bin/sh
# 마을 하나를 처음부터 끝까지 만든다: sh make.sh 마을번호(0~7) [작업폴더]
# 먼저: pip install bpy OpenEXR opencv-python-headless pillow numpy  (화면 묶기는 village 폴더에서 npm install)
set -e; N=$1; W=${2:-/tmp/skin$N}; H=$(cd "$(dirname "$0")" && pwd); A=$H/../../../app/src/main/assets/village
PPU=84 SPP=48 python3 "$H/bake.py" "$W/o" | grep -v DONE || true
SPP=48 python3 "$H/back.py" "$W/back.png" >/dev/null
python3 "$H/pack.py" "$W/o" "$W/back.png" "$N" "$A"; cd "$H/../.." && node build.mjs
