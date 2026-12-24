(() => {
  const $ = (id) => document.getElementById(id), d = JSON.parse($('data').textContent);
  const T = {
    ko: { ready: '영상 상담', note: '아래 버튼을 누르면 전화가 걸립니다. 내 얼굴은 보이지 않아요.', call: '전화 걸기', calling: '연결하는 중', ringing: '전화를 거는 중', cancel: '끊기', join: '영상을 불러오는 중', mute: '소리 끄기', unmute: '소리 켜기', show: '내 얼굴 보이기', hide: '얼굴 끄기', end: '끊기',
      a1: '내 얼굴을 보여 줄까요?', a2: '지금은 상대방에게 목소리만 들립니다.', mask: '가면 쓰고 보이기', face: '내 얼굴로 보이기', no: '취소', loading: '가면을 준비하는 중입니다', nomask: '이 브라우저에서는 가면을 쓸 수 없어 얼굴을 보내지 않았습니다.', nocam: '카메라를 열 수 없습니다. 브라우저 설정에서 카메라를 허용해 주세요.',
      missed: '지금은 받을 수 없어요', busy: '다른 분과 통화 중이에요', closed: '지금은 상담 시간이 아니에요', leave: '남겨 주시면 확인하고 연락드릴게요.', contact: '연락받을 곳 (전화번호, 메일, 메신저)', want: '용건', send: '남기기', sent: '남겨 주셨어요', sent2: '확인하고 연락드리겠습니다.', over: '통화가 끝났습니다', again: '다시 걸기', write: '메모 남기기',
      gone: '사용하지 않는 링크입니다', mic: '마이크를 쓸 수 있어야 통화할 수 있어요', mic2: '브라우저에서 마이크를 허용한 뒤 다시 걸어 주세요.', inapp: '이 앱 안에서는 마이크가 막혀 있을 수 있어요. 브라우저에서 열어 주세요.', outside: '브라우저에서 열기', copied: '주소를 복사했습니다. Safari나 Chrome 주소창에 붙여 넣어 주세요.', fail: '연결하지 못했습니다. 잠시 후 다시 걸어 주세요.', lost: '연결을 다시 잇는 중' },
    en: { ready: 'Video consultation', note: 'Tap the button to call. Your face stays hidden.', call: 'Call', calling: 'Connecting', ringing: 'Calling', cancel: 'Hang up', join: 'Loading the video', mute: 'Mute', unmute: 'Unmute', show: 'Show my face', hide: 'Hide my face', end: 'Hang up',
      a1: 'Show your face?', a2: 'Right now only your voice is shared.', mask: 'Show with a mask', face: 'Show my real face', no: 'Cancel', loading: 'Getting the mask ready', nomask: 'This browser cannot use the mask, so your face was not sent.', nocam: 'The camera could not be opened. Please allow it in your browser settings.',
      missed: 'No one can answer right now', busy: 'On another call right now', closed: 'Outside consultation hours', leave: 'Leave a note and we will get back to you.', contact: 'How to reach you (phone, email, messenger)', want: 'What is it about?', send: 'Leave a note', sent: 'Your note was left', sent2: 'We will read it and get back to you.', over: 'The call has ended', again: 'Call again', write: 'Leave a note',
      gone: 'This link is no longer in use', mic: 'The call needs your microphone', mic2: 'Please allow the microphone in your browser and call again.', inapp: 'The microphone may be blocked inside this app. Please open the page in your browser.', outside: 'Open in browser', copied: 'Address copied. Paste it into Safari or Chrome.', fail: 'Could not connect. Please try again shortly.', lost: 'Reconnecting' },
    vi: { ready: 'Tư vấn qua video', note: 'Nhấn nút bên dưới để gọi. Khuôn mặt của bạn không hiển thị.', call: 'Gọi', calling: 'Đang kết nối', ringing: 'Đang gọi', cancel: 'Kết thúc', join: 'Đang tải video', mute: 'Tắt tiếng', unmute: 'Bật tiếng', show: 'Hiện khuôn mặt', hide: 'Ẩn khuôn mặt', end: 'Kết thúc',
      a1: 'Hiện khuôn mặt của bạn?', a2: 'Hiện tại bên kia chỉ nghe thấy giọng nói của bạn.', mask: 'Hiện với mặt nạ', face: 'Hiện mặt thật', no: 'Hủy', loading: 'Đang chuẩn bị mặt nạ', nomask: 'Trình duyệt này không dùng được mặt nạ nên khuôn mặt chưa được gửi.', nocam: 'Không mở được máy ảnh. Vui lòng cho phép trong cài đặt trình duyệt.',
      missed: 'Hiện không thể nghe máy', busy: 'Đang có cuộc gọi khác', closed: 'Ngoài giờ tư vấn', leave: 'Hãy để lại lời nhắn, chúng tôi sẽ liên hệ lại.', contact: 'Cách liên hệ (điện thoại, email, tin nhắn)', want: 'Nội dung', send: 'Gửi lời nhắn', sent: 'Đã gửi lời nhắn', sent2: 'Chúng tôi sẽ xem và liên hệ lại.', over: 'Cuộc gọi đã kết thúc', again: 'Gọi lại', write: 'Để lại lời nhắn',
      gone: 'Liên kết này không còn được sử dụng', mic: 'Cuộc gọi cần micro của bạn', mic2: 'Vui lòng cho phép micro trong trình duyệt rồi gọi lại.', inapp: 'Micro có thể bị chặn trong ứng dụng này. Vui lòng mở trang bằng trình duyệt.', outside: 'Mở bằng trình duyệt', copied: 'Đã sao chép địa chỉ. Hãy dán vào Safari hoặc Chrome.', fail: 'Không kết nối được. Vui lòng thử lại sau.', lost: 'Đang kết nối lại' },
    ja: { ready: 'ビデオ相談', note: '下のボタンを押すと電話がかかります。あなたの顔は表示されません。', call: '電話をかける', calling: '接続しています', ringing: '呼び出しています', cancel: '切る', join: '映像を読み込んでいます', mute: '消音', unmute: '消音解除', show: '顔を見せる', hide: '顔を隠す', end: '切る',
      a1: '顔を見せますか？', a2: '今は相手に声だけが届いています。', mask: 'マスクをつけて見せる', face: '素顔で見せる', no: 'キャンセル', loading: 'マスクを準備しています', nomask: 'このブラウザではマスクを使えないため、顔は送信していません。', nocam: 'カメラを開けません。ブラウザの設定でカメラを許可してください。',
      missed: '今は電話に出られません', busy: 'ほかの方と通話中です', closed: '相談時間外です', leave: 'メモを残していただければ、確認してご連絡します。', contact: '連絡先（電話、メール、メッセンジャー）', want: 'ご用件', send: 'メモを残す', sent: 'メモを受け付けました', sent2: '確認してご連絡します。', over: '通話が終わりました', again: 'もう一度かける', write: 'メモを残す',
      gone: 'このリンクは使われていません', mic: '通話にはマイクが必要です', mic2: 'ブラウザでマイクを許可してから、もう一度かけてください。', inapp: 'このアプリ内ではマイクが使えないことがあります。ブラウザで開いてください。', outside: 'ブラウザで開く', copied: 'アドレスをコピーしました。SafariかChromeに貼り付けてください。', fail: '接続できませんでした。少し待ってからもう一度かけてください。', lost: '再接続しています' },
    zh: { ready: '视频咨询', note: '点击下方按钮即可拨打。对方看不到您的脸。', call: '拨打', calling: '正在连接', ringing: '正在呼叫', cancel: '挂断', join: '正在加载视频', mute: '静音', unmute: '取消静音', show: '露脸', hide: '关闭露脸', end: '挂断',
      a1: '要让对方看到您的脸吗？', a2: '目前对方只能听到您的声音。', mask: '戴面具露脸', face: '真实露脸', no: '取消', loading: '正在准备面具', nomask: '此浏览器无法使用面具，因此没有发送您的画面。', nocam: '无法打开摄像头。请在浏览器设置中允许使用摄像头。',
      missed: '现在无法接听', busy: '正在与其他人通话', closed: '现在不是咨询时间', leave: '请留言，我们看到后会与您联系。', contact: '联系方式（电话、邮箱、聊天软件）', want: '咨询内容', send: '留言', sent: '留言已收到', sent2: '我们看到后会与您联系。', over: '通话已结束', again: '重新拨打', write: '留言',
      gone: '此链接已停用', mic: '通话需要使用麦克风', mic2: '请在浏览器中允许使用麦克风后重新拨打。', inapp: '在此应用内麦克风可能被限制。请用浏览器打开。', outside: '用浏览器打开', copied: '地址已复制。请粘贴到 Safari 或 Chrome。', fail: '无法连接。请稍后再试。', lost: '正在重新连接' },
  };
  const known = (l) => (T[l] ? l : null), wish = new URLSearchParams(location.search).get('lang');
  let lang = known(wish) ?? known(d.lang) ?? navigator.languages.map((l) => known(l.slice(0, 2))).find(Boolean) ?? 'en';
  let step = 'start', why = '', fault = '', call = null, ws = null, pc = null, mic = null, cam = null, sender = null, stopMask = null, began = 0, tick = 0, tone = null, awake = null, queue = [], tries = 0, joined = false;
  const ua = navigator.userAgent, app = /KAKAOTALK|Instagram|FBAN|FBAV|Line\/|TikTok|musical_ly|BytedanceWebview|NAVER\(inapp|Threads|; wv\)/i.test(ua), android = /Android/i.test(ua);

  function draw() {
    const t = T[lang], live = step === 'live';
    document.documentElement.lang = lang; $('lang').value = lang; $('mark').textContent = [...d.name.replace(/\s/g, '')][0] ?? 'S'; $('name').textContent = d.name; $('who').textContent = d.name;
    $('page').hidden = live; $('talk').hidden = !live;
    $('page').classList.toggle('ring', step === 'ring');
    const bad = step === 'miss';
    $('line').textContent = { start: d.say || t.ready, dial: t.calling, ring: t.ringing, miss: t[why] ?? t.missed, memo: t.leave, sent: t.sent, over: t.over, gone: t.gone, mic: t.mic }[step] ?? '';
    $('note').textContent = { start: t.note, miss: t.leave, sent: t.sent2, mic: app ? t.inapp : t.mic2 }[step] ?? '';
    $('fault').textContent = fault ? t[fault] : '';
    const form = step === 'memo' || (bad && why !== 'fail');
    $('memo').hidden = !form; $('l1').textContent = t.contact; $('l2').textContent = t.want; $('send').textContent = t.send;
    const can = !d.gone && d.open;
    $('again').hidden = !(can && ['over', 'miss', 'mic', 'memo'].includes(step)); $('again').textContent = t.again;
    $('write').hidden = !(['over', 'mic'].includes(step) || (step === 'miss' && !form)); $('write').textContent = t.write;
    $('outside').hidden = !(app && ['start', 'mic'].includes(step)); $('outside').textContent = t.outside; $('outside').className = step === 'mic' ? 'wide' : 'wide line';
    const calling = step === 'dial' || step === 'ring';
    $('call').hidden = !(step === 'start' || calling); $('call').classList.toggle('red', calling); $('cap').textContent = $('call').hidden ? '' : calling ? t.cancel : t.call; $('call').setAttribute('aria-label', $('cap').textContent);
    const muted = mic && !mic.getAudioTracks()[0].enabled;
    $('mute').lastElementChild.textContent = muted ? t.unmute : t.mute; $('mute').classList.toggle('on', !!muted);
    $('cam').lastElementChild.textContent = cam ? t.hide : t.show; $('cam').classList.toggle('on', !!cam); $('end').lastElementChild.textContent = t.end;
    $('a1').textContent = t.a1; $('a2').textContent = t.a2; $('mask').textContent = t.mask; $('face').textContent = t.face; $('cancel').textContent = t.no;
  }
  const go = (s, w = '') => { step = s; why = w; draw(); };
  const say = (text) => { $('say').textContent = ''; if (!text) return; const b = document.createElement('b'); b.textContent = text; $('say').append(b); clearTimeout(say.t); say.t = setTimeout(() => say(''), 4000 + text.length * 90); };
  const tell = (o) => { if (ws?.readyState === 1) ws.send(JSON.stringify(o)); };
  const cover = (text) => { $('wait').textContent = text; $('wait').hidden = !text; };

  // 거는 동안 들리는 신호음
  function beep(on) {
    if (!on) { clearInterval(tone?.timer); tone?.ctx.close(); tone = null; return; }
    try {
      const ctx = new (window.AudioContext ?? window.webkitAudioContext)();
      const once = () => [440, 480].forEach((f) => { const o = ctx.createOscillator(), g = ctx.createGain(); o.frequency.value = f; g.gain.value = 0.05; o.connect(g).connect(ctx.destination); o.start(); o.stop(ctx.currentTime + 1); });
      once(); tone = { ctx, timer: setInterval(once, 3000) };
    } catch {}
  }
  function clean() {
    beep(false); clearInterval(tick); hideFace(); $('ask').hidden = true; say('');
    pc?.close(); pc = null; mic?.getTracks().forEach((t) => t.stop()); mic = null;
    const s = ws; ws = null; s?.close(); $('big').srcObject = null; awake?.release?.().catch(() => {}); awake = null; queue = []; joined = false;
  }
  function over(state) {
    const was = step; clean();
    if (was === 'live' || state === 'ended') go('over');
    else if (state === 'cancelled') go('start');
    else go('miss', state === 'busy' || state === 'closed' || state === 'fail' ? state : 'missed');
  }
  async function dial() {
    fault = ''; go('dial'); beep(true);
    try { mic = await navigator.mediaDevices.getUserMedia({ audio: { echoCancellation: true, noiseSuppression: true, autoGainControl: true } }); }
    catch (e) { console.warn(e?.name); clean(); return go('mic'); }
    if (step !== 'dial') return clean();
    try {
      const r = await fetch('/ssai/call', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ code: d.code, lang }) }), o = await r.json();
      if (step !== 'dial') { if (o.call) { call = o; join(true); } else clean(); return; }
      if (o.error === 'gone') { clean(); d.gone = true; return go('gone'); }
      if (!r.ok) return over({ busy: 'busy', closed: 'closed' }[o.error] ?? 'fail');
      call = o;
      if (!o.ringing) return over('missed');
      go('ring'); join();
    } catch { over('fail'); }
  }
  function join(hang) {
    const s = ws = new WebSocket(location.origin.replace(/^http/, 'ws') + '/ssai/ws');
    s.onopen = () => { s.send(JSON.stringify({ type: 'join', role: 'guest', call: call.call, key: call.key })); if (hang) s.send(JSON.stringify({ type: 'hang' })); };
    s.onmessage = (e) => { if (ws === s) hear(JSON.parse(e.data)).catch((x) => console.warn(x)); };
    s.onclose = () => { if (ws !== s) return; if (tries++ < 8) setTimeout(() => { if (ws === s) join(); }, 700); else over('fail'); };
  }
  async function hear(m) {
    if (m.type === 'call') { tries = 0; if (m.state === 'answered' && !pc) await start(m.iceServers); else if (m.state === 'answered') { flush(); } joined = true; }
    else if (m.type === 'accepted') await start(m.iceServers);
    else if (m.type === 'over') over(m.state === 'gone' ? (step === 'live' ? 'ended' : 'missed') : m.state);
    else if (m.type === 'caption') say(m.text);
    else if (m.type === 'signal' && pc) {
      if (m.data.sdp) await pc.setRemoteDescription(m.data); else if (m.data.candidate) await pc.addIceCandidate(m.data).catch((e) => console.warn(e));
    } else if (m.type === 'again' && pc) offer(true);
  }
  // 신호 서버가 잠깐 끊긴 동안 생긴 것은 모아 두었다 보낸다.
  const signal = (data) => { if (ws?.readyState === 1) tell({ type: 'signal', data }); else queue.push(data); };
  const flush = () => { const q = queue; queue = []; q.forEach((data) => tell({ type: 'signal', data })); };
  async function offer(again) { await pc.setLocalDescription(await pc.createOffer({ iceRestart: !!again })); signal({ type: 'offer', sdp: pc.localDescription.sdp }); }
  async function start(iceServers) {
    if (pc) return;
    beep(false); go('live'); cover(T[lang].join); began = 0; $('time').textContent = '';
    const p = pc = new RTCPeerConnection({ iceServers });
    p.addTrack(mic.getAudioTracks()[0], mic);
    sender = p.addTransceiver('video', { direction: 'sendrecv' }).sender;
    const all = new MediaStream(); $('big').srcObject = all;
    p.ontrack = (e) => { all.addTrack(e.track); $('big').play().catch(() => {}); };
    p.onicecandidate = (e) => { if (e.candidate) signal(e.candidate.toJSON()); };
    let wait;
    p.onconnectionstatechange = () => {
      if (pc !== p) return; clearTimeout(wait);
      if (p.connectionState === 'connected') { if (!began) { began = Date.now(); tick = setInterval(clock, 1000); clock(); } if ($('big').videoWidth) cover(''); }
      if (p.connectionState === 'disconnected' || p.connectionState === 'failed') { cover(T[lang].lost); wait = setTimeout(() => { if (pc === p) offer(true).catch(() => {}); }, p.connectionState === 'failed' ? 0 : 3000); }
    };
    await offer();
    navigator.wakeLock?.request('screen').then((l) => { awake = l; }, () => {});
  }
  $('big').onresize = $('big').onplaying = () => { if ($('big').videoWidth && pc?.connectionState === 'connected') cover(''); };
  const clock = () => { const s = Math.floor((Date.now() - began) / 1000); $('time').textContent = String(Math.floor(s / 60)).padStart(2, '0') + ':' + String(s % 60).padStart(2, '0'); };

  // ---- 손님 얼굴: 누르고 확인해야만 나간다 ----
  function hideFace() {
    if (!cam) return; stopMask?.(); stopMask = null; cam.getTracks().forEach((t) => t.stop()); cam = null;
    $('me').hidden = true; $('me').srcObject = null; sender?.replaceTrack(null).catch(() => {}); tell({ type: 'camera', on: false }); draw();
  }
  async function showFace(masked) {
    $('ask').hidden = true; let c;
    try { c = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'user', width: { ideal: 640 }, height: { ideal: 480 } } }); } catch { return say(T[lang].nocam); }
    let out = c;
    if (masked) {
      say(T[lang].loading);
      try { const m = await wear(c); out = m.stream; stopMask = m.stop; say(''); }
      catch (e) { console.warn(e); c.getTracks().forEach((t) => t.stop()); return say(T[lang].nomask); }
    }
    if (step !== 'live' || !pc) { stopMask?.(); stopMask = null; return c.getTracks().forEach((t) => t.stop()); }
    cam = c; $('me').srcObject = out; $('me').hidden = false;
    await sender.replaceTrack(out.getVideoTracks()[0]); tell({ type: 'camera', on: true, mask: masked }); draw();
  }
  const OVAL = [10,338,297,332,284,251,389,356,454,323,361,288,397,365,379,378,400,377,152,148,176,149,150,136,172,58,132,93,234,127,162,21,54,103,67,109], EYES = [[33,160,158,133,153,144],[362,385,387,263,373,380]], LIPS = [61,40,37,0,267,270,291,321,314,17,84,91];
  /** 얼굴을 찾은 화면만 가면을 그려 내보낸다. 못 찾은 순간에는 화면 전체를 가린다. */
  async function wear(stream) {
    const base = 'https://cdn.jsdelivr.net/npm/@mediapipe/tasks-vision@0.10.14', v = await import(base + '/vision_bundle.mjs');
    const seer = await v.FaceLandmarker.createFromOptions(await v.FilesetResolver.forVisionTasks(base + '/wasm'), { baseOptions: { modelAssetPath: 'https://storage.googleapis.com/mediapipe-models/face_landmarker/face_landmarker/float16/1/face_landmarker.task' }, runningMode: 'VIDEO', numFaces: 2 });
    const src = document.createElement('video'); src.muted = true; src.playsInline = true; src.srcObject = stream; await src.play();
    const c = document.createElement('canvas'), g = c.getContext('2d'); c.width = src.videoWidth; c.height = src.videoHeight;
    let on = true, last = -1;
    const path = (f, ids, grow = 1) => { const x = ids.reduce((a, i) => a + f[i].x, 0) / ids.length, y = ids.reduce((a, i) => a + f[i].y, 0) / ids.length; ids.forEach((i, n) => g[n ? 'lineTo' : 'moveTo']((x + (f[i].x - x) * grow) * c.width, (y + (f[i].y - y) * grow) * c.height)); g.closePath(); };
    const paint = () => {
      if (!on) return;
      if (src.currentTime !== last) {
        last = src.currentTime; let faces = [];
        try { faces = seer.detectForVideo(src, performance.now()).faceLandmarks; } catch {}
        if (!faces.length) { g.fillStyle = '#26385f'; g.fillRect(0, 0, c.width, c.height); }
        else {
          g.drawImage(src, 0, 0, c.width, c.height);
          for (const f of faces) {
            g.beginPath(); path(f, OVAL, 1.12); EYES.forEach((e) => path(f, e, 1.25)); g.fillStyle = '#f3b64c'; g.fill('evenodd');
            g.lineWidth = c.width / 110; g.strokeStyle = '#16213a'; EYES.forEach((e) => { g.beginPath(); path(f, e, 1.5); g.stroke(); });
            g.beginPath(); path(f, LIPS); g.fillStyle = '#b83a35'; g.fill();
          }
        }
      }
      setTimeout(paint, 33);
    };
    paint();
    return { stream: c.captureStream(24), stop() { on = false; src.srcObject = null; seer.close(); } };
  }

  $('lang').onchange = (e) => { lang = e.target.value; draw(); };
  $('call').onclick = () => { if (step === 'start') return dial(); tell({ type: 'hang' }); clean(); go('start'); };
  $('again').onclick = dial; $('write').onclick = () => go('memo');
  $('end').onclick = () => { tell({ type: 'hang' }); over('ended'); };
  $('mute').onclick = () => { const t = mic?.getAudioTracks()[0]; if (t) { t.enabled = !t.enabled; draw(); } };
  $('cam').onclick = () => { if (cam) hideFace(); else { $('ask').hidden = false; $('mask').focus(); } };
  $('mask').onclick = () => showFace(true); $('face').onclick = () => showFace(false); $('cancel').onclick = () => { $('ask').hidden = true; };
  $('ask').onclick = (e) => { if (e.target === $('ask')) $('ask').hidden = true; };
  $('outside').onclick = async () => {
    const url = location.origin + location.pathname + '?lang=' + lang;
    if (/KAKAOTALK/i.test(ua)) location.href = 'kakaotalk://web/openExternal?url=' + encodeURIComponent(url);
    else if (/Line\//i.test(ua)) location.href = url + '&openExternalBrowser=1';
    else if (android) location.href = 'intent://' + url.replace(/^https?:\/\//, '') + '#Intent;scheme=https;action=android.intent.action.VIEW;end';
    else { await navigator.clipboard?.writeText(url).catch(() => {}); fault = 'copied'; draw(); }
  };
  $('memo').onsubmit = async (e) => {
    e.preventDefault(); fault = ''; $('send').disabled = true;
    try {
      const r = await fetch('/ssai/message', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ code: d.code, lang, call: call?.call, key: call?.key, contact: $('contact').value, text: $('text').value }) });
      if (!r.ok) throw 0; $('memo').reset(); call = null; go('sent');
    } catch { fault = 'fail'; draw(); }
    $('send').disabled = false;
  };
  window.addEventListener('pagehide', () => { if (step !== 'start') tell({ type: 'hang' }); });
  window.__ssai = { get step() { return step; }, get pc() { return pc; }, wear };
  if (d.gone) go('gone'); else if (!d.open) go('miss', 'closed'); else go('start');
})();
