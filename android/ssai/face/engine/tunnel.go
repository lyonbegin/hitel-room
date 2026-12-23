package main

// 손님 화면을 폰에서 직접 보내는 통로. hitel-phone/engine/door.go 의 데이터 채널 방식 그대로이고, 방 서버로 가는 부분만 뺐다.

import (
	"bytes"
	"context"
	"embed"
	"encoding/binary"
	"encoding/json"
	"errors"
	"io"
	"io/fs"
	"path"
	"strings"
	"sync"
	"time"

	"github.com/pion/webrtc/v4"
)

//go:embed web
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

type mux struct {
	d    *door
	ctx  context.Context
	dc   *webrtc.DataChannel
	mu   sync.Mutex
	low  chan struct{}
	reqs map[uint32]*tunnelReq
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

func (d *door) serve(ctx context.Context, dc *webrtc.DataChannel) {
	m := &mux{d: d, ctx: ctx, dc: dc, low: make(chan struct{}, 1), reqs: map[uint32]*tunnelReq{}}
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

// handle: 손님 화면 파일과, 얼굴 영상 연결 요청 하나만 받는다.
func (d *door) handle(_ context.Context, m *mux, id uint32, r *tunnelReq) {
	p, _, _ := strings.Cut(r.head.URL, "?")
	if p != "/api/connect" {
		d.static(m, id, p)
		return
	}
	var in struct {
		SDP string `json:"sdp"`
	}
	viewer := r.head.Headers["x-hitel-client"]
	if r.head.Method != "POST" || len(viewer) < 16 || json.Unmarshal(r.body.Bytes(), &in) != nil || in.SDP == "" {
		m.jsonErr(id, 400, "bad request")
		return
	}
	sdp, err := d.answer(in.SDP, viewer, phoneServers())
	if err != nil {
		code := 503
		if errors.Is(err, errTaken) {
			code = 409
		}
		m.jsonErr(id, code, err.Error())
		return
	}
	b, _ := json.Marshal(map[string]string{"sdp": sdp})
	m.reply(id, 200, map[string]string{"content-type": "application/json"}, bytes.NewReader(b))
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
		m.jsonErr(id, 404, "not found")
		return
	}
	defer f.Close()
	ct := ""
	switch path.Ext(p) {
	case ".js":
		ct = "text/javascript; charset=utf-8"
	case ".html":
		ct = "text/html; charset=utf-8"
	}
	if ct == "" {
		ct = "application/octet-stream"
	}
	m.reply(id, 200, map[string]string{"content-type": ct}, f)
}
