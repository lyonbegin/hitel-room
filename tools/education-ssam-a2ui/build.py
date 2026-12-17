#!/usr/bin/env python3
import json, shutil, sys
from pathlib import Path
overlay,target=map(Path,sys.argv[1:])
target=target.resolve()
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

# Standalone zero-API UI demo: reuse the exact production layout; strip all network/inference code.
demo=target/'ssam-demo'
demo.mkdir(parents=True,exist_ok=True)
shutil.copyfile(overlay/'ssam.css',demo/'ssam.css')
html=(overlay/'index.html').read_text()
html=html.replace('<title>','<meta http-equiv="Content-Security-Policy" content="default-src \'self\'; script-src \'self\'; style-src \'self\' \'unsafe-inline\'; connect-src \'none\'; img-src \'self\' data:; object-src \'none\'; base-uri \'none\'"><title>')
html=html.replace('<script src="./ssam.js" defer></script>','<script src="./demo-data.js" defer></script><script src="./ssam.js" defer></script>')
(demo/'index.html').write_text(html)
shutil.copyfile(overlay/'demo-data.js',demo/'demo-data.js')
js=(overlay/'ssam.js').read_text()
a=js.index('const API=')
b=js.index('const SUBJECTS=',a)
js=js[:a]+'''const MODEL="demo-only", EFFORT="none";
const PROFILE="ssam-demo-profile-v1", SAVED="ssam-demo-selected-v1", MY="ssam-demo-my-v1";
'''+js[b:]
js=js.replace('profile:read(PROFILE)', 'profile:read(PROFILE,{school:"등촌고등학교",grade:"고2"})')
a=js.index('const POLICY=')
b=js.index('function cancel()',a)
js=js[:a]+js[b:]
a=js.index('async function generate(')
b=js.index('function updateProgress()',a)
js=js[:a]+'''async function generate(subject,force=false){
 cancel();state.error="";state.progress="";
 const sample=window.SSAM_DEMO_DATA;
 state.data.set(subject,{...sample,courses:sample.courses.filter(c=>subject==="전체"||c.subject===subject)});
 render();
}
'''+js[b:]
a=js.index('function navigate(screen)')
b=js.index('function scrollTop()',a)
js=js[:a]+'''function navigate(screen){
 const msg=screen==="groupPhotoSolve"?"이 데모에서는 실제 AI 과외를 실행하지 않습니다. 선택한 과정은 데모에만 저장됩니다.":"이 데모는 족보 DB에 연결하지 않습니다. 학교별 족보 선택 방식만 체험하실 수 있습니다.";
 const box=e("div","panel");box.setAttribute("role","dialog");box.setAttribute("aria-label","데모 안내");
 add(box,e("h3","","데모 안내"),e("p","muted",msg),button("확인","secondary",()=>box.remove()));root.prepend(box);scrollTop();
}
'''+js[b:]
js=js.replace('button("새 추천","tiny-action",()=>generate(state.subject,true))','null')
js=js.replace('button("학교·학년 변경","link"','button("첫 실행 화면 보기","link"')
js=js.replace('학교와 학년만 알려주시면 지금 필요한 공부를 먼저 제안해 드립니다.','학교와 학년을 입력하는 최초 화면입니다. 이 데모는 고2 예시 강의만 표시합니다.')
js=js.replace('AI가 기획한 맞춤 과정입니다. 교재는 추천 후보이며, 실제 교재·족보 보유 여부는 아직 확인하지 않았습니다.','직접 작성한 고2 UI 검토용 예시입니다. 교재의 판본·학년도 및 실제 보유 여부는 검증하지 않았습니다.')
js=js.replace('function render(){root.replaceChildren();','function render(){root.replaceChildren();const banner=e("div","demo-banner","UI 데모 · AI 호출 없음 · 고2 예시");root.append(banner);')
assert 'fetch(' not in js and 'api.openai.com' not in js and 'Authorization' not in js
(demo/'ssam.js').write_text(js)
with (demo/'ssam.css').open('a') as f:f.write('\n.demo-banner{padding:8px 12px;margin:0 0 15px;border-radius:8px;background:#edf1e9;color:#4e6559;font-size:11px;font-weight:700;text-align:center;letter-spacing:.02em}\n')
p=target/'migration-version.json'
v=json.loads(p.read_text());v['ssam_demo']='offline-static-v1';p.write_text(json.dumps(v,ensure_ascii=False))
print('SSAM_DEMO_ZERO_API')
