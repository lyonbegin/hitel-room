package main

// 직접 연결 통로. 브라우저와 데이터 채널을 맺은 뒤 웹 화면, API, Socket.IO 를 그 위로 주고받는다.

import (
	"bytes"
	"context"
	"crypto/sha256"
	"embed"
	"encoding/binary"
	"encoding/hex"
	"encoding/json"
	"errors"
	"io"
	"io/fs"
	"log"
	"mime"
	"net/http"
	"os"
	"path"
	"path/filepath"
	"strings"
	"sync"
	"sync/atomic"
	"time"

	"github.com/gorilla/websocket"
	"github.com/pion/webrtc/v4"
)

//go:embed all:web
var webFS embed.FS

const (
	fReqHead = 1 + iota
	fReqBody
	fReqEnd
	fResHead
	fResBody
	fResEnd
	fAbort
	fWsOpen
	fWsOpened
	fWsText
	fWsClose
)

const chunk = 16 * 1024
const maxBody = 1 << 20

type door struct {
	nodeBase string // http://127.0.0.1:PORT
	loginKey string
	users    *userStore
	peers    atomic.Int64
	client   *http.Client
	lastErr  atomic.Value
}

func newDoor(nodeBase, loginKey, dataDir string) *door {
	return &door{nodeBase: nodeBase, loginKey: loginKey, users: loadUsers(filepath.Join(dataDir, "users.json")),
		client: &http.Client{Timeout: 60 * time.Second, Transport: &http.Transport{MaxIdleConnsPerHost: 16}}}
}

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
	return webrtc.NewAPI(webrtc.WithSettingEngine(se)), nil
}

// answer 는 Railway 로 받은 브라우저의 연결 정보에 응답을 만든다. 이후 Railway 는 쓰지 않는다.
func (d *door) answer(offer string, iceServers []webrtc.ICEServer) (string, error) {
	api, err := d.newAPI()
	if err != nil {
		return "", err
	}
	pc, err := api.NewPeerConnection(webrtc.Configuration{ICEServers: iceServers})
	if err != nil {
		return "", err
	}
	ctx, cancel := context.WithCancel(context.Background())
	var once, up sync.Once
	var isUp atomic.Bool
	shut := func() {
		once.Do(func() {
			cancel()
			if isUp.Load() {
				d.peers.Add(-1)
			}
			go pc.Close()
		})
	}
	pc.OnConnectionStateChange(func(s webrtc.PeerConnectionState) {
		log.Printf("door %s", s)
		switch s {
		case webrtc.PeerConnectionStateConnected:
			up.Do(func() {
				isUp.Store(true)
				d.peers.Add(1)
				if p, err := pc.SCTP().Transport().ICETransport().GetSelectedCandidatePair(); err == nil && p != nil {
					log.Printf("직접 연결됨: 폰[%s %s:%d] ↔ 상대[%s %s:%d]", p.Local.Typ, p.Local.Address, p.Local.Port, p.Remote.Typ, p.Remote.Address, p.Remote.Port)
				}
			})
		case webrtc.PeerConnectionStateFailed, webrtc.PeerConnectionStateClosed:
			shut()
		}
	})
	log.Printf("접속 요청: 상대 주소 %v", candidates(offer))
	time.AfterFunc(17*time.Second, func() {
		if !isUp.Load() {
			log.Printf("17초 안에 직접 연결 안 됨")
			explain(pc)
		}
	})
	time.AfterFunc(45*time.Second, func() {
		if !isUp.Load() {
			shut()
		}
	})
	pc.OnDataChannel(func(dc *webrtc.DataChannel) { d.serve(ctx, dc) })
	if err = pc.SetRemoteDescription(webrtc.SessionDescription{Type: webrtc.SDPTypeOffer, SDP: offer}); err != nil {
		shut()
		return "", err
	}
	ans, err := pc.CreateAnswer(nil)
	if err != nil {
		shut()
		return "", err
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
		shut()
		return "", err
	}
	select {
	case <-done:
	case <-time.After(2 * time.Second):
	}
	sdp := pc.LocalDescription().SDP
	log.Printf("폰 주소 %v", candidates(sdp))
	return sdp, nil
}

type mux struct {
	d    *door
	ctx  context.Context
	dc   *webrtc.DataChannel
	mu   sync.Mutex
	low  chan struct{}
	reqs map[uint32]*tunnelReq
	wss  map[uint32]*wsPipe
	smu  sync.Mutex
}

type tunnelReq struct {
	head struct {
		Method, URL string
		Headers     map[string]string
	}
	body   bytes.Buffer
	cancel context.CancelFunc
}

type wsPipe struct {
	in chan string
	cl context.CancelFunc
}

func (d *door) serve(ctx context.Context, dc *webrtc.DataChannel) {
	m := &mux{d: d, ctx: ctx, dc: dc, low: make(chan struct{}, 1), reqs: map[uint32]*tunnelReq{}, wss: map[uint32]*wsPipe{}}
	dc.SetBufferedAmountLowThreshold(256 * 1024)
	dc.OnBufferedAmountLow(func() {
		select {
		case m.low <- struct{}{}:
		default:
		}
	})
	dc.OnClose(func() {
		m.mu.Lock()
		defer m.mu.Unlock()
		for _, w := range m.wss {
			w.cl()
		}
		for _, r := range m.reqs {
			if r.cancel != nil {
				r.cancel()
			}
		}
	})
	dc.OnMessage(func(msg webrtc.DataChannelMessage) {
		if len(msg.Data) >= 5 {
			m.frame(binary.BigEndian.Uint32(msg.Data), msg.Data[4], msg.Data[5:])
		}
	})
}

func (m *mux) send(id uint32, typ byte, payload []byte) error {
	m.smu.Lock()
	defer m.smu.Unlock()
	for m.dc.BufferedAmount() > 1024*1024 {
		select {
		case <-m.low:
		case <-time.After(time.Second):
		case <-m.ctx.Done():
			return m.ctx.Err()
		}
		if m.dc.ReadyState() != webrtc.DataChannelStateOpen {
			return errors.New("channel closed")
		}
	}
	b := make([]byte, 5+len(payload))
	binary.BigEndian.PutUint32(b, id)
	b[4] = typ
	copy(b[5:], payload)
	return m.dc.Send(b)
}

func (m *mux) frame(id uint32, typ byte, p []byte) {
	m.mu.Lock()
	defer m.mu.Unlock()
	switch typ {
	case fReqHead:
		if len(m.reqs) >= 128 {
			go m.send(id, fAbort, []byte("too many requests"))
			return
		}
		r := &tunnelReq{}
		if json.Unmarshal(p, &r.head) == nil {
			m.reqs[id] = r
		}
	case fReqBody:
		if r := m.reqs[id]; r != nil {
			if r.body.Len()+len(p) > maxBody {
				delete(m.reqs, id)
				go m.send(id, fAbort, []byte("body too large"))
				return
			}
			r.body.Write(p)
		}
	case fReqEnd:
		if r := m.reqs[id]; r != nil && r.cancel == nil {
			ctx, cancel := context.WithCancel(m.ctx)
			r.cancel = cancel
			go func() {
				m.d.handle(ctx, m, id, r)
				cancel()
				m.mu.Lock()
				delete(m.reqs, id)
				m.mu.Unlock()
			}()
		}
	case fAbort:
		if r := m.reqs[id]; r != nil && r.cancel != nil {
			r.cancel()
		}
	case fWsOpen:
		if m.wss[id] != nil || len(m.wss) >= 8 {
			return
		}
		ctx, cancel := context.WithCancel(m.ctx)
		w := &wsPipe{in: make(chan string, 256), cl: cancel}
		m.wss[id] = w
		q := string(p)
		go func() {
			m.d.pipeWS(ctx, m, id, q, w)
			cancel()
			m.mu.Lock()
			delete(m.wss, id)
			m.mu.Unlock()
			_ = m.send(id, fWsClose, nil)
		}()
	case fWsText:
		if w := m.wss[id]; w != nil {
			select {
			case w.in <- string(p):
			default:
				w.cl()
			}
		}
	case fWsClose:
		if w := m.wss[id]; w != nil {
			w.cl()
		}
	}
}

func (d *door) pipeWS(ctx context.Context, m *mux, id uint32, query string, w *wsPipe) {
	u := "ws" + strings.TrimPrefix(d.nodeBase, "http") + "/socket.io/?" + strings.TrimPrefix(query, "?")
	c, _, err := websocket.DefaultDialer.DialContext(ctx, u, nil)
	if err != nil {
		return
	}
	defer c.Close()
	c.SetReadLimit(maxBody)
	_ = m.send(id, fWsOpened, nil)
	go func() {
		defer c.Close()
		for {
			select {
			case <-ctx.Done():
				return
			case s := <-w.in:
				if c.WriteMessage(websocket.TextMessage, []byte(s)) != nil {
					return
				}
			}
		}
	}()
	for {
		t, b, err := c.ReadMessage()
		if err != nil {
			return
		}
		if t == websocket.TextMessage && m.send(id, fWsText, b) != nil {
			return
		}
	}
}

func (m *mux) reply(id uint32, status int, hdr map[string]string, body io.Reader) {
	h, _ := json.Marshal(map[string]any{"status": status, "headers": hdr})
	if m.send(id, fResHead, h) != nil {
		return
	}
	b := make([]byte, chunk)
	for body != nil {
		n, err := body.Read(b)
		if n > 0 && m.send(id, fResBody, b[:n]) != nil {
			return
		}
		if err == io.EOF {
			break
		}
		if err != nil {
			_ = m.send(id, fAbort, []byte("read failed"))
			return
		}
	}
	_ = m.send(id, fResEnd, nil)
}

func (m *mux) jsonErr(id uint32, status int, msg string) {
	b, _ := json.Marshal(map[string]any{"statusCode": status, "message": msg})
	m.reply(id, status, map[string]string{"content-type": "application/json"}, bytes.NewReader(b))
}

func (d *door) handle(ctx context.Context, m *mux, id uint32, r *tunnelReq) {
	p, _, _ := strings.Cut(r.head.URL, "?")
	if !strings.HasPrefix(p, "/api/") {
		d.static(m, id, p)
		return
	}
	req, err := http.NewRequestWithContext(ctx, r.head.Method, d.nodeBase+strings.TrimPrefix(r.head.URL, "/api"), nil)
	if err != nil {
		m.jsonErr(id, 400, "잘못된 요청입니다.")
		return
	}
	body := r.body.Bytes()
	for k, v := range r.head.Headers {
		switch strings.ToLower(k) {
		case "authorization", "content-type", "accept":
			req.Header.Set(k, v)
		}
	}
	// 대소문자나 이중 슬래시로 우회하지 못하게 정규화해서 비교한다.
	if strings.EqualFold(path.Clean(req.URL.Path), "/auth/dev-token") {
		nb, code, msg := d.login(body, r.head.Headers["x-hitel-client"])
		if code != 0 {
			m.jsonErr(id, code, msg)
			return
		}
		body = nb
		req.Header.Set("x-test-login-key", d.loginKey)
	}
	if len(body) > 0 {
		req.Body = io.NopCloser(bytes.NewReader(body))
		req.ContentLength = int64(len(body))
	}
	res, err := d.client.Do(req)
	if err != nil {
		m.jsonErr(id, 502, "폰 안의 서버가 아직 준비되지 않았습니다. 잠시 후 다시 시도해 주세요.")
		return
	}
	defer res.Body.Close()
	m.reply(id, res.StatusCode, map[string]string{"content-type": res.Header.Get("content-type")}, res.Body)
}

// login 은 관리자 역할을 막고, 이미 다른 사람이 쓰는 ID 로 들어오지 못하게 한다.
func (d *door) login(body []byte, clientKey string) ([]byte, int, string) {
	var in struct {
		UserID       string `json:"userId"`
		Name         string `json:"name,omitempty"`
		PlatformRole string `json:"platformRole,omitempty"`
	}
	if json.Unmarshal(body, &in) != nil || strings.TrimSpace(in.UserID) == "" || len(in.UserID) > 64 || len(in.Name) > 120 {
		return nil, 400, "사용자 ID를 확인해 주세요."
	}
	if len(clientKey) < 16 {
		return nil, 400, "브라우저 식별값이 없습니다. 새로고침해 주세요."
	}
	in.UserID = strings.TrimSpace(in.UserID)
	if in.PlatformRole != "doctor" {
		in.PlatformRole = "user"
	}
	if !d.users.claim(in.UserID, clientKey) {
		return nil, 409, "이미 다른 사람이 쓰고 있는 사용자 ID입니다. 다른 ID를 입력해 주세요."
	}
	b, _ := json.Marshal(in)
	return b, 0, ""
}

func (d *door) static(m *mux, id uint32, p string) {
	p = strings.TrimPrefix(path.Clean("/"+p), "/")
	if p == "" {
		p = "index.html"
	}
	f, err := webFS.Open("web/" + p)
	if err == nil {
		if st, e := f.Stat(); e != nil || st.IsDir() {
			f.Close()
			err = fs.ErrNotExist
		}
	}
	if err != nil {
		if path.Ext(p) != "" {
			m.jsonErr(id, 404, "not found")
			return
		}
		p = "index.html"
		if f, err = webFS.Open("web/index.html"); err != nil {
			m.jsonErr(id, 404, "not found")
			return
		}
	}
	defer f.Close()
	ct := mime.TypeByExtension(path.Ext(p))
	switch path.Ext(p) { // 안드로이드에는 mime 표가 없다
	case ".js", ".mjs":
		ct = "text/javascript; charset=utf-8"
	case ".wasm":
		ct = "application/wasm"
	case ".json", ".map":
		ct = "application/json"
	}
	if ct == "" {
		ct = "application/octet-stream"
	}
	m.reply(id, 200, map[string]string{"content-type": ct}, f)
}

type userStore struct {
	mu   sync.Mutex
	file string
	m    map[string]string
}

func loadUsers(file string) *userStore {
	u := &userStore{file: file, m: map[string]string{}}
	if b, err := os.ReadFile(file); err == nil {
		_ = json.Unmarshal(b, &u.m)
	}
	return u
}

func (u *userStore) claim(id, key string) bool {
	sum := sha256.Sum256([]byte(key))
	h := hex.EncodeToString(sum[:])
	u.mu.Lock()
	defer u.mu.Unlock()
	if old, ok := u.m[id]; ok {
		return old == h
	}
	if len(u.m) >= 20000 {
		return false
	}
	u.m[id] = h
	b, _ := json.Marshal(u.m)
	if os.WriteFile(u.file+".tmp", b, 0o600) == nil {
		_ = os.Rename(u.file+".tmp", u.file)
	}
	return true
}
