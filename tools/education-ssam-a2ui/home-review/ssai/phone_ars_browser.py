"""Run against the SSAI source directory served by a local HTTP server."""
import os
from playwright.sync_api import sync_playwright, expect
URL=os.environ.get("SSAI_URL","http://127.0.0.1:8765/ssai/")
with sync_playwright() as p:
    browser=p.chromium.launch(executable_path=os.environ.get("CHROME_BIN","/usr/bin/chromium"),args=["--no-sandbox"])
    page=browser.new_page(viewport={"width":390,"height":844})
    page.set_default_timeout(4000)
    errors=[]
    page.on("pageerror",lambda e:errors.append(str(e)))
    def tap(a): page.locator('[data-a="'+a+'"]').first.click()
    def show(s): expect(page.locator('main')).to_contain_text(s)
    def form(i): return page.locator('#'+i)
    def submit(i): form(i).locator('button.d-primary').click()
    def stored(): return page.evaluate("JSON.parse(localStorage.getItem('ssai.review.v2'))")
    def visit():
        tap('d:try:mobile'); submit('d-scenario'); show('번호로 선택하기')
    page.goto(URL+'#ars')
    show('ARS 번호 메뉴'); show('연결한 크루가 없습니다.')
    assert not any(x in page.locator('main').inner_text() for x in ['카카오톡','인스타그램','일상 응대 규칙'])
    assert stored()['phoneArsVersion']==1 and len(stored()['lines'])==4
    visit(); show('본인 연결 요청'); show('메시지 남기기'); assert page.locator('#d-say').count()==0
    tap('go:ars'); tap('d:newCrew:mobile'); show('받기로 돌아가기')
    page.goto(URL+'#ars')
    page.evaluate("""() => { const s=JSON.parse(localStorage.getItem('ssai.review.v2'));
      for(const [id,name,active,versionNo] of [['a','크루 A',true,1],['b','크루 B',true,1],['c','크루 C',true,1],['paused','중지 크루',false,1],['draft','초안 크루',false,0]]){
        const a=Switchboard.advisor(id,name,'기타','문의 접수','문의');Object.assign(a,{active,versionNo});s.agents.push(a)
      }localStorage.setItem('ssai.review.v2',JSON.stringify(s)); }""")
    page.reload()
    for n,id,mode in [('1','a','phone'),('2','b','visual'),('3','c','phone')]:
        tap('d:assign:mobile')
        f=form('d-assign');f.locator('[name=key]').select_option(n);f.locator('[name=agent]').select_option(id);f.locator('[name=method]').select_option(mode)
        assert 'paused' not in f.locator('[name=agent]').inner_html() and 'draft' not in f.locator('[name=agent]').inner_html()
        submit('d-assign');show(n+'번 · 크루 '+id.upper())
    visit();page.keyboard.press('1');show('전화 유지 · 음성 응대 시험');show('크루 A')
    tap('d:back');page.keyboard.press('2');show('보이는 ARS 문자 발송 시험');show('#visit/b')
    tap('d:smsFail');show('전화 유지');tap('d:back');page.keyboard.press('2');tap('d:smsOk');show('전화 종료');tap('d:openVisual');show('보이는 ARS · 웹 상담 시험');show('크루 B')
    tap('go:ars')
    tap('d:rule:mobile');f=form('d-rule');f.locator('[name=name]').fill('가족');f.locator('[name=number]').fill('010-0000-0000');f.locator('[name=to]').select_option('answer');f.locator('[name=text]').fill('지정 안내');submit('d-rule');show('가족')
    tap('d:try:mobile');form('d-scenario').locator('[name=caller]').fill('01000000000');submit('d-scenario');show('지정 전화번호 안내');show('지정 안내')
    tap('go:ars');tap('d:try:mobile');form('d-scenario').locator('[name=caller]').fill('01000000001');submit('d-scenario');show('번호로 선택하기')
    tap('go:ars');tap('d:try:mobile');form('d-scenario').locator('[name=missed]').uncheck();submit('d-scenario');show('대신 받지 않는 조건입니다.')
    tap('go:ars');page.locator('nav [data-nav=consult]').click();show('크루 A');assert page.evaluate('location.hash')=='#agents'
    page.goto(URL+'#agent/a');show('받기에서 응대 맡기기');tap('d:connect:a');tap('d:assignCrew:mobile:a');assert form('d-assign').locator('[name=agent]').input_value()=='a'
    assert not errors,errors
    print('PASS: zero crews, three crew digits, both connection methods, SMS failure and success, exact phone exception, unknown caller, missed condition, crew navigation.')
    browser.close()
