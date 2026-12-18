"""Index each design page against runtime observations. Search hits are leads, never scores."""
from pathlib import Path
from playwright.sync_api import sync_playwright
import base64, json, traceback, csv
out=Path('evidence')
out.mkdir(exist_ok=True)
live='https://lyonbegin.github.io/hitel-room/education/'
candidate='http://127.0.0.1:8767/hitel-room/education/'
items=Path(__file__).with_name('review-checklist.txt').read_text().splitlines()
assert len(items)==100
observed={}
def capture(label,root):
    text=root.locator('body').inner_text()
    names=root.locator('[aria-label]:visible').evaluate_all('els=>els.map(e=>e.ariaLabel)')
    observed[label]=text+' '+' '.join(x for x in names if x)
    print('CAPTURE',label,len(text))
    page.screenshot(path=out/(label+'.png'),timeout=5000)
def test(name,fn):
    try:fn()
    except Exception as e:print('INCOMPLETE',name,str(e)[:350],flush=True)
def click(name,root=None):
    (root or page).get_by_role('button',name=name,exact=True).click()
def demo():
    page.goto(live+'ssam-demo/',wait_until='domcontentloaded')
    page.locator('.a2-static').wait_for()
    capture('public-home',page)
    click('학교·학년 변경');capture('public-profile',page);click('취소')
    click('커리큘럼 보기 · 수학');capture('public-detail',page)
    click('이 쌤으로 공부 시작하기');capture('public-saved',page)
    click('AI 쌤 열기');capture('public-tutor-link',page)
def check_tutor(url,label):
    page.goto(url,wait_until='domcontentloaded')
    area=page.get_by_role('textbox',name='쌤에게 질문')
    area.wait_for()
    page.wait_for_timeout(900)
    capture(label+'-entry',page)
    print('EMPTY_DISABLED',label,page.get_by_role('button',name='보내기',exact=True).is_disabled())
    area.fill('기울기')
    area.evaluate("""e=>e.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter',isComposing:true,bubbles:true}))""")
    print('IME',label,area.input_value(),len(records))
    area.press('Shift+Enter')
    print('NEWLINE',label,repr(area.input_value()))
    area.fill('')
    png=base64.b64decode('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jR1sAAAAASUVORK5CYII=')
    print('CAMERA',label,page.get_by_test_id('camera-input').get_attribute('capture'))
    page.get_by_test_id('album-input').set_input_files([{'name':f'image{i}.png','mimeType':'image/png','buffer':png} for i in range(4)])
    page.locator('.hitel-photo-preview').first.wait_for()
    print('COUNT',label,page.locator('.hitel-photo-preview').count())
    click('image1.png 삭제');click('image2.png 삭제')
    if label=='v5':click('추론 LOW')
    click('MAX')
    if label=='v5':click('적용')
    capture(label+'-attachment',page)
    click('보내기')
    page.get_by_text('Turn the crank',exact=True).wait_for(timeout=13000)
    capture(label+'-result',page)
    print('PHOTO_ONLY',label,records[-1]['reasoning_effort'],records[-1]['messages'][-1]['content'][0]['text'])
    if label=='v5':
        click('읽기')
        click('마이크')
        print('INTERRUPT',page.evaluate('window.cancelCount'),page.get_by_role('button',name='녹음 종료').count())
        click('취소')
        click('새 대화')
        click('목록')
        capture('v5-history',page)
        page.locator('.v5-head dialog button').last.click()
        page.get_by_text('Turn the crank',exact=True).wait_for()
        print('RESTORE_OK')
def mock(route):
    headers={'Access-Control-Allow-Origin':'*','Access-Control-Allow-Methods':'POST, OPTIONS','Access-Control-Allow-Headers':'Content-Type, Accept, Authorization'}
    if route.request.method=='OPTIONS':return route.fulfill(status=204,headers=headers)
    records.append(route.request.post_data_json)
    body='data: '+json.dumps({'choices':[{'delta':{'content':program}}]})+'\n\ndata: [DONE]\n\n'
    route.fulfill(status=200,headers=headers,content_type='text/event-stream',body=body)
program=Path('upstream-src/src/app/gallery/programs.ts').read_text().split('id: "svg"')[1].split('code: `',1)[1].split('`',1)[0]
with sync_playwright() as p:
    b=p.chromium.launch()
    for name,url in [('public',live+'intelligent-ui/'),('v5',candidate+'intelligent-ui/?ssam=5')]:
        records=[]
        page=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True)
        page.set_default_timeout(5000)
        page.route('https://api.openai.com/**',mock)
        page.add_init_script("""localStorage.setItem('hitel-photo-dev-api-key-v1','sk-local-fixture-only');
          window.cancelCount=0;
          window.SpeechRecognition=class{start(){} abort(){}};
          speechSynthesis.speak=()=>{};speechSynthesis.cancel=()=>window.cancelCount++;""")
        if name=='public':test('demo',demo)
        test(name,lambda:check_tutor(url,name))
        page.close()
    b.close()
with (out/'page-index.csv').open('w',encoding='utf-8-sig') as f:
    w=csv.writer(f)
    w.writerow(['쪽','제목','확인 기준','관련 캡처 검색 결과'])
    for i,line in enumerate(items,1):
        title,criteria=line.split('|')
        assert len(criteria.split('/'))==5,(i,title)
        terms=[t for t in title.split() if len(t)>1]
        hits=[key for key,s in observed.items() if any(t in s for t in terms)]
        w.writerow([i,title,criteria,', '.join(hits)])
        print('DESIGN_PAGE',i,title,'TEXT_MATCH_ONLY',hits)
