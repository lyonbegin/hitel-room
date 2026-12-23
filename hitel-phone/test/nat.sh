#!/bin/bash
# nat.sh <폰쪽 cone|symmetric> <PC쪽 cone|symmetric> [turn]
cd $(cd $(dirname $0)/.. && pwd); D=/tmp/hnat; rm -rf $D; mkdir -p $D
clean(){ for n in pub natp natc phone pc; do ip netns pids $n 2>/dev/null | xargs -r kill -9 2>/dev/null; ip netns del $n 2>/dev/null; done; }
clean; sleep 0.3
for n in pub natp natc phone pc; do ip netns add $n; ip -n $n link set lo up; done
link(){ ip link add $2$1 type veth peer name $1$2; ip link set $2$1 netns $1 name $5; ip link set $1$2 netns $2 name $6; ip -n $1 addr add $3 dev $5; ip -n $2 addr add $4 dev $6; ip -n $1 link set $5 up; ip -n $2 link set $6 up; }
ip -n pub link add br0 type bridge; ip -n pub addr add 203.0.113.1/24 dev br0; ip -n pub link set br0 up
i=2; for n in natp natc; do ip link add v$n type veth peer name w$n; ip link set v$n netns pub; ip link set w$n netns $n name wan; ip -n pub link set v$n master br0 up; ip -n $n addr add 203.0.113.$i/24 dev wan; ip -n $n link set wan up; i=$((i+1)); done
j=1; for p in "natp phone $1" "natc pc $2"; do set -- $p; ip link add a$1 type veth peer name b$1; ip link set a$1 netns $1 name lan; ip link set b$1 netns $2 name eth0; ip -n $1 addr add 10.0.$j.1/24 dev lan; ip -n $1 link set lan up; ip -n $2 addr add 10.0.$j.2/24 dev eth0; ip -n $2 link set eth0 up; ip -n $2 route add default via 10.0.$j.1
 ip netns exec $1 sysctl -qw net.ipv4.ip_forward=1
 o=""; [ "$3" = symmetric ] && o="--random-fully"
 ip netns exec $1 iptables -t nat -A POSTROUTING -o wan -j MASQUERADE $o
 ip netns exec $1 iptables -A INPUT -i wan -m conntrack --ctstate ESTABLISHED,RELATED -j ACCEPT; ip netns exec $1 iptables -A INPUT -i wan -j DROP
 ip netns exec $1 iptables -A FORWARD -i wan -m conntrack --ctstate ESTABLISHED,RELATED -j ACCEPT; ip netns exec $1 iptables -A FORWARD -i wan -j DROP; j=$((j+1)); done
T=""; [ -n "$TURN" ] && T="TURN_URL=turn:203.0.113.1:3478 TURN_USERNAME=u TURN_CREDENTIAL=pw"
export ENGINE_SECRET=engine-secret-engine-secret TEST_LOGIN_KEY=k1234567 HITEL_PHONE_SECRET=0123456789abcdef0123456789abcdef0123 HITEL_DATA_DIR=$D HITEL_RELAY_URL=http://203.0.113.1:3000
ip netns exec pub build/testturn 203.0.113.1 >$D/turn.log 2>&1 &
(cd relay; ip netns exec pub env $T PORT=3000 STUN_URLS=stun:203.0.113.1:3478 node server.mjs >$D/relay.log 2>&1 &)
sleep 0.7
ENGINE_PORT=18081 PORT=18080 ip netns exec phone build/engine-host >$D/engine.log 2>&1 &
NODE_ENV=production HOST=127.0.0.1 PORT=18080 ENGINE_PORT=18081 JWT_SECRET=x1 MEDIASOUP_ANNOUNCED_ADDRESS=x CORS_ORIGINS=x TEST_LOGIN_ENABLED=true MEDIASOUP_WORKERS=1 ip netns exec phone test/node_modules/node-linux-x64/bin/node server/out/server.js >$D/node.log 2>&1 &
sleep 4
# 폰에서 나가는 접속이 Railway 역할 서버를 통해 얼마나 흐르는지 센다
ip netns exec pub iptables -A INPUT -p tcp --dport 3000 ; ip netns exec pub iptables -A OUTPUT -p tcp --sport 3000
ip netns exec pub iptables -A INPUT -p udp --dport 3478; ip netns exec pub iptables -A OUTPUT -p udp --sport 3478
timeout 200 ip netns exec pc env -u HTTPS_PROXY -u HTTP_PROXY -u https_proxy -u http_proxy node test/natclient.mjs
echo "Railway 역할 서버 바이트(받음/보냄):" $(ip netns exec pub iptables -nvxL INPUT | awk '/dpt:3000/{print $2}') / $(ip netns exec pub iptables -nvxL OUTPUT | awk '/spt:3000/{print $2}') "| TURN/STUN:" $(ip netns exec pub iptables -nvxL INPUT | awk '/dpt:3478/{print $2}') / $(ip netns exec pub iptables -nvxL OUTPUT | awk '/spt:3478/{print $2}')
clean
