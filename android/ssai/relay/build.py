"""The owner's hitel-relay with the SSAI part added: base (as it runs today) + ssai.ts + the customer's page -> index.tsx"""
import base64, gzip
from pathlib import Path
d = Path(__file__).parent
s = (d / '../face/test/hitel-relay.tsx').read_text()
def put(old, new):
    global s
    assert s.count(old) == 1, old
    s = s.replace(old, new)
put('import { createHash, randomUUID } from "node:crypto";', 'import { createHash, createSign, randomUUID } from "node:crypto";')
# A Railway function has little room, so the page travels packed.
page = lambda n: 'gunzipSync(Buffer.from("' + base64.b64encode(gzip.compress((d / n).read_bytes(), 9, mtime=0)).decode() + '", "base64")).toString()'
put('import { gzipSync }', 'import { gunzipSync, gzipSync }')
put('return json({ ok: true, phones: phones.size });', 'return json({ ok: true, phones: phones.size, ssai: await ssai.state() });')
put('    if (path === "/__hitel/phone")', '    if (path.startsWith("/ssai/") || path.startsWith("/v/")) return ssai.fetch(req, path, server);\n    if (path === "/__hitel/phone")')
put('open(ws: any) { ws.data.timer', 'open(ws: any) { if (ws.data.ssai) return ssai.open(ws); ws.data.timer')
put('async message(ws: any, raw: any) {\n      let m: any;\n      try { m = JSON.parse(String(raw)); } catch { return ws.terminate(); }\n      if (!ws.data.code)', 'async message(ws: any, raw: any) {\n      if (ws.data.ssai) return ssai.message(ws, raw);\n      let m: any;\n      try { m = JSON.parse(String(raw)); } catch { return ws.terminate(); }\n      if (!ws.data.code)')
put('close(ws: any) {\n      clearTimeout(ws.data.timer);\n      if (ws.data.code', 'close(ws: any) {\n      if (ws.data.ssai) return ssai.close(ws);\n      clearTimeout(ws.data.timer);\n      if (ws.data.code')
put('const server = Bun.serve({', 'const LINK_HTML = ' + page('link.html') + ';\nconst LINK_JS = page(' + page('link.js') + ', js);\n' + (d / 'ssai.ts').read_text() + '\nconst server = Bun.serve({')
s += 'ssai.ready();\n'
(d / 'index.tsx').write_text(s)
print(len(s.encode()), 'bytes')
