#!/bin/bash
# nat.sh <폰쪽 cone|symmetric> <손님쪽 cone|symmetric>  (hitel-phone/test/nat.sh 의 가상 공유기)
cd "$(dirname "$0")"; D=/tmp/fnat; rm -rf $D; mkdir -p $D
clean(){ for n in pub natp natc phone pc; do ip netns pids $n 2>/dev/null | xargs -r kill -9 2>/dev/null; ip netns del $n 2>/dev/null; done; }
clean; sleep 0.3
for n in pub natp natc phone pc; do ip netns add $n; ip -n $n link set lo up; done
ip -n pub link add br0 type bridge; ip -n pub addr add 203.0.113.1/24 dev br0; ip -n pub link set br0 up
i=2; for n in natp natc; do ip link add v$n type veth peer name w$n; ip link set v$n netns pub; ip link set w$n netns $n name wan; ip -n pub link set v$n master br0 up; ip -n $n addr add 203.0.113.$i/24 dev wan; ip -n $n link set wan up; i=$((i+1)); done
j=1; for p in "natp phone $1" "natc pc $2"; do set -- $p; ip link add a$1 type veth peer name b$1; ip link set a$1 netns $1 name lan; ip link set b$1 netns $2 name eth0; ip -n $1 addr add 10.0.$j.1/24 dev lan; ip -n $1 link set lan up; ip -n $2 addr add 10.0.$j.2/24 dev eth0; ip -n $2 link set eth0 up; ip -n $2 route add default via 10.0.$j.1
 ip netns exec $1 sysctl -qw net.ipv4.ip_forward=1
 o=""; [ "$3" = symmetric ] && o="--random-fully"
 ip netns exec $1 iptables -t nat -A POSTROUTING -o wan -j MASQUERADE $o
 ip netns exec $1 iptables -A INPUT -i wan -m conntrack --ctstate ESTABLISHED,RELATED -j ACCEPT; ip netns exec $1 iptables -A INPUT -i wan -j DROP
 ip netns exec $1 iptables -A FORWARD -i wan -m conntrack --ctstate ESTABLISHED,RELATED -j ACCEPT; ip netns exec $1 iptables -A FORWARD -i wan -j DROP; j=$((j+1)); done
export HITEL_PHONE_SECRET=$(openssl rand -hex 24) HITEL_RELAY_URL=http://203.0.113.1:3000 APP_LOG=$D/app.log
ip netns exec pub /tmp/fb/testturn 203.0.113.1 >$D/turn.log 2>&1 &
ip netns exec pub env TURN_URL=turn:203.0.113.1:3478 TURN_USERNAME=u TURN_CREDENTIAL=pw PORT=3000 STUN_URLS=stun:203.0.113.1:3478 bun ${RELAY:-/tmp/fb/hitel-relay.tsx} >$D/relay.log 2>&1 &
[ -n "$BLOCK" ] && { ip netns exec natc iptables -I FORWARD -p udp ! --dport 3478 -o wan -j DROP; export UPGRADE='nsenter --net=/run/netns/natc iptables -D FORWARD 1'; }
sleep 1; ip netns exec phone node app.mjs & sleep 3.5
ip netns exec pub iptables -A INPUT -p tcp --dport 3000; ip netns exec pub iptables -A OUTPUT -p tcp --sport 3000
timeout 150 ip netns exec pc env -u HTTPS_PROXY -u HTTP_PROXY -u https_proxy -u http_proxy BASE=http://203.0.113.1:3000 INSECURE=1 APP_PID=$(pgrep -xf 'node app.mjs' | tail -1) node view.mjs; S=$?
echo "연결 서버를 지난 바이트(받음/보냄):" $(ip netns exec pub iptables -nvxL INPUT | awk '/dpt:3000/{print $2}') / $(ip netns exec pub iptables -nvxL OUTPUT | awk '/spt:3000/{print $2}')
grep -E '연결됨|안 됨' $D/app.log; clean; exit $S
