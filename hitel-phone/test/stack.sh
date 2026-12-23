#!/bin/bash
# 사용법: stack.sh start|stop
D=/tmp/hstack; mkdir -p $D; cd $(cd $(dirname $0)/.. && pwd)
if [ "$1" = stop ]; then for f in $D/*.pid; do kill $(cat $f) 2>/dev/null; rm -f $f; done; exit; fi
export ENGINE_SECRET=engine-secret-engine-secret TEST_LOGIN_KEY=test-login-key-1234 HITEL_PHONE_SECRET=0123456789abcdef0123456789abcdef0123 HITEL_DATA_DIR=$D HITEL_RELAY_URL=${RELAY:-http://localhost:3000}
rm -f $D/users.json
[ -z "$NORELAY" ] && { (cd relay; PORT=3000 STUN_URLS=${STUN:-stun:127.0.0.1:3478} setsid node server.mjs >$D/relay.log 2>&1 & echo $! >$D/relay.pid); }
sleep 0.5
(ENGINE_PORT=18081 PORT=18080 setsid build/engine-host >$D/engine.log 2>&1 & echo $! >$D/engine.pid)
(NODE_ENV=production HOST=127.0.0.1 PORT=18080 ENGINE_PORT=18081 JWT_SECRET=jwt-secret-for-test-only MEDIASOUP_ANNOUNCED_ADDRESS=unused CORS_ORIGINS=http://localhost TEST_LOGIN_ENABLED=true MEDIASOUP_WORKERS=1 setsid test/node_modules/node-linux-x64/bin/node $NODE_EXTRA server/out/boot.js >$D/node.log 2>&1 & echo $! >$D/node.pid)
sleep 4; tail -3 $D/engine.log; tail -8 $D/node.log
