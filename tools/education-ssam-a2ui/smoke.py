import json,sys
from playwright.sync_api import sync_playwright
base=sys.argv[1].rstrip("/")+"/"
# Fixture-only model output: test layout and actual button behavior without a billable request.
def course(subject,title):
    return dict(subject=subject,title=title,pitch='시험용 강의 소개',target='고2',duration='30일',daily='하루 40분',goal='핵심 개념 연결',method='학생이 먼저 근거를 설명하고 질문으로 확인합니다.',plan=[dict(period='1~3일',title='개념 연결',content='핵심 개념의 관계를 설명합니다.'),dict(period='4~10일',title='문제 적용',content='실제 문제에서 개념을 활용합니다.')],books=[dict(title='검증 교재 '+str(i),role='선택 교재',reason='활용 범위 확인') for i in range(1,6)],exam=dict(scope='학교별 고2 기출',strategy='학교별 문제 풀이'),color='sm')
reply=json.dumps(dict(headline='겨울방학 준비',intro='검증용 추천',courses=[course('수학','검증 수학 쌤'),course('영어','검증 영어 쌤')]),ensure_ascii=False)
with sync_playwright() as p:
    b=p.chromium.launch()
    pg=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True)
    pg.add_init_script("localStorage.setItem('hitel-photo-dev-api-key-v1','sk-local-test-only-000000000000')")
    calls=[];errors=[]
    pg.on('pageerror',lambda e:errors.append(str(e)))
    def route(r):
        if r.request.method=='OPTIONS':
            return r.fulfill(status=204,headers={'Access-Control-Allow-Origin':'*','Access-Control-Allow-Methods':'POST, OPTIONS','Access-Control-Allow-Headers':'Content-Type, Authorization'})
        calls.append(r.request.post_data_json)
        parts=[reply[i:i+113] for i in range(0,len(reply),113)]
        body=''.join('data: '+json.dumps({'choices':[{'delta':{'content':s}}]})+'\n\n' for s in parts)+'data: [DONE]\n\n'
        return r.fulfill(status=200,headers={'Access-Control-Allow-Origin':'*','Content-Type':'text/event-stream'},body=body)
    pg.route('https://api.openai.com/v1/chat/completions',route)
    pg.goto(base+'?screen=groups',wait_until='domcontentloaded')
    f=pg.frame_locator('#hitel-ssam-a2ui')
    f.get_by_placeholder('학교 이름을 입력해 주세요').fill('등촌고등학교')
    f.locator('select').select_option('고2')
    f.get_by_role('button',name='나에게 맞는 쌤 찾기').click()
    f.get_by_role('button',name='검증 수학 쌤 커리큘럼 보기').wait_for(timeout=60000)
    assert len(calls)==1 and calls[0]['model']=='gpt-6-luna' and calls[0]['reasoning_effort']=='xhigh'
    assert calls[0]['response_format']=={'type':'json_object'}
    assert '포도밭국어논술학원' in calls[0]['messages'][1]['content']
    assert 'courses' in calls[0]['messages'][0]['content']
    assert 'Section(' not in calls[0]['messages'][0]['content']
    pg.screenshot(path='evidence/ssam-fixed-home.png',full_page=True)
    f.get_by_role('button',name='영어',exact=True).click()
    f.get_by_role('button',name='검증 영어 쌤 커리큘럼 보기').click()
    f.get_by_role('heading',name='이 쌤만의 공부법').wait_for()
    assert f.get_by_role('checkbox').count()==6
    f.get_by_role('checkbox',name='검증 교재 2',exact=True).check()
    f.get_by_role('checkbox',name='학교별 족보 활용').uncheck()
    assert '교재 2권 선택' in f.locator('#selection-summary').inner_text()
    pg.screenshot(path='evidence/ssam-fixed-detail.png',full_page=True)
    f.get_by_role('button',name='이 쌤으로 공부 시작하기').click()
    f.get_by_role('heading',name='검증 영어 쌤').wait_for()
    assert len(calls)==1,'Course and book selection must not call the model'
    saved=pg.evaluate("JSON.parse(localStorage.getItem('ssam-selected-course-v1'))")
    assert saved['selectedBooks']==['검증 교재 1','검증 교재 2'] and saved['useExam'] is False
    pg.reload(wait_until='domcontentloaded')
    f.get_by_role('button',name='검증 수학 쌤 커리큘럼 보기').wait_for()
    assert len(calls)==1,'Reload must use cached content'
    f.get_by_role('button',name='내 쌤',exact=True).click()
    f.get_by_role('button',name='AI 쌤 열기',exact=True).click()
    pg.locator('#hitel-official-openui').wait_for()
    assert not errors,errors
    print('PASS_SSAM_FIXED_UI_JSON_XHIGH_SUBJECT_BOOK_EXAM_SAVE_CACHE_TUTOR')
    b.close()
