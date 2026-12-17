import os, sys, json, base64, pathlib
from urllib.parse import urljoin
from playwright.sync_api import sync_playwright
base=sys.argv[1] if len(sys.argv)>1 else 'http://127.0.0.1:8891/dist/index.html'
# A test-only original 1x1 PNG; no learner data leaves browser.
image=base64.b64decode('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jR1sAAAAASUVORK5CYII=')
with sync_playwright() as p:
    exe=os.environ.get('CHROMIUM_EXECUTABLE')
    browser=p.chromium.launch(headless=True,args=['--no-sandbox'],**({'executable_path':exe} if exe else {}))
    page=browser.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True)
    errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
    # A one-click personal setup link uses only a dummy credential in this test.
    setup=urljoin(base,'photo-setup.html')+'#key=sk-local-test-only-000000000000'
    page.goto(setup,wait_until='domcontentloaded')
    page.wait_for_function("!location.pathname.endsWith('photo-setup.html')",timeout=15000)
    assert '#key=' not in page.url
    assert page.evaluate("localStorage.getItem('hitel-photo-dev-api-key-v1')")=='sk-local-test-only-000000000000'
    print('PASS_PRIVATE_LINK_AUTO_SETUP')
    page.goto(base,wait_until='domcontentloaded')
    page.locator('#phone .hxs-nav').get_by_role('button',name='문제 풀이',exact=True).click()
    page.get_by_role('button',name='직각삼각형',exact=True).click()
    page.get_by_text('5cm',exact=True).wait_for()
    assert page.locator('.hs-diagram svg').count()==1
    page.get_by_role('button',name='13cm',exact=True).click()
    page.get_by_text('맞았습니다.',exact=False).wait_for()
    page.get_by_role('button',name='이차함수',exact=True).click()
    page.get_by_text('x = 1, 3',exact=True).wait_for()
    page.locator('.hs-fallback').wait_for(state='hidden')
    assert page.locator('.hs-solution .hs-result strong').inner_text() == 'x = 1, 3'
    print('PASS_OPENUI_EXAMPLES_AND_QUIZ')
    if os.environ.get('SOLVER_EVIDENCE'): page.screenshot(path=os.path.join(os.environ['SOLVER_EVIDENCE'],'photo-solver-example.png'),full_page=True)
    page.get_by_role('button',name='연결 설정',exact=True).click()
    page.locator('#hs-access-code').fill('sk-local-test-only-000000000000')
    page.get_by_role('button',name='설정 저장',exact=True).click()
    page.locator('input[aria-label="문제 사진 첨부"]').set_input_files({'name':'test.png','mimeType':'image/png','buffer':image})
    page.get_by_alt_text('선택한 문제 사진').wait_for()
    captured=[]
    def route(r):
        if r.request.method=='OPTIONS': return r.fulfill(status=200,headers={'Access-Control-Allow-Origin':'*','Access-Control-Allow-Methods':'POST, OPTIONS','Access-Control-Allow-Headers':'Content-Type, Accept, Authorization'})
        assert r.request.headers.get('authorization')=='Bearer sk-local-test-only-000000000000'
        captured.append(r.request.post_data_json)
        seq=['root = Solution([Problem("2+2=?"), ', 'Result("4", "덧셈")])']
        body=''.join('data: '+json.dumps({'choices':[{'delta':{'content':s}}]},ensure_ascii=False)+'\n\n' for s in seq)+'data: [DONE]\n\n'
        r.fulfill(status=200,headers={'Content-Type':'text/event-stream','Access-Control-Allow-Origin':'*'},body=body)
    page.route('https://api.openai.com/v1/chat/completions',route)
    page.get_by_role('button',name='AI 풀이 시작',exact=False).click()
    page.get_by_text('4',exact=True).wait_for()
    assert captured[0]['messages'][-1]['content'][1]['image_url']['url'].startswith('data:image/jpeg')
    assert 'Solution' in captured[0]['messages'][0]['content']
    assert captured[0]['stream'] is True
    assert captured[0]['model']=='gpt-6-luna'
    assert captured[0]['max_completion_tokens']==3000
    assert captured[0]['reasoning_effort']=='low'
    assert captured[0]['stream_options']['include_usage'] is True
    assert page.evaluate("localStorage.getItem('hitel-photo-dev-api-key-v1')") == 'sk-local-test-only-000000000000'
    assert 'sk-local-test-only-' not in page.evaluate('JSON.stringify(sessionStorage)')
    print('PASS_PHOTO_MULTIMODAL_REQUEST_AND_SSE_RENDER')
    page.locator('#phone .hxs-nav').get_by_role('button',name='학습반',exact=True).click()
    page.locator('#phone .hxs-nav').get_by_role('button',name='문제 풀이',exact=True).click()
    page.get_by_text('4',exact=True).wait_for()
    assert not errors,errors
    print('PASS_NAVIGATION_AND_STATE')
    # Reproduce the user's empty-output symptom without using their photo or making an API call.
    page.unroute('https://api.openai.com/v1/chat/completions',route)
    retried=[]
    def empty_then_json(r):
        if r.request.method=='OPTIONS': return r.fulfill(status=204,headers={'Access-Control-Allow-Origin':'*','Access-Control-Allow-Methods':'POST, OPTIONS','Access-Control-Allow-Headers':'Content-Type, Accept, Authorization'})
        request=r.request.post_data_json
        assert r.request.headers.get('authorization')=='Bearer sk-local-test-only-000000000000'
        retried.append(request)
        if request['stream']:
            payload={'choices':[{'delta':{},'finish_reason':'length'}],'usage':{'completion_tokens':3000,'completion_tokens_details':{'reasoning_tokens':3000}}}
            return r.fulfill(status=200,headers={'Content-Type':'text/event-stream','Access-Control-Allow-Origin':'*'},body='data: '+json.dumps(payload)+'\n\ndata: [DONE]\n\n')
        assert request['reasoning_effort']=='none'
        return r.fulfill(status=200,headers={'Content-Type':'application/json','Access-Control-Allow-Origin':'*'},body=json.dumps({'choices':[{'message':{'content':'root = Solution([Problem("3×3=?"), Result("9", "곱셈")])'},'finish_reason':'stop'}]},ensure_ascii=False))
    page.route('https://api.openai.com/v1/chat/completions',empty_then_json)
    page.locator('#hs-question').fill('3×3=?')
    page.get_by_role('button',name='AI 풀이 시작',exact=False).click()
    page.get_by_text('9',exact=True).wait_for()
    assert len(retried)==2 and retried[0]['stream'] is True and retried[1]['stream'] is False
    assert not page.locator('.hs-notice').count()
    print('PASS_EMPTY_REASONING_STREAM_RECOVERY')
    page.reload(wait_until='domcontentloaded')
    if page.locator('#hs-question').count()==0:
        page.locator('#phone .hxs-nav').get_by_role('button',name='문제 풀이',exact=True).click()
    page.get_by_role('button',name='연결 설정',exact=True).click()
    assert page.locator('#hs-access-code').input_value()=='sk-local-test-only-000000000000'
    page.get_by_role('button',name='API 키 삭제',exact=True).click()
    assert page.evaluate("localStorage.getItem('hitel-photo-dev-api-key-v1')") is None
    assert not errors,errors
    print('PASS_BROWSER_KEY_REMEMBER_AND_CLEAR')
    browser.close()
