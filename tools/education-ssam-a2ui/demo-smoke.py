import sys
from playwright.sync_api import sync_playwright
base=sys.argv[1].rstrip("/")+"/"
with sync_playwright() as p:
    b=p.chromium.launch()
    pg=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True)
    external=[];errors=[]
    pg.on('pageerror',lambda e:errors.append(str(e)))
    def route(r):
        if r.request.url.startswith(base) or r.request.url.startswith('https://contents.kyobobook.co.kr/') or r.request.url.startswith('https://image.yes24.com/') or r.request.url.startswith('https://image.aladin.co.kr/'):return r.continue_()
        external.append(r.request.url);return r.abort()
    pg.route('**/*',route)
    pg.goto(base+'ssam-demo/',wait_until='domcontentloaded')
    pg.locator('[data-ssam-a2ui-demo="official"] .a2-static').wait_for()
    pg.get_by_text('UI 데모 · 공식 A2UI Playground · AI 호출 없음',exact=True).wait_for()
    pg.locator('.ssam-wordmark').wait_for()
    assert pg.evaluate("getComputedStyle(document.querySelector('.a2-static [data-generative-ui-chat-surface]') || document.querySelector('.a2-static')).getPropertyValue('--a2ui-color-accent').trim()")=='#254a44'
    assert pg.evaluate("document.documentElement.scrollWidth <= window.innerWidth + 2")
    pg.get_by_role('button',name='커리큘럼 보기 · 수학',exact=True).wait_for()
    pg.locator('[data-ssam-rive="ready"]').wait_for(timeout=30000)
    pg.wait_for_function("document.querySelector('[data-ssam-rive]').dataset.reaction==='1' || document.querySelector('[data-ssam-rive]').dataset.reaction==='0'")
    assert pg.locator('[data-ssam-rive] canvas').count()==1
    pg.wait_for_function("Array.from(document.querySelectorAll('.a2-static img')).some(i=>i.complete && i.naturalWidth>0 && /ssam-assets\\/\\d{13}\\.jpg/.test(i.src))",timeout=30000)
    pg.screenshot(path='evidence/ssam-a2ui-demo-home.png',full_page=True)
    pg.get_by_role('button',name='영어',exact=True).click()
    pg.locator('[data-ssam-rive][data-reaction="2"]').wait_for(timeout=10000)
    pg.get_by_role('button',name='커리큘럼 보기 · 영어',exact=True).click()
    pg.get_by_text('이 쌤만의 공부법',exact=True).wait_for()
    pg.locator('[data-ssam-rive][data-reaction="3"]').wait_for(timeout=10000)
    pg.get_by_text('함께 공부할 교재',exact=True).wait_for()
    pg.wait_for_function("Array.from(document.querySelectorAll('.a2-static img')).some(i=>i.complete && i.naturalWidth>0 && /ssam-assets\\/\\d{13}\\.jpg/.test(i.src))",timeout=30000)
    pg.screenshot(path='evidence/ssam-a2ui-demo-detail.png',full_page=True)
    pg.get_by_role('button',name='이 쌤으로 공부 시작하기',exact=True).click()
    pg.get_by_role('button',name='AI 쌤 열기',exact=True).wait_for()
    pg.locator('[data-ssam-rive][data-reaction="5"]').wait_for(timeout=10000)
    assert pg.evaluate("JSON.parse(localStorage.getItem('ssam-a2ui-demo-saved-v1'))[0].index")==1
    assert not any('openai.com' in u for u in external),external
    assert not errors,errors
    print('PASS_OFFICIAL_A2UI_RIVE_REACTIONS_COVERS_NO_AI')
    b.close()

# Test the built 1:1 surface without network access, an API key or payments.
def check_teacher_roundtrip(browser,base,width):
    import json
    p=browser.new_page(viewport=dict(width=width,height=844),is_mobile=True,has_touch=True)
    p.set_default_timeout(15000)
    errors=[]; requests=[]
    p.on('pageerror',lambda e:errors.append(str(e)))
    def route(r):
     if r.request.url.startswith(base): return r.continue_()
     if r.request.url!='https://api.openai.com/v1/chat/completions': return r.abort()
     headers={'Access-Control-Allow-Origin':'*','Access-Control-Allow-Methods':'POST, OPTIONS','Access-Control-Allow-Headers':'authorization,content-type'}
     if r.request.method=='OPTIONS':return r.fulfill(status=204,headers=headers)
     requests.append(r.request.post_data_json)
     n=len(requests)
     result={'status':'review' if n==1 else 'met','understood':n>1,'required':n>1,'progress':19 if n==1 else 20,'feedback':'private feedback','question':'공비를 구하는 방법은 무엇일까요?','next':'수열의 합'}
     txt='한번 더 살펴볼까요?' if n==1 else 'root = Col([reply])\nreply = Text("복습을 마쳤습니다.")'
     content=txt+'\nSSAM_RESULT '+json.dumps(result,ensure_ascii=False)
     chunks=[content[:6],content[6:len(txt)+5],content[len(txt)+5:]]
     body=''.join('data: '+json.dumps(dict(choices=[dict(delta=dict(content=x))]))+'\n\n' for x in chunks)+'data: [DONE]\n\n'
     return r.fulfill(status=200,headers=headers,content_type='text/event-stream',body=body)
    p.route('**/*',route)
    def go(s):p.goto(base+'ssam-demo/home-review/?browse=1#learning/8/'+s,wait_until='domcontentloaded')
    def send(msg):
     p.locator('.lesson-ui textarea').fill(msg)
     p.locator('.lesson-ui .send5').click()
     p.locator('.status5 button').wait_for()
     p.wait_for_timeout(600)
     assert 'SSAM_RESULT' not in p.locator('body').inner_text()
     assert not errors,errors
    def back():
     p.locator('.lesson-ui [aria-label="뒤로"]').click()
     p.wait_for_url('**#learning/8/today')
    def task():return p.evaluate("Object.values(JSON.parse(localStorage.getItem('ssam-hub-v1-8')).tasks).find(t=>t.id===0)")
    go('notes/0')
    p.locator('#lh-note').fill('private memo');p.locator('[data-lh=note]').click()
    go('today')
    p.evaluate("localStorage.setItem('hitel-photo-dev-api-key-v1','fixture-only')")
    p.locator('[data-lh=start]').first.click()
    p.locator('.lesson-ui textarea').wait_for()
    p.wait_for_timeout(650)
    p.screenshot(path=f'evidence/teacher-goal-{width}.png')
    assert '수리쌤' in p.locator('.actor5').inner_text()
    send('공비가 2인가요?')
    assert '수리' in requests[0]['messages'][0]['content'] and 'private memo' not in str(requests[0])
    p.wait_for_function("Object.values(SSAMLearning.get(8).tasks).some(t=>t.review)")
    assert task()['review'] and task()['status']=='waiting'
    tid=task()['thread'];back()
    assert '공비를 구하는 방법' in p.locator('.lh-speech').first.inner_text()
    p.locator('[data-lh=start]').first.click()
    p.locator('.lesson-ui textarea').wait_for()
    p.wait_for_timeout(650)
    p.locator('.lesson-ui[data-thread="'+tid+'"]').wait_for()
    p.get_by_text('한번 더 살펴볼까요?',exact=True).first.wait_for()
    send('다음 항을 바로 앞 항으로 나누면 2입니다.')
    assert 'private feedback' in requests[1]['messages'][0]['content']
    p.wait_for_function("Object.values(SSAMLearning.get(8).tasks).some(t=>t.status==='done')")
    assert len(requests[-1]['messages'])>=4
    assert p.evaluate("JSON.parse(localStorage.getItem('ssam-mission-v4-8')).progress['0-3'].goalMet")
    back()
    assert '1 / 3 완료' in p.locator('.lh-summary').inner_text()
    go('notes/0')
    assert 'private memo' in p.locator('#myclass').inner_text() and '대화 열기' in p.locator('#myclass').inner_text()
    go('reports')
    assert 'private' not in p.locator('#myclass').inner_text()
    for path in ['missions','support/0']:
     p.goto(base+'ssam-demo/home-review/weekly/#demo8/'+path)
     p.locator('main h1').wait_for()
     s=p.locator('main').inner_text()
     assert '1 / 3 완료' in s and 'private' not in s and '공비가 2' not in s,s[:700]
    assert not errors,errors
    print('PASS_TUTOR_ROUNDTRIP',width,flush=True)
    p.close()

with sync_playwright() as engine:
    browser=engine.chromium.launch()
    for width in (360,390,414):
        page=browser.new_page(viewport=dict(width=width,height=844),is_mobile=True,has_touch=True)
        page.on('pageerror',lambda e:print('SSAM_HOME_ERROR',str(e)[:240],flush=True))
        page.goto(base+'ssam-demo/home-review/')
        assert page.evaluate('window.SSAMLibrary?.d.length && window.SSAMCourseCatalog?.count'), 'Missing SSAM public course or book index'
        page.locator('#sheet[open] #school-search').fill('등촌고')
        page.locator('#school-results [data-school-id=s01]').click()
        page.locator('#school-grade').select_option('2')
        page.locator('#owned-books input').first.check()
        page.locator('#academy-select').select_option('a1')
        page.locator('#profile-save').click()
        page.locator('#profile-context').get_by_text('추천 기준',exact=False).wait_for()
        assert page.locator('#profile').inner_text().find('등촌고등학교')>=0
        page.reload()
        assert not page.locator('#sheet[open]').count()
        page.locator('#home-sections [data-home-action=load-samples]').click()
        page.evaluate('scrollTo(0,0)')
        page.wait_for_timeout(550)
        print('PASS_MOBILE_PROFILE_SETUP_PERSISTENCE',width,flush=True)
        page.locator('canvas[data-ready=yes]').wait_for(timeout=20000)
        assert page.locator('#ssam-mobile-design').count()==1
        assert page.evaluate("getComputedStyle(document.body).getPropertyValue('--indigo').trim().toUpperCase()==='#5055B1'")
        assert page.evaluate("getComputedStyle(document.documentElement).getPropertyValue('--positive').trim().toUpperCase()==='#4DAC27'")
        assert page.evaluate("getComputedStyle(document.documentElement).getPropertyValue('--warning').trim().toUpperCase()==='#EC1F2D'")
        assert page.locator('.search label').evaluate("e=>getComputedStyle(e).height")=='40px'
        assert page.locator('.search label').evaluate("e=>getComputedStyle(e).borderRadius")=='22px'
        assert page.evaluate("getComputedStyle(document.body).fontFamily.includes('Noto Sans KR Variable')")
        assert page.evaluate("document.documentElement.scrollWidth<=innerWidth+1")
        print('PASS_MOBILE_DESIGN_RULES',width,flush=True)
        assert page.evaluate('document.documentElement.scrollWidth<=innerWidth && document.querySelector("nav").getBoundingClientRect().bottom<=innerHeight+1')
        page.evaluate("document.fonts.ready")
        page.wait_for_function("Array.from(document.images).every(i=>i.complete&&i.naturalWidth>0)")
        assert page.locator('.slide').first.locator('img').count()==2
        page.locator('#home-sections').get_by_role('heading',name='새로 등록된 문제집').wait_for()
        page.locator('.resume[data-home-action=resume]').click()
        page.locator('#class-dialog[open] [data-demo-act=choose]').first.wait_for()
        page.locator('#class-dialog-close').click()
        page.locator('#home-sections [data-home-action=compare]').click()
        page.locator('#sheet[open]').get_by_text('같은 단원 교재 비교').wait_for()
        page.locator('#close').click()
        page.locator('#home-sections [data-home-action=paper]').first.click()
        page.get_by_role('heading',name='시험지 미리보기').wait_for()
        page.locator('nav [data-nav=home]').click()
        page.evaluate('scrollTo(0,0)')
        page.wait_for_timeout(550)
        print('PASS_MOBILE_HOME_CONTENT',width,flush=True)
        print('HOME_STYLE',width,page.evaluate("""[...document.fonts].filter(f=>f.status==='loaded').map(f=>f.family).filter((x,i,a)=>a.indexOf(x)===i)"""),page.locator('.slide img').count())
        page.screenshot(path=f'evidence/home-{width}.png')
        for route,title in [('my-class','나의 수업'),('together','함께'),('missions','용돈미션')]:
            page.locator('nav [data-nav='+route+']').click()
            page.get_by_role('heading',name=title,exact=True).wait_for()
            assert page.locator('nav [data-nav='+route+']').get_attribute('aria-current')=='page'
        page.locator('nav [data-nav=home]').click()
        page.locator('.tabs [data-nav-menu]').click()
        page.locator('dialog[open]').get_by_role('button',name='자료 탐색',exact=True).click()
        page.get_by_role('heading',name='자료 탐색',exact=True).wait_for()
        page.locator('nav [data-nav=home]').click()
        page.locator('#subjects').wait_for()
        print('PASS_MOBILE_NAVIGATION',width,flush=True)
        page.evaluate('scrollTo(0,document.querySelector("#subjects").offsetTop+20)')
        page.wait_for_timeout(550)
        assert page.evaluate('document.querySelector("nav").getBoundingClientRect().top>=innerHeight && document.querySelector("#subjects").getBoundingClientRect().top===0')
        page.screenshot(path=f'evidence/scroll-{width}.png')
        page.evaluate('scrollTo(0,0)')
        page.wait_for_timeout(550)
        assert page.evaluate('document.querySelector("nav").getBoundingClientRect().top<innerHeight')
        page.locator('.tabs [data-nav-menu]').click()
        page.locator('dialog[open] [data-nav=personal]').click()
        page.get_by_role('heading',name='과목별 맞춤 학습').wait_for()
        page.locator('#section-view [data-personal-action=unit]').first.click()
        page.locator('#section-view [data-personal-action=help]').click()
        page.locator('#section-view [data-personal-action=choose]').first.click()
        page.locator('#section-view [data-personal-action=check]').click()
        page.locator('#section-view [data-personal-action=original]').click()
        page.get_by_role('heading',name='원문 문제').wait_for()
        page.locator('nav [data-nav=home]').click()
        print('PASS_MOBILE_PERSONAL_HELP_RETURN',width,flush=True)
        page.locator('.tabs [data-nav-menu]').click()
        page.locator('dialog[open] [data-nav=timed]').click()
        page.get_by_role('heading',name='기간별 학습 과정').wait_for()
        page.locator('#section-view [data-time-action=track]').first.click()
        page.locator('#section-view [data-time-action=lesson]').first.click()
        page.locator('#section-view [data-time-action=choose]').first.click()
        page.locator('#section-view [data-time-action=check]').click()
        page.locator('#section-view .time-feedback').wait_for()
        page.locator('#section-view [data-time-action=next]').click()
        page.get_by_role('heading',name='2주 · 유형 적용').wait_for()
        page.locator('#section-view [data-time-action=result]').click()
        page.get_by_role('heading',name='과정 결과').wait_for()
        page.locator('nav [data-nav=home]').click()
        print('PASS_MOBILE_TIMED_LESSONS_RESULTS',width,flush=True)
        page.locator('.tabs [data-nav=school]').click()
        page.locator('#section-view [data-school-action=papers]').click()
        page.get_by_role('heading',name='우리 학교 시험지').wait_for()
        page.locator('#section-view [data-school-action=exam]').first.click()
        page.locator('#section-view [data-school-check=exam]').first.check()
        page.get_by_role('button',name='선택 문항 확인',exact=True).click()
        page.get_by_role('heading',name='수업 자료 조합').wait_for()
        page.locator('#section-view .print-sheet').wait_for()
        page.locator('nav [data-nav=home]').click()
        print('PASS_MOBILE_SCHOOL_PAPERS_COMPOSE',width,flush=True)
        page.locator('.tabs [data-nav=books]').click()
        page.locator('#section-view [data-cat-action=subject][data-cat-id=수학]').click()
        page.get_by_role('heading',name='문제집 서가').wait_for()
        assert page.locator('#section-view [data-cat-action=book]').count()>0
        page.locator('#section-view [data-cat-action=back]').click()
        page.locator('#section-view [data-cat-action=rank]').click()
        page.locator('#section-view [data-cat-action=period][data-cat-id=오늘]').click()
        page.locator('#section-view [data-cat-action=course]').first.click()
        page.get_by_role('heading',name='수업 미리보기').wait_for()
        page.locator('nav [data-nav=home]').click()
        print('PASS_MOBILE_CATALOG_SHELF_RANK',width,flush=True)
        page.locator('#counter').click()
        page.wait_for_timeout(700)
        assert page.locator('#counter').inner_text().startswith('2')
        page.get_by_label('통합 검색').fill('수학')
        page.get_by_label('통합 검색').press('Enter')
        page.get_by_role('heading',name='통합 검색 결과').wait_for()
        page.locator('#section-view [data-cat-action=type][data-cat-id=문제집]').click()
        page.locator('#section-view [data-cat-action=book]').first.click()
        page.get_by_role('heading',name='교재 목차').wait_for()
        page.locator('#section-view [data-cat-action=unit]').nth(1).click()
        page.locator('#section-view a.primary').wait_for()
        assert 'unit=' in page.locator('#section-view a.primary').get_attribute('href')
        page.locator('#section-view [data-cat-action=back]').click()
        page.locator('#section-view [data-cat-action=save-book]').click()
        print('PASS_MOBILE_CATALOG_SEARCH_UNIT',width,flush=True)
        # Wait for the hashchange handler to render the saved course before counting samples.
        page.locator('#myclass [data-home-course]').first.wait_for()
        if page.locator('#myclass [data-sample]').count():
            assert page.locator('#myclass [data-sample]').count()==9
            page.locator('#myclass [data-home-course]').wait_for()
            page.reload()
            page.locator('#myclass [data-home-course]').wait_for()
            page.screenshot(path=f'evidence/my-class-{width}.png')
            page.locator('#myclass [data-classfilter=done]').click()
            assert page.locator('#myclass [data-sample]').count()==2
            page.locator('#myclass [data-sample] [data-demo-act=result]').first.click()
            page.locator('#class-dialog[open]').wait_for()
            page.locator('#class-dialog-close').click()
            page.locator('#myclass [data-classfilter=all]').click()
            page.locator('#myclass .recent [data-demo-act=study]').click()
            page.locator('#class-dialog [data-demo-act=choose]').first.click()
            page.locator('#class-dialog [data-demo-act=check]').click()
            page.locator('#class-dialog .feedback').wait_for()
            page.locator('#class-dialog-close').click()
            page.locator('#myclass [data-demo-act=reset]').click()
            page.locator('#class-dialog [data-demo-act=confirm-reset]').click()
            page.locator('#myclass [data-home-course] [data-remove]').click()
            assert page.locator('#myclass [data-home-course]').count()==0
        else:
            page.locator('#myclass .coursebox').wait_for()
            assert page.locator('#myclass .coursebox').count()==1
            page.reload()
            page.locator('#myclass .coursebox').wait_for()
            page.screenshot(path=f'evidence/my-class-{width}.png')
            page.locator('#myclass [data-remove]').click()
            page.locator('#myclass .empty').wait_for()
        page.locator('#myclass [data-do=홈]').click()
        page.locator('#myclass').wait_for(state='hidden')
        print('PASS_MY_CLASS_ENROLL_RELOAD_REMOVE_HOME',width)
        print('SSAM_HOME_VERIFIED',width,'Rive, sticky, restore, carousel, search')
        page.locator('nav a.tutor').click()
        page.set_default_timeout(18000)
        page.on('pageerror',lambda e:print('LESSON_ERROR',str(e)[:210],flush=True))
        page.locator('.lesson-ui h1').wait_for()
        page.locator('.buddy5 canvas[data-loaded=true]').wait_for()
        page.wait_for_timeout(650)
        print('LESSON5',width,page.locator('.actor5').bounding_box(),page.locator('.entry5').bounding_box(),flush=True)
        page.screenshot(path=f'evidence/lesson-{width}.png')
        assert page.locator('.lesson-ui canvas').count()==1 and page.locator('.send5').is_disabled()
        page.locator('.lesson-ui textarea').fill('이 문제의 첫 단계가 궁금해요.')
        page.locator('.level5').click()
        page.get_by_role('button',name='자세히',exact=True).click()
        page.screenshot(path=f'evidence/effort-{width}.png')
        page.locator('.apply5').click()
        assert '자세히' in page.locator('.level5').inner_text()
        page.locator('[aria-label="사진 첨부"]').click()
        page.locator('.lesson-ui input[multiple]').set_input_files([f'evidence/home-{width}.png']*3)
        page.locator('.hitel-photo-preview').nth(2).wait_for()
        page.locator('.hitel-photo-preview button').first.click()
        assert page.locator('.hitel-photo-preview').count()==2
        page.locator('.lesson-ui textarea').fill('하나씩 설명해 주세요.\n'*8)
        assert page.locator('.lesson-ui textarea').bounding_box()['height']<=121
        page.locator('[aria-label="대화 목록"]').click()
        page.locator('.close5').click()
        page.locator('[aria-label="새 대화"]').click()
        assert page.locator('.lesson-ui textarea').input_value()==''
        if width==390:
            import json
            page.locator('.lesson-ui textarea').fill('지수와 로그의 관계를 알려 주세요.')
            page.locator('.send5').click()
            page.locator('.foot5 [role=alert]').wait_for()
            assert page.locator('.lesson-ui textarea').input_value().startswith('지수')
            page.evaluate("localStorage.setItem('hitel-photo-dev-api-key-v1','local-simulated-response')")
            requests=[]
            def respond(route):
                headers={'Access-Control-Allow-Origin':'*','Access-Control-Allow-Methods':'POST, OPTIONS','Access-Control-Allow-Headers':'authorization,content-type'}
                if route.request.method=='OPTIONS':return route.fulfill(status=204,headers=headers)
                requests.append(route.request.post_data_json)
                chunk=json.dumps(dict(choices=[dict(delta=dict(content='2를 몇 번 곱하면 8이 될까요?'))]))
                return route.fulfill(status=200,headers=headers,content_type='text/event-stream',body='data: '+chunk+'\n\ndata: [DONE]\n\n')
            page.route('https://api.openai.com/**',respond)
            page.get_by_role('button',name='재시도').click()
            page.locator('.status5 button').wait_for()
            page.get_by_text('2를 몇 번 곱하면 8이 될까요?',exact=True).first.wait_for()
            page.wait_for_timeout(650)
            assert len(requests)==1 and len([x for x in requests[0]['messages'] if x['role']=='user'])==1
            assert requests[0]['reasoning_effort']=='high'
            page.evaluate("""() => {const el=document.querySelector('.lesson-ui');window.dispatchEvent(new CustomEvent('ssam:lesson-result',{detail:{threadId:'stale',messageId:el.dataset.message,result:'correct'}}))}""")
            assert page.locator('.buddy5').get_attribute('data-state')!='5'
            page.evaluate("""() => {const el=document.querySelector('.lesson-ui');window.dispatchEvent(new CustomEvent('ssam:lesson-result',{detail:{threadId:el.dataset.thread,messageId:el.dataset.message,result:'correct'}}))}""")
            page.locator('.buddy5[data-state="5"]').wait_for()
            page.wait_for_function("JSON.parse(localStorage.getItem('ssam-learning-events-v1')||'[]').some(e=>e.type==='dialogue')")
            page.screenshot(path='evidence/lesson-dialog.png')
            page.locator('[aria-label="새 대화"]').click()
            page.locator('.actor5.hello').wait_for()
            page.locator('[aria-label="대화 목록"]').click()
            page.locator('.veil5 section>button:not(.close5)').first.click()
            page.locator('.status5 button').wait_for()
            page.get_by_text('2를 몇 번 곱하면 8이 될까요?',exact=True).first.wait_for()
            assert len(requests)==1
            print('LESSON_RETRY_MOCK_RESTORE_OK',flush=True)
        page.locator('[aria-label="뒤로"]').click()
        page.locator('nav a.tutor').wait_for()
        page.locator('.tabs [data-nav=notifications]').click()
        page.get_by_role('heading',name='알림',exact=True).wait_for()
        page.locator('#section-view [data-rem-action=settings]').click()
        page.locator('#rem-settings [name=time]').fill('19:30')
        page.locator('#rem-settings button').click()
        page.locator('#section-view [data-rem-action=weekly]').click()
        page.get_by_role('heading',name='주간 학습 계획').wait_for()
        page.locator('#section-view [data-rem-action=plan-check]').first.click()
        page.locator('nav [data-nav=home]').click()
        page.locator('.tabs [data-nav-menu]').click()
        page.locator('dialog[open] [data-nav=print-search]').click()
        page.get_by_label('수업 번호 검색').fill('SS-MATH-POWERS-02')
        page.locator('#print-find button').click()
        page.locator('#section-view [data-rem-action=print-open]').first.click()
        page.get_by_role('heading',name='인쇄 자료',exact=True).wait_for()
        assert 'SS-MATH-POWERS-02' in page.locator('.rem-print').inner_text()
        page.locator('nav [data-nav=home]').click()
        print('PASS_MOBILE_REMINDERS_PLAN_PRINT',width,flush=True)
        # Exercise the local mobile screens from the real app menu, then check older saved links.
        page.locator('nav [data-nav=together]').click()
        page.locator('[data-a="create"]').wait_for()
        # Weekly uses the same loaded fonts, palette, mobile width, and nav as the home app.
        def assert_weekly_theme():
            theme = page.evaluate("""async () => {
              await document.fonts.ready;
              const cs = e => getComputedStyle(e);
              const nav = document.querySelector('#nav');
              const btn = nav.querySelector('[aria-current=page]');
              return {
                font: cs(document.body).fontFamily,
                fontSize: cs(document.body).fontSize,
                accent: cs(document.body).getPropertyValue('--p').trim(),
                titleWeight: cs(document.querySelector('main h1')).fontWeight,
                width: document.querySelector('#app').getBoundingClientRect().width,
                navHeight: nav.hidden ? 0 : nav.getBoundingClientRect().height,
                navColor: btn ? cs(btn).color : null,
                navVisible: !nav.hidden,
                horizontalOverflow: document.querySelector('main').scrollWidth > document.querySelector('main').clientWidth + 1,
                desktopDock: cs(document.querySelector('#desk')).display
              };
            }""")
            assert 'Roboto Variable' in theme['font'] and 'Noto Sans KR Variable' in theme['font'], theme
            assert theme['fontSize'] == '15px' and theme['accent'] == '#5055B1', theme
            assert theme['titleWeight'] == '700' and theme['width'] <= 520, theme
            assert not theme['horizontalOverflow'] and theme['desktopDock'] == 'none', theme
            if theme['navVisible']:
                assert theme['navHeight'] >= 59 and theme['navColor'] == 'rgb(80, 85, 177)', theme
        assert_weekly_theme()
        page.locator('[data-a="join:0"]').click()
        assert page.locator('dialog[open]').evaluate("e => getComputedStyle(e).borderTopLeftRadius") == '16px'
        page.locator('[data-a="joinok"]').click()
        page.locator('#msg').fill('공부 시작')
        page.locator('[data-a="chat:0"]').click()
        page.get_by_text('나 · 공부 시작',exact=True).wait_for()
        page.locator('[data-a="private:0"]').click()
        page.locator('#myclass [data-lh="start"]').first.wait_for()
        assert '#learning/0/teacher/' in page.url and not page.locator('[data-m^="answer:"]').count()
        page.locator('nav [data-nav=missions]').click()
        # The visible temporary parent link is a real, same-origin approval page.
        page.locator('[data-parent-link]').wait_for()
        assert page.locator('[data-parent-link]').get_attribute('href') == '#family'
        page.locator('[data-m="toInvite"]').click()
        page.locator('[data-m="send"]').click()
        parent_link = page.locator('[data-parent-link]')
        parent_link.wait_for()
        assert parent_link.get_attribute('href') == '#support/0'
        assert parent_link.get_attribute('target') == '_blank'
        with page.context.expect_page() as opened:
            parent_link.click()
        parent = opened.value
        parent.locator('[data-m="approve:0"]').wait_for()
        assert parent.url.endswith('#support/0'), parent.url
        assert parent.locator('[data-m="counter:0"]').is_visible()
        assert parent.locator('[data-m="reject:0"]').is_visible()
        parent.locator('[data-m="approve:0"]').click()
        parent.get_by_text('약속 완료 · 이미 답한 요청이에요.',exact=True).wait_for()
        # The other tab must get the updated approval from the shared local record.
        page.wait_for_function("document.querySelector('[data-parent-link]')?.getAttribute('href') === '#family'")
        assert page.evaluate("JSON.parse(localStorage.getItem('ssam-mission-v4-0')).people[0].status") == 'ok'
        parent.locator('[data-student-link]').click()
        parent.wait_for_url('**/#missions')
        parent.locator('main h1').wait_for()
        parent.close()
        print('PASS_WEEKLY_DIRECT_GUARDIAN_LINK_APPROVAL_SYNC',width,flush=True)
        for scenario in range(1,26):
            page.locator('header [data-m="help"]').click()
            page.locator('dialog [data-m="go:lab"]').click()
            page.locator('[data-m="demo:'+str(scenario)+'"]').click()
            page.wait_for_function('prefix => location.hash.startsWith(prefix)', arg='#demo'+str(scenario)+'/')
            page.locator('[data-m="demo:1"]').wait_for(state='detached')
            page.locator('main h1').wait_for()
            assert page.evaluate('document.documentElement.scrollWidth<=innerWidth'),(width,scenario)
            assert_weekly_theme()
        print('PASS_WEEKLY_MOBILE_AND_25_EXAMPLES',width,flush=True)
        page.goto(base+'ssam-demo/home-review/weekly/#demo8/missions')
        page.locator('[data-m="hub:today"]').first.click()
        page.locator('#myclass .lh-speech').first.wait_for()
        assert '#learning/8/today' in page.url and not page.locator('[data-m^="answer:"]').count()
        assert page.evaluate("""() => {
            const L=SSAMLearning, row=L.prepare(8).rows[0], v={g:8,uid:row.uid};
            const done={status:'met',understood:true,required:true,feedback:'private feedback'};
            if(!L.update(v,'fixture','a',{...done,understood:false}) || L.get(8).tasks[row.uid].status!=='waiting')return false;
            if(L.update({...v,optional:true},'fixture','b',done))return false;
            if(!L.update(v,'fixture','c',done)||L.update(v,'fixture','c',done))return false;
            const h=L.get(8);
            return h.tasks[row.uid].status==='done' && L.weekly(8).progress[row.task].goalMet
                && Object.keys(h.reports).length===1 && !JSON.stringify(h.reports).includes('private feedback');
        }""")
        print('PASS_LEARNING_HUB_RESULT_AND_PRIVACY',width,flush=True)
        page.goto(base+'ssam-demo/home-review/?browse=1#missions/home')
        page.get_by_role('heading',name='용돈미션',exact=True).wait_for()
        page.locator('.wm-demo [data-val=cases]').click()
        page.locator('[data-wm=example][data-val="4"]').click()
        page.locator('[data-wm=go][data-val=invite]').click()
        page.locator('[data-wm=respond]').click()
        page.locator('[data-wm=accept]').click()
        page.get_by_role('heading',name='응원 약속',exact=True).wait_for()
        page.locator('[data-wm=exit]').click()
        page.locator('nav [data-nav=home]').click()
        print('PASS_WEEKLY_MISSION_APPROVAL',width,flush=True)
        page.goto(base+'ssam-demo/home-review/?browse=1#together/home')
        page.get_by_role('heading',name='함께',exact=True).wait_for()
        def tg(action,value=None):
            q='[data-tg="'+action+'"]'+('' if value is None else '[data-v="'+value+'"]')
            page.locator('#section-view '+q).first.click(timeout=6000)
        tg('go','choose')
        tg('pick','c0743')
        tg('go','detail')
        page.locator('.tg').get_by_text('10,000원 예상액 확인하고 시작',exact=False).wait_for(timeout=5000)
        tg('join')
        tg('go','study')
        for j in range(3):
            tg('check',str(j))
            tg('check-confirm',str(j))
        tg('go','room')
        tg('go','invite')
        assert 'together/join/' in page.get_by_label('초대 링크',exact=True).input_value()
        tg('add')
        tg('go','manage')
        tg('expire')
        page.locator('.tg [data-tg=confirm-final]').wait_for(timeout=5000)
        assert '15,000원' in page.locator('.tg').inner_text()
        tg('confirm-final')
        tg('pay-status')
        assert '결제 대기' in page.locator('.tg').inner_text() and not page.locator('.tg [data-tg=pay]').count()
        tg('go','cases')
        for prefix,count in [('A',20),('B',35)]:
            for j in range(1,count+1):
                code=prefix+str(j)
                tg('example',code)
                page.locator('.tg .wm-demo .wm-tag').filter(has_text=code+' ·').wait_for(timeout=4500)
                assert page.evaluate('document.documentElement.scrollWidth<=innerWidth'),(width,code)
                if code in ('A3','B2','B18','B23'):page.screenshot(path=f'evidence/together-{code}-{width}.png')
                tg('go','cases')
        tg('example','A17')
        page.locator('.tg [data-tg=confirm-final]').wait_for(timeout=5000)
        assert '6,667원' in page.locator('.tg').inner_text()
        tg('confirm-final')
        tg('pay')
        assert '정산 체험 완료' in page.locator('.tg').inner_text()
        tg('go','cases')
        tg('example','A13')
        assert page.locator('.tg [data-tg=pay]').count()==0
        page.locator('nav [data-nav=home]').click()
        print('PASS_TOGETHER_55_AND_SETTLEMENT',width,flush=True)
        page.goto(base+'ssam-demo/home-review/#my-wrongs')
        page.get_by_role('heading',name='오답 복습').wait_for()
        page.locator('#section-view [data-study-action=open]').first.click()
        page.locator('#section-view [data-study-action=choose]').first.click()
        page.locator('#section-view [data-study-action=check]').click()
        page.locator('#section-view').get_by_text('최근 복습',exact=False).wait_for()
        page.goto(base+'ssam-demo/home-review/#my-dialogues')
        page.get_by_role('heading',name='나의 대화').wait_for()
        print('PASS_MOBILE_STUDY_REVIEW_DIALOGUES',width,flush=True)
        from urllib.parse import urlencode
        page.goto(base+'intelligent-ui/?'+urlencode({'ssam':'1','course':'지수와 로그','unit':'로그의 뜻','scope':'math-powers:1,math-powers:2'}))
        page.locator('.source5').get_by_text('지수와 로그',exact=False).wait_for()
        page.locator('.source5').click()
        page.get_by_text('선택 문항 · 2개',exact=True).wait_for()
        page.locator('.quiz5 button').first.click()
        page.get_by_role('button',name='답 확인',exact=True).click()
        page.locator('.quiz5 [role=status]').wait_for()
        page.get_by_role('button',name='다음 문항').click()
        page.get_by_role('button',name='대화로 돌아가기').click()
        assert page.locator('.lesson-ui canvas').count()==1
        print('PASS_MOBILE_TUTOR_CONTEXT_AND_CHARACTER',width,flush=True)
        print('LESSON5_PASS',width,flush=True)
        page.close()
    check_teacher_roundtrip(browser,base,390)
    browser.close()
