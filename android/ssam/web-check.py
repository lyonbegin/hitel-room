"""Run real OpenUI components with local SSE fixtures only."""
from playwright.sync_api import sync_playwright,expect
import json
root='http://127.0.0.1:8765/hitel-room/education/intelligent-ui/?ssam=1'
with sync_playwright() as pw:
 b=pw.chromium.launch(channel='chrome',args=['--no-sandbox'])
 page=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True)
 page.set_default_timeout(12000)
 calls=[];errors=[]
 page.on('pageerror',lambda e:errors.append(str(e)))
 page.add_init_script("localStorage.setItem('hitel-photo-dev-api-key-v1','local-fixture')")
 def route(r):
  if r.request.url.startswith(('http://127.0.0.1:8765/','blob:','data:')):return r.continue_()
  if r.request.url!='https://api.openai.com/v1/chat/completions':return r.abort()
  h={'Access-Control-Allow-Methods':'POST, OPTIONS','Access-Control-Allow-Origin':'*','Access-Control-Allow-Headers':'Authorization, Content-Type, Accept'}
  if r.request.method=='OPTIONS':return r.fulfill(status=204,headers=h)
  calls.append(r.request.post_data_json)
  payload='root = Col([Text("함수 연습"), Button("힌트")])\nSSAM_RESULT '+json.dumps(dict(status="met",progress=3,required=True,understood=True,feedback='확인'),ensure_ascii=False)
  body=''.join('data: '+json.dumps({'choices':[{'delta':{'content':payload[i:i+5]}}]})+'\n\n' for i in range(0,len(payload),5))
  r.fulfill(status=200,headers=h,content_type='text/event-stream',body=body+('data: [DONE]\n\n' if len(calls)>1 else ''))
 page.route('**/*',route)
 L=page.locator
 try:
  for w,h in [(360,800),(390,844),(430,932)]:
   page.set_viewport_size({'width':w,'height':h})
   page.goto(root)
   L('.buddy5 canvas[data-loaded=true]').wait_for()
   expect(L('.buddy5')).to_have_attribute('data-state','1')
   assert L('.entry5').bounding_box()['width']<=w
   page.screenshot(path=f'evidence/web-{w}.png')
  page.evaluate("""() => {
   let L=window.SSAMLearning,h=L.get(0);h.chosen=[0];L.save(0,h);
   const r=L.prepare(0).rows[0];h=L.get(0);h.tasks[r.uid].quantity='3개';L.save(0,h);
   const v=L.start(0,L.get(0).tasks[r.uid],false,{scope:'math-powers:0',page:8});
   sessionStorage.setItem('testURL',v.slice(v.indexOf('?')));
  }""")
  page.goto(root.split('?')[0]+page.evaluate("sessionStorage.getItem('testURL')"))
  L('.lesson-ui textarea').fill('제 풀이 확인')
  L('.lesson-ui .send5').click()
  L('.lesson-ui [role=alert] button').first.wait_for()
  expect(L('.lesson-ui textarea')).to_have_value('제 풀이 확인')
  assert page.evaluate('Object.values(SSAMLearning.get(0).tasks)[0].status')=='new'
  L('.lesson-ui [role=alert] button').first.click()
  page.wait_for_function('Object.values(SSAMLearning.get(0).tasks)[0].status==="done"')
  assert len(calls)==2 and 'SSAM_RESULT' not in L('body').inner_text()
  assert 'math-powers:0' in str(calls[-1]['messages'])
  page.get_by_text('힌트',exact=True).first.wait_for()
  page.screenshot(path='evidence/web-managed.png')
  assert not errors,errors
  print('PASS Rive x3, truncated stream, retry, structured results, context and OpenUI button')
 finally:
  page.screenshot(path='evidence/web-last.png')
  print(errors)
  b.close()
