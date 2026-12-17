import sys
from playwright.sync_api import sync_playwright
base=sys.argv[1].rstrip("/")+"/"
with sync_playwright() as p:
    b=p.chromium.launch()
    pg=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True)
    external=[];errors=[]
    pg.on('pageerror',lambda e:errors.append(str(e)))
    def route(r):
        if r.request.url.startswith(base):return r.continue_()
        external.append(r.request.url);return r.abort()
    pg.route('**/*',route)
    pg.goto(base+'ssam-demo/',wait_until='domcontentloaded')
    pg.get_by_text('UI 데모 · AI 호출 없음 · 고2 예시',exact=True).wait_for()
    pg.get_by_role('button',name='수능 수학, 겨울에 판을 바꾸는 쌤 커리큘럼 보기').wait_for()
    pg.screenshot(path='evidence/ssam-demo-home.png',full_page=True)
    pg.get_by_role('button',name='영어',exact=True).click()
    pg.get_by_role('button',name='고3 첫 영어 모의고사 독해를 바꾸는 쌤 커리큘럼 보기').click()
    assert pg.get_by_role('checkbox').count()==6
    pg.get_by_role('checkbox',name='천일문 기본',exact=True).check()
    pg.get_by_role('checkbox',name='학교별 족보 활용').uncheck()
    assert '교재 2권 선택' in pg.locator('#selection-summary').inner_text()
    pg.screenshot(path='evidence/ssam-demo-detail.png',full_page=True)
    pg.get_by_role('button',name='이 쌤으로 공부 시작하기').click()
    pg.get_by_role('button',name='AI 쌤 열기',exact=True).click()
    pg.get_by_role('dialog',name='데모 안내').wait_for()
    assert pg.evaluate("localStorage.getItem('ssam-selected-course-v1')") is None
    assert not external,external
    assert not errors,errors
    print('PASS_SSAM_DEMO_ZERO_EXTERNAL_REQUESTS_AND_LOCAL_SELECTION')
    b.close()
