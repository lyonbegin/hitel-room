// SSAI 앱을 흉내 낸다: 시험 영상을 H.264(또는 VP8)로 인코딩해 엔진에 넣고, 화면 상태와 자막을 보낸다.
import { spawn } from 'node:child_process';
import { appendFileSync, writeFileSync } from 'node:fs';
const log = process.env.APP_LOG ?? '/tmp/face-app.log'; writeFileSync(log, '');
const engine = spawn(process.env.ENGINE ?? '/tmp/fb/face', { stdio: ['pipe', 'pipe', 'pipe'], env: { ...process.env } });
const put = (type, body) => { if (engine.stdin.writable) { const h = Buffer.alloc(5); h.writeUInt32BE(body.length); h[4] = type.charCodeAt(0); engine.stdin.write(Buffer.concat([h, body])); } };
const say = (o) => put('J', Buffer.from(JSON.stringify(o)));
engine.stderr.on('data', (d) => appendFileSync(log, d));
engine.stdin.on('error', () => {});
engine.on('exit', (c) => { appendFileSync(log, 'EXIT ' + c + '\n'); process.exit(); });
let started = false, tail = '';
engine.stdout.on('data', (d) => { appendFileSync(log, d); tail += d; let i; while ((i = tail.indexOf('\n')) >= 0) { const l = tail.slice(0, i); tail = tail.slice(i + 1); if (l.startsWith('CODEC') && !started) { started = true; video(l.slice(6)); } } });
function video(codec) {
  let us = 0;
  const frame = (key, data) => { const h = Buffer.alloc(9); h[0] = key ? 1 : 0; h.writeBigUInt64BE(BigInt(us), 1); us += 66667; put('V', Buffer.concat([h, data])); };
  const src = ['-loglevel', 'error', '-re', '-f', 'lavfi', '-i', 'testsrc2=size=720x1280:rate=15'];
  if (codec === 'h264') {
    const f = spawn('ffmpeg', [...src, '-c:v', 'libx264', '-profile:v', 'baseline', '-preset', 'ultrafast', '-tune', 'zerolatency', '-g', '15', '-b:v', '1000k', '-pix_fmt', 'yuv420p', '-x264-params', 'aud=1', '-f', 'h264', '-']);
    let b = Buffer.alloc(0); const aud = Buffer.from([0, 0, 0, 1, 9]);
    f.stdout.on('data', (d) => { b = Buffer.concat([b, d]); let i; while ((i = b.indexOf(aud, 5)) > 0) { const u = b.subarray(0, i); b = b.subarray(i); frame(u.includes(Buffer.from([0, 0, 1, 0x65])), u); } });
  } else {
    const f = spawn('ffmpeg', [...src, '-c:v', 'libvpx', '-deadline', 'realtime', '-cpu-used', '8', '-g', '15', '-b:v', '1000k', '-f', 'ivf', '-']);
    let b = Buffer.alloc(0), head = false;
    f.stdout.on('data', (d) => { b = Buffer.concat([b, d]); if (!head && b.length >= 32) { b = b.subarray(32); head = true; } while (head && b.length >= 12 && b.length >= 12 + b.readUInt32LE(0)) { const n = b.readUInt32LE(0), u = b.subarray(12, 12 + n); b = b.subarray(12 + n); frame((u[0] & 1) === 0, u); } });
  }
}
say({ t: 'state', mode: 'wait', name: '하이텔 상담' });
const live = Number(process.env.LIVE_AFTER ?? 0);
setTimeout(() => say({ t: 'state', mode: 'live', name: '하이텔 상담' }), live);
process.on('SIGUSR1', () => say({ t: 'caption', id: 'a', text: 'Hello, how can I help you?', ai: true }));
process.on('SIGTERM', () => engine.stdin.end());
