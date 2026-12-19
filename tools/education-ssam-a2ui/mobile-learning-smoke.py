#!/usr/bin/env python3
"""Check the mobile design on every SSAM learning route."""
import os
import sys
from playwright.sync_api import sync_playwright

base = sys.argv[1].rstrip('/') + '/'
home = base + 'ssam-demo/home-review/'
routes = """
books discover shelf book-detail rank preview results school school-papers
exam-detail exam-compose scope timed timed-detail timed-lesson timed-result
personal personal-unit personal-help personal-map my-study my-dialogues
my-wrongs review-item material-fallback study-summary together group-detail
group-pay group-room group-new group-invite group-list group-learn missions
mission-new mission-detail mission-support mission-approve mission-payout
mission-share notifications weekly-plan reminder-settings print-search print-lesson
""".split()
sample = {
    'books', 'book-detail', 'school-papers', 'exam-detail', 'timed-detail',
    'personal', 'together', 'group-new', 'missions', 'weekly-plan',
    'reminder-settings', 'print-lesson'
}

with sync_playwright() as pw:
    options = {'executable_path': os.environ['CHROMIUM_EXECUTABLE']} if os.getenv('CHROMIUM_EXECUTABLE') else {}
    browser = pw.chromium.launch(**options)
    for width in (360, 390, 414):
        context = browser.new_context(viewport={'width': width, 'height': 844}, is_mobile=True, has_touch=True)
        page = context.new_page()
        errors = []
        page.on('pageerror', lambda e: errors.append(str(e)))
        page.goto(home, wait_until='domcontentloaded')
        if page.locator('#profile-skip').is_visible():
            page.locator('#profile-skip').click()
        load_samples=page.locator('#home-sections [data-home-action=load-samples]')
        if load_samples.is_visible():
            load_samples.click()
        for i, route in enumerate(routes):
            errors.clear()
            page.goto(home + '?browse=1&layout=' + str(i) + '#' + route, wait_until='domcontentloaded')
            if route in ('together','missions'):
                page.wait_for_url('**/weekly/#'+route)
                page.locator('nav [data-nav="'+route+'"][aria-current="page"]').wait_for()
                assert page.locator('#section-view header h1').is_visible(), route
            else:
                page.locator('#section-view .cat-head .learn-menu').wait_for()
                page.wait_for_function("document.querySelector('#section-view').dataset.learningRoute === currentMobileRoute()")
                assert page.locator('#section-view .cat-head h1').is_visible(), route
            assert page.evaluate('document.documentElement.scrollWidth <= innerWidth'), (width, route, 'overflow')
            assert not errors, (width, route, errors)
            if width == 390 and route in sample:
                os.makedirs('evidence', exist_ok=True)
                page.screenshot(path='evidence/ssam-learning-' + route + '-390.png')

        def visit(route):
            page.goto(home + '?browse=1&flow=' + route + '#' + route, wait_until='domcontentloaded')
            page.locator('#section-view .learn-menu').wait_for()

        visit('books')
        assert page.locator('.learn-book-rail button').count() >= 3
        page.locator('.learn-book-rail button').first.click()
        page.locator('.learn-hero').wait_for()
        assert page.locator('.learn-hero img').is_visible()
        page.locator('#section-view .learn-menu').click()
        assert page.locator('#sheet .learn-sheet-icon').count() >= 10
        page.locator('#close').click()

        visit('school-papers')
        page.locator('[data-school-action=exam]').first.click()
        page.locator('[data-school-check=exam]').first.check()
        page.locator('[data-school-action=compose]').first.click()
        page.locator('.print-sheet').wait_for()

        visit('timed')
        assert page.locator('.learn-track').count() == 4
        page.locator('[data-time-action=track]').first.click()
        page.locator('[data-time-action=lesson]').first.click()
        page.locator('[data-time-action=choose]').first.click()
        page.locator('[data-time-action=check]').click()
        page.locator('.time-feedback').wait_for()

        visit('personal')
        page.locator('.map-row').first.click()
        page.locator('[data-personal-action=help]').click()
        page.locator('[data-personal-action=choose]').first.click()
        page.locator('[data-personal-action=check]').click()

        visit('my-wrongs')
        page.locator('[data-study-action=open]').first.click()
        page.locator('.study-choice').first.click()
        page.locator('[data-study-action=check]').click()
        context.close()
        print('PASS_MOBILE_LEARNING_ROUTES', width, len(routes), flush=True)

    page = browser.new_page(viewport={'width': 390, 'height': 844}, is_mobile=True, has_touch=True)
    page.goto(base + 'intelligent-ui/?ssam=1', wait_until='domcontentloaded')
    page.locator('.lesson-ui .entry5').wait_for()
    assert page.locator('.entry5').evaluate("e => getComputedStyle(e).borderTopColor") == 'rgb(189, 189, 189)'
    page.locator('.level5').click()
    page.locator('.veil5 [role=dialog]').wait_for()
    page.locator('.apply5').click()
    assert page.locator('.entry5 textarea').is_visible()
    browser.close()
print('SSAM_MOBILE_LEARNING_DESIGN passed')
