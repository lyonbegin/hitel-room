"""Exercise the actual shared OpenUI chat. Never send a live message or call."""
import os
from playwright.sync_api import sync_playwright, expect

BASE='http://127.0.0.1:8765/hitel-room/ssai/'
CHAT=BASE+'chat/?ssam=1'

def exercise(page):
    errors=[]
    console_errors=[]
    external=[]
    page.on('pageerror',lambda e:errors.append(str(e)))
    page.on('console',lambda msg:console_errors.append(msg.text[:500]) if msg.type=='error' else None)
    page.set_default_timeout(9000)
    def offline(r):
        if r.request.url.startswith('http://127.0.0.1:8765/') or r.request.url.startswith('blob:'):
            return r.continue_()
        if r.request.method=='POST':
            external.append(r.request.url)
        r.abort()
    page.route('**/*',offline)
    def home(r='home'):
        page.goto(BASE+'?preview=1#'+r)
        page.locator('main[data-screen-route="'+r+'"]').wait_for()
    def tap(a):
        page.locator('[data-a="'+a+'"]').first.click()
    def button(name):
        page.get_by_role('button',name=name,exact=True).first.click()
    def ready(text):
        page.get_by_text(text,exact=False).filter(visible=True).first.wait_for()
    def thread(expect_card=True):
        page.locator('.lesson-ui header').wait_for()
        assert page.url.startswith(CHAT),page.url
        page.locator('textarea[aria-label="SSAI에게 질문"]').wait_for()
        if expect_card:
            page.locator('.ssai-services').wait_for(state='attached')
            assert '&thread=' in page.url and len(page.url)<130,page.url
            assert not page.locator('#x-prepare').count()
        assert page.evaluate('document.body.scrollWidth<=innerWidth+1')
    def ask(text):
        page.locator('#find input').fill(text)
        page.locator('#find input').press('Enter')
        thread()
        ready(text)
    def reply(text):
        page.locator('.lesson-ui textarea').fill(text)
        page.locator('.lesson-ui textarea').press('Enter')
        ready(text)
    def latest():
        return page.evaluate("JSON.parse(localStorage.getItem('ssai.review.v2')).hub.tickets[0]")
    for width in (320,360,390,768,980,1280):
        page.set_viewport_size(dict(width=width,height=844))
        home()
        assert page.locator('.topics button').count()==12
        ready('찾기·비교·전화·예약을 한 대화에서 시작해요')
        for i in range(7):
            expect(page.locator('.x-pager span')).to_have_text(str(i+1)+' / 7')
            assert page.evaluate('document.body.scrollWidth<=innerWidth+1')
            tap('h:slide:1')
    print('PASS home layout at six widths',flush=True)
    page.set_viewport_size(dict(width=390,height=844))
    tap('go:chat')
    thread(False)
    ready('무엇이든 물어보세요')
    print('PASS bottom SSAI opens original Lesson',flush=True)
    button('뒤로')
    page.locator('#x-hero').wait_for()
    for i,name in enumerate(('강서구에서 오전','마곡역에서 김포공항','치킨 한 마리','이대서울병원','강남점 예약 AI','마곡역 근처 꽃집','카메라 촬영')):
        home()
        for step in range(i):
            tap('h:slide:1')
        page.locator('.x-cover').click()
        thread(i!=6)
        ready(name)
        if i==6:
            assert '사진 속 내용' in page.locator('.lesson-ui textarea').input_value()
        print('PASS banner',i+1,name,flush=True)
    home()
    ask('강서구에서 오전 3시간 일할 곳 찾아줘')
    ready('5건 일치')
    ready('마곡 문구점')
    expect(page.locator('.sa-progress')).to_contain_text('결과 준비됨')
    expect(page.locator('.sa-progress')).to_contain_text('비교·연결 완료')
    assistant=page.locator('.openui-shell-thread-message-assistant__content').first
    assert assistant.evaluate("el=>getComputedStyle(el,'::before').content")=='"SSAI"'
    expect(page.locator('.level5')).to_contain_text('답변')
    original=page.url
    item=latest()['id']
    assert '강서구' not in original
    button('가까운 순')
    ready('가장 가까운 곳')
    assert page.locator('.ssai-tail').evaluate('n=>n.parentElement.lastElementChild===n')
    button('3번 업체 문의 문구')
    ready('마곡 문구점에 문의할 내용')
    button('이 조건 계속 확인')
    ready('홈을 열 때마다')
    assert latest()['watch']
    button('뒤로')
    tap('h:resume:'+item)
    thread()
    assert page.url==original
    ready('마곡 문구점에 문의할 내용')
    page.reload()
    thread()
    expect(page.get_by_text('강서구에서 오전 3시간 일할 곳 찾아줘',exact=True).filter(visible=True)).to_have_count(1)
    page.locator('.sa-list button').first.click()
    button('승인 체험')
    ready('승인 체험을 마쳤어요')
    expect(page.locator('.sa-progress')).to_contain_text('후속 처리 완료')
    assert latest()['status']=='체험 완료' and not latest()['watch']
    print('PASS original question, local turns, selection, history, refresh without duplicate and approval',flush=True)
    home()
    ask('강서구청 대표전화')
    expect(page.locator('a[href^="tel:"]')).to_have_attribute('href','tel:0226006114')
    button('즐겨찾기')
    ready('즐겨찾기에 저장')
    home()
    tap('h:open:ai-gang')
    thread()
    reply('금요일 17시 6명 예약')
    button('동의하고 접수 요청')
    ready('이 기기의 상담 기록')
    assert page.evaluate("JSON.parse(localStorage.getItem('ssai.review.v2')).records[0].intent")=='금요일 17시 6명 예약'
    home()
    tap('h:browse:ars')
    thread()
    page.locator('.sa-list button').first.click()
    button('2번 영업시간')
    ready('오전 11시')
    print('PASS phone, favorites, AI consultation with consent and ARS inside one chat',flush=True)
    for k in ('meal','table','taxi'):
        home()
        tap('h:example:'+k)
        thread()
        page.locator('.sa-list button').first.click()
        button('선택 취소')
        button('요청 중단')
        assert latest()['status']=='중단'
    home('tasks')
    tap('task:3')
    thread()
    ready('서울에서 부산까지')
    ready('떠나실 날짜')
    home()
    ask('모르는 업무 문구')
    ready('웹에서 보기')
    home()
    page.locator('#find input').fill('첨부 사진 설명해 줘')
    tap('photo')
    thread(False)
    ready('사진 앨범')
    expect(page.locator('.lesson-ui textarea')).to_have_value('첨부 사진 설명해 줘')
    home()
    # A browser speech stub exercises redirect, automatic input and routing without a microphone.
    page.add_init_script('''window.SpeechRecognition=class{
      abort(){}
      start(){const result=[{transcript:'강서구에서 오전 3시간 일자리 찾아줘'}]
        result.isFinal=true;this.onresult({resultIndex:0,results:[result]})}
    }''')
    tap('h:voice')
    ready('5건 일치')
    thread()
    assert latest()['text']=='강서구에서 오전 3시간 일자리 찾아줘'
    assert not external,external
    assert not errors,errors
    assert not console_errors,console_errors
    print('PASS no external submission, no page or console errors, task catalog, unmatched query and photo prompt',flush=True)

if __name__=='__main__':
    with sync_playwright() as p:
        launch={'executable_path':os.environ['CHROME_BIN']} if os.environ.get('CHROME_BIN') else {'channel':'chrome'}
        b=p.chromium.launch(**launch)
        page=b.new_page()
        try:
            exercise(page)
        except Exception:
            print(page.url,page.locator('body').inner_text()[:1400],flush=True)
            print(page.locator('#root').inner_html()[:1500] if page.locator('#root').count() else 'home',flush=True)
            raise
        finally:
            b.close()
