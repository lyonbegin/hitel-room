"""Two servers: relay.tsx (hitel-relay as it always ran + sending pushes) and server.tsx (SSAI: links, calls, records, the customer's page)."""
import base64, gzip
from pathlib import Path
d = Path(__file__).parent
read = lambda n: (d / n).read_text()

s = read('../face/test/hitel-relay.tsx')
def put(old, new):
    global s
    assert s.count(old) == 1, old
    s = s.replace(old, new)
put('import { createHash, randomUUID }', 'import { createHash, createSign, randomUUID }')
put('return json({ ok: true, phones: phones.size });', 'return json({ ok: true, phones: phones.size, push: await push.ready() });')
put('    if (path === "/__hitel/phone")', '    if (path === "/ssai/push" && req.method === "POST") return push.take(req);\n    if (path === "/__hitel/phone")')
put('const server = Bun.serve({', read('push.ts') + '\nconst server = Bun.serve({')
(d / 'relay.tsx').write_text(s)

pack = lambda n: 'gunzipSync(Buffer.from("' + base64.b64encode(gzip.compress((d / n).read_bytes(), 9, mtime=0)).decode() + '", "base64")).toString()'
(d / 'server.tsx').write_text(read('server.template.ts').replace('@@HTML', pack('link.html')).replace('@@JS', pack('link.js')).replace('// @@SSAI', read('manage.ts').replace('@@ADMIN_HTML', pack('admin/index.html')).replace('@@ADMIN_JS', pack('admin/app.js')).replace('@@ADMIN_CSS', pack('admin/style.css')).replace('@@CATALOG', pack('../app/src/main/assets/catalog.json')) + read('home.ts').replace('@@HOME', pack('../app/src/main/assets/home.json')) + read('ssai.ts')))
for n in ('relay.tsx', 'server.tsx'): print(n, (d / n).stat().st_size, 'bytes')
