package main

// 폰의 네트워크 주소 목록을 얻는다. 안드로이드 11 이상은 표준 방법(netlink bind)을 막으므로
// 되는 방법을 찾을 때까지 차례로 시도하고, 모두 막히면 실제로 쓰이는 주소만이라도 알아낸다.

import (
	"errors"
	"fmt"
	"log"
	"net"
	"os"
	"strings"
	"sync"
	"time"

	"github.com/pion/transport/v5"
	"github.com/pion/transport/v5/stdnet"
	"github.com/pion/webrtc/v4"
)

type phoneNet struct {
	*stdnet.Net
	ifs []*transport.Interface
}

func (n *phoneNet) Interfaces() ([]*transport.Interface, error) { return n.ifs, nil }
func (n *phoneNet) InterfaceByIndex(i int) (*transport.Interface, error) {
	for _, f := range n.ifs {
		if f.Index == i {
			return f, nil
		}
	}
	return nil, fmt.Errorf("%w: index=%d", transport.ErrInterfaceNotFound, i)
}
func (n *phoneNet) InterfaceByName(s string) (*transport.Interface, error) {
	for _, f := range n.ifs {
		if f.Name == s {
			return f, nil
		}
	}
	return nil, fmt.Errorf("%w: %s", transport.ErrInterfaceNotFound, s)
}

var (
	netMu   sync.Mutex
	netLast string
)

// newPhoneNet 은 연결마다 새로 불러 Wi-Fi ↔ LTE 전환을 따라간다.
func newPhoneNet() (transport.Net, error) {
	skip := os.Getenv("HITEL_TEST_NET") // 시험용: 앞 방법들을 일부러 실패시킨다
	var how string
	var errs []error
	var base *stdnet.Net
	var ifs []*transport.Interface
	for _, m := range netModes() {
		m.use()
		n, err := stdnet.NewNet()
		base = n
		if err == nil && skip != "" {
			err = errors.New("시험용 차단")
		}
		if err == nil {
			ifs, _ = n.Interfaces()
			if usable(ifs) > 0 {
				how = m.name
				break
			}
			err = errors.New("쓸 수 있는 주소 없음")
		}
		errs = append(errs, fmt.Errorf("%s: %w", m.name, err))
	}
	if how == "" {
		if ifs = routeInterfaces(); len(ifs) == 0 {
			return nil, fmt.Errorf("네트워크 주소를 알 수 없습니다: %w", errors.Join(errs...))
		}
		how = "경로 조회"
	}
	// 목록에 빠진 주소가 있어도, 실제로 인터넷에 쓰는 주소(Wi-Fi 등)는 반드시 넣는다.
	if how != "경로 조회" {
		for _, r := range routeInterfaces() {
			as, _ := r.Addrs()
			if len(as) == 1 && !hasIP(ifs, as[0]) {
				ifs = append(append([]*transport.Interface{}, ifs...), r)
				how += "+경로 조회"
			}
		}
	}
	desc := how
	for _, f := range ifs {
		as, _ := f.Addrs()
		desc += " " + f.Name
		if f.Flags&net.FlagUp == 0 {
			desc += "(꺼짐)"
		}
		for _, a := range as {
			desc += "[" + a.String() + "]"
		}
	}
	netMu.Lock()
	if desc != netLast {
		netLast = desc
		log.Printf("네트워크: %s", desc)
		for _, e := range errs {
			log.Printf("네트워크 실패한 방법: %v", e)
		}
	}
	netMu.Unlock()
	return &phoneNet{Net: base, ifs: ifs}, nil
}

func usable(ifs []*transport.Interface) (n int) {
	for _, f := range ifs {
		if f.Flags&net.FlagUp == 0 || (f.Flags&net.FlagLoopback != 0 && !devLoopback) {
			continue
		}
		as, _ := f.Addrs()
		for _, a := range as {
			if ip, ok := a.(*net.IPNet); ok && !ip.IP.IsLinkLocalUnicast() {
				n++
			}
		}
	}
	return n
}

func hasIP(ifs []*transport.Interface, want net.Addr) bool {
	w, _, _ := net.ParseCIDR(want.String())
	for _, f := range ifs {
		if f.Flags&net.FlagUp == 0 {
			continue
		}
		as, _ := f.Addrs()
		for _, a := range as {
			if ip, _, err := net.ParseCIDR(a.String()); err == nil && ip.Equal(w) {
				return true
			}
		}
	}
	return false
}

// explain 은 직접 연결이 안 될 때 어느 주소끼리 시도했고 어디까지 갔는지 남긴다.
func explain(pc *webrtc.PeerConnection) {
	st := pc.GetStats()
	name := map[string]string{}
	for _, s := range st {
		if c, ok := s.(webrtc.ICECandidateStats); ok {
			name[c.ID] = fmt.Sprintf("%s %s:%d", c.CandidateType, c.IP, c.Port)
		}
	}
	n := 0
	for _, s := range st {
		if p, ok := s.(webrtc.ICECandidatePairStats); ok && n < 24 {
			n++
			log.Printf("  폰[%s] ↔ 상대[%s] %s 보냄%d 응답%d 받음%d", name[p.LocalCandidateID], name[p.RemoteCandidateID], p.State, p.RequestsSent, p.ResponsesReceived, p.RequestsReceived)
		}
	}
	if n == 0 {
		log.Printf("  시도한 주소 짝이 없음: 상대 주소를 알 수 없거나 상대 패킷이 하나도 오지 않음")
	}
}

func candidates(sdp string) (out []string) {
	for _, l := range strings.Split(sdp, "\n") {
		f := strings.Fields(l)
		if strings.HasPrefix(l, "a=candidate:") && len(f) > 7 && f[1] == "1" {
			out = append(out, f[7]+" "+f[2]+" "+f[4]+":"+f[5])
		}
	}
	return out
}

// routeInterfaces: 외부로 나갈 때 실제로 쓰는 내 주소를 운영체제에 물어본다. 패킷은 보내지 않는다.
func routeInterfaces() []*transport.Interface {
	var out []*transport.Interface
	for i, t := range []struct{ network, to string }{{"udp4", "1.1.1.1:53"}, {"udp6", "[2606:4700:4700::1111]:53"}} {
		c, err := net.DialTimeout(t.network, t.to, time.Second)
		if err != nil {
			continue
		}
		a, ok := c.LocalAddr().(*net.UDPAddr)
		_ = c.Close()
		if !ok || a.IP.IsUnspecified() {
			continue
		}
		bits := 8 * len(a.IP)
		if v4 := a.IP.To4(); v4 != nil {
			a.IP, bits = v4, 32
		}
		f := transport.NewInterface(net.Interface{Index: 1000 + i, MTU: 1400, Name: fmt.Sprintf("route%d", i), Flags: net.FlagUp | net.FlagMulticast})
		f.AddAddress(&net.IPNet{IP: a.IP, Mask: net.CIDRMask(bits, bits)})
		out = append(out, f)
	}
	return out
}

// selfTest 는 켜자마자 연결 정보를 직접 만들어 보고 결과를 기록에 남긴다.
func (d *door) selfTest(servers []webrtc.ICEServer) string {
	api, err := d.newAPI()
	if err != nil {
		return err.Error()
	}
	pc, err := api.NewPeerConnection(webrtc.Configuration{ICEServers: servers})
	if err != nil {
		return err.Error()
	}
	defer pc.Close()
	if _, err = pc.CreateDataChannel("t", nil); err != nil {
		return err.Error()
	}
	offer, err := pc.CreateOffer(nil)
	if err != nil {
		return err.Error()
	}
	done := webrtc.GatheringCompletePromise(pc)
	if err = pc.SetLocalDescription(offer); err != nil {
		return err.Error()
	}
	select {
	case <-done:
	case <-time.After(6 * time.Second):
	}
	sdp := pc.LocalDescription().SDP
	host, srflx := strings.Count(sdp, "typ host"), strings.Count(sdp, "typ srflx")
	log.Printf("자체 점검: 내부 주소 %d개, 공인 주소 %d개", host, srflx)
	if host+srflx == 0 {
		return "연결에 쓸 주소를 하나도 만들지 못했습니다"
	}
	return ""
}
