package main

// 얼굴 영상 한 방향 송신. 연결 방식은 hitel-phone/engine 의 door.go 를 그대로 따르고, 방과 웹 전달만 뺐다.

import (
	"context"
	"encoding/json"
	"errors"
	"log"
	"strings"
	"sync"
	"sync/atomic"
	"time"

	"github.com/pion/interceptor"
	"github.com/pion/rtcp"
	"github.com/pion/webrtc/v4"
	"github.com/pion/webrtc/v4/pkg/media"
)

const (
	minBitrate = 150_000
	maxBitrate = 1_600_000
)

var errTaken = errors.New("taken")

type door struct {
	mu      sync.Mutex
	viewer  string // 처음 연결된 손님만 볼 수 있다
	links   map[*link]bool
	state   json.RawMessage // 마지막 화면 상태. 늦게 붙은 손님에게도 보낸다
	bitrate int
	lastErr atomic.Value
}

type link struct {
	d      *door
	pc     *webrtc.PeerConnection
	track  *webrtc.TrackLocalStaticSample
	viewer string
	page   bool // 화면만 보내는 연결
	cancel context.CancelFunc
	up     bool
	keyed  bool
	path   string
	last   int64
	dc     *webrtc.DataChannel
	once   sync.Once
}

func newDoor() *door { return &door{links: map[*link]bool{}} }

func (d *door) newAPI() (*webrtc.API, error) {
	n, err := newPhoneNet()
	if err != nil {
		return nil, err
	}
	se := webrtc.SettingEngine{}
	se.SetNet(n)
	se.SetICETimeouts(10*time.Second, 30*time.Second, 2*time.Second)
	se.SetSTUNGatherTimeout(2 * time.Second)
	se.SetIncludeLoopbackCandidate(devLoopback)
	// transport-cc 를 알리지 않으면 브라우저가 받을 수 있는 속도를 REMB 로 알려 준다.
	me := &webrtc.MediaEngine{}
	fb := []webrtc.RTCPFeedback{{Type: "goog-remb"}, {Type: "ccm", Parameter: "fir"}, {Type: "nack"}, {Type: "nack", Parameter: "pli"}}
	for _, c := range []webrtc.RTPCodecParameters{
		{RTPCodecCapability: webrtc.RTPCodecCapability{MimeType: webrtc.MimeTypeH264, ClockRate: 90000, SDPFmtpLine: "level-asymmetry-allowed=1;packetization-mode=1;profile-level-id=42e01f", RTCPFeedback: fb}, PayloadType: 102},
		{RTPCodecCapability: webrtc.RTPCodecCapability{MimeType: webrtc.MimeTypeRTX, ClockRate: 90000, SDPFmtpLine: "apt=102"}, PayloadType: 103},
		{RTPCodecCapability: webrtc.RTPCodecCapability{MimeType: webrtc.MimeTypeVP8, ClockRate: 90000, RTCPFeedback: fb}, PayloadType: 96},
		{RTPCodecCapability: webrtc.RTPCodecCapability{MimeType: webrtc.MimeTypeRTX, ClockRate: 90000, SDPFmtpLine: "apt=96"}, PayloadType: 97},
	} {
		if err := me.RegisterCodec(c, webrtc.RTPCodecTypeVideo); err != nil {
			return nil, err
		}
	}
	ir := &interceptor.Registry{}
	if err := webrtc.ConfigureNack(me, ir); err != nil {
		return nil, err
	}
	if err := webrtc.ConfigureRTCPReports(ir); err != nil {
		return nil, err
	}
	return webrtc.NewAPI(webrtc.WithSettingEngine(se), webrtc.WithMediaEngine(me), webrtc.WithInterceptorRegistry(ir)), nil
}

// codecOf: 아이폰과 크롬은 대부분 H.264 를 받는다. 없으면 VP8 을 쓴다.
func codecOf(offer string) (string, webrtc.RTPCodecCapability) {
	if strings.Contains(offer, "H264/90000") && strings.Contains(offer, "42e01f") && !strings.EqualFold(env("FACE_CODEC", ""), "vp8") {
		return "h264", webrtc.RTPCodecCapability{MimeType: webrtc.MimeTypeH264, ClockRate: 90000, SDPFmtpLine: "level-asymmetry-allowed=1;packetization-mode=1;profile-level-id=42e01f"}
	}
	return "vp8", webrtc.RTPCodecCapability{MimeType: webrtc.MimeTypeVP8, ClockRate: 90000}
}

// open 은 Railway 로 받은 첫 연결 요청에 답한다. 이 길로 손님 화면을 보내고, 이후 Railway 는 쓰지 않는다.
func (d *door) open(offer string, iceServers []webrtc.ICEServer) (string, error) {
	api, err := d.newAPI()
	if err != nil {
		return "", err
	}
	pc, err := api.NewPeerConnection(webrtc.Configuration{ICEServers: iceServers})
	if err != nil {
		return "", err
	}
	ctx, cancel := context.WithCancel(context.Background())
	l := &link{d: d, pc: pc, page: true, cancel: cancel}
	pc.OnConnectionStateChange(l.changed)
	pc.OnDataChannel(func(dc *webrtc.DataChannel) { d.serve(ctx, dc) })
	return l.finish(offer, iceServers, nil)
}

// answer 는 손님 화면이 요청한 얼굴 영상 연결에 답한다.
func (d *door) answer(offer, viewer string, iceServers []webrtc.ICEServer) (string, error) {
	d.mu.Lock()
	taken := d.viewer != "" && d.viewer != viewer
	if !taken && len(d.links) >= 12 {
		d.mu.Unlock()
		return "", errors.New("busy")
	}
	d.mu.Unlock()
	if taken {
		return "", errTaken
	}
	api, err := d.newAPI()
	if err != nil {
		return "", err
	}
	pc, err := api.NewPeerConnection(webrtc.Configuration{ICEServers: iceServers})
	if err != nil {
		return "", err
	}
	l := &link{d: d, pc: pc, viewer: viewer}
	name, codec := codecOf(offer)
	fail := func(err error) (string, error) { l.shut(); return "", err }
	if l.track, err = webrtc.NewTrackLocalStaticSample(codec, "face", "ssai"); err != nil {
		return fail(err)
	}
	pc.OnConnectionStateChange(l.changed)
	pc.OnDataChannel(func(dc *webrtc.DataChannel) {
		dc.OnOpen(func() {
			d.mu.Lock()
			l.dc = dc
			s := d.state
			d.mu.Unlock()
			if s != nil {
				_ = dc.SendText(string(s))
			}
		})
		dc.OnMessage(func(m webrtc.DataChannelMessage) { l.message(m.Data) })
	})
	sdp, err := l.finish(offer, iceServers, func() error {
		sender, err := pc.AddTrack(l.track)
		if err == nil {
			go l.feedback(sender)
		}
		return err
	})
	if err == nil {
		say("CODEC " + name)
	}
	return sdp, err
}

func (l *link) finish(offer string, iceServers []webrtc.ICEServer, tracks func() error) (string, error) {
	d, pc := l.d, l.pc
	fail := func(err error) (string, error) { l.shut(); return "", err }
	log.Printf("접속 요청: 상대 주소 %v", candidates(offer))
	if err := pc.SetRemoteDescription(webrtc.SessionDescription{Type: webrtc.SDPTypeOffer, SDP: offer}); err != nil {
		return fail(err)
	}
	if tracks != nil {
		if err := tracks(); err != nil {
			return fail(err)
		}
	}
	d.mu.Lock()
	d.links[l] = true
	d.mu.Unlock()
	time.AfterFunc(17*time.Second, func() {
		if !l.isUp() && pc.ConnectionState() != webrtc.PeerConnectionStateClosed {
			log.Printf("17초 안에 연결 안 됨")
			explain(pc)
		}
	})
	time.AfterFunc(45*time.Second, func() {
		if !l.isUp() {
			l.shut()
		}
	})
	ans, err := pc.CreateAnswer(nil)
	if err != nil {
		return fail(err)
	}
	done := make(chan struct{})
	var found sync.Once
	pc.OnICECandidate(func(c *webrtc.ICECandidate) {
		if c == nil {
			found.Do(func() { close(done) })
		} else if c.Typ == webrtc.ICECandidateTypeSrflx {
			time.AfterFunc(200*time.Millisecond, func() { found.Do(func() { close(done) }) })
		}
	})
	if err = pc.SetLocalDescription(ans); err != nil {
		return fail(err)
	}
	select {
	case <-done:
	case <-time.After(2 * time.Second):
	}
	sdp := pc.LocalDescription().SDP
	log.Printf("폰 주소 %v", candidates(sdp))
	return sdp, nil
}

func (l *link) isUp() bool { l.d.mu.Lock(); defer l.d.mu.Unlock(); return l.up }

func (l *link) shut() {
	l.once.Do(func() {
		l.d.mu.Lock()
		delete(l.d.links, l)
		l.up = false
		l.d.mu.Unlock()
		if l.cancel != nil {
			l.cancel()
		}
		go l.pc.Close()
	})
}

func (l *link) changed(s webrtc.PeerConnectionState) {
	log.Printf("face %s", s)
	switch s {
	case webrtc.PeerConnectionStateConnected:
		d := l.d
		path := "direct"
		if p, err := l.pc.SCTP().Transport().ICETransport().GetSelectedCandidatePair(); err == nil && p != nil {
			if p.Remote.Typ == webrtc.ICECandidateTypeRelay || p.Local.Typ == webrtc.ICECandidateTypeRelay {
				path = "turn"
			}
			log.Printf("연결됨(%s): 폰[%s %s:%d] ↔ 상대[%s %s:%d]", path, p.Local.Typ, p.Local.Address, p.Local.Port, p.Remote.Typ, p.Remote.Address, p.Remote.Port)
		}
		d.mu.Lock()
		stranger := !l.page && d.viewer != "" && d.viewer != l.viewer
		if !stranger {
			if !l.page {
				d.viewer = l.viewer
			}
			l.up, l.path = true, path
		}
		d.mu.Unlock()
		if stranger {
			l.shut()
			return
		}
		if !l.page {
			say("KEYFRAME")
		}
	case webrtc.PeerConnectionStateFailed, webrtc.PeerConnectionStateClosed:
		l.shut()
	}
}

// feedback: 손님 쪽이 요청하는 키프레임과 받을 수 있는 속도를 앱에 알린다.
func (l *link) feedback(s *webrtc.RTPSender) {
	for {
		ps, _, err := s.ReadRTCP()
		if err != nil {
			return
		}
		for _, p := range ps {
			switch m := p.(type) {
			case *rtcp.PictureLossIndication, *rtcp.FullIntraRequest:
				say("KEYFRAME")
			case *rtcp.ReceiverEstimatedMaximumBitrate:
				l.d.rate(int(m.Bitrate * 0.85))
			}
		}
	}
}

func (d *door) rate(b int) {
	b = min(max(b, minBitrate), maxBitrate)
	d.mu.Lock()
	old := d.bitrate
	// 조금씩 바뀔 때마다 인코더를 건드리지 않는다.
	change := old == 0 || b < old*9/10 || b > old*12/10 || (b == maxBitrate && old != b)
	if change {
		d.bitrate = b
	}
	d.mu.Unlock()
	if change {
		say("BITRATE " + itoa(b))
	}
}

// message: 손님 화면이 보낸 것(언어, 영상이 나오기 시작함)을 앱에 알린다.
func (l *link) message(b []byte) {
	if len(b) > 4096 {
		return
	}
	if c, err := json.Marshal(json.RawMessage(b)); err == nil { // 한 줄로 만든다
		say("DATA " + string(c))
	}
}

// frame: 앱의 인코더가 만든 한 장면을 보낸다.
func (d *door) frame(key bool, us int64, data []byte) {
	d.mu.Lock()
	var to []*link
	for l := range d.links {
		if l.up && !l.page && (key || l.keyed) {
			l.keyed = true
			to = append(to, l)
		}
	}
	d.mu.Unlock()
	for _, l := range to {
		dur := time.Duration(us-l.last) * time.Microsecond
		if l.last == 0 || dur <= 0 || dur > 5*time.Second {
			dur = 33 * time.Millisecond
		}
		l.last = us
		_ = l.track.WriteSample(media.Sample{Data: data, Duration: dur})
	}
}

// tell: 화면 상태와 자막을 손님 화면으로 보낸다.
func (d *door) tell(b json.RawMessage) {
	var m struct {
		T string `json:"t"`
	}
	if json.Unmarshal(b, &m) != nil {
		return
	}
	d.mu.Lock()
	if m.T == "state" {
		d.state = b
	}
	var to []*webrtc.DataChannel
	for l := range d.links {
		if l.dc != nil {
			to = append(to, l.dc)
		}
	}
	d.mu.Unlock()
	for _, dc := range to {
		_ = dc.SendText(string(b))
	}
}

func (d *door) status() (bool, string) {
	d.mu.Lock()
	defer d.mu.Unlock()
	up, path := false, ""
	for l := range d.links {
		if l.up && !l.page {
			up = true
			if path != "direct" {
				path = l.path
			}
		}
	}
	return up, path
}

func (d *door) closeAll() {
	d.tell(json.RawMessage(`{"t":"state","mode":"ended"}`))
	time.Sleep(250 * time.Millisecond)
	d.mu.Lock()
	var all []*link
	for l := range d.links {
		all = append(all, l)
	}
	d.mu.Unlock()
	for _, l := range all {
		_ = l.pc.Close()
	}
}
