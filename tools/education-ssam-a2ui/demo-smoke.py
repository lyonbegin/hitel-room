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

with sync_playwright() as engine:
    browser=engine.chromium.launch()
    for width in (360,390,414):
        page=browser.new_page(viewport=dict(width=width,height=844),is_mobile=True,has_touch=True)
        page.goto(base+'ssam-demo/home-review/')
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
        print('PASS_MOBILE_PROFILE_SETUP_PERSISTENCE',width,flush=True)
        page.locator('canvas[data-ready=yes]').wait_for(timeout=20000)
        assert page.locator('#ssam-mobile-design').count()==1
        assert page.evaluate("getComputedStyle(document.documentElement).getPropertyValue('--indigo').trim().toUpperCase()==='#5055B1'")
        assert page.evaluate("getComputedStyle(document.documentElement).getPropertyValue('--positive').trim().toUpperCase()==='#4DAC27'")
        assert page.evaluate("getComputedStyle(document.documentElement).getPropertyValue('--warning').trim().toUpperCase()==='#EC1F2D'")
        assert page.locator('.search label').evaluate("e=>getComputedStyle(e).height")=='40px'
        assert page.locator('.search label').evaluate("e=>getComputedStyle(e).borderRadius")=='8px'
        assert page.evaluate("getComputedStyle(document.body).fontFamily.includes('Noto Sans KR Variable')")
        assert page.evaluate("document.documentElement.scrollWidth<=innerWidth+1")
        print('PASS_MOBILE_DESIGN_RULES',width,flush=True)
        assert page.evaluate('document.documentElement.scrollWidth<=innerWidth && document.querySelector("nav").getBoundingClientRect().bottom<=innerHeight+1')
        page.evaluate("document.fonts.ready")
        page.wait_for_function("Array.from(document.images).every(i=>i.complete&&i.naturalWidth>0)")
        assert page.locator('.slide').first.locator('img').count()==2
        print('HOME_STYLE',width,page.evaluate("""[...document.fonts].filter(f=>f.status==='loaded').map(f=>f.family).filter((x,i,a)=>a.indexOf(x)===i)"""),page.locator('.slide img').count())
        page.screenshot(path=f'evidence/home-{width}.png')
        for route,title in [('my-class','내 수업'),('together','함께'),('missions','용돈미션')]:
            page.locator('nav [data-nav='+route+']').click()
            page.get_by_role('heading',name=title,exact=True).wait_for()
            assert page.locator('nav [data-nav='+route+']').get_attribute('aria-current')=='page'
        page.locator('nav [data-nav=home]').click()
        page.locator('.tabs [data-nav-menu]').click()
        page.locator('dialog[open]').get_by_role('button',name='문제집',exact=True).click()
        page.get_by_role('heading',name='문제집',exact=True).wait_for()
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
        page.locator('#counter').click()
        page.wait_for_timeout(700)
        assert page.locator('#counter').inner_text().startswith('2')
        page.get_by_label('통합 검색').fill('수학')
        page.get_by_label('통합 검색').press('Enter')
        page.locator('dialog[open] .line').first.click()
        page.locator('dialog[open] a.primary').wait_for()
        page.locator('dialog[open] [data-save]').click()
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
        page.get_by_role('button',name='HIGH',exact=True).click()
        page.screenshot(path=f'evidence/effort-{width}.png')
        page.locator('.apply5').click()
        assert 'HIGH' in page.locator('.level5').inner_text()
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
        print('LESSON5_PASS',width,flush=True)
        page.close()
    browser.close()
