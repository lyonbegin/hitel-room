// Railway 는 여기서 연결 정보를 한 번 교환할 때만 쓴다. 그 뒤로는 화면, API, 방 신호가 모두 폰과 직접 오간다.
(() => {
  const code = location.pathname.split('/')[2];
  const T = { reqHead: 1, reqBody: 2, reqEnd: 3, resHead: 4, resBody: 5, resEnd: 6, abort: 7, wsOpen: 8, wsOpened: 9, wsText: 10, wsClose: 11 };
  const enc = new TextEncoder(), dec = new TextDecoder();
  const $ = (id) => document.getElementById(id);
  const show = (title, msg, retry) => { if (!$('hitel-boot')) return; $('hitel-title').textContent = title; $('hitel-msg').textContent = msg; $('hitel-retry').hidden = !retry; };

  // 같은 사용자 ID 를 다른 사람이 쓰지 못하게 하는 브라우저 식별값
  const keyName = 'hitel-client-' + code;
  let clientKey = null;
  try { clientKey = localStorage.getItem(keyName); } catch {}
  if (!clientKey) {
    clientKey = [...crypto.getRandomValues(new Uint8Array(24))].map((b) => b.toString(16).padStart(2, '0')).join('');
    try { localStorage.setItem(keyName, clientKey); } catch {}
  }

  let link = null; // 현재 직접 연결
  let linking = null;
  let seq = 0;

  class Link {
    constructor() { this.calls = new Map(); this.sockets = new Map(); this.dead = false; }

    async open() {
      const ice = await (await fetch('/__hitel/ice', { cache: 'no-store' })).json();
      const pc = this.pc = new RTCPeerConnection({ iceServers: ice.iceServers });
      this.http = pc.createDataChannel('http');
      this.ws = pc.createDataChannel('ws');
      for (const dc of [this.http, this.ws]) { dc.binaryType = 'arraybuffer'; dc.onmessage = (e) => this.frame(e.data); dc.onclose = () => this.kill(); }
      const opened = Promise.all([this.http, this.ws].map((dc) => new Promise((r) => { dc.onopen = r; })));
      pc.onconnectionstatechange = () => {
        clearTimeout(this.timer);
        if (pc.connectionState === 'failed' || pc.connectionState === 'closed') this.kill();
        if (pc.connectionState === 'disconnected') this.timer = setTimeout(() => this.kill(), 7000);
      };
      // TURN 이 있으면 그 주소까지 받아서 보내야 폰이 그쪽으로 길을 열 수 있다.
      const turn = ice.iceServers.some((s) => [].concat(s.urls).some((u) => u.startsWith('turn')));
      const want = turn ? 'relay' : 'srflx';
      await pc.setLocalDescription(await pc.createOffer());
      await Promise.race([
        new Promise((r) => { const f = () => pc.iceGatheringState === 'complete' && r(); pc.addEventListener('icegatheringstatechange', f); f(); }),
        new Promise((r) => pc.addEventListener('icecandidate', (e) => { if (e.candidate?.type === want) setTimeout(r, 200); })),
        new Promise((r) => setTimeout(r, turn ? 7000 : 2000)),
      ]);
      const res = await fetch('/__hitel/connect', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ code, sdp: pc.localDescription.sdp }) });
      const ans = await res.json().catch(() => ({}));
      if (!res.ok) { this.kill(); throw Object.assign(new Error(ans.error || 'failed'), { stage: 'relay', reason: ans.error }); }
      await pc.setRemoteDescription({ type: 'answer', sdp: ans.sdp });
      await Promise.race([opened, new Promise((_, no) => setTimeout(() => no(Object.assign(new Error('direct'), { stage: 'direct' })), 20000))]).catch((e) => { this.kill(); throw e; });
      if (this.dead) throw Object.assign(new Error('direct'), { stage: 'direct' });
      return this;
    }

    kill() {
      if (this.dead) return;
      this.dead = true;
      try { this.pc?.close(); } catch {}
      for (const c of this.calls.values()) c.fail('폰과의 연결이 끊겼습니다. 다시 연결하고 있습니다.');
      for (const s of this.sockets.values()) s.ended();
      this.calls.clear(); this.sockets.clear();
      if (link === this) { link = null; if (started) ensure(); }
    }

    post(dc, id, type, payload = new Uint8Array(0)) {
      const b = new Uint8Array(5 + payload.length);
      new DataView(b.buffer).setUint32(0, id); b[4] = type; b.set(payload, 5);
      try { dc.send(b); } catch { this.kill(); }
    }

    frame(buf) {
      const id = new DataView(buf).getUint32(0), type = new Uint8Array(buf, 4, 1)[0], data = new Uint8Array(buf, 5);
      const call = this.calls.get(id), sock = this.sockets.get(id);
      if (type === T.resHead) call?.head(JSON.parse(dec.decode(data)));
      else if (type === T.resBody) call?.body(data);
      else if (type === T.resEnd) { this.calls.delete(id); call?.end(); }
      else if (type === T.abort) { this.calls.delete(id); call?.fail(dec.decode(data)); }
      else if (type === T.wsOpened) sock?.opened();
      else if (type === T.wsText) sock?.onmessage?.({ data: dec.decode(data) });
      else if (type === T.wsClose) { this.sockets.delete(id); sock?.ended(); }
    }

    request({ method, url, headers, body }, handlers) {
      const id = ++seq;
      this.calls.set(id, handlers);
      this.post(this.http, id, T.reqHead, enc.encode(JSON.stringify({ method, url, headers: { ...headers, 'x-hitel-client': clientKey } })));
      const b = body ? new Uint8Array(body) : null;
      for (let i = 0; b && i < b.length; i += 16384) this.post(this.http, id, T.reqBody, b.subarray(i, i + 16384));
      this.post(this.http, id, T.reqEnd);
      return () => { this.calls.delete(id); this.post(this.http, id, T.abort); };
    }
  }

  // Socket.IO 가 쓰는 WebSocket 모양의 통로
  class DirectSocket {
    constructor(query) {
      this.binaryType = 'arraybuffer';
      this.link = link; this.id = ++seq; this.closed = false;
      if (!link) { setTimeout(() => this.ended(), 0); return; }
      link.sockets.set(this.id, this);
      link.post(link.ws, this.id, T.wsOpen, enc.encode(query));
    }
    opened() { this.onopen?.({}); }
    ended() { if (!this.closed) { this.closed = true; this.onclose?.({ code: 1006, reason: 'closed' }); } }
    send(text) {
      const b = enc.encode(text);
      if (this.closed) return;
      this.link.post(this.link.ws, this.id, T.wsText, b);
    }
    close() { if (this.closed) return; this.link.sockets.delete(this.id); this.link.post(this.link.ws, this.id, T.wsClose); this.ended(); }
  }

  let started = false;
  function ensure() {
    if (link) return Promise.resolve(link);
    linking ??= (async () => {
      for (let wait = 500; ; wait = Math.min(wait * 2, 15000)) {
        try { link = await new Link().open(); return link; }
        catch (e) { if (!started) throw e; await new Promise((r) => setTimeout(r, wait)); }
      }
    })().finally(() => { linking = null; });
    return linking;
  }

  navigator.serviceWorker?.addEventListener('message', async (e) => {
    if (e.data?.type !== 'hitel-fetch') return;
    const port = e.ports[0];
    const h = {
      head: (head) => port.postMessage({ head }),
      body: (d) => { const c = d.slice().buffer; port.postMessage({ body: c }, [c]); },
      end: () => port.postMessage({ end: true }),
      fail: (error) => port.postMessage({ error }),
    };
    if (!link) {
      const up = await Promise.race([ensure().catch(() => null), new Promise((r) => setTimeout(() => r(null), 15000))]);
      if (!up) return h.fail('폰과 연결되어 있지 않습니다.');
    }
    const abort = link.request(e.data, h);
    port.onmessage = () => abort();
  });

  async function controlled() {
    if (!navigator.serviceWorker) throw Object.assign(new Error('sw'), { stage: 'browser' });
    const reg = await navigator.serviceWorker.register('/sw.js', { scope: '/' });
    await navigator.serviceWorker.ready;
    if (navigator.serviceWorker.controller) return;
    await new Promise((r, no) => {
      navigator.serviceWorker.addEventListener('controllerchange', r, { once: true });
      reg.active?.postMessage('claim');
      setTimeout(() => (navigator.serviceWorker.controller ? r() : no(Object.assign(new Error('sw'), { stage: 'browser' }))), 5000);
    });
  }

  async function start() {
    show('폰 서버에 연결하고 있습니다', '잠시만 기다려 주세요.');
    try {
      await Promise.all([controlled(), ensure()]);
      started = true;
      if (!link) await ensure();
      const html = await (await fetch('/index.html')).text();
      const doc = new DOMParser().parseFromString(html, 'text/html');
      if (!doc.querySelector('script[src]')) throw new Error('index');
      $('hitel-boot-style').remove();
      document.title = doc.title || document.title;
      for (const el of doc.head.querySelectorAll('link,style,meta[name]')) document.head.append(document.importNode(el, true));
      document.body.innerHTML = '';
      for (const el of [...doc.body.children]) if (el.tagName !== 'SCRIPT') document.body.append(document.importNode(el, true));
      for (const old of doc.querySelectorAll('script')) {
        const s = document.createElement('script');
        for (const a of old.attributes) s.setAttribute(a.name, a.value);
        s.textContent = old.textContent;
        document.body.append(s);
      }
    } catch (e) {
      started = false;
      const why = {
        offline: ['폰 서버가 꺼져 있습니다', '폰에서 서버 앱이 켜져 있는지, 주소가 맞는지 확인해 주세요.'],
        busy: ['접속이 몰려 있습니다', '잠시 후 다시 시도해 주세요.'],
        'bad offer': ['폰 서버가 접속을 처리하지 못했습니다', '폰 앱에서 문제 기록 복사를 눌러 확인해 주세요.'],
        timeout: ['폰이 응답하지 않습니다', '폰의 인터넷 연결을 확인해 주세요.'],
      }[e.reason] ?? { direct: ['폰과 직접 연결하지 못했습니다', '이 네트워크에서는 직접 연결이 막혀 있습니다. 다른 Wi-Fi나 휴대폰 데이터로 바꿔 보세요.'], browser: ['이 브라우저에서는 열 수 없습니다', '크롬이나 사파리에서 이 주소를 열어 주세요.'] }[e.stage] ?? ['연결하지 못했습니다', '인터넷 연결을 확인하고 다시 시도해 주세요.'];
      show(...why, true);
      console.warn('[hitel]', e);
    }
  }

  window.__hitel = { openSocket: (query) => new DirectSocket(query), get connected() { return !!link; }, stats: () => link?.pc.getStats() };
  $('hitel-retry').onclick = start;
  start();
})();
