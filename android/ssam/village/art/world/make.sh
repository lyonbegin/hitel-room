#!/bin/sh
# 마을 하나를 처음부터 끝까지: sh make.sh 마을(paper clay tin ceram snow yarn steam) [작업폴더]
# 번호: paper 0, clay 2, tin 3, ceram 4, snow 5, yarn 6, steam 7. 나무 장난감(1)은 ../toy/make.sh
set -e; T=$1; H=$(cd "$(dirname "$0")" && pwd); A=$H/../../../app/src/main/assets/village
case $T in paper)N=0;;clay)N=2;;tin)N=3;;ceram)N=4;;snow)N=5;;yarn)N=6;;steam)N=7;;*)echo "모르는 마을 $T";exit 1;;esac
W=${2:-/tmp/w$N}; (STEP=0/2 SKIP=1 python3 "$H/bake.py" $T "$W" & STEP=1/2 SKIP=1 python3 "$H/bake.py" $T "$W"; wait) | grep FAIL || true
[ -f "$W/back.png" ] || python3 "$H/back.py" $T "$W/back.png" >/dev/null
python3 "$H/skin.py" $T "$W/skin.json"; SKIN_JSON="$W/skin.json" python3 "$H/../toy/pack.py" "$W" "$W/back.png" $N "$A"; cd "$H/../.." && node build.mjs
