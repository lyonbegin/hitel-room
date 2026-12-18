"""Collect visible evidence from Pages and the candidate without real API calls."""
from playwright.sync_api import sync_playwright
from pathlib import Path
import traceback
base='http://127.0.0.1:8767/hitel-room/education/'
live='https://lyonbegin.github.io/hitel-room/education/'
Path('evidence').mkdir(exist_ok=True)
with sync_playwright() as p:
    b=p.chromium.launch()
    page=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True)
    page.set_default_timeout(9500)
    page.on('pageerror',lambda e:print('PAGE_ERROR',str(e)[:300]))
    page.route('**/api.openai.com/**',lambda r:r.abort())
    def shot(label,frame=None):
        root=frame or page
        print('VIEW',label,root.locator('body').inner_text()[:450].replace('\n',' | '),flush=True)
        page.screenshot(path='evidence/'+label+'.png',timeout=6000)
    def click(name,root=page):
        root.get_by_role('button',name=name,exact=True).click()
    for route in ['ssam-demo/','ssam-demo/v5/','intelligent-ui/']:
        try:
            res=page.goto(live+route,wait_until='domcontentloaded',timeout=18000)
            print('PUBLIC',route,res.status)
            if res.ok:
                page.wait_for_timeout(1800)
                shot('live-'+route.replace('/','-'))
        except Exception as e:print('PUBLIC_ERROR',str(e)[:220])
    page.add_init_script("""window.SpeechRecognition=class{
      start(){window.testRecognition=this}
      stop(){this.onend()}
      abort(){}
    }""")
    page.goto(base+'ssam-demo/v5/')
    shot('19-profile')
    click('닫기')
    for width in [360,390,414,1280]:
        page.set_viewport_size({'width':width,'height':844})
        for name in ['홈','문제집','학교족보','함께','용돈미션','내 수업']:
            page.locator('[data-view="'+name+'"]').last.click()
            print('WIDTH',width,name,page.evaluate('document.documentElement.scrollWidth-innerWidth'))
            if width==390 or name=='홈':shot(str(width)+'-'+name)
    page.set_viewport_size({'width':390,'height':844})
    for name,create,save in [('함께','함께 수강 계획 만들기','계획 저장'),('용돈미션','미션 만들기','미션 시작')]:
        click(name);click(create);shot(name+'-form');click(save);shot(name+'-saved')
    page.locator('nav [data-view=홈]').click()
    page.locator('#search').fill('수학');shot('10-search')
    page.locator('#search').fill('')
    page.locator('.book').first.click();shot('25-preview');click('내 수업에 담기');shot('62-saved')
    click('이어하기')
    f=page.frame_locator('iframe')
    try:
        f.get_by_role('textbox',name='쌤에게 질문').wait_for()
        shot('88-course',f)
        click('뒤로',f);shot('88-return')
        click('1:1 쌤 열기')
        f.get_by_role('button',name='마이크').wait_for()
        page.wait_for_timeout(1000)
        shot('87-greeting',f)
        child=page.frames[-1]
        print('RIVE',child.evaluate("""Array.from(document.querySelectorAll('.v5-reaction canvas'),e=>[e.offsetWidth,e.offsetHeight,e.hidden])"""))
        area=f.get_by_role('textbox',name='쌤에게 질문')
        click('마이크',f)
        child.evaluate("testRecognition.onresult({results:[[{transcript:'음성 시험'}]]})")
        shot('93-voice',f)
        click('녹음 종료',f)
        print('VOICE_RESULT',area.input_value())
        area.fill('')
        click('추론 LOW',f);shot('92-effort',f);click('MAX',f);click('적용',f)
        click('사진 첨부',f);shot('91-camera',f)
        area=f.get_by_role('textbox',name='쌤에게 질문')
        area.fill('기울기 구하는 방법');area.press('Shift+Enter');shot('90-input',f)
        print('SHIFT_ENTER',repr(area.input_value()))
        area.press('Enter');page.wait_for_timeout(800);shot('99-error',f)
        print('TUTOR_DONE')
        click('뒤로',f)
        page.locator('iframe').wait_for(state='detached')
        print('RETURN_OK')
        page.locator('nav [data-view=홈]').click()
        page.evaluate("scrollTo(0,600)")
        page.wait_for_timeout(500)
        print('SCROLL',page.evaluate("document.querySelector('nav').className"))
        shot('53-scroll')
        page.evaluate("scrollTo(0,0)")
        page.wait_for_timeout(500)
        print('TOP',page.evaluate("document.querySelector('nav').className"))
        page.get_by_role('button',name='전체 메뉴').click()
        shot('50-menu')
        print('MENU',page.locator('#sheet').inner_text())
    except Exception:
        traceback.print_exc();shot('tutor-debug',f);raise
    finally:b.close()
