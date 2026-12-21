"""Exercise home and the original teacher at phone width, keeping all traffic local."""
from playwright.sync_api import sync_playwright, expect
import json
base='http://127.0.0.1:8765/hitel-room/education/'
home=base+'ssam-demo/home-review/?browse=1#home'
with sync_playwright() as pw:
 browser=pw.chromium.launch(executable_path='/usr/bin/google-chrome',args=['--no-sandbox'])
 page=browser.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True)
 errors=[]
 page.on('pageerror',lambda e: errors.append(str(e)))
 page.route('**/*',lambda r:r.continue_() if r.request.url.startswith(('http://127.0.0.1:8765/','blob:','data:')) else r.abort())
 page.set_default_timeout(8500)
 L=page.locator
 def tap(s): L(s).first.click()
 def verify():
  page.goto(home)
  L('#picture-home .hero').wait_for()
  tabs=L('#subjects .tabs button')
  assert tabs.count()==22,tabs.all_text_contents()
  assert L('nav a.tutor').is_visible()
  assert L('body').evaluate('el=>el.scrollWidth<=innerWidth+1')
  for i in range(1,22):
   tabs.nth(i).click()
   assert L('#picture-home .scene').count()==2
   assert L('#picture-home .hero').count()==1
  print('PASS all 21 subjects, each with three examples',flush=True)
  tap('#subjects [data-a="tab:수학"]')
  for title in ['수능','문제집','짧은 수업','전체 강좌','내신']:
   tap('#picture-home .quick [data-a="goal:'+title+'"]')
   expect(L('#picture-home h2').first).to_contain_text('수학 · '+title)
  tap('#picture-home .hero')
  page.wait_for_url('**/intelligent-ui/?ssam=1&thread=*')
  L('.plan-list button').first.wait_for()
  expect(L('body')).to_contain_text('중간고사까지 딱 2주')
  assert all('수학' in n for n in L('.plan-list button').all_text_contents())
  print('PASS original tutor opened with auto request and matching catalog',flush=True)
  page.reload()
  L('.plan-list button').first.wait_for()
  assert page.evaluate("JSON.parse(localStorage.getItem('oiu:v2:messages:'+new URLSearchParams(location.search).get('thread'))).length")==2
  before=L('.plan-list button').all_text_contents()
  page.get_by_role('button',name='다른 강좌',exact=True).click()
  expect(L('.plan-list button').first).not_to_have_text(before[0])
  L('.lesson-ui textarea').fill('중2 수학 하루 10분씩 3문제로 해줘')
  tap('.lesson-ui .send5')
  expect(L('.plan-tools strong')).to_contain_text('10분씩')
  expect(L('.plan-tools strong')).to_contain_text('3문제씩')
  tap('.plan-list button')
  L('.plan-final button').wait_for()
  assert not page.evaluate("Object.keys(JSON.parse(localStorage.getItem('ssam-curriculum-shelf-v2')||'{}')).length")
  tap('.plan-final button')
  page.wait_for_url('**/home-review/?browse=1#learning/0/teachers')
  assert page.evaluate("Object.values(JSON.parse(localStorage.getItem('ssam-curriculum-shelf-v2'))).some(c=>c.days[0].quantity===3&&c.days[0].topic.includes('10분'))")
  print('PASS resume without duplication, alternatives, revision, explicit confirmation and original class roster',flush=True)
  page.goto(home)
  tap('#subjects [data-a="tab:추천"]')
  tap('nav a.tutor')
  L('.lesson-ui textarea').wait_for()
  assert not L('.plan-tools').count()
  print('PASS unchanged free tutor',flush=True)
  page.goto(home)
  page.evaluate("localStorage.setItem('hitel-photo-dev-api-key-v1','isolated-test')")
  calls=[]
  def verify_request(r):
   data=r.request.post_data_json
   calls.append(data['messages'])
   r.fulfill(status=200,content_type='text/event-stream',headers={'Access-Control-Allow-Origin':'*'},body='data: '+json.dumps({'choices':[{'delta':{'content':'이번 시험 범위는 어디까지인가요?'}}]})+'\n\ndata: [DONE]\n\n')
  page.route('https://api.openai.com/v1/chat/completions',verify_request)
  tap('#subjects [data-a="tab:국어"]')
  tap('#picture-home .hero')
  expect(L('body')).to_contain_text('이번 시험 범위는 어디까지인가요?')
  assert len(calls)==1 and '비문학' in str(calls[0][-1]) and '수업 설계' in calls[0][0]['content']
  assert not errors,errors
  print('PASS single OpenUI transport request with selected prompt, intercepted locally, no real credentials',flush=True)
 try:verify()
 except Exception:
  print('ERRORS',errors, page.url, page.locator('body').inner_text()[:900],flush=True)
  raise
 finally:browser.close()
