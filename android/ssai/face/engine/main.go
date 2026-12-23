package main

// SSAI 앱의 자식 프로세스. 표준 입력으로 카메라 장면과 화면 상태를 받고, 표준 출력으로 상태를 알린다.
// 비밀값은 통화마다 새로 받으므로 손님 주소도 통화마다 새로 생긴다.

import (
	"bufio"
	"context"
	"crypto/sha256"
	"encoding/base32"
	"encoding/binary"
	"encoding/json"
	"fmt"
	"io"
	"log"
	"net/url"
	"os"
	"strconv"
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

// code: hitel-relay 와 같은 방법으로 비밀값에서 주소를 계산한다.
func code(secret string) string {
	sum := sha256.Sum256([]byte("hitel-phone:" + secret))
	return strings.ToLower(base32.StdEncoding.WithPadding(base32.NoPadding).EncodeToString(sum[:]))[:12]
}
func itoa(n int) string { return strconv.Itoa(n) }

var outMu sync.Mutex

func say(s string) { outMu.Lock(); fmt.Println(s); outMu.Unlock() }

type relayState struct {
	mu      sync.Mutex
	state   string
	code    string
	servers []webrtc.ICEServer
}

var rs = &relayState{state: "connecting"}

func (r *relayState) set(s string) { r.mu.Lock(); r.state = s; r.mu.Unlock(); report() }

// phoneServers: 폰은 STUN 만 쓴다. TURN 은 필요한 브라우저 쪽에서만 붙는다.
func phoneServers() []webrtc.ICEServer {
	rs.mu.Lock()
	defer rs.mu.Unlock()
	var urls []string
	for _, s := range rs.servers {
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

var (
	theDoor  = newDoor()
	reportMu sync.Mutex
	reported string
)

func report() {
	reportMu.Lock()
	defer reportMu.Unlock()
	up, path := theDoor.status()
	warn, _ := theDoor.lastErr.Load().(string)
	rs.mu.Lock()
	b, _ := json.Marshal(map[string]any{"relay": rs.state, "code": rs.code, "viewer": up, "path": path, "warn": warn})
	rs.mu.Unlock()
	if s := string(b); s != reported {
		reported = s
		say("STATUS " + s)
	}
}

func main() {
	log.SetFlags(log.Ltime)
	setupDNS()
	secret := os.Getenv("HITEL_PHONE_SECRET")
	if len(secret) < 32 {
		log.Fatal("HITEL_PHONE_SECRET 가 필요합니다")
	}
	rs.code = code(secret)
	go relayLoop(strings.TrimRight(os.Getenv("HITEL_RELAY_URL"), "/"), secret, theDoor)
	go func() {
		for range time.Tick(time.Second) {
			report()
		}
	}()
	readApp(bufio.NewReaderSize(os.Stdin, 1<<20))
	theDoor.closeAll()
}

// readApp: [길이 4바이트][종류 1바이트][내용]. 앱이 닫으면 끝난다.
func readApp(r io.Reader) {
	head := make([]byte, 5)
	for {
		if _, err := io.ReadFull(r, head); err != nil {
			return
		}
		n := binary.BigEndian.Uint32(head)
		if n > 4<<20 {
			log.Printf("잘못된 입력 길이 %d", n)
			return
		}
		b := make([]byte, n)
		if _, err := io.ReadFull(r, b); err != nil {
			return
		}
		switch head[4] {
		case 'V': // 키프레임 여부 1바이트, 시각(마이크로초) 8바이트, 장면
			if len(b) > 9 {
				theDoor.frame(b[0] == 1, int64(binary.BigEndian.Uint64(b[1:])), b[9:])
			}
		case 'J':
			theDoor.tell(b)
		}
	}
}

func relayLoop(relay, secret string, d *door) {
	u, err := url.Parse(relay)
	if relay == "" || err != nil || (u.Scheme != "https" && u.Scheme != "http") {
		rs.set("bad-url")
		return
	}
	u.Scheme = strings.Replace(u.Scheme, "http", "ws", 1)
	u.Path = "/__hitel/phone"
	wait := time.Second
	for {
		start := time.Now()
		err := relayOnce(u.String(), secret, d)
		log.Printf("relay: %v", err)
		rs.set("connecting")
		if time.Since(start) > time.Minute {
			wait = time.Second
		}
		time.Sleep(wait)
		wait = min(wait*2, 10*time.Second)
	}
}

func relayOnce(u, secret string, d *door) error {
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
	slots := make(chan struct{}, 4)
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
			go func() { d.lastErr.Store(d.selfTest(phoneServers())) }()
		case "offer":
			select {
			case slots <- struct{}{}:
			default:
				_ = write(map[string]string{"type": "answer", "id": m.ID, "error": "busy"})
				continue
			}
			go func() {
				defer func() { <-slots }()
				sdp, err := d.open(m.SDP, phoneServers())
				switch {
				case err != nil:
					log.Printf("offer: %v", err)
					d.lastErr.Store("접속 요청을 처리하지 못했습니다: " + err.Error())
					_ = write(map[string]string{"type": "answer", "id": m.ID, "error": "bad offer"})
				default:
					d.lastErr.Store("")
					_ = write(map[string]string{"type": "answer", "id": m.ID, "sdp": sdp})
				}
			}()
		}
	}
}
