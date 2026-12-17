#!/usr/bin/env python3
import json, shutil, sys
from pathlib import Path
app, overlay, target = map(Path,sys.argv[1:])
app=app.resolve(); overlay=overlay.resolve(); target=target.resolve()
# Keep the entire official catalog, definitions, CSS, renderer and SDK sources.
root=app/'src/app'
for p in root.iterdir():
    if p.name=='globals.css': continue
    if p.is_dir(): shutil.rmtree(p)
    else: p.unlink()
for name in ('page.tsx','layout.tsx'): shutil.copyfile(overlay/name,root/name)
shutil.copyfile(overlay/'next.config.ts',app/'next.config.ts')
(app/'src/proxy.ts').unlink(missing_ok=True)
shutil.copyfile(overlay/'academy-courses.json',app/'public/academy-courses.json')
catalog=json.loads((app/'src/a2ui/export/catalog.json').read_text())
assert len(catalog['components'])==121
assert len(catalog['functions'])==16
print('SSAM_ORIGINAL_CATALOG',len(catalog['components']),len(catalog['functions']))
# Shell integration is limited to the groups route; preserve existing route smoke contract.
shutil.copyfile(overlay/'shell.js',target/'hitel-ssam-a2ui.js')
for name in ('index.html','ypt-rebuild.html'):
    p=target/name
    s=p.read_text()
    anchor='<script>if(window.__HITEL_PAGES_REQUESTED_SCREEN'
    assert s.count(anchor)==1
    p.write_text(s.replace(anchor,'<script src="/hitel-room/education/hitel-ssam-a2ui.js"></script>\n'+anchor,1))
