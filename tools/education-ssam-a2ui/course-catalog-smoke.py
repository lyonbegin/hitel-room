#!/usr/bin/env python3
"""Mobile course catalogue interaction checks."""
import os
import sys
from playwright.sync_api import sync_playwright

base = sys.argv[1].rstrip('/') + '/ssam-demo/home-review/'
with sync_playwright() as p:
    options = {'executable_path': os.environ['CHROMIUM_EXECUTABLE']} if os.getenv('CHROMIUM_EXECUTABLE') else {}
    browser = p.chromium.launch(**options)
    for width in (360, 390, 414):
        context = browser.new_context(viewport={'width': width, 'height': 844}, is_mobile=True, has_touch=True)
        page = context.new_page()
        errors = []
        page.on('pageerror', lambda error: errors.append(str(error)))
        page.goto(base, wait_until='domcontentloaded')
        page.wait_for_function('window.SSAMCourseCatalog && window.SSAMCourseCatalog.coveredSources === 152')
        assert page.evaluate('SSAMCourseCatalog.count') >= 152
        if page.locator('#profile-skip').is_visible():
            page.locator('#profile-skip').click()
        assert page.locator('main > .tabs button').all_text_contents()[:3] == ['쌤','자료탐색','학교정보']
        assert page.locator('#learn-home').is_visible()
        assert page.locator('#myclass [data-sample]').count()==0
        page.evaluate('document.fonts.ready')
        page.wait_for_function("""() => {
          const images=[...document.querySelectorAll('#kb-home .kb-book img')];
          return images.length >= 4 && images.every(i=>i.complete && i.naturalWidth>0);
        }""")
        assert page.locator('main > header').count()==0
        assert page.locator('.search label').evaluate("e=>getComputedStyle(e).borderRadius")=='22px'
        assert page.locator('#subjects button.on').count()==1
        assert page.locator('#subjects button:first-child').evaluate(
            "e=>getComputedStyle(e, ':after').display")=='none'
        assert page.locator('#subjects button.on').evaluate(
            "e=>getComputedStyle(e, ':after').display")!='none'
        assert page.locator('.kb-bookrail .kb-book').first.evaluate("""e => {
          const rail=e.parentElement.getBoundingClientRect();
          const book=e.getBoundingClientRect();
          const cover=e.querySelector('img').getBoundingClientRect();
          return book.width > rail.width/4 && book.width < rail.width*0.4
            && cover.width <= book.width + 1 && cover.height < rail.width*0.6;
        }""")
        assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
        os.makedirs('evidence',exist_ok=True)
        page.screenshot(path=f'evidence/ssam-store-home-{width}.png')
        page.locator('main > .tabs .brand').click()
        page.locator('[data-sc-field=level]').select_option('중등')
        page.locator('[data-sc-field=grade]').select_option('2')
        page.locator('[data-sc-field=term]').select_option('2')
        page.locator('[data-sc-field=subject]').select_option('국어')
        page.locator('[data-sc-field=goal]').select_option('내신')
        card = page.locator('.sc-card').first
        assert '중2 2학기 국어' in card.inner_text()
        card.get_by_role('button', name='과정 보기').click()
        page.get_by_role('heading', name='쌤 상세').wait_for()
        assert page.locator('.sc-weeks li').count() == 3
        assert '3주 학습 계획' in page.locator('.kb-plan').inner_text()
        assert page.locator('.sc-ref a').count() >= 1
        page.get_by_role('button', name='관심 과정 저장').click()
        page.get_by_role('button', name='‹ 목록').click()
        page.get_by_role('button', name='관심 과정', exact=True).click()
        assert page.locator('.sc-card').count() >= 1
        page.reload(wait_until='domcontentloaded')
        page.locator('.sc-card').first.wait_for()
        assert page.get_by_role('button', name='관심 과정만 보는 중').count() == 1
        page.get_by_role('button', name='필터 초기화').click()
        page.locator('#sc-query').fill('일차방정식')
        assert page.locator('.sc-card').count() >= 1
        page.get_by_role('button', name='필터 초기화').click()
        page.locator('[data-sc-field=kind]').select_option('특별강좌')
        page.locator('[data-sc-field=goal]').select_option('선행')
        assert page.locator('.sc-card').count() >= 1
        assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')
        os.makedirs('evidence',exist_ok=True)
        assert page.evaluate('[SSAMCourseCatalog.count, SSAMCourseCatalog.docs]')==[1476,10513]
        page.locator('#section-view [data-sc-action=new]').click()
        assert page.locator('.sc-count b').inner_text()=='79'
        page.locator('#sc-query').fill('영어 어휘')
        page.locator('.sc-card [data-sc-action=open]').first.click()
        page.locator('#kb-resource [data-sc-action=pick]').first.click()
        page.locator('.kb-selected').wait_for()
        page.locator('.kb-selected [data-sc-action=enroll-book]').click()
        page.locator('#myclass [data-lh=start]').first.wait_for()
        teacher_url = page.url
        assert '#learning/0/teacher/' in teacher_url
        assert '0 / 28일' in page.locator('#myclass').inner_text()
        page.locator('#myclass [data-lh=detail]').click()
        page.locator('.kb-plan [data-sc-action=week]').first.click()
        page.locator('#sheet [data-sc-action=schedule]').wait_for()
        assert page.locator('[data-sc-action=week-confirm]').count()==0
        page.locator('#close').click()
        assert page.locator('.kb-plan [aria-pressed=true]').count()==0
        assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
        page.evaluate('scrollTo(0,0)')
        page.screenshot(path=f'evidence/ssam-v2-detail-{width}.png')
        page.goto(base+'#my-class')
        page.locator('#myclass [href*="/teacher/"]').first.wait_for()
        page.reload(wait_until='domcontentloaded')
        page.locator('#myclass [href*="/teacher/"]').first.click()
        page.locator('#myclass [data-lh=start]').first.wait_for()
        assert page.url.split('#')[1]==teacher_url.split('#')[1]
        assert '0 / 28일' in page.locator('#myclass').inner_text()
        page.screenshot(path=f'evidence/ssam-v2-mine-{width}.png')
        page.goto(base+'#academies')
        page.locator('#section-view [data-sc-action=documents]').click()
        page.locator('#sc-query').fill('블랙라벨')
        page.locator('#sc-results .kb-result').first.click()
        page.locator('#sheet [data-sc-action=fromdoc]').first.click()
        page.locator('.kb-selected').wait_for()
        assert '블랙라벨' in page.locator('.kb-selected').inner_text()
        assert 'unit=' in page.locator('.sc-card a.solid').first.get_attribute('href')
        page.goto(base+'?browse=1#home')
        page.locator('#kb-home .kb-all').wait_for()
        page.locator('#kb-home [data-sc-action=goal][data-sc-id="선행"]').click()
        assert page.locator('#kb-rec .kb-row').count()==3
        page.locator('#kb-home .kb-rail').evaluate('e=>e.scrollIntoView({block:"center"})')
        page.screenshot(path=f'evidence/ssam-v2-shelf-{width}.png')
        assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
        page.locator('#today [data-course]').first.click()
        page.locator('#section-view .sc-title').wait_for()
        assert '대수' in page.locator('#section-view .sc-title').inner_text()
        page.goto(base+'?view=new#academies',wait_until='domcontentloaded')
        assert page.locator('.sc-count b').inner_text()=='79'
        page.screenshot(path=f'evidence/ssam-v2-catalog-{width}.png')
        page.goto(base+'?course=c0031#academy-detail',wait_until='domcontentloaded')
        page.locator('.kb-match button').nth(1).click()
        page.locator('#kb-resource .kb-entry').first.wait_for()
        assert page.locator('.kb-related .kb-row').count()>0
        assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
        page.locator('.kb-materials').evaluate('el=>el.scrollIntoView()')
        page.screenshot(path=f'evidence/ssam-v2-books-{width}.png')
        # Start from a different catalog course, this time by joining through a room.
        page.locator('#section-view [data-sc-action=together]').click()
        page.locator('dialog[open] [data-a=preview]').click()
        page.locator('dialog[open] [data-a=joinok]').click()
        page.locator('dialog[open] [data-a^="private:"]').click()
        page.locator('#myclass [data-lh=start]').first.wait_for()
        assert '함께 수강' in page.locator('#myclass').inner_text()
        assert '0 / 28일' in page.locator('#myclass').inner_text()
        assert page.evaluate("SSAMCourseCatalog.myCourses().some(c=>c.id==='c0031')")
        page.locator('nav [data-nav=missions]').click()
        page.locator('main .classpick').first.wait_for()
        assert page.locator('main .classpick').count()==2
        print('PASS_ROOM_COURSE_IDENTITY_AND_ALLOWANCE_ROSTER',width,flush=True)
        print('PASS_CURRICULUM_REVERSE_LOOKUP_PROGRESS',width,flush=True)
        assert not errors, errors
        context.close()
    browser.close()
print('SSAM_COURSE_CATALOG_SMOKE passed at 360/390/414px')
