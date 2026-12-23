package main

import (
	"context"
	"crypto/sha256"
	"crypto/subtle"
	"encoding/base32"
	"encoding/json"
	"fmt"
	"io"
	"log"
	"net"
	"net/http"
	"net/url"
	"os"
	"strings"
	"sync"
	"time"

	"github.com/gorilla/websocket"
	"github.com/pion/webrtc/v4"
)

var devLoopback = os.Getenv("HITEL_DEV_LOOPBACK") == "1"

func env(k, def string) string {
	if v := os.Getenv(k); v != "" {
		return v
	}
	return def
}

type relayState struct {
	mu      sync.Mutex
	state   string
	servers []webrtc.ICEServer
}

func (r *relayState) set(s string) { r.mu.Lock(); r.state = s; r.mu.Unlock() }

// phoneServers: 폰은 STUN 만 쓴다. TURN 은 필요한 브라우저 쪽에서만 붙는다.
func (r *relayState) phoneServers() []webrtc.ICEServer {
	r.mu.Lock()
	defer r.mu.Unlock()
	var urls []string
	for _, s := range r.servers {
		for _, u := range s.URLs {
			if strings.HasPrefix(u, "stun:") {
				urls = append(urls, u)
			}
		}
	}
	if len(urls) == 0 {
		return nil
	}
	return []webrtc.ICEServer{{URLs: urls}}
}

func code(secret string) string {
	sum := sha256.Sum256([]byte("hitel-phone:" + secret))
	return strings.ToLower(base32.StdEncoding.WithPadding(base32.NoPadding).EncodeToString(sum[:]))[:12]
}

func main() {
	log.SetFlags(log.Ltime)
	setupDNS()
	if os.Getenv("HITEL_EXIT_WITH_PARENT") == "1" {
		// 앱이 종료되면 표준 입력이 닫힌다. 혼자 남아 돌지 않게 같이 끝낸다.
		go func() {
			_, _ = io.Copy(io.Discard, os.Stdin)
			os.Exit(0)
		}()
	}
	secret, key := os.Getenv("HITEL_PHONE_SECRET"), os.Getenv("ENGINE_SECRET")
	if len(secret) < 32 || len(key) < 16 {
		log.Fatal("HITEL_PHONE_SECRET / ENGINE_SECRET 가 필요합니다")
	}
	relay := strings.TrimRight(os.Getenv("HITEL_RELAY_URL"), "/")
	rs := &relayState{state: "connecting"}
	eng, err := newMediaEngine(func() []string {
		var out []string
		for _, s := range rs.phoneServers() {
			out = append(out, s.URLs...)
		}
		return out
	})
	if err != nil {
		log.Fatal(err)
	}
	nodeBase := "http://127.0.0.1:" + env("PORT", "18080")
	d := newDoor(nodeBase, os.Getenv("TEST_LOGIN_KEY"), env("HITEL_DATA_DIR", "."))

	ln, err := net.Listen("tcp", "127.0.0.1:"+env("ENGINE_PORT", "18081"))
	if err != nil {
		log.Fatal(err)
	}
	go serveControl(ln, eng, rs, key)
	go relayLoop(relay, secret, d, rs)

	for {
		node := "starting"
		c := http.Client{Timeout: 2 * time.Second}
		if r, err := c.Get(nodeBase + "/health"); err == nil {
			r.Body.Close()
			node = "ok"
		}
		rs.mu.Lock()
		st := rs.state
		rs.mu.Unlock()
		eng.mu.Lock()
		media := len(eng.transports)
		eng.mu.Unlock()
		warn, _ := d.lastErr.Load().(string)
		b, _ := json.Marshal(map[string]any{"warn": warn, "relay": st, "node": node, "peers": d.peers.Load(), "media": media, "url": relay + "/s/" + code(secret)})
		fmt.Println("STATUS " + string(b))
		time.Sleep(2 * time.Second)
	}
}

// serveControl: 같은 폰 안의 기존 Node 서버가 영상 엔진을 부르는 통로.
func serveControl(ln net.Listener, eng *mediaEngine, rs *relayState, key string) {
	up := websocket.Upgrader{CheckOrigin: func(r *http.Request) bool { return r.Header.Get("Origin") == "" }}
	h := http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if subtle.ConstantTimeCompare([]byte(r.Header.Get("x-engine-secret")), []byte(key)) != 1 {
			http.Error(w, "forbidden", 403)
			return
		}
		c, err := up.Upgrade(w, r, nil)
		if err != nil {
			return
		}
		defer eng.closeAll()
		defer c.Close()
		var wmu sync.Mutex
		// 같은 transport 의 명령은 순서가 중요하므로 transport 별로 줄을 세운다.
		queues := map[string]chan func(){}
		defer func() {
			for _, q := range queues {
				close(q)
			}
		}()
		for {
			var m struct {
				ID     int             `json:"id"`
				Method string          `json:"method"`
				Queue  string          `json:"queue"`
				Args   json.RawMessage `json:"args"`
			}
			if c.ReadJSON(&m) != nil {
				return
			}
			run := func() {
				res, err := eng.call(m.Method, m.Args)
				out := map[string]any{"id": m.ID, "result": res}
				if err != nil {
					out["error"] = err.Error()
				}
				if m.Method == "createTransport" && err == nil {
					rs.mu.Lock()
					res.(map[string]any)["iceServers"] = rs.servers
					rs.mu.Unlock()
				}
				wmu.Lock()
				_ = c.WriteJSON(out)
				wmu.Unlock()
			}
			q := queues[m.Queue]
			if q == nil {
				q = make(chan func(), 64)
				queues[m.Queue] = q
				go func() {
					for f := range q {
						f()
					}
				}()
			}
			q <- run
			if m.Method == "closeTransport" {
				close(q)
				delete(queues, m.Queue)
			}
		}
	})
	log.Fatal(http.Serve(ln, h))
}

func relayLoop(relay, secret string, d *door, rs *relayState) {
	if relay == "" {
		rs.set("no-url")
		return
	}
	u, err := url.Parse(relay)
	if err != nil || (u.Scheme != "https" && u.Scheme != "http") {
		rs.set("bad-url")
		return
	}
	u.Scheme = strings.Replace(u.Scheme, "http", "ws", 1)
	u.Path = "/__hitel/phone"
	wait := time.Second
	for {
		start := time.Now()
		err := relayOnce(u.String(), secret, d, rs)
		log.Printf("relay: %v", err)
		rs.set("connecting")
		if time.Since(start) > time.Minute {
			wait = time.Second
		}
		time.Sleep(wait)
		wait = min(wait*2, 30*time.Second)
	}
}

func relayOnce(u, secret string, d *door, rs *relayState) error {
	ctx, cancel := context.WithTimeout(context.Background(), 15*time.Second)
	defer cancel()
	c, _, err := websocket.DefaultDialer.DialContext(ctx, u, nil)
	if err != nil {
		return err
	}
	defer c.Close()
	var wmu sync.Mutex
	write := func(v any) error {
		wmu.Lock()
		defer wmu.Unlock()
		_ = c.SetWriteDeadline(time.Now().Add(10 * time.Second))
		return c.WriteJSON(v)
	}
	if err = write(map[string]string{"type": "hello", "secret": secret}); err != nil {
		return err
	}
	stop := make(chan struct{})
	defer close(stop)
	go func() {
		t := time.NewTicker(25 * time.Second)
		defer t.Stop()
		for {
			select {
			case <-stop:
				return
			case <-t.C:
				wmu.Lock()
				_ = c.WriteControl(websocket.PingMessage, nil, time.Now().Add(5*time.Second))
				wmu.Unlock()
			}
		}
	}()
	c.SetReadLimit(256 * 1024)
	c.SetPongHandler(func(string) error { return c.SetReadDeadline(time.Now().Add(70 * time.Second)) })
	_ = c.SetReadDeadline(time.Now().Add(70 * time.Second))
	slots := make(chan struct{}, 16)
	for {
		var m struct {
			Type       string             `json:"type"`
			ID         string             `json:"id"`
			SDP        string             `json:"sdp"`
			ICEServers []webrtc.ICEServer `json:"iceServers"`
		}
		if err := c.ReadJSON(&m); err != nil {
			return err
		}
		if m.ICEServers != nil {
			rs.mu.Lock()
			rs.servers = m.ICEServers
			rs.mu.Unlock()
		}
		switch m.Type {
		case "ready":
			rs.set("connected")
			go func() { d.lastErr.Store(d.selfTest(rs.phoneServers())) }()
		case "offer":
			select {
			case slots <- struct{}{}:
			default:
				_ = write(map[string]string{"type": "answer", "id": m.ID, "error": "busy"})
				continue
			}
			go func() {
				defer func() { <-slots }()
				sdp, err := d.answer(m.SDP, rs.phoneServers())
				if err != nil {
					log.Printf("offer: %v", err)
					d.lastErr.Store("접속 요청을 처리하지 못했습니다: " + err.Error())
					_ = write(map[string]string{"type": "answer", "id": m.ID, "error": "bad offer"})
					return
				}
				d.lastErr.Store("")
				_ = write(map[string]string{"type": "answer", "id": m.ID, "sdp": sdp})
			}()
		}
	}
}
