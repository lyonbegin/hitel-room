#!/usr/bin/env python3
"""Mobile browser evidence audit for the SSAM v5 planning workbook.
A criterion receives 20 points only when its observable probe passes at every width.
Unverified criteria receive zero. Core interaction smoke tests run separately.
"""
import html, json, sys
from pathlib import Path
from urllib.parse import urlencode
from playwright.sync_api import sync_playwright

BASE=sys.argv[1].rstrip('/')+'/'
OUT=Path(sys.argv[2])
PLAN=json.loads(Path(__file__).with_name('audit-plan.json').read_text())
HOME=BASE+'ssam-demo/home-review/'
TUTOR=BASE+'intelligent-ui/?'
click=lambda s:['click',s]
fill=lambda s,v:['fill',s,v]
ALIASES={
 '@tutor':(TUTOR+'ssam=1',[]),
 '@tutor-scope':(TUTOR+urlencode({'ssam':'1','course':'지수와 로그','unit':'로그의 뜻','scope':'math-powers:1,math-powers:2'}),[]),
 '@tutor-photo':(TUTOR+'ssam=1&photo=1',[]),
 '@tutoreffort':(TUTOR+'ssam=1',[click('.level5')]),
 '@academies':(HOME+'#academies',[]),
 '@academy':(HOME+'#academy-detail',[]),
 '@summary':(HOME,[click('[data-home-action=summary]')]),
 '@basic':(HOME+'#timed',[click('[data-time-action=track][data-time-id=basic]')]),
 '@examtrack':(HOME+'#timed',[click('[data-time-action=track][data-time-id=exam]')]),
 '@vacation':(HOME+'#timed',[click('[data-time-action=track][data-time-id=vacation]')]),
 '@reviewtrack':(HOME+'#timed',[click('[data-time-action=track][data-time-id=review]')]),
 '@timeresult':(HOME+'#timed',[click('[data-time-action=track][data-time-id=basic]'),click('[data-time-action=lesson]'),click('[data-time-action=choose]'),click('[data-time-action=check]'),click('[data-time-action=result]')]),
 '@group':(HOME+'#together',[click('[data-group-action=detail]')]),
 '@grouppay':(HOME+'#together',[click('[data-group-action=list]'),click('[data-group-action=detail][data-group-id=g4]'),click('[data-group-action=pay]')]),
 '@grouplearn':(HOME+'#together',[click('[data-group-action=list]'),click('[data-group-action=detail][data-group-id=g4]'),click('[data-group-action=learn]')]),
 '@missionshare':(HOME+'#missions',[click('[data-mission-action=detail][data-mission-id=m1]'),click('[data-mission-action=share]')]),
 '@missionapprove':(HOME+'#missions',[click('[data-mission-action=detail][data-mission-id=m0]'),click('[data-mission-action=review-approval]')]),
 '@missiondetail':(HOME+'#missions',[click('[data-mission-action=detail][data-mission-id=m2]')]),
 '@missionpayout':(HOME+'#missions',[click('[data-mission-action=detail][data-mission-id=m3]'),click('[data-mission-action=payout]')]),
 '@missionfunded':(HOME+'#missions',[click('[data-mission-action=detail][data-mission-id=m2]')]),
}
PROBE="""p => {
 try {
  if(p==='?')return null;
  if(p.startsWith('js:'))return Boolean((0,eval)(p.slice(3)));
  let [sel,needle]=p.trim().split('~');
  return [...document.querySelectorAll(sel)].some(el=>{
   const rect=el.getBoundingClientRect(),style=getComputedStyle(el);
   if(!rect.width||!rect.height||style.visibility==='hidden'||style.display==='none')return false;
   if(el.tagName==='IMG'&&(!el.complete||!el.naturalWidth))return false;
   return needle===undefined||(el.innerText||el.textContent||'').includes(needle);
  });
 }catch{return false}
}"""
def run_step(page,step):
 kind,sel,*args=step
 loc=page.locator(sel).first
 if kind=='click':loc.click(timeout=4000)
 elif kind=='fill':loc.fill(args[0],timeout=4000)
 elif kind=='press':loc.press(args[0],timeout=4000)
 elif kind=='wait':page.wait_for_timeout(int(sel))
 else:raise ValueError(kind)

results={r['page']:[] for r in PLAN}
with sync_playwright() as pw:
 browser=pw.chromium.launch()
 for width in (360,390,414):
  ctx=browser.new_context(viewport={'width':width,'height':844},is_mobile=True,has_touch=True)
  page=ctx.new_page()
  page.route('**/*',lambda r:r.continue_() if r.request.url.startswith(BASE.split('/hitel-room/')[0]+'/') else r.abort())
  page.goto(HOME,wait_until='domcontentloaded')
  for row in PLAN:
   if row['page']<=2:continue
   errors=[]
   def onerror(e):errors.append(str(e)[:200])
   page.on('pageerror',onerror)
   checks=[]
   try:
    page.evaluate("""() => {
      localStorage.clear();sessionStorage.clear();
      localStorage.setItem('ssam-home-profile-v2',JSON.stringify({schoolId:'s01',school:'등촌고등학교',region:'서울 강서구',level:'고',grade:2,books:[0],academy:'a1'}));
      sessionStorage.setItem('ssam-profile-deferred','1');
    }""")
    route=row['route']
    url,steps=ALIASES.get(route,(HOME+('' if route=='home' else '#'+str(route)),[]))
    page.goto('about:blank')
    page.goto(url,wait_until='domcontentloaded',timeout=20000)
    if route.startswith('@tutor'):page.locator('.lesson-ui').wait_for(timeout=15000)
    else:page.locator('#home-sections').wait_for(state='attached',timeout=10000)
    page.wait_for_timeout(120)
    for step in steps+row.get('steps',[]):run_step(page,step)
    page.wait_for_timeout(100)
    checks=[page.evaluate(PROBE,p) for p in row['checks']]
   except Exception as e:
    errors.append(str(e)[:260]);checks=[None if p=='?' else False for p in row['checks']]
   page.remove_listener('pageerror',onerror)
   results[row['page']].append({'width':width,'checks':checks,'errors':errors})
  ctx.close()
 browser.close()

escape=lambda v:html.escape(str(v),quote=True)
total=passed=0
sections=[]
for row in PLAN:
 n=row['page']
 if n<=2:continue
 total+=1
 runs=results[n]
 checks=[all(r['checks'][i] is True for r in runs) for i in range(5)]
 score=sum(checks)*20
 ok=score>=90
 passed+=int(ok)
 details=[]
 for i,(criterion,probe) in enumerate(zip(row['criteria'],row['checks'])):
  states=[]
  for run in runs:
   v=run['checks'][i]
   states.append(str(run['width'])+'px '+('통과' if v is True else '미검증' if v is None else '실패'))
  details.append('<li><b>'+escape(criterion)+'</b> · '+escape(' / '.join(states))+'<small>'+escape(probe)+'</small></li>')
 err=[str(r['width'])+'px '+e for r in runs for e in r['errors']]
 error_html=('<details><summary>실행 오류</summary><pre>'+escape('\n'.join(err))+'</pre></details>') if err else ''
 sections.append('<article data-pass="'+str(ok).lower()+'"><header><b>'+str(n)+'쪽 · '+escape(row['title'])+'</b><strong>'+str(score)+'% · '+('통과' if ok else '실패')+'</strong></header><details><summary>항목별 결과</summary><ol>'+''.join(details)+'</ol>'+error_html+'</details></article>')
doc="""<!doctype html><html lang="ko"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>SSAM v5 모바일 검수</title>
<style>body{font:15px/1.5 system-ui,sans-serif;color:#162337;background:#f5f6fa;margin:auto;max-width:860px;padding:16px}h1{font-size:24px}article{background:white;border:1px solid #dfe3eb;border-radius:10px;margin:8px 0;padding:12px}header{display:flex;justify-content:space-between;gap:8px;align-items:center}article[data-pass=false] strong{color:#a22d38}article[data-pass=true] strong{color:#28633b}small{display:block;color:#647084;overflow-wrap:anywhere}button{padding:8px 12px;border:1px solid #cbd1dc;border-radius:8px;background:white;color:#5055b1}pre{white-space:pre-wrap;overflow-wrap:anywhere}summary{cursor:pointer;color:#5055b1}article[hidden]{display:none}</style>
<h1>SSAM v5 모바일 검수</h1><p>실행 결과: PASSCOUNT / TOTALCOUNT쪽 통과. 표지와 목차는 제외했습니다.</p>
<p>360·390·414px Chromium에서 각 항목을 관찰했습니다. 다섯 기준이 모두 통과해야 90% 이상입니다. 미검증은 0점입니다. 이 점수는 실행 가능한 관찰 기준의 결과이며 디자인의 완전한 동일성, 실제 결제·지급·기기 권한을 보증하지 않습니다.</p>
<button onclick="filter(false)">실패만</button> <button onclick="filter(null)">전체</button>
ARTICLES
<script>function filter(v){document.querySelectorAll('article').forEach(e=>e.hidden=v!==null&&e.dataset.pass!==String(v))}</script></html>"""
doc=doc.replace('PASSCOUNT',str(passed)).replace('TOTALCOUNT',str(total)).replace('ARTICLES','\n'.join(sections))
OUT.parent.mkdir(parents=True,exist_ok=True)
OUT.write_text(doc,encoding='utf-8')
print('SSAM_MOBILE_AUDIT',json.dumps({'pages':total,'passed':passed,'failed':total-passed,'widths':[360,390,414]}),flush=True)
