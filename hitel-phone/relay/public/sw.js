// 화면 파일과 /api 요청을 가로채 페이지가 폰과 맺은 직접 연결로 보낸다.
self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', (e) => e.waitUntil(self.clients.claim()));
self.addEventListener('message', (e) => { if (e.data === 'claim') e.waitUntil(self.clients.claim()); });

self.addEventListener('fetch', (event) => {
  const url = new URL(event.request.url);
  if (url.origin !== location.origin || event.request.mode === 'navigate') return;
  if (url.pathname.startsWith('/s/') || url.pathname.startsWith('/__hitel/') || url.pathname === '/sw.js') return;
  event.respondWith(tunnel(event, url));
});

async function owner(id) {
  const c = id && await self.clients.get(id);
  if (c && c.type === 'window') return c;
  const all = await self.clients.matchAll({ type: 'window' });
  return all.find((w) => new URL(w.url).pathname.startsWith('/s/') && w.focused) || all.find((w) => new URL(w.url).pathname.startsWith('/s/'));
}

async function tunnel(event, url) {
  const page = await owner(event.clientId);
  if (!page) return new Response('no page', { status: 503 });
  const req = event.request;
  const body = req.method === 'GET' || req.method === 'HEAD' ? null : await req.arrayBuffer();
  const { port1, port2 } = new MessageChannel();
  return new Promise((resolve) => {
    let out;
    const stream = new ReadableStream({ start(c) { out = c; }, cancel() { port1.postMessage('abort'); } });
    port1.onmessage = ({ data: m }) => {
      if (m.head) {
        const empty = [101, 204, 205, 304].includes(m.head.status);
        resolve(new Response(empty ? null : stream, { status: m.head.status, headers: m.head.headers }));
      } else if (m.body) { try { out.enqueue(new Uint8Array(m.body)); } catch {} }
      else if (m.end) { try { out.close(); } catch {} port1.close(); }
      else if (m.error) { resolve(new Response(JSON.stringify({ message: m.error }), { status: 503, headers: { 'content-type': 'application/json' } })); try { out.error(new Error(m.error)); } catch {} port1.close(); }
    };
    page.postMessage({ type: 'hitel-fetch', method: req.method, url: url.pathname + url.search, headers: Object.fromEntries(req.headers), body }, [port2]);
  });
}
