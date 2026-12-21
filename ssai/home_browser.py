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
        chat_nav=page.locator('.ssai-chat-nav')
        expect(chat_nav).to_be_visible()
        assert chat_nav.locator('a').all_inner_texts()==['홈','액션','받기','AI 크루']
        nav_box=chat_nav.bounding_box()
        foot_box=page.locator('.lesson-ui .foot5').bounding_box()
        assert nav_box and foot_box and foot_box['y']+foot_box['height']<=nav_box['y']+1,(foot_box,nav_box)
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
        expect(page.locator('.gallery')).to_be_visible()
        assert page.locator('.gallery>.hero').count()==3
        assert page.locator('.tile').count()==4
        assert page.locator('svg.lucide').count()>10
        page.wait_for_function('[...document.images].every(i=>i.complete&&i.naturalWidth>0)')
        assert page.locator('.ev-slides button').count()==12
        assert page.locator('#ev-directory button').count()==17
        assert page.evaluate('document.body.scrollWidth<=innerWidth+1')
    print('PASS supplied photo home at six widths',flush=True)
    for width in (390,1280):
        page.set_viewport_size(dict(width=width,height=844))
        for route in ('home','ars','consult','settings'):
            page.goto(BASE+'?preview=1#'+route)
            page.locator('main[data-screen-route="'+route+'"]').wait_for()
            page.evaluate('window.scrollTo(0,0)')
            owner_nav=page.locator('nav')
            expect(owner_nav).to_be_visible()
            assert owner_nav.locator('button').all_inner_texts()==['홈','액션','받기','AI 크루']
            before=owner_nav.bounding_box()
            assert before and abs(before['y']+before['height']-844)<2,(width,route,before)
            if page.evaluate('document.documentElement.scrollHeight>innerHeight'):
                page.mouse.move(width//2,300)
                page.mouse.wheel(0,560)
                page.wait_for_timeout(180)
                assert page.evaluate('scrollY')>0,(width,route,'mousewheel did not scroll')
                after=owner_nav.bounding_box()
                assert after and abs(after['y']-before['y'])<1,(width,route,before,after)
    print('PASS mousewheel scrolling and persistent owner navigation',flush=True)
    page.set_viewport_size(dict(width=390,height=844))
    home()
    for i in range(17):
        tap('h:group:'+str(i))
        assert page.locator('.ev-topic button').count()==6
        assert page.evaluate('document.body.scrollWidth<=innerWidth+1')
    tap('h:group:-1')
    tap('h:next')
    page.wait_for_function("document.querySelector('.ev-slides').scrollLeft>document.querySelector('.ev-slides').clientWidth")
    tap('h:prev')
    page.wait_for_function("document.querySelector('.ev-slides').scrollLeft<2")
    tap('h:sample:0-0')
    thread()
    ready('5건 일치')
    home()
    tap('h:group:4')
    tap('h:sample:4-0')
    thread()
    ready('관리비')
    ready('직방')
    home()
    tap('h:sample:3-0')
    thread()
    ready('89,500원')
    home()
    tap('h:sample:13-1')
    thread(False)
    ready('사진 앨범')
    expect(page.locator('.lesson-ui textarea')).to_have_value('사진과 같은 상품을 어디서 살 수 있는지 찾아줘')
    home()
    print('PASS expanded feed, carousel, 17 topics, rent and shopping comparisons, job and photo handoff',flush=True)
    tap('go:chat')
    thread(False)
    ready('무엇이든 물어보세요')
    print('PASS bottom SSAI opens original Lesson',flush=True)
    button('뒤로')
    page.locator('.gallery').wait_for()
    scenes=[('route','인천공항에서 숙소'),('ride','인천공항에서 숙소'),('home','집에 가고 싶어'),('night','숙소에서 먹을 야식'),('translate','서로 말하는 내용을 통역'),('proxy','나 대신 전화'),('market','메뉴판'),('bus','막차'),('trip','산책'),('apps','한국 생활에 필요한 앱')]
    for scene,name in scenes:
        home()
        page.locator('[data-go="'+scene+'"]').first.click()
        thread(scene!='market')
        ready(name)
        if scene=='market':
            assert name in page.locator('.lesson-ui textarea').input_value()
        print('PASS supplied scene',scene,name,flush=True)
    home()
    page.locator('[data-action="lang"]').click()
    button('English')
    ready('Incheon Airport')
    page.locator('[data-action="lang"]').click()
    button('한국어')
    ready('인천공항')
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
    page.locator('[data-chat="'+item+'"]').first.click()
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
    ask('강남점 예약 AI')
    reply('금요일 17시 6명 예약')
    button('동의하고 접수 요청')
    ready('이 기기의 상담 기록')
    assert page.evaluate("JSON.parse(localStorage.getItem('ssai.review.v2')).records[0].intent")=='금요일 17시 6명 예약'
    home()
    ask('ARS 목록을 보여줘')
    assert not page.locator('.sa-list').get_by_text('강남점 전화').count()
    print('PASS phone, favorites, AI consultation with consent and ARS inside one chat',flush=True)
    for text in ('치킨 한 마리 배달비까지 비교해서 주문해 줘','금요일 저녁 6명 단체석이 있는 식당을 알아봐 줘','마곡역에서 김포공항까지 택시 잡아줘'):
        home()
        ask(text)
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
    page.locator('[data-action="photo"]').click()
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
    page.locator('#find input').press('Enter')
    ready('5건 일치')
    thread()
    assert latest()['text']=='강서구에서 오전 3시간 일자리 찾아줘'
    page.locator('.ssai-chat-nav a[href="../#consult"]').click()
    page.locator('main[data-screen-route="consult"]').wait_for()
    expect(page.locator('nav')).to_be_visible()
    page.locator('nav [data-nav="home"]').click()
    page.locator('main[data-screen-route="home"]').wait_for()
    page.locator('nav [data-nav="chat"]').click()
    page.locator('.ssai-chat-nav').wait_for()
    page.locator('.ssai-chat-nav a[href="../#home"]').click()
    page.locator('main[data-screen-route="home"]').wait_for()
    expect(page.locator('nav')).to_be_visible()
    print('PASS persistent navigation between home, chat, ARS and consultation',flush=True)
    home('ars')
    tap('d:newCrew:mobile')
    page.locator('.crew-origin').wait_for()
    tap('d:crewFilter:mobile:0')
    page.wait_for_url('**#consult/mobile/0')
    expect(page.locator('.crew-example')).to_have_count(3)
    tap('d:crewStart:mobile:0-0')
    thread()
    assert latest()['crew']['line']=='mobile'
    ready('어떤 이름으로')
    reply('한빛 수학')
    ready('고객에게 알려도 되는')
    reply('수업료는 월 30만 원입니다.')
    page.locator('.crew-plan[open]').wait_for()
    assert page.locator('.crew-plan input[name=owner]').input_value()=='한빛 수학'
    button('크루 만들고 번호 설정')
    page.wait_for_url('**#ars')
    page.locator('#d-assign [name=key]').select_option('1')
    page.locator('#d-assign [name=method]').select_option('phone')
    page.locator('#d-assign button.d-primary').click()
    expect(page.locator('#route-crew')).to_contain_text('1번')
    tap('d:try:mobile')
    page.locator('#d-scenario button.d-primary').click()
    page.keyboard.press('1')
    ready('한빛 수학 AI 크루')
    home('consult')
    page.locator('#st-crew input').fill('전시회 관람객 입장 문의')
    page.locator('#st-crew input').press('Enter')
    thread()
    assert latest()['crew']['work']=='전시회 관람객 입장 문의'
    assert latest()['crew']['line']==''
    # Exercise the actual OpenUI transport without sending credentials or prompts off-device.
    def proposal(r):
        import json
        packet=r.request.post_data_json
        assert '고객 응대용 AI 크루' in packet['messages'][0]['content']
        answer=json.dumps(dict(reply='공개할 첫인사를 확인해 주세요.',owner='아트홀',name='관람 안내 크루',
            keywords='전시,관람',hello='아트홀 AI 크루입니다.',work='관람 안내',facts='오후 6시 마감'),ensure_ascii=False)
        data=json.dumps(dict(choices=[dict(delta=dict(content=answer))]),ensure_ascii=False)
        r.fulfill(content_type='text/event-stream',body='data: '+data+'\n\ndata: [DONE]\n\n')
    page.route('https://api.openai.com/v1/chat/completions',proposal)
    page.evaluate("localStorage.setItem('hitel-photo-dev-api-key-v1','browser-test-placeholder')")
    reply('아트홀입니다. 오후 여섯 시에 마감합니다.')
    ready('공개할 첫인사를 확인해 주세요.')
    page.evaluate("localStorage.removeItem('hitel-photo-dev-api-key-v1')")
    assert latest()['crew']['owner']=='아트홀'
    button('내 크루 만들기')
    page.locator('main[data-screen-route="agent"]').wait_for()
    ready('관람 안내 크루')
    print('PASS simulated model response maps to editable profile and standalone creation',flush=True)
    print('PASS receive -> crew discovery -> Action -> consent -> assigned crew -> inbound test and custom entry',flush=True)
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

