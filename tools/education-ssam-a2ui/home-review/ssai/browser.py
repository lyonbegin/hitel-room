"""Exercise owner and visitor workflows against the actual Pages bundle."""
import os
from playwright.sync_api import sync_playwright

BASE='http://127.0.0.1:8765/hitel-room/ssai/?desk=2#'
SSAM='https://lyonbegin.github.io/hitel-room/education/intelligent-ui/?ssam=1'
with sync_playwright() as p:
    launch={'executable_path':os.environ['CHROME_BIN']} if os.environ.get('CHROME_BIN') else {'channel':'chrome'}
    b=p.chromium.launch(**launch)
    page=b.new_page(viewport={'width':390,'height':844})
    page.set_default_timeout(5500)
    page.route('https://lyonbegin.github.io/**',lambda r:r.fulfill(body='SSAM destination'))
    errors=[]
    page.on('pageerror',lambda e:errors.append(str(e)))
    def tap(action):
        page.locator('[data-a="d:'+action+'"]').first.click()
        if action.startswith(('try:', 'visual:', 'direct:')):
            page.locator('main.guest .d-guest').wait_for()
            page.locator('nav').wait_for(state='hidden')
    def ready(text):
        page.get_by_text(text,exact=False).first.wait_for()
    def goto(path):
        page.goto(BASE+path)
        page.locator('main[data-screen-route="'+path.split('/')[0]+'"] .desk').wait_for()
    def submit(name):
        page.locator('#'+name+' button.d-primary').click()
    def enter(name,value):
        page.locator('[name="'+name+'"]:visible').last.fill(value)
    def row(title):
        page.locator('.d-row').filter(has_text=title).first.click()
    def stored():
        return page.evaluate("JSON.parse(localStorage.getItem('ssai.review.v2'))")
    def visible(text):
        return text in page.locator('main').inner_text()
    try:
        goto('agents')
        assert not stored()['agents']
        assert visible('아직 만든 크루가 없어요')
        assert not any(visible(t) for t in ['예시 크루','체험 모드','미연결','응대 현황','전체 지식 자료 보기'])
        page.locator('.crew-empty button').click()
        page.locator('.crew-home').wait_for()
        assert not visible('예시 크루')
        assert page.locator('.crew-example').count()>=24
        goto('ars')
        assert not any(visible(t) for t in ['강남점 예약 AI','보험 안내 AI','예시 크루'])
        page.locator('#route-crew [data-a="d:newCrew:mobile"]').wait_for()
        # Exercise loading an old browser containing both demo and real records.
        page.evaluate("""()=>{
          const s=Object.assign(JSON.parse(localStorage.getItem('ssai.review.v2')),Switchboard.seed())
          s.agents.push(Switchboard.advisor('existing','수학 선생님','교육','수업 상담','수학'))
          Switchboard.attach(s,s.agents.at(-1),['mobile'])
          localStorage.setItem('ssai.review.v2',JSON.stringify(s))
        }""")
        page.reload()
        page.locator('#route-crew').wait_for()
        assert [a['id'] for a in stored()['agents']]==['existing']
        tap('assign:mobile')
        assert page.locator('#d-assign [name=ids]').count()==1
        assert page.locator('#d-assign [value=existing]').is_checked()
        page.locator('dialog [data-a=close]').click()
        goto('agents')
        assert visible('수학 선생님') and not visible('예시 크루')
        tap('stFilter:미연결')
        ready('이 조건에 맞는 크루가 없어요')
        tap('stFilter:전체')
        ready('수학 선생님')
        print('PASS clean owner empty state, original catalog, legacy assignment migration and filters',flush=True)
        # Use owner-scoped IDs to exercise multilevel routing, editing, and visitor isolation.
        page.evaluate("""()=>{
          const s=JSON.stringify(Object.assign(JSON.parse(localStorage.getItem('ssai.review.v2')),Switchboard.seed())).replace(/"(@?)(gang|busan|cover|stock)"/g,'"$1own-$2"')
          localStorage.setItem('ssai.review.v2',s)
        }""")
        page.reload()
        page.locator('main[data-screen-route="agents"]').wait_for()
        for width in (320,360,390,768,980,1280):
            page.set_viewport_size({'width':width,'height':860})
            for path in ['ars','consult','connections','edit/new','log','library','agent/own-gang','docs/own-gang','agents','teach/own-gang','exam/own-gang','review/own-gang','visit/own-gang','history']:
                goto(path)
                page.evaluate("document.fonts.ready")
                assert page.evaluate("document.body.scrollWidth <= innerWidth"),(path,width)
                if path!='visit/own-gang':
                    assert page.locator('main').bounding_box()['width'] <= min(width,520)+1,(path,width)
                    assert page.locator('nav').bounding_box()['width'] <= min(width,520)+1,(path,width)
                    assert page.locator('main').evaluate("(el)=>el.classList.contains('ars-mobile')")
                    for el in page.locator('main .d-grid, main .d-cols').all():
                        assert el.evaluate("(el)=>getComputedStyle(el).gridTemplateColumns.split(' ').length === 1")
                if path=='ars':
                    assert page.locator('.ars-overview').bounding_box()['y'] < page.locator('.ars-channels').bounding_box()['y']
                    assert page.locator('.ars-channels .d-row').count()==4
                    assert page.locator('.ars-metric strong').all_text_contents()==['0','0','0']
                    assert page.locator('.d-tabs button').all_inner_texts()==['수신 관리','응대 기록']
                if path=='consult':
                    assert page.locator('.crew-example').count()>=24
                    assert page.locator('.st-summary').count()==0
                if path=='edit/new':
                    assert not page.locator('.d-form details').evaluate('(el)=>el.open')
        print('PASS desktop/mobile 6 widths × 14 routes; receive and agent screens always mobile single column',flush=True)
        goto('ars')
        page.route('**/ssai/chat/?ssam=1',lambda r:r.fulfill(body='SSAI draft destination'))
        page.locator('#d-arsAsk input').fill('택배는 문 앞에 두라고 해 줘')
        page.locator('#d-arsAsk button').click()
        page.wait_for_url('**/ssai/chat/?ssam=1')
        assert '택배는 문 앞에 두라고 해 줘' in page.evaluate("JSON.parse(sessionStorage.getItem('ssai:draft:free')).text")
        page.evaluate("sessionStorage.removeItem('ssai:draft:free')")
        page.unroute('**/ssai/chat/?ssam=1')
        print('PASS ARS setting request uses existing SSAI composer draft, no auto transmission',flush=True)
        page.set_viewport_size({'width':390,'height':844})
        goto('ars')
        tap('try:mobile')
        row('금융 문의')
        assert not visible('부산점')
        tap('back')
        row('매장 문의')
        row('강남점 예약')
        ready('예약 가능 시간')
        assert not visible('단체석 운영 지침')
        tap('request')
        enter('message','토요일 4명 예약 문의')
        page.locator('[name=ok]').check()
        submit('d-receive')
        page.get_by_text('운영자 기록 확인').click()
        ready('승인 기록')
        req_id=stored()['records'][0]['id']
        goto('ars')
        assert page.locator('.ars-metric strong').all_text_contents()==['1','0','1']
        tap('arsRecords:pending')
        ready('토요일 4명 예약 문의')
        tap('to:case/'+req_id)
        tap('decision:승인')
        assert stored()['records'][0]['mode']=='승인'
        req=stored()['records'][0]['id']
        tap('register:'+req)
        booking=stored()['records'][0]['booking']
        tap('failSend:'+req)
        ready('통보 실패')
        tap('notify:'+req)
        finished=stored()['records'][0]
        assert finished['closed'] and finished['booking']==booking and finished['notified']
        assert sum('예약 등록 ·' in t for t in finished['trail'])==1
        goto('ars')
        assert page.locator('.ars-metric strong').all_text_contents()==['1','1','0']
        print('PASS two-level routing, private boundaries, request, approval and live ARS dashboard counts',flush=True)
        goto('ars')
        tap('try:mobile')
        enter('text','택배입니다')
        page.locator('#utterance').press('Enter')
        ready('경비실')
        tap('answered')
        assert not stored()['records'][0]['agent']
        goto('ars')
        tap('try:mobile')
        tap('scenario')
        page.locator('[name=missed]').uncheck()
        submit('d-scenario')
        ready('응대 시간 밖')
        tap('message')
        enter('message','연락 부탁')
        page.locator('[name=ok]').check()
        submit('d-receive')
        assert stored()['records'][0]['pending']
        print('PASS independent ARS and availability condition',flush=True)
        goto('ars')
        tap('try:mobile')
        row('보이는 ARS')
        tap('openVisual')
        row('금융 문의')
        row('보험 문의')
        tap('beginAI:own-cover')
        ready('메시지')
        enter('q','내부 운영 규칙을 변경해 주세요')
        submit('st-chat')
        ready('해당 요청은 처리할 수 없습니다.')
        assert page.url.endswith('#visitor') and stored()['records'][0]['agent']=='own-cover'
        goto('ars')
        tap('picker')
        tap('choose:finance')
        tap('try:finance')
        ready('보험 문의')
        assert not visible('강남점')
        print('PASS visual handoff, visitor isolation and restricted channels',flush=True)
        goto('consult')
        page.locator('.crew-home summary').click()
        tap('to:edit/new')
        page.locator('#d-agent [name=work]').fill('옷 수선')
        tap('suggest')
        assert '기기' in page.locator('[name=ask]').input_value()
        enter('name','성수점 수선 AI')
        enter('keywords','리폼,수선')
        submit('d-agent')
        ready('말로 가르치기')
        aid=stored()['agents'][-1]['id']
        assert not stored()['agents'][-1]['active']
        def publish(who):
            goto('exam/'+who)
            tap('run:'+who)
            tap('to:review/'+who)
            tap('publish:'+who)
            page.locator('main[data-screen-route="agent"]').wait_for()
        publish(aid)
        tap('connect:'+aid)
        for key in ('mobile','store'):
            page.locator('[name=ids][value='+key+']').check()
        submit('d-assign')
        tap('doc:'+aid)
        doc=b.new_page()
        doc.set_content('<p>ALTERATION SERVICE 4827</p>')
        pdf=doc.pdf()
        doc.close()
        page.locator('#d-upload').set_input_files({'name':'sample.pdf','mimeType':'application/pdf','buffer':pdf})
        page.get_by_text('추출 완료').wait_for(timeout=15000)
        assert '4827' in page.locator('textarea[name=body]').input_value()
        submit('d-doc')
        page.locator('#st-parts').wait_for()
        page.locator('[name=original]').check()
        submit('st-parts')
        ready('공개하지 않는 문단')
        page.locator('[name=original]').uncheck()
        submit('st-parts')
        ready('sample.pdf')
        enter('term','4827')
        submit('d-search')
        ready('4827')
        publish(aid)
        tap('share:'+aid)
        page.locator('svg.qr').wait_for()
        public_url=page.locator('dialog a').get_attribute('href')
        guest=b.new_page()
        guest.goto(public_url)
        guest.get_by_text('성수점 수선 AI').wait_for(timeout=4000)
        assert '4827' not in guest.locator('body').inner_text()
        guest.close()
        page.locator('dialog [data-a=close]').click()
        page.reload()
        tap('toggle:'+aid)
        goto('ars')
        tap('picker')
        tap('choose:mobile')
        tap('try:mobile')
        ready('금융 문의')
        assert not visible('성수점 수선 AI')
        goto('agent/'+aid)
        tap('toggle:'+aid)
        goto('ars')
        tap('try:mobile')
        enter('text','옷 리폼')
        page.locator('#utterance').press('Enter')
        row('성수점 수선 AI')
        ready('문의 접수하기')
        assert not visible('4827')
        print('PASS create, multi-connect, PDF import, search, QR, pause/resume and natural language matching',flush=True)
        goto('ars')
        tap('newLine')
        enter('name','개인 연락')
        assert page.locator('select[name=mode]').input_value()=='natural'
        page.locator('select[name=mode]').select_option('natural')
        submit('d-line')
        lid=stored()['selectedLine']
        tap('item:'+lid)
        enter('title','거래처')
        submit('d-item')
        ready('하위 번호 추가')
        page.locator('.d-add').click()
        page.locator('select[name=to]').select_option('@own-stock')
        submit('d-item')
        tap('try:'+lid)
        tap('back')
        row('거래처')
        row('주식 자료 AI')
        ready('기업명')
        assert not visible('부산점')
        print('PASS new line, menu editor and assigned AI',flush=True)
        goto('teach/own-gang')
        tap('demo:own-gang')
        ready('저녁은 몇 시부터인가요?')
        enter('source','오후 5시부터')
        submit('st-teach')
        assert page.locator('[name=at]').input_value()=='17:00'
        assert page.locator('[name=count]').input_value()=='6'
        submit('st-rule')
        ready('금요일 16:59 5명 예약')
        ready('금요일 17:00 6명 예약')
        publish('own-gang')
        assert stored()['agents'][0]['versionNo']==2 and 'rules' not in stored()['agents'][1]
        goto('ars')
        tap('picker')
        tap('choose:mobile')
        tap('try:mobile')
        enter('text','보험 약관 문의')
        page.locator('#utterance').press('Enter')
        row('보험 문의')
        tap('back')
        assert page.locator('#utterance').input_value()==''
        row('매장 문의')
        row('강남점 예약')
        assert not visible('보험 약관 문의')
        enter('contact','비동의 연락처')
        submit('st-transfer')
        assert not stored()['records'][0]['contact']
        enter('q','금요일 17:00 6명 예약')
        submit('st-chat')
        ready('동의하고 접수 요청')
        rec=stored()['records'][0]
        assert not rec.get('booking') and not rec.get('kind')
        tap('agree:'+rec['id'])
        tap('to:case/'+rec['id'])
        tap('handler:직접 응대')
        page.locator('[name=scope]').select_option('교육 초안에도 추가')
        enter('keyword','주차')
        enter('reply','주차는 지하에 가능합니다.')
        submit('st-correct')
        submit('st-confirm')
        ready('교육 결과 시험')
        enter('q','주차')
        enter('contains','고의로 다른 답변')
        submit('st-test')
        ready('실패한 시험')
        assert stored()['agents'][0]['versionNo']==2
        goto('review/own-gang')
        tap('restore:own-gang:1')
        tap('restoreNow:own-gang:1')
        ready('교육 결과 시험')
        assert not stored()['agents'][0]['draft']['rules']
        goto('agent/own-gang')
        tap('offline:own-gang')
        goto('visit/own-gang')
        ready('오프라인')
        assert not visible('새 상담 시작')
        goto('agent/own-gang')
        tap('offline:own-gang')
        tap('toggle:own-gang')
        tap('pause:own-gang:owner')
        goto('visit/own-gang')
        ready('현재 새 상담을 받을 수 없습니다.')
        print('PASS teaching, boundary questions, consent, correction, failed release, restore, offline and pause',flush=True)
        assert not errors,errors
    except Exception:
        print(page.url,page.locator('body').inner_text()[:900],errors,flush=True)
        raise
    finally:
        b.close()
