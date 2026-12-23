package main

// Pion 영상 엔진. 기존 서버의 mediasoup worker 자리를 대신한다.
// mediasoup 과 달리 full ICE 이므로 폰이 먼저 패킷을 보내 NAT 를 뚫는다.

import (
	"context"
	"crypto/ecdsa"
	"crypto/elliptic"
	"crypto/rand"
	"crypto/sha256"
	"crypto/tls"
	"crypto/x509"
	"encoding/hex"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"log"
	"net"
	"strings"
	"sync"
	"time"

	"github.com/pion/dtls/v3"
	"github.com/pion/dtls/v3/pkg/crypto/selfsign"
	"github.com/pion/ice/v4"
	"github.com/pion/interceptor"
	"github.com/pion/interceptor/pkg/nack"
	"github.com/pion/interceptor/pkg/report"
	"github.com/pion/interceptor/pkg/twcc"
	"github.com/pion/rtcp"
	"github.com/pion/rtp"
	"github.com/pion/srtp/v3"
	"github.com/pion/stun/v4"
	"github.com/pion/transport/v5/packetio"
)

const twccURI = "http://www.ietf.org/id/draft-holmer-rmcat-transport-wide-cc-extensions-01"

type mediaEngine struct {
	mu         sync.Mutex
	transports map[string]*mediaTransport
	producers  map[string]*producer
	consumers  map[string]*consumer
	cert       tls.Certificate
	fp         string
	stunURLs   func() []string
}

type mediaTransport struct {
	eng         *mediaEngine
	id          string
	controlling bool
	agent       *ice.Agent

	mu       sync.Mutex
	conn     *ice.Conn
	remoteFP string
	haveFP   chan struct{}
	fpOnce   sync.Once
	closed   bool
	ufrag    string // 적용된 상대 ufrag

	dtlsBuf *packetio.Buffer
	chain   interceptor.Interceptor
	rtcpOut interceptor.RTCPWriter
	rtcpIn  interceptor.RTCPReader
	curRTCP []byte

	srtpMu sync.Mutex
	in     *srtp.Context // 읽기 루프에서만 사용
	out    *srtp.Context

	routeMu sync.RWMutex
	prods   map[uint32]*producer
	cons    map[uint32]*consumer
}

type producer struct {
	id     string
	t      *mediaTransport
	kind   string
	ssrc   uint32
	info   *interceptor.StreamInfo
	reader interceptor.RTPReader
	cur    []byte
	buf    []byte

	mu      sync.RWMutex
	paused  bool
	outs    map[string]*consumer
	lastPLI time.Time
	cap     float64
	stop    chan struct{}
	once    sync.Once
}

type consumer struct {
	id     string
	t      *mediaTransport
	p      *producer
	ssrc   uint32
	pt     uint8
	info   *interceptor.StreamInfo
	writer interceptor.RTPWriter

	mu      sync.Mutex
	paused  bool
	started bool
	resync  bool
	offset  uint16
	lastOut uint16
	loss    float64
}

func newMediaEngine(stunURLs func() []string) (*mediaEngine, error) {
	key, err := ecdsa.GenerateKey(elliptic.P256(), rand.Reader)
	if err != nil {
		return nil, err
	}
	cert, err := selfsign.SelfSign(key)
	if err != nil {
		return nil, err
	}
	return &mediaEngine{
		transports: map[string]*mediaTransport{}, producers: map[string]*producer{}, consumers: map[string]*consumer{},
		cert: cert, fp: fingerprint(cert.Certificate[0]), stunURLs: stunURLs,
	}, nil
}

func fingerprint(der []byte) string {
	sum := sha256.Sum256(der)
	parts := make([]string, len(sum))
	for i, b := range sum {
		parts[i] = strings.ToUpper(hex.EncodeToString([]byte{b}))
	}
	return strings.Join(parts, ":")
}

type rpcArgs struct {
	ID          string   `json:"id"`
	TransportID string   `json:"transportId"`
	ProducerID  string   `json:"producerId"`
	Direction   string   `json:"direction"`
	Kind        string   `json:"kind"`
	MimeType    string   `json:"mimeType"`
	ClockRate   uint32   `json:"clockRate"`
	SSRC        uint32   `json:"ssrc"`
	PT          uint8    `json:"payloadType"`
	TwccID      int      `json:"twccId"`
	Paused      bool     `json:"paused"`
	Fingerprint string   `json:"fingerprint"`
	Ufrag       string   `json:"usernameFragment"`
	Password    string   `json:"password"`
	Candidates  []string `json:"candidates"`
}

func (e *mediaEngine) call(method string, raw json.RawMessage) (any, error) {
	var a rpcArgs
	if err := json.Unmarshal(raw, &a); err != nil {
		return nil, err
	}
	if method == "createTransport" {
		return e.createTransport(a.ID, a.Direction)
	}
	e.mu.Lock()
	t, p, c := e.transports[a.TransportID], e.producers[a.ProducerID], e.consumers[a.ID]
	e.mu.Unlock()
	switch method {
	case "connect", "remoteIce", "restartIce", "produce", "consume":
		if t == nil {
			return nil, errors.New("transport not found")
		}
	}
	switch method {
	case "connect":
		t.setFingerprint(a.Fingerprint)
		return nil, nil
	case "remoteIce":
		return nil, t.remoteIce(a.Ufrag, a.Password, a.Candidates)
	case "restartIce":
		return t.restart()
	case "closeTransport":
		if t != nil {
			t.close()
		}
		return nil, nil
	case "produce":
		return nil, t.produce(a)
	case "consume":
		if p == nil {
			return nil, errors.New("producer not found")
		}
		return nil, t.consume(a, p)
	case "pauseProducer", "resumeProducer":
		if p != nil {
			p.mu.Lock()
			p.paused = method == "pauseProducer"
			p.mu.Unlock()
			p.keyframe(true)
		}
		return nil, nil
	case "closeProducer":
		if p != nil {
			p.close()
		}
		return nil, nil
	case "pauseConsumer", "resumeConsumer":
		if c != nil {
			c.mu.Lock()
			c.paused = method == "pauseConsumer"
			c.resync = true
			c.mu.Unlock()
			if method == "resumeConsumer" {
				c.p.keyframe(true)
			}
		}
		return nil, nil
	case "closeConsumer":
		if c != nil {
			c.close()
		}
		return nil, nil
	}
	return nil, fmt.Errorf("unknown method %s", method)
}

func (e *mediaEngine) closeAll() {
	e.mu.Lock()
	all := make([]*mediaTransport, 0, len(e.transports))
	for _, t := range e.transports {
		all = append(all, t)
	}
	e.mu.Unlock()
	for _, t := range all {
		t.close()
	}
}

func (e *mediaEngine) createTransport(id, direction string) (any, error) {
	var urls []*stun.URI
	for _, s := range e.stunURLs() {
		if u, err := stun.ParseURI(s); err == nil {
			urls = append(urls, u)
		}
	}
	pn, err := newPhoneNet()
	if err != nil {
		return nil, err
	}
	opts := []ice.AgentOption{
		ice.WithNet(pn),
		ice.WithUrls(urls),
		ice.WithNetworkTypes([]ice.NetworkType{ice.NetworkTypeUDP4, ice.NetworkTypeUDP6}),
		ice.WithCandidateTypes([]ice.CandidateType{ice.CandidateTypeHost, ice.CandidateTypeServerReflexive}),
		ice.WithMulticastDNSMode(ice.MulticastDNSModeQueryOnly),
		ice.WithSTUNGatherTimeout(2 * time.Second),
		ice.WithDisconnectedTimeout(8 * time.Second),
		ice.WithFailedTimeout(25 * time.Second),
	}
	if devLoopback {
		opts = append(opts, ice.WithIncludeLoopback())
	}
	agent, err := ice.NewAgentWithOptions(opts...)
	if err != nil {
		return nil, err
	}
	t := &mediaTransport{
		eng: e, id: id, agent: agent,
		// 받는 쪽 transport 는 서버가 offer 를 내므로 서버가 controlling 이다.
		controlling: direction == "recv",
		haveFP:      make(chan struct{}), dtlsBuf: packetio.NewBuffer(),
		prods: map[uint32]*producer{}, cons: map[uint32]*consumer{},
	}
	if t.chain, err = buildChain(); err != nil {
		return nil, err
	}
	t.rtcpOut = t.chain.BindRTCPWriter(interceptor.RTCPWriterFunc(t.writeRTCP))
	t.rtcpIn = t.chain.BindRTCPReader(interceptor.RTCPReaderFunc(func(b []byte, at interceptor.Attributes) (int, interceptor.Attributes, error) {
		return copy(b, t.curRTCP), at, nil
	}))

	cands, err := t.gather()
	if err != nil {
		_ = agent.Close()
		return nil, err
	}
	uf, pw, err := agent.GetLocalUserCredentials()
	if err != nil {
		return nil, err
	}
	_ = agent.OnConnectionStateChange(func(s ice.ConnectionState) {
		log.Printf("media %s ice=%s", id[:8], s)
	})
	e.mu.Lock()
	e.transports[id] = t
	e.mu.Unlock()
	return map[string]any{
		"iceParameters":  map[string]any{"usernameFragment": uf, "password": pw, "iceLite": false},
		"iceCandidates":  cands,
		"dtlsParameters": map[string]any{"role": "auto", "fingerprints": []any{map[string]string{"algorithm": "sha-256", "value": e.fp}}},
	}, nil
}

// gather 는 STUN 으로 폰의 공인 주소까지 알아낸 뒤 mediasoup 형식의 후보 목록을 만든다.
func (t *mediaTransport) gather() ([]map[string]any, error) {
	done := make(chan struct{})
	var once sync.Once
	if err := t.agent.OnCandidate(func(c ice.Candidate) {
		if c == nil {
			once.Do(func() { close(done) })
		} else if c.Type() == ice.CandidateTypeServerReflexive {
			// 공인 주소를 하나 알아냈으면 느린 STUN 서버를 끝까지 기다리지 않는다.
			time.AfterFunc(200*time.Millisecond, func() { once.Do(func() { close(done) }) })
		}
	}); err != nil {
		return nil, err
	}
	if err := t.agent.GatherCandidates(); err != nil {
		return nil, err
	}
	select {
	case <-done:
	case <-time.After(2 * time.Second):
	}
	cs, err := t.agent.GetLocalCandidates()
	if err != nil {
		return nil, err
	}
	out := []map[string]any{}
	for _, c := range cs {
		typ := "host"
		if c.Type() == ice.CandidateTypeServerReflexive {
			typ = "srflx"
		}
		out = append(out, map[string]any{
			"foundation": c.Foundation(), "priority": c.Priority(), "ip": c.Address(), "address": c.Address(),
			"protocol": "udp", "port": c.Port(), "type": typ,
		})
	}
	return out, nil
}

func (t *mediaTransport) setFingerprint(fp string) {
	t.mu.Lock()
	t.remoteFP = strings.ToUpper(fp)
	t.mu.Unlock()
	t.fpOnce.Do(func() { close(t.haveFP) })
}

func (t *mediaTransport) remoteIce(ufrag, pwd string, cands []string) error {
	if ufrag == "" || pwd == "" {
		return errors.New("missing ICE credentials")
	}
	for _, s := range cands {
		c, err := ice.UnmarshalCandidate(strings.TrimPrefix(s, "candidate:"))
		if err != nil || c.NetworkType().IsTCP() {
			continue
		}
		_ = t.agent.AddRemoteCandidate(c)
	}
	t.mu.Lock()
	defer t.mu.Unlock()
	if t.closed {
		return errors.New("transport closed")
	}
	if t.conn != nil {
		if t.ufrag != ufrag {
			t.ufrag = ufrag
			return t.agent.SetRemoteCredentials(ufrag, pwd)
		}
		return nil
	}
	var err error
	if t.controlling {
		t.conn, err = t.agent.StartDial(ufrag, pwd)
	} else {
		t.conn, err = t.agent.StartAccept(ufrag, pwd)
	}
	if err != nil {
		return err
	}
	t.ufrag = ufrag
	go t.readLoop(t.conn)
	go t.handshake()
	return nil
}

func (t *mediaTransport) restart() (any, error) {
	if err := t.agent.Restart("", ""); err != nil {
		return nil, err
	}
	if _, err := t.gather(); err != nil {
		return nil, err
	}
	uf, pw, err := t.agent.GetLocalUserCredentials()
	return map[string]any{"usernameFragment": uf, "password": pw, "iceLite": false}, err
}

func (t *mediaTransport) handshake() {
	select {
	case <-t.haveFP:
	case <-time.After(60 * time.Second):
		return
	}
	// 통로가 뚫리기 전에 시작하면 첫 응답을 보낼 곳이 없어 협상이 실패한다.
	ctx, cancel := context.WithTimeout(context.Background(), 60*time.Second)
	defer cancel()
	if err := t.agent.AwaitConnect(ctx); err != nil {
		log.Printf("media %s 직접 연결 실패: %v", t.id[:8], err)
		return
	}
	pc := &dtlsPipe{t: t}
	conn, err := dtls.Server(pc, pc.RemoteAddr(), &dtls.Config{
		Certificates:           []tls.Certificate{t.eng.cert},
		SRTPProtectionProfiles: []dtls.SRTPProtectionProfile{dtls.SRTP_AEAD_AES_128_GCM, dtls.SRTP_AES128_CM_HMAC_SHA1_80},
		ClientAuth:             dtls.RequireAnyClientCert,
		InsecureSkipVerify:     true, // 인증서 대신 시그널링으로 받은 지문을 검사한다
		ExtendedMasterSecret:   dtls.RequireExtendedMasterSecret,
		VerifyPeerCertificate: func(raw [][]byte, _ [][]*x509.Certificate) error {
			t.mu.Lock()
			want := t.remoteFP
			t.mu.Unlock()
			if len(raw) == 0 || fingerprint(raw[0]) != want {
				return errors.New("dtls fingerprint mismatch")
			}
			return nil
		},
	})
	if err == nil {
		err = conn.Handshake()
	}
	if err != nil {
		log.Printf("media %s dtls: %v", t.id[:8], err)
		return
	}
	state, ok := conn.ConnectionState()
	prof, ok2 := conn.SelectedSRTPProtectionProfile()
	if !ok || !ok2 {
		return
	}
	cfg := &srtp.Config{Profile: srtp.ProtectionProfile(prof)}
	if err = cfg.ExtractSessionKeysFromDTLS(&state, false); err != nil {
		log.Printf("srtp keys: %v", err)
		return
	}
	in, err1 := srtp.CreateContext(cfg.Keys.RemoteMasterKey, cfg.Keys.RemoteMasterSalt, cfg.Profile, srtp.SRTPNoReplayProtection(), srtp.SRTCPReplayProtection(64))
	out, err2 := srtp.CreateContext(cfg.Keys.LocalMasterKey, cfg.Keys.LocalMasterSalt, cfg.Profile)
	if err1 != nil || err2 != nil {
		log.Printf("srtp ctx: %v %v", err1, err2)
		return
	}
	t.srtpMu.Lock()
	t.in, t.out = in, out
	t.srtpMu.Unlock()
	log.Printf("media %s ready", t.id[:8])
	t.routeMu.RLock()
	for _, c := range t.cons {
		go c.p.keyframe(true)
	}
	t.routeMu.RUnlock()
	// DTLS 종료 알림을 받기 위해 계속 읽는다.
	b := make([]byte, 2048)
	for {
		if _, err := conn.Read(b); err != nil {
			return
		}
	}
}

func (t *mediaTransport) readLoop(conn *ice.Conn) {
	buf := make([]byte, 2048)
	var in *srtp.Context
	for {
		n, err := conn.Read(buf)
		if err != nil {
			_ = t.dtlsBuf.Close()
			return
		}
		if n < 2 {
			continue
		}
		pkt := buf[:n]
		switch {
		case pkt[0] >= 20 && pkt[0] <= 63:
			_, _ = t.dtlsBuf.Write(pkt, nil)
		case pkt[0] >= 128 && pkt[0] <= 191:
			if in == nil {
				t.srtpMu.Lock()
				in = t.in
				t.srtpMu.Unlock()
				if in == nil {
					continue
				}
			}
			if pkt[1] >= 192 && pkt[1] <= 223 {
				if dec, err := in.DecryptRTCP(nil, pkt, nil); err == nil {
					t.handleRTCP(dec)
				}
				continue
			}
			var h rtp.Header
			dec, err := in.DecryptRTP(nil, pkt, &h)
			if err != nil {
				continue
			}
			t.routeMu.RLock()
			p := t.prods[h.SSRC]
			t.routeMu.RUnlock()
			if p != nil {
				p.packet(dec)
			}
		}
	}
}

func (t *mediaTransport) handleRTCP(raw []byte) {
	t.curRTCP = raw
	b := make([]byte, len(raw)+16)
	_, _, _ = t.rtcpIn.Read(b, interceptor.Attributes{})
	pkts, err := rtcp.Unmarshal(raw)
	if err != nil {
		return
	}
	t.routeMu.RLock()
	defer t.routeMu.RUnlock()
	for _, pk := range pkts {
		switch v := pk.(type) {
		case *rtcp.PictureLossIndication:
			if c := t.cons[v.MediaSSRC]; c != nil {
				c.p.keyframe(false)
			}
		case *rtcp.FullIntraRequest:
			for _, f := range v.FIR {
				if c := t.cons[f.SSRC]; c != nil {
					c.p.keyframe(false)
				}
			}
		case *rtcp.ReceiverReport:
			for _, r := range v.Reports {
				if c := t.cons[r.SSRC]; c != nil {
					c.mu.Lock()
					c.loss = float64(r.FractionLost) / 256
					c.mu.Unlock()
				}
			}
		case *rtcp.SenderReport:
			if p := t.prods[v.SSRC]; p != nil {
				p.forwardSR(v)
			}
		}
	}
}

func (t *mediaTransport) writeRTCP(pkts []rtcp.Packet, _ interceptor.Attributes) (int, error) {
	raw, err := rtcp.Marshal(pkts)
	if err != nil {
		return 0, err
	}
	t.srtpMu.Lock()
	defer t.srtpMu.Unlock()
	if t.out == nil {
		return 0, nil
	}
	enc, err := t.out.EncryptRTCP(nil, raw, nil)
	if err != nil {
		return 0, err
	}
	return t.conn.Write(enc)
}

func (t *mediaTransport) writeRTP(h *rtp.Header, payload []byte, _ interceptor.Attributes) (int, error) {
	raw, err := (&rtp.Packet{Header: *h, Payload: payload}).Marshal()
	if err != nil {
		return 0, err
	}
	t.srtpMu.Lock()
	defer t.srtpMu.Unlock()
	if t.out == nil {
		return 0, nil
	}
	enc, err := t.out.EncryptRTP(nil, raw, nil)
	if err != nil {
		return 0, err
	}
	return t.conn.Write(enc)
}

func (t *mediaTransport) close() {
	t.mu.Lock()
	if t.closed {
		t.mu.Unlock()
		return
	}
	t.closed = true
	t.mu.Unlock()
	t.eng.mu.Lock()
	delete(t.eng.transports, t.id)
	t.eng.mu.Unlock()
	t.routeMu.RLock()
	ps, cs := []*producer{}, []*consumer{}
	for _, p := range t.prods {
		ps = append(ps, p)
	}
	for _, c := range t.cons {
		cs = append(cs, c)
	}
	t.routeMu.RUnlock()
	for _, p := range ps {
		p.close()
	}
	for _, c := range cs {
		c.close()
	}
	_ = t.chain.Close()
	_ = t.dtlsBuf.Close()
	go func() { _ = t.agent.Close() }()
}

func (t *mediaTransport) produce(a rpcArgs) error {
	if a.SSRC == 0 {
		return errors.New("producer needs an SSRC")
	}
	info := &interceptor.StreamInfo{
		ID: a.ProducerID, SSRC: a.SSRC, PayloadType: a.PT, MimeType: a.MimeType, ClockRate: a.ClockRate, Attributes: interceptor.Attributes{},
	}
	if a.TwccID > 0 {
		info.RTPHeaderExtensions = []interceptor.RTPHeaderExtension{{URI: twccURI, ID: a.TwccID}}
		info.RTCPFeedback = append(info.RTCPFeedback, interceptor.RTCPFeedback{Type: "transport-cc"})
	}
	if a.Kind == "video" {
		info.RTCPFeedback = append(info.RTCPFeedback, interceptor.RTCPFeedback{Type: "nack"})
	}
	p := &producer{id: a.ProducerID, t: t, kind: a.Kind, ssrc: a.SSRC, info: info, paused: a.Paused,
		outs: map[string]*consumer{}, buf: make([]byte, 2048), cap: 2_500_000, stop: make(chan struct{})}
	p.reader = t.chain.BindRemoteStream(info, interceptor.RTPReaderFunc(func(b []byte, at interceptor.Attributes) (int, interceptor.Attributes, error) {
		return copy(b, p.cur), at, nil
	}))
	t.routeMu.Lock()
	if t.prods[a.SSRC] != nil {
		t.routeMu.Unlock()
		return errors.New("SSRC already in use")
	}
	t.prods[a.SSRC] = p
	t.routeMu.Unlock()
	t.eng.mu.Lock()
	t.eng.producers[p.id] = p
	t.eng.mu.Unlock()
	if p.kind == "video" {
		go p.rateLoop()
	}
	return nil
}

func (p *producer) packet(raw []byte) {
	p.cur = raw
	n, _, err := p.reader.Read(p.buf, interceptor.Attributes{})
	if err != nil {
		return
	}
	var pkt rtp.Packet
	if err := pkt.Unmarshal(p.buf[:n]); err != nil {
		return
	}
	p.mu.RLock()
	defer p.mu.RUnlock()
	if p.paused {
		return
	}
	for _, c := range p.outs {
		c.send(&pkt)
	}
}

func (p *producer) forwardSR(sr *rtcp.SenderReport) {
	p.mu.RLock()
	defer p.mu.RUnlock()
	for _, c := range p.outs {
		cp := &rtcp.SenderReport{SSRC: c.ssrc, NTPTime: sr.NTPTime, RTPTime: sr.RTPTime, PacketCount: sr.PacketCount, OctetCount: sr.OctetCount}
		_, _ = c.t.rtcpOut.Write([]rtcp.Packet{cp}, nil)
	}
}

func (p *producer) keyframe(force bool) {
	if p.kind != "video" {
		return
	}
	p.mu.Lock()
	if !force && time.Since(p.lastPLI) < 400*time.Millisecond {
		p.mu.Unlock()
		return
	}
	p.lastPLI = time.Now()
	p.mu.Unlock()
	_, _ = p.t.rtcpOut.Write([]rtcp.Packet{&rtcp.PictureLossIndication{SenderSSRC: 1, MediaSSRC: p.ssrc}}, nil)
}

// rateLoop 는 받는 사람 쪽 손실을 보고 보내는 사람의 최대 전송률을 조절한다.
func (p *producer) rateLoop() {
	tick := time.NewTicker(time.Second)
	defer tick.Stop()
	for {
		select {
		case <-p.stop:
			return
		case <-tick.C:
		}
		worst := 0.0
		p.mu.Lock()
		for _, c := range p.outs {
			c.mu.Lock()
			if !c.paused && c.loss > worst {
				worst = c.loss
			}
			c.mu.Unlock()
		}
		switch {
		case worst > 0.10:
			p.cap = max(200_000, p.cap*(1-worst/2))
		case worst < 0.02:
			p.cap = min(2_500_000, p.cap*1.08)
		}
		br := p.cap
		p.mu.Unlock()
		_, _ = p.t.rtcpOut.Write([]rtcp.Packet{&rtcp.ReceiverEstimatedMaximumBitrate{SenderSSRC: 1, Bitrate: float32(br), SSRCs: []uint32{p.ssrc}}}, nil)
	}
}

func (p *producer) close() {
	p.once.Do(func() {
		close(p.stop)
		p.t.routeMu.Lock()
		delete(p.t.prods, p.ssrc)
		p.t.routeMu.Unlock()
		p.t.chain.UnbindRemoteStream(p.info)
		p.t.eng.mu.Lock()
		delete(p.t.eng.producers, p.id)
		p.t.eng.mu.Unlock()
		p.mu.RLock()
		cs := []*consumer{}
		for _, c := range p.outs {
			cs = append(cs, c)
		}
		p.mu.RUnlock()
		for _, c := range cs {
			c.close()
		}
	})
}

func (t *mediaTransport) consume(a rpcArgs, p *producer) error {
	info := &interceptor.StreamInfo{ID: a.ID, SSRC: a.SSRC, PayloadType: a.PT, MimeType: a.MimeType, ClockRate: a.ClockRate, Attributes: interceptor.Attributes{}}
	if p.kind == "video" {
		info.RTCPFeedback = []interceptor.RTCPFeedback{{Type: "nack"}}
	}
	c := &consumer{id: a.ID, t: t, p: p, ssrc: a.SSRC, pt: a.PT, paused: a.Paused, info: info}
	c.writer = t.chain.BindLocalStream(info, interceptor.RTPWriterFunc(t.writeRTP))
	t.routeMu.Lock()
	t.cons[c.ssrc] = c
	t.routeMu.Unlock()
	p.mu.Lock()
	p.outs[c.id] = c
	p.mu.Unlock()
	t.eng.mu.Lock()
	t.eng.consumers[c.id] = c
	t.eng.mu.Unlock()
	return nil
}

func (c *consumer) send(in *rtp.Packet) {
	c.mu.Lock()
	if c.paused {
		c.mu.Unlock()
		return
	}
	if !c.started {
		c.started, c.resync, c.offset = true, false, 0
		c.lastOut = in.SequenceNumber
	} else if c.resync {
		// 멈췄다 다시 시작할 때 순번이 비지 않게 이어 붙인다.
		c.resync = false
		c.offset = in.SequenceNumber - (c.lastOut + 1)
	}
	seq := in.SequenceNumber - c.offset
	if int16(seq-c.lastOut) > 0 {
		c.lastOut = seq
	}
	c.mu.Unlock()
	h := rtp.Header{Version: 2, Marker: in.Marker, PayloadType: c.pt, SequenceNumber: seq, Timestamp: in.Timestamp, SSRC: c.ssrc}
	_, _ = c.writer.Write(&h, in.Payload, interceptor.Attributes{})
}

func (c *consumer) close() {
	c.t.routeMu.Lock()
	delete(c.t.cons, c.ssrc)
	c.t.routeMu.Unlock()
	c.p.mu.Lock()
	delete(c.p.outs, c.id)
	c.p.mu.Unlock()
	c.t.eng.mu.Lock()
	delete(c.t.eng.consumers, c.id)
	c.t.eng.mu.Unlock()
	c.t.chain.UnbindLocalStream(c.info)
}

func buildChain() (interceptor.Interceptor, error) {
	reg := &interceptor.Registry{}
	gen, err := nack.NewGeneratorInterceptor(nack.GeneratorInterval(30 * time.Millisecond))
	if err != nil {
		return nil, err
	}
	res, err := nack.NewResponderInterceptor()
	if err != nil {
		return nil, err
	}
	rr, err := report.NewReceiverInterceptor()
	if err != nil {
		return nil, err
	}
	tw, err := twcc.NewSenderInterceptor()
	if err != nil {
		return nil, err
	}
	for _, f := range []interceptor.Factory{gen, res, rr, tw} {
		reg.Add(f)
	}
	return reg.Build("")
}

// dtlsPipe 는 같은 UDP 통로에서 DTLS 패킷만 골라 dtls 라이브러리에 넘긴다.
type dtlsPipe struct{ t *mediaTransport }

func (d *dtlsPipe) ReadFrom(b []byte) (int, net.Addr, error) {
	n, _, err := d.t.dtlsBuf.Read(b, nil)
	return n, d.RemoteAddr(), err
}
func (d *dtlsPipe) WriteTo(b []byte, _ net.Addr) (int, error) {
	// 통로가 잠깐 바뀌는 동안의 전송 실패는 UDP 유실과 같게 취급한다. DTLS 가 재전송한다.
	if _, err := d.t.conn.Write(b); err != nil && errors.Is(err, io.ErrClosedPipe) {
		return 0, err
	}
	return len(b), nil
}
func (d *dtlsPipe) Close() error                      { return nil }
func (d *dtlsPipe) LocalAddr() net.Addr               { return &net.UDPAddr{IP: net.IPv4zero} }
func (d *dtlsPipe) RemoteAddr() net.Addr              { return &net.UDPAddr{IP: net.IPv4(127, 0, 0, 1), Port: 1} }
func (d *dtlsPipe) SetDeadline(t time.Time) error     { return d.t.dtlsBuf.SetReadDeadline(t) }
func (d *dtlsPipe) SetReadDeadline(t time.Time) error { return d.t.dtlsBuf.SetReadDeadline(t) }
func (d *dtlsPipe) SetWriteDeadline(time.Time) error  { return nil }
