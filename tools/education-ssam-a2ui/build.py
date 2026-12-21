#!/usr/bin/env python3
import json, shutil, sys, re, subprocess
from pathlib import Path
overlay,target=map(Path,sys.argv[1:])
target=target.resolve()
home=target/'ssam-demo'/'home-review'
home.mkdir(parents=True,exist_ok=True)
for name in ['study-home.js','study-home.css','study.css']:
    shutil.copy2(overlay/'home-review'/name,home/name)
shutil.copytree(overlay/'home-review'/'study-photos',home/'study-photos',dirs_exist_ok=True)
inline = re.findall(r'<script(?:\s[^>]*)?>([\s\S]*?)</script>', (overlay/'home-review'/'index.html').read_text())
subprocess.run(['node','--check'], input='\n;\n'.join(inline), text=True, check=True)
shutil.copyfile(overlay/'home-review'/'index.html',home/'index.html')
subprocess.run(['node','--check',str(overlay/'home-review'/'course-catalog.js')],check=True)
shutil.copyfile(overlay/'home-review'/'course-catalog.js',home/'course-catalog.js')
shutil.copyfile(overlay/'home-review'/'sample-exams.pdf',home/'sample-exams.pdf')
import gzip
shutil.copyfile(overlay/'home-review'/'curriculum.css',home/'curriculum.css')
(home/'library.js').write_bytes(gzip.decompress((overlay/'home-review'/'library.js.gz').read_bytes()))
subprocess.run(['node','--check',str(home/'library.js')],check=True)
ssam=target/'ssam'
ssam.mkdir(parents=True,exist_ok=True)
for name in ('index.html','ssam.css','ssam.js','academy-courses.json'):
    shutil.copyfile(overlay/name,ssam/name)
assert len(json.loads((ssam/'academy-courses.json').read_text()))==152
shutil.copyfile(overlay/'shell.js',target/'hitel-ssam-a2ui.js')
for name in ('index.html','ypt-rebuild.html'):
    p=target/name
    s=p.read_text()
    anchor='<script>if(window.__HITEL_PAGES_REQUESTED_SCREEN'
    assert s.count(anchor)==1
    p.write_text(s.replace(anchor,'<script src="/hitel-room/education/hitel-ssam-a2ui.js"></script>\n'+anchor,1))
p=target/'migration-version.json'
v=json.loads(p.read_text())
v.update(ssam_renderer='fixed-html-dom',ssam_model='gpt-6-luna',ssam_effort='xhigh',ssam_response='curriculum-content-json-v2')
p.write_text(json.dumps(v,ensure_ascii=False))
print('SSAM_FIXED_UI_152_ACADEMY_ROWS')

