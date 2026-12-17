import json,sys
from playwright.sync_api import sync_playwright
base=sys.argv[1].rstrip("/")+"/"
# This fixture is ONLY for testing the live renderer/transport. No fixed recommendation is shipped.
invalid_reply='<a2ui>\nroot = Section(_, "검증용 추천 쌤")\n</a2ui>'
reply='<a2ui>\nroot = Section(_, "검증용 추천 쌤", _, [detail])\ndetail = Text("공식 A2UI 렌더러")\n</a2ui>'
with sync_playwright() as p:
    b=p.chromium.launch()
    pg=b.new_page(viewport={'width':390,'height':844})
    pg.add_init_script("localStorage.setItem('hitel-photo-dev-api-key-v1','sk-local-test-only-000000000000')")
    calls=[]
    errors=[]
    pg.on('pageerror',lambda e:errors.append(str(e)))
    def route(r):
        if r.request.method=='OPTIONS':
            return r.fulfill(status=204,headers={'Access-Control-Allow-Origin':'*','Access-Control-Allow-Methods':'POST, OPTIONS','Access-Control-Allow-Headers':'Content-Type, Authorization'})
        req=r.request.post_data_json
        calls.append(req)
        response=invalid_reply if len(calls)==1 else reply
        body='data: '+json.dumps({'choices':[{'delta':{'content':response}}]})+'\n\ndata: [DONE]\n\n'
        return r.fulfill(status=200,headers={'Access-Control-Allow-Origin':'*','Content-Type':'text/event-stream'},body=body)
    pg.route('https://api.openai.com/v1/chat/completions',route)
    pg.goto(base+'?screen=groups',wait_until='domcontentloaded')
    f=pg.frame_locator('#hitel-ssam-a2ui')
    f.get_by_placeholder('학교 이름을 입력해 주세요').fill('거제고현중학교')
    f.locator('select').select_option('중2')
    f.get_by_role('button',name='나에게 맞는 쌤 찾기').click()
    f.get_by_text('검증용 추천 쌤',exact=True).wait_for(timeout=60000)
    assert len(calls)==2,calls
    assert 'children' in calls[1]['messages'][-1]['content'],calls[1]['messages'][-1]
    assert calls[1]['reasoning_effort']=='xhigh'
    assert calls[0]['model']=='gpt-6-luna' and calls[0]['reasoning_effort']=='xhigh',calls
    assert '포도밭국어논술학원' in calls[0]['messages'][1]['content']
    assert 'Column' in calls[0]['messages'][0]['content']
    assert not errors,errors
    pg.screenshot(path='evidence/ssam-a2ui.png',full_page=True)
    print('PASS_SSAM_FIRST_PAGE_A2UI_LUNA_XHIGH_SECTION_AUTO_REPAIR')
    b.close()
