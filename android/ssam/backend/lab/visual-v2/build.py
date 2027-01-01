from pathlib import Path
import json
p=Path(__file__).parent
examples={f.stem:json.loads(f.read_text()) for f in sorted((p/'examples').glob('*.json'))}
s=(p/'template.html').read_text().replace('/*__CORE__*/',(p/'core.js').read_text()).replace('/*__RENDERER__*/',(p/'renderer.js').read_text()).replace('/*__API__*/',(p/'api-client.js').read_text()).replace('/*__PROMPT__*/',json.dumps((p/'API_PROMPT.md').read_text(),ensure_ascii=False).replace('</','<\\/')).replace('/*__EXAMPLES__*/',json.dumps(examples,ensure_ascii=False,separators=(',',':')).replace('</','<\\/'))
(p/'index.html').write_text(s)
