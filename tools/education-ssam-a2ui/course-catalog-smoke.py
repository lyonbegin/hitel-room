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
        page.get_by_role('button', name='전체 쌤 과정 보기').click()
        page.locator('[data-sc-field=level]').select_option('중등')
        page.locator('[data-sc-field=grade]').select_option('2')
        page.locator('[data-sc-field=term]').select_option('2')
        page.locator('[data-sc-field=subject]').select_option('국어')
        page.locator('[data-sc-field=goal]').select_option('내신')
        card = page.locator('.sc-card').first
        assert '중2 2학기 국어' in card.inner_text()
        card.get_by_role('button', name='과정 보기').click()
        page.get_by_role('heading', name='쌤 과정 상세').wait_for()
        assert page.locator('.sc-weeks li').count() == 4
        assert page.locator('.sc-ref a').count() >= 1
        page.get_by_role('button', name='과정 저장').click()
        page.get_by_role('button', name='‹ 목록').click()
        page.get_by_role('button', name='저장한 과정', exact=True).click()
        assert page.locator('.sc-card').count() >= 1
        page.reload(wait_until='domcontentloaded')
        page.locator('.sc-card').first.wait_for()
        assert page.get_by_role('button', name='저장한 과정만 보는 중').count() == 1
        page.get_by_role('button', name='필터 초기화').click()
        page.locator('#sc-query').fill('일차방정식')
        assert page.locator('.sc-card').count() >= 1
        page.get_by_role('button', name='필터 초기화').click()
        page.locator('[data-sc-field=kind]').select_option('특별강좌')
        page.locator('[data-sc-field=goal]').select_option('선행')
        assert page.locator('.sc-card').count() >= 1
        assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')
        assert not errors, errors
        context.close()
    browser.close()
print('SSAM_COURSE_CATALOG_SMOKE passed at 360/390/414px')
