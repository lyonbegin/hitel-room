// 문구는 손님 브라우저의 언어를 따른다.
const L = (() => {
  const all = {
    ko: { send: '보내기', ask: '글로 물어보기', cap: '자막 언어', heard: '번역을 위해 통화 내용을 인식하고 있습니다', title: '영상 상담', net: '인터넷 연결을 확인해 주세요.', link: '연결하고 있습니다', wait: '담당자를 연결하고 있습니다', keep: '전화는 끊지 말고 그대로 두세요.', live: '실시간', ended: '영상 상담이 끝났습니다', ended2: '이 주소는 다시 쓸 수 없습니다.', taken: '이미 다른 기기에서 보고 있습니다', taken2: '처음 연 기기에서만 볼 수 있습니다.', fail: '영상을 연결하지 못했습니다', fail2: '전화로 계속 상담하실 수 있습니다.', retry: '다시 시도', again: '다시 연결하고 있습니다', ai: 'AI 번역이라 틀릴 수 있습니다', mask: '가면 사용 중' },
    en: { send: 'Send', ask: 'Type a message', cap: 'Caption language', heard: 'This call is being transcribed for translation', title: 'Video consultation', net: 'Please check your internet connection.', link: 'Connecting', wait: 'Connecting you to a person', keep: 'Please stay on the phone.', live: 'LIVE', ended: 'The video consultation has ended', ended2: 'This link can no longer be used.', taken: 'Already open on another device', taken2: 'Only the first device can watch.', fail: 'The video could not be connected', fail2: 'You can continue by phone.', retry: 'Try again', again: 'Reconnecting', ai: 'AI translation, may contain mistakes', mask: 'Mask on' },
    ja: { send: '送信', ask: '文字で質問する', cap: '字幕の言語', heard: '翻訳のため通話内容を認識しています', title: 'ビデオ相談', net: 'インターネット接続を確認してください。', link: '接続しています', wait: '担当者におつなぎしています', keep: '電話は切らずにお待ちください。', live: 'ライブ', ended: 'ビデオ相談は終了しました', ended2: 'このリンクはもう使えません。', taken: 'すでに別の端末で表示しています', taken2: '最初に開いた端末でのみ見られます。', fail: '映像に接続できませんでした', fail2: 'お電話で相談を続けられます。', retry: 'もう一度試す', again: '再接続しています', ai: 'AI翻訳のため誤りがある場合があります', mask: 'マスク使用中' },
    zh: { send: '发送', ask: '输入文字提问', cap: '字幕语言', heard: '为了翻译，正在识别通话内容', title: '视频咨询', net: '请检查网络连接。', link: '正在连接', wait: '正在为您接通工作人员', keep: '请不要挂断电话。', live: '直播', ended: '视频咨询已结束', ended2: '此链接已失效。', taken: '已在其他设备上打开', taken2: '只有最先打开的设备可以观看。', fail: '无法连接视频', fail2: '您可以继续通过电话咨询。', retry: '重试', again: '正在重新连接', ai: 'AI翻译，可能有误', mask: '正在使用面具' },
    vi: { send: 'Gửi', ask: 'Nhập câu hỏi', cap: 'Ngôn ngữ phụ đề', heard: 'Cuộc gọi đang được chuyển thành chữ để dịch', title: 'Tư vấn qua video', net: 'Vui lòng kiểm tra kết nối internet.', link: 'Đang kết nối', wait: 'Đang kết nối với nhân viên', keep: 'Vui lòng không gác máy.', live: 'TRỰC TIẾP', ended: 'Buổi tư vấn đã kết thúc', ended2: 'Liên kết này không dùng được nữa.', taken: 'Đã mở trên thiết bị khác', taken2: 'Chỉ thiết bị mở đầu tiên xem được.', fail: 'Không kết nối được video', fail2: 'Bạn có thể tiếp tục qua điện thoại.', retry: 'Thử lại', again: 'Đang kết nối lại', ai: 'Bản dịch AI, có thể có sai sót', mask: 'Đang dùng mặt nạ' }
  };
  const code = (navigator.languages || [navigator.language]).map((x) => x.slice(0, 2).toLowerCase()).find((x) => all[x]) || 'en';
  return Object.assign({ code }, all[code]);
})();
// 폰이 보내는 손님 화면. hitel-relay 의 boot.js 가 폰과 이어 준 뒤 이 파일을 연다.
// 여기서 부르는 /api/ 는 모두 폰으로 직접 가고, 연결 순서와 기다리는 시간은 boot.js 와 같다.
(() => {
  const $ = (id) => document.getElementById(id);
  document.documentElement.lang = L.code; document.title = L.title; $('live').textContent = L.live; $('retry').textContent = L.retry;
  const box = (title, msg, retry) => { $('box').hidden = !title; $('title').textContent = title || ''; $('msg').textContent = msg || ''; $('retry').hidden = !retry; };
  // 자막 언어는 손님이 바꿀 수 있다. 안내 문구가 없는 언어도 자막은 된다.
  const tongues = [['ko', '한국어'], ['en', 'English'], ['ja', '日本語'], ['zh', '中文'], ['vi', 'Tiếng Việt'], ['th', 'ไทย'], ['id', 'Bahasa Indonesia'], ['ru', 'Русский'], ['uz', 'O‘zbekcha'], ['mn', 'Монгол'], ['ne', 'नेपाली'], ['km', 'ខ្មែរ'], ['my', 'မြန်မာ'], ['tl', 'Filipino'], ['es', 'Español'], ['fr', 'Français'], ['de', 'Deutsch'], ['pt', 'Português'], ['ar', 'العربية'], ['hi', 'हिन्दी']];
  let tongue = (navigator.languages || [navigator.language]).map((x) => x.slice(0, 2).toLowerCase()).find((x) => tongues.some((t) => t[0] === x)) || 'en';
  try { tongue = sessionStorage.getItem('tongue') || tongue; } catch {}
  for (const [v, n] of tongues) { const o = document.createElement('option'); o.value = v; o.textContent = n; $('lang').append(o); }
  $('lang').value = tongue; $('lang').setAttribute('aria-label', L.cap);
  $('lang').onchange = () => { tongue = $('lang').value; try { sessionStorage.setItem('tongue', tongue); } catch {} current?.send({ t: 'hello', lang: tongue }); };
  $('text').placeholder = L.ask; $('text').setAttribute('aria-label', L.ask); $('send').textContent = L.send;
  $('say').onsubmit = (e) => { e.preventDefault(); const v = $('text').value.trim(); if (!v || !current) return; current.send({ t: 'say', text: v }); caption({ text: v, me: true }); $('text').value = ''; };
  let current = null, state = { mode: 'wait' }, ended = false, starting = false, tries = 0, saw = false;
  const error = (stage, reason) => Object.assign(new Error(reason || stage), { stage, reason });

  class Link {
    constructor(onlyDirect) { this.onlyDirect = onlyDirect; this.dead = false; }
    async open() {
      const ice = await (await fetch('/__hitel/ice', { cache: 'no-store' })).json();
      let servers = ice.iceServers;
      if (this.onlyDirect) servers = servers.filter((s) => ![].concat(s.urls).some((u) => u.startsWith('turn')));
      const pc = this.pc = new RTCPeerConnection({ iceServers: servers });
      const v = this.video = document.createElement('video');
      v.muted = true; v.autoplay = true; v.playsInline = true; v.setAttribute('playsinline', ''); v.setAttribute('muted', '');
      pc.addTransceiver('video', { direction: 'recvonly' });
      pc.ontrack = (e) => { v.srcObject = e.streams[0] || new MediaStream([e.track]); v.play().catch(() => {}); };
      const dc = this.dc = pc.createDataChannel('face');
      const opened = new Promise((r) => { dc.onopen = r; });
      dc.onmessage = (e) => this.message(e.data);
      dc.onclose = () => this.kill();
      pc.onconnectionstatechange = () => {
        clearTimeout(this.timer);
        if (pc.connectionState === 'failed' || pc.connectionState === 'closed') this.kill();
        if (pc.connectionState === 'disconnected') this.timer = setTimeout(() => this.kill(), 7000);
      };
      // TURN 이 있으면 그 주소까지 받아서 보내야 폰이 그쪽으로 길을 열 수 있다.
      const turn = servers.some((s) => [].concat(s.urls).some((u) => u.startsWith('turn')));
      const want = turn ? 'relay' : 'srflx';
      await pc.setLocalDescription(await pc.createOffer());
      await Promise.race([
        new Promise((r) => { const f = () => pc.iceGatheringState === 'complete' && r(); pc.addEventListener('icegatheringstatechange', f); f(); }),
        new Promise((r) => pc.addEventListener('icecandidate', (e) => { if (e.candidate?.type === want) setTimeout(r, 200); })),
        new Promise((r) => setTimeout(r, turn ? 7000 : 2000)),
      ]);
      const ans = await connect(pc.localDescription.sdp).catch((e) => { this.kill(); throw e; });
      await pc.setRemoteDescription({ type: 'answer', sdp: ans });
      await Promise.race([opened, new Promise((_, no) => setTimeout(() => no(error('direct')), 20000))]).catch((e) => { this.kill(); throw e; });
      if (this.dead) throw error('direct');
      return this;
    }
    kill() {
      if (this.dead) return;
      this.dead = true;
      clearTimeout(this.timer);
      try { this.pc?.close(); } catch {}
      if (current === this) { current = null; if (!ended) reconnect(); }
      else this.video?.remove();
    }
    send(m) { try { this.dc.send(JSON.stringify(m)); } catch {} }
    message(raw) {
      let m; try { m = JSON.parse(raw); } catch { return; }
      if (m.t === 'state') { state = m; draw(); }
      else if (m.t === 'caption') caption(m);
    }
    async relayed() {
      const st = await this.pc.getStats();
      let pair = null;
      st.forEach((s) => { if (s.type === 'transport' && s.selectedCandidatePairId) pair = st.get(s.selectedCandidatePairId); });
      if (!pair) st.forEach((s) => { if (s.type === 'candidate-pair' && s.nominated && s.state === 'succeeded') pair = s; });
      return !!pair && st.get(pair.localCandidateId)?.candidateType === 'relay';
    }
  }
  async function connect(sdp) {
    let res;
    try { res = await fetch('/api/connect', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ sdp }) }); } catch { throw error('net'); }
    const a = await res.json().catch(() => ({}));
    if (!res.ok) throw error('phone', res.status === 409 ? 'taken' : a.message);
    return a.sdp;
  }
  function firstFrame(v) {
    return new Promise((r) => { if (v.requestVideoFrameCallback) v.requestVideoFrameCallback(r); else { const f = () => (v.videoWidth && v.currentTime > 0 ? r() : setTimeout(f, 100)); f(); } });
  }
  function show(l) {
    const old = current;
    current = l;
    $('stage').append(l.video);
    l.send({ t: 'hello', lang: tongue });
    firstFrame(l.video).then(() => {
      if (current !== l) return;
      l.video.className = 'on'; saw = true;
      for (const v of document.querySelectorAll('video')) if (v !== l.video) v.remove();
      l.send({ t: 'playing' });
      draw();
    });
    if (old && old !== l) setTimeout(() => old.kill(), 1500);
    draw();
  }
  function draw() {
    if (state.mode === 'ended') { finish(); return; }
    const on = state.mode === 'live' && !!current && current.video.className === 'on';
    $('live').className = on ? 'on' : '';
    $('name').textContent = (state.name || '') + (on && state.mask ? ' · ' + L.mask : '');
    $('say').className = current ? 'on' : '';
    if (current) current.video.style.visibility = state.mode === 'live' ? 'visible' : 'hidden';
    if (on) box(''); else if (current) box(state.mode === 'live' ? L.link : L.wait, L.keep);
  }
  let lines = [], clear = 0;
  function caption(m) {
    if (!m.text) return;
    if (m.id && lines.length && lines[lines.length - 1].id === m.id) lines[lines.length - 1] = m; else lines.push(m);
    lines = lines.slice(-2);
    const s = $('sub');
    s.textContent = '';
    for (const l of lines) { const p = document.createElement('p'); p.textContent = l.text; p.dir = 'auto'; if (l.me) p.className = 'me'; s.append(p); }
    if (m.ai) { const n = document.createElement('small'); n.textContent = L.ai + (m.heard ? ' · ' + L.heard : ''); s.append(n); }
    s.style.display = 'block';
    clearTimeout(clear); clear = setTimeout(() => { s.style.display = 'none'; lines = []; }, 12000);
  }
  function finish() {
    ended = true;
    current?.kill(); current = null;
    for (const v of document.querySelectorAll('video')) v.remove();
    $('say').className = ''; $('live').className = ''; $('sub').style.display = 'none';
    box(L.ended, L.ended2);
  }
  // TURN 으로 붙었으면 뒤에서 직접 길을 찾아 보고, 되면 끊김 없이 갈아탄다.
  async function upgrade(l) {
    for (const wait of [6000, 20000, 45000]) {
      await new Promise((r) => setTimeout(r, wait));
      if (current !== l || ended || !(await l.relayed().catch(() => false))) return;
      const next = new Link(true);
      try {
        await next.open();
        if (current !== l) { next.kill(); return; }
        show(next);
        console.info('[face] direct');
        return;
      } catch { next.kill(); }
    }
  }
  function reconnect() { box(L.again, L.keep); setTimeout(start, 800); }
  async function start() {
    if (starting || ended || current) return;
    starting = true;
    box(saw ? L.again : L.link, L.keep);
    try {
      const l = await new Link(false).open();
      tries = 0;
      show(l);
      upgrade(l);
    } catch (e) {
      console.warn('[face]', e.stage, e.reason);
      if (e.reason === 'taken') box(L.taken, L.taken2);
      else if (++tries < 5) setTimeout(start, 1500 * tries);
      else if (saw) finish();
      else box(L.fail, e.stage === 'net' ? L.net : L.fail2, true);
    }
    starting = false;
  }
  $('retry').onclick = () => { tries = 0; start(); };
  document.addEventListener('visibilitychange', () => { if (!document.hidden) { current?.video.play().catch(() => {}); start(); } });
  window.__face = { get relayed() { return current ? current.relayed() : null; }, get video() { return current?.video; }, get state() { return state; } };
  start();
})();
