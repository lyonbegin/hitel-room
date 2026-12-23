// 시험용 STUN/TURN 서버. 배포에는 쓰지 않는다.
package main

import (
	"log"
	"net"
	"os"

	"github.com/pion/turn/v5"
)

func main() {
	ip := os.Args[1]
	pc, err := net.ListenPacket("udp4", "0.0.0.0:3478")
	if err != nil {
		log.Fatal(err)
	}
	_, err = turn.NewServer(turn.ServerConfig{Realm: "t",
		AuthHandler: func(ra *turn.RequestAttributes) (string, []byte, bool) {
			return ra.Username, turn.GenerateAuthKey(ra.Username, "t", "pw"), true
		},
		PacketConnConfigs: []turn.PacketConnConfig{{PacketConn: pc, RelayAddressGenerator: &turn.RelayAddressGeneratorStatic{RelayAddress: net.ParseIP(ip), Address: "0.0.0.0"}}}})
	if err != nil {
		log.Fatal(err)
	}
	select {}
}
