#!/usr/bin/env python3
"""Exercise the integrated Together storefront, local room lifecycle, and legacy cases."""
import os, sys, re
from playwright.sync_api import sync_playwright, expect

base=sys.argv[1].rstrip('/')+'/'
home=base+'ssam-demo/home-review/'

def tg(page,action,value=None):
    sel=f'#section-view [data-tg="{action}"]'+(f'[data-v="{value}"]' if value is not None else '')
    page.locator(sel).first.click(timeout=8000)

def wait(page,selector):
    page.locator(selector).first.wait_for(timeout=8000)

def context(browser,width):
    ctx=browser.new_context(viewport={'width':width,'height':844}, is_mobile=True, has_touch=True)
    # The test intentionally does not invoke an external service or AI endpoint.
    ctx.route('**/*',lambda route: route.continue_() if route.request.url.startswith(base) or route.request.url.startswith(('data:','blob:')) else route.abort())
    return ctx

def start(page):
    page.goto(home+'?browse=1#together',wait_until='domcontentloaded')
    wait(page,'.tg-market .tg-banner')
    if page.locator('#profile-skip').is_visible():page.locator('#profile-skip').click()
    wait(page,'.tg-market .tg-card')

def amount(card):
    return int(re.sub(r'[^0-9]','',card.locator('.tg-rate b').inner_text()))

with sync_playwright() as pw:
    opts={'executable_path':os.environ['CHROMIUM_EXECUTABLE']} if os.getenv('CHROMIUM_EXECUTABLE') else {}
    browser=pw.chromium.launch(**opts)
    for width in (360,390,414):
        ctx=context(browser,width); page=ctx.new_page(); errors=[]
        page.on('pageerror',lambda err:errors.append(str(err)))
        start(page)
        assert page.get_by_role('heading',name='함께',exact=True).is_visible()
        assert page.get_by_role('button',name='방 찾기',exact=True).is_visible()
        assert page.get_by_role('button',name='내 공부방',exact=True).is_visible()
        cards=page.locator('.tg-card'); assert cards.count()>=3
        page.get_by_label('공부방 정렬').select_option('price')
        nums=[amount(cards.nth(i)) for i in range(cards.count())]; assert nums==sorted(nums),nums
        tg(page,'filter','한 자리'); wait(page,'.tg-card')
        assert all('4/5명' in cards.nth(i).inner_text() for i in range(cards.count()))
        tg(page,'clear-filter') if page.locator('[data-tg=clear-filter]').is_visible() else tg(page,'filter','전체')
        title=cards.first.locator('.wm-book b').inner_text()
        page.get_by_role('button',name='공부방 검색',exact=True).click()
        page.locator('#tg-query').fill(title); page.locator('#tg-search-form button[type=submit]').click()
        wait(page,'.tg-search-caption'); assert title in page.locator('.tg-card').first.inner_text()
        tg(page,'clear-search'); wait(page,'.tg-card')
        tg(page,'go','books');tg(page,'filter','교과서');wait(page,'.tg-card')
        assert all('교과서' in page.locator('.tg-card').nth(i).inner_text() for i in range(page.locator('.tg-card').count()))
        tg(page,'go','list');expect(page.get_by_text('아직 참여한 공부방이 없어요',exact=True)).to_be_visible()
        tg(page,'go','code');page.locator('#tg-entry').fill('INVALID');page.locator('#tg-code-form button[type=submit]').click();wait(page,'.tg-error')
        tg(page,'fill-code');assert page.locator('#tg-entry').input_value()=='SSAM25';page.locator('#tg-code-form button[type=submit]').click()
        wait(page,'.tg [data-tg=join]');assert '나를 포함한 인원' in page.locator('.tg').inner_text()
        tg(page,'join');wait(page,'.tg [data-tg=go][data-v=study]')
        tg(page,'go','invite');wait(page,'input[aria-label="초대 링크"]');assert 'SSAM25' in page.locator('.tg').inner_text()
        tg(page,'go','room');tg(page,'go','chat');page.locator('#tg-text').fill('함께 학습할 문제를 질문해요.');tg(page,'post');assert '함께 학습할 문제를 질문해요.' in page.locator('.tg').inner_text()
        tg(page,'go','room');wait(page,'[data-tg=go][data-v=mission]')
        # Create a distinct course and set an explicit period from the mockup.
        page.locator('nav [data-nav=together]').click();wait(page,'.tg-market-tabs');tg(page,'go','choose');wait(page,'[data-tg=pick]')
        used=page.evaluate("Object.values(JSON.parse(localStorage.getItem('ssam-study-rooms-2'))).map(r=>r.course)")
        options=page.locator('[data-tg=pick]').evaluate_all('(xs)=>xs.map(x=>x.dataset.v)')
        chosen=next(x for x in options if x not in used)
        tg(page,'pick',chosen);tg(page,'mode','0');tg(page,'period','7');tg(page,'go','detail');wait(page,'[data-tg=join]')
        assert '7일 동안 모집' in page.locator('.tg').inner_text()
        tg(page,'join');wait(page,'[data-tg=go][data-v=invite]')
        tg(page,'go','invite');invite=page.get_by_label('초대 링크',exact=True).input_value();assert invite.endswith('~7')
        # Separate browser context validates the link snapshot and 7-day setting.
        guest=context(browser,width);gp=guest.new_page();gp.goto(invite,wait_until='domcontentloaded');wait(gp,'[data-tg=join]');assert '7일 동안 모집' in gp.locator('.tg').inner_text();guest.close()
        tg(page,'add');tg(page,'go','study')
        for i in range(3):tg(page,'check',str(i));tg(page,'check-confirm',str(i))
        expect(page.get_by_text('오늘 공부 완료',exact=True)).to_be_visible()
        assert page.locator('.tg a[href*="intelligent-ui/"]').count()>=1
        tg(page,'go','room');tg(page,'go','manage');tg(page,'expire');wait(page,'[data-tg=pay]');assert '15,000원' in page.locator('.tg').inner_text();tg(page,'pay');assert '정산 완료' in page.locator('.tg').inner_text()
        selected=page.evaluate("sessionStorage.getItem('ssam-study-room-active-v2')")
        tg(page,'go','room');page.reload(wait_until='domcontentloaded');wait(page,'.tg-tabs');assert page.evaluate("sessionStorage.getItem('ssam-study-room-active-v2')")==selected
        page.locator('nav [data-nav=together]').click();wait(page,'.tg-market-tabs');tg(page,'go','list');expect(page.locator('.tg-card')).to_have_count(2)
        assert page.evaluate('document.documentElement.scrollWidth<=innerWidth'),(width,'market overflow')
        assert not errors,(width,errors)
        print('PASS_TOGETHER_INTEGRATED',width,'search/sort/filter/invite/setup/settlement/chat/course/reload',flush=True)
        ctx.close()
    browser.close()
