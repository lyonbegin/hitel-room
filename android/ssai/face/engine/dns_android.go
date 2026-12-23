package main

import (
	"context"
	"net"
	"time"
)

// 안드로이드에는 /etc/resolv.conf 가 없어서 Go 가 이름을 풀지 못한다. 공용 DNS 를 직접 쓴다.
func setupDNS() {
	servers := []string{"1.1.1.1:53", "8.8.8.8:53", "168.126.63.1:53", "[2606:4700:4700::1111]:53"}
	n := 0
	net.DefaultResolver = &net.Resolver{PreferGo: true, Dial: func(ctx context.Context, network, _ string) (net.Conn, error) {
		d := net.Dialer{Timeout: 3 * time.Second}
		var err error
		for range servers {
			s := servers[n%len(servers)]
			var c net.Conn
			if c, err = d.DialContext(ctx, network, s); err == nil {
				n++
				return c, nil
			}
			n++
		}
		return nil, err
	}}
}
