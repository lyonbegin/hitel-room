"""Exercise actual home actions on a bundled local preview with fresh storage."""
from playwright.sync_api import sync_playwright, expect

BASE = 'http://127.0.0.1:8765/hitel-room/ssai/?preview=home#'

def exercise(page):
    errors = []
    page.on('pageerror', lambda e: errors.append(str(e)))
    page.set_default_timeout(5500)
    page.route('https://lyonbegin.github.io/**', lambda r:r.fulfill(body='Destination probe'))
    def go(route='home'):
        page.goto(BASE+route)
        page.locator('main[data-screen-route="'+route.split('/')[0]+'"]').wait_for()

    def tap(key):
        page.locator('[data-a="'+key+'"]').first.click()

    def ready(value):
        page.get_by_text(value, exact=False).first.wait_for()

    def enter(name, value):
        page.locator('[name="'+name+'"]:visible').last.fill(value)

    def search(value):
        enter('q', value)
        page.locator('#find input').press('Enter')

    def stored():
        return page.evaluate("JSON.parse(localStorage.getItem('ssai.review.v2'))")

    def latest():
        return stored()['hub']['tickets'][0]

    def send(ref):
        page.locator('#x-'+ref+' button.x-primary').click()

    def width_ok():
        assert page.evaluate("document.body.scrollWidth<=innerWidth"),page.url

    for w in (320,360,390,768,980,1280):
        page.set_viewport_size(dict(width=w,height=844))
        for path in ('home','discover','jobs','place/ai-gang','place/gangseo','notifications'):
            go(path)
            width_ok()
        go()
        assert page.locator('.x-quick button').count()==5
        assert page.locator('.topics button').count()==13
        for i in range(7):
            expect(page.locator('.x-pager span')).to_have_text(str(i+1)+' / 7')
            width_ok()
            tap('h:slide:1')
        tap('h:example:work')
        page.locator('#x-prepare').wait_for()
        width_ok()
        send('prepare')
        ready('5건 일치')
        width_ok()
    print('PASS home 6 widths, 7 banners, directory, preparation, results and inbox',flush=True)
    page.set_viewport_size(dict(width=390,height=844))
    for i in range(1,13):
        go()
        tap('h:topic:'+str(i))
        page.locator('main[data-screen-route="discover"]').wait_for()
        assert page.locator('#find input').input_value()
    for i in range(24):
        go('tasks')
        tap('task:'+str(i))
        page.locator('#x-prepare').wait_for()
        assert page.locator('[name="text"]').input_value()
    print('PASS all category and 24 task destinations retain a prompt',flush=True)
    go()
    search('강서구청 대표전화')
    tap('h:open:gangseo')
    tap('h:dial:gangseo')
    send('dial')
    expect(page.locator('a[href^="tel:"]')).to_have_attribute('href','tel:0226006114')
    tap('close')
    go()
    tap('h:browse:phone')
    tap('h:contact')
    enter('name','연락처 테스트')
    enter('number','010-0000-0000')
    send('contact')
    ready('연락처 테스트')
    tap('h:pin:'+stored()['hub']['contacts'][0]['id'])
    go()
    tap('h:browse:saved')
    ready('연락처 테스트')
    search('병원')
    ready('이대서울병원')
    ready('오늘 진료 가능한 병원')
    search('강남점 예약 AI')
    tap('h:open:ai-gang')
    tap('h:handoff:ai-gang')
    enter('intent','금요일 17시 6명 예약')
    send('handoff')
    ready('동의하고 접수 요청')
    assert stored()['records'][0]['intent']=='금요일 17시 6명 예약'
    go()
    tap('h:browse:ars')
    tap('h:open:ars-store')
    tap('h:connect:ars-store')
    page.locator('.d-guest').wait_for()
    ready('강남점 예약')
    assert not page.locator('nav').is_visible()
    go('agent/gang')
    tap('d:listing:gang:ai')
    go()
    tap('h:browse:ai')
    page.locator('[data-screen-route="discover"]').wait_for()
    assert not page.locator('[data-a="h:open:ai-gang"]').count()
    go('agent/gang')
    tap('d:listing:gang:ai')
    tap('d:listNow:gang:ai')
    assert stored()['agents'][0]['listed']
    print('PASS contact, favorites, official number, visitor consent, public ARS and opt-in listing',flush=True)
    go()
    search('강서구에서 오전 3시간 일할 곳 찾아줘')
    expect(page.locator('[name=duration]')).to_have_value('3')
    page.locator('[name=watch]').check()
    send('prepare')
    ready('중복 1건')
    item=latest()['id']
    tap('h:sort:'+item+':1')
    tap('h:choose:'+item+':0')
    ready('선택한 요청')
    assert latest()['choice'].startswith('화곡 꽃집')
    go('notifications')
    tap('h:go:request/'+item)
    tap('h:approve:'+item)
    ready('체험 완료')
    page.reload()
    assert not latest()['watch']
    for key in ['taxi','meal','table']:
        go()
        tap('h:example:'+key)
        send('prepare')
        ready('비교 결과')
        item=latest()['id']
        tap('h:choose:'+item+':0')
        tap('h:undo:'+item)
        tap('h:stop:'+item)
        assert latest()['status']=='중단'
    go()
    search('모르는 업무 문구')
    tap('h:ask')
    expect(page.locator('[name=text]')).to_have_value('모르는 업무 문구')
    send('prepare')
    ready('요청 저장')
    assert latest()['text']=='모르는 업무 문구'
    assert not errors, errors
    print('PASS comparison, approval, cancel, pause, persistence and unmatched query handling',flush=True)

if __name__=='__main__':
    with sync_playwright() as p:
        browser=p.chromium.launch(channel='chrome')
        page=browser.new_page()
        try:
            exercise(page)
        except Exception:
            print(page.url, page.locator('body').inner_text()[:850],flush=True)
            raise
        finally:
            browser.close()
