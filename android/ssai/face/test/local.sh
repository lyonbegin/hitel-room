#!/bin/bash
# 한 컴퓨터 안에서 전체 흐름을 시험한다. 엔진은 /tmp/fb/face 에 먼저 빌드하고, 연결 서버는 hitel-phone/relay-function/index.tsx 를 /tmp/fb/hitel-relay.tsx 로 둔다.
cd "$(dirname "$0")"; pkill -x testturn; pkill -x face; sleep 0.3
export HITEL_PHONE_SECRET=$(openssl rand -hex 24) HITEL_RELAY_URL=http://localhost:3000 HITEL_DEV_LOOPBACK=1 no_proxy=localhost,127.0.0.1 NO_PROXY=localhost,127.0.0.1
/tmp/fb/testturn 127.0.0.1 & T=$!
PORT=3000 STUN_URLS=stun:127.0.0.1:3478 bun ${RELAY:-/tmp/fb/hitel-relay.tsx} > /tmp/face-relay.log 2>&1 & R=$!
sleep 1; node app.mjs & A=$!; sleep 2.5
[ -n "$KILL" ] && export KILL_RELAY=$R
APP_PID=$A FULL=1 SHOT=/tmp/face-view.png node view.mjs; S=$?
kill $A $R $T 2>/dev/null; grep -E '연결됨|panic|BITRATE|CODEC|DATA' /tmp/face-app.log | sort | uniq -c | head -12; exit $S
