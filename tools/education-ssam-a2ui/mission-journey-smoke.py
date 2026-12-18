#!/usr/bin/env python3
"""Verify the selected-course to daily-plan to mission path on mobile."""
import os
import sys
from playwright.sync_api import sync_playwright, expect

home=sys.argv[1].rstrip('/')+'/ssam-demo/home-review/'
with sync_playwright() as p:
    opts={'executable_path':os.environ['CHROMIUM_EXECUTABLE']} if os.getenv('CHROMIUM_EXECUTABLE') else {}
    browser=p.chromium.launch(**opts)
    for width in (360,390,414):
        context=browser.new_context(viewport={'width':width,'height':844},is_mobile=True,has_touch=True)
        page=context.new_page()
        errors=[]
        page.on('pageerror',lambda e: errors.append(str(e)))
        def action(name):
            return page.locator('#section-view [data-mj-action="'+name+'"]')
        page.goto(home+'?browse=1#missions',wait_until='domcontentloaded')
        expect(page.get_by_text('아직 선택한 쌤이 없어요')).to_be_visible()
        expect(page.locator('.mj-flow [aria-current=step]')).to_contain_text('쌤 선택')
        assert page.locator('.mj-course').count()==0
        action('find').click()
        expect(page.get_by_role('heading',name='미션에 연결할 쌤 선택')).to_be_visible()
        page.locator('#sc-query').fill('일차방정식')
        page.locator('.sc-card [data-sc-action=mission-pick]').first.wait_for()
        selected_name=page.locator('.sc-card .kb-title').first.inner_text()
        page.locator('.sc-card [data-sc-action=mission-pick]').first.click()
        expect(page.get_by_role('heading',name='미션에 연결할 매일 일정')).to_be_visible()
        expect(page.locator('.mj-card h2').first).to_have_text(selected_name)
        expect(page.locator('.mj-flow [aria-current=step]')).to_contain_text('매일 일정 확인')
        assert page.locator('.mj-day').count()==7
        action('edit').first.click()
        page.locator('#mj-day-form [name=topic]').fill('직접 수정한 일차방정식 일정')
        page.locator('#mj-day-form [name=quantity]').fill('8')
        page.locator('#mj-day-form button.mj-primary').click()
        expect(page.get_by_text('직접 수정한 일차방정식 일정')).to_be_visible()
        action('start').first.click()
        expect(page.get_by_role('heading',name='미션 조건 설정')).to_be_visible()
        expect(page.locator('.mj-preview')).to_contain_text('38개')
        page.locator('#mj-mission-form [name=title]').fill('나의 일차방정식 미션')
        page.locator('#mj-mission-form [name=amount]').fill('20000')
        action('edit-schedule').click()
        expect(page.locator('#section-view .mj-day').first).to_contain_text('직접 수정한')
        action('return-form').click()
        expect(page.locator('#mj-mission-form [name=title]')).to_have_value('나의 일차방정식 미션')
        expect(page.locator('#mj-mission-form [name=amount]')).to_have_value('20000')
        page.locator('#mj-mission-form button.mj-primary').click()
        expect(page.get_by_role('heading',name='미션 상세')).to_be_visible()
        expect(page.locator('#section-view')).to_contain_text(selected_name)
        expect(page.locator('#section-view')).to_contain_text('승인 대기')
        expect(page.locator('#section-view')).to_contain_text('통과 기준 80점 · 희망 20,000원')
        page.locator('[data-mission-action=review-approval]').click()
        page.locator('[data-mission-action=approve]').click()
        page.locator('[data-mission-action=support]').click()
        page.locator('#mission-support-form [name=name]').fill('응원자 예시')
        page.locator('#mission-support-form button').click()
        expect(page.get_by_text('응원자 예시',exact=False)).to_be_visible()
        page.locator('[data-mission-action=share]').click()
        assert 'missionDemo=' in page.locator('#mission-link').input_value()
        page.goto(home+'?browse=1#missions',wait_until='domcontentloaded')
        expect(page.get_by_role('heading',name='내가 선택한 쌤')).to_be_visible()
        expect(page.locator('.mj-course').first).to_contain_text(selected_name)
        action('choose').first.click()
        expect(page.get_by_text('직접 수정한 일차방정식 일정')).to_be_visible()
        action('start').first.click()
        page.locator('#mj-mission-form button.mj-primary').click()
        expect(page.locator('#mj-form-error')).to_contain_text('같은 일정')
        assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')
        assert not errors, (width,errors)
        context.close()
        print('PASS_MISSION_SELECTED_COURSE_DAILY_PLAN',width,flush=True)
    browser.close()
