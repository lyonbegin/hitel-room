"""Exercise the real Rive runtime and OpenUI. No API calls or personal credentials."""
from playwright.sync_api import sync_playwright,expect
import os
with sync_playwright() as p:
    b=p.chromium.launch(**({'executable_path':os.environ['CHROME_BIN']} if os.environ.get('CHROME_BIN') else {'channel':'chrome'}))
    page=b.new_page(viewport=dict(width=390,height=844))
    page.set_default_timeout(9000)
    page.on('pageerror',lambda e: print('JS error',str(e)[:170],flush=True))
    page.route('**/*',lambda r:r.continue_() if r.request.url.startswith('http://127.0.0.1:8765/') else r.abort())
    page.add_init_script("""const fetchReal=window.fetch.bind(window)
    window.fetch=async (url,opts)=>{
      if(String(url)!=='https://api.openai.com/v1/chat/completions')return fetchReal(url,opts)
      window.attempts=(window.attempts||0)+1
      if(opts.headers.Authorization!=='Bearer offline-test')return new Response('',{status:401})
      const data={choices:[{delta:{content:'연결 복구 확인'}}]}
      return new Response('data: '+JSON.stringify(data)+'\\n\\ndata: [DONE]\\n\\n',{headers:{'Content-Type':'text/event-stream'}})
    }
    window.SpeechRecognition=class{start(){this.onstart()} abort(){}}
    window.speechSynthesis.speak=u=>u.onstart()
    """)
    base='http://127.0.0.1:8765/hitel-room/ssai/'
    def button(s):
        page.get_by_role('button',name=s,exact=True).first.click()
    canvas=page.locator('.buddy5 canvas')
    def pose(s):
        expect(canvas).to_have_attribute('data-pose',s,timeout=8500)
        expect(canvas).to_be_visible()
        print('Rive',s,flush=True)
    page.goto(base+'chat/?ssam=1')
    pose('welcome')
    page.wait_for_function("""async()=>{let c=document.querySelector('.buddy5 canvas'),a=c.toDataURL();await new Promise(r=>setTimeout(r,180));return c.toDataURL()!==a}""",timeout=7000)
    button('사진 첨부')
    pose('explore')
    page.keyboard.press('Escape')
    button('마이크')
    pose('ready')
    page.goto(base)
    page.locator('[data-a="h:sample:3-0"]').first.click()
    page.locator('.sa-list button').first.wait_for()
    button('빠른 순')
    pose('select')
    page.locator('.sa-list button').first.click()
    button('승인 체험')
    pose('celebrate')
    page.evaluate("""()=>{const {thread,message}=document.querySelector('.lesson-ui').dataset
    window.dispatchEvent(new CustomEvent('ssam:lesson-result',{detail:{threadId:thread,messageId:message,result:'retry'}}))}""")
    pose('encourage')
    button('읽어 주기')
    pose('explain')
    page.goto(base+'chat/?ssam=1')
    pose('welcome')
    field=page.locator('.lesson-ui textarea')
    field.fill('왜 하늘은 푸른색인가요')
    button('보내기')
    alert=page.locator('.foot5 [role=alert]').first
    expect(alert).to_contain_text('연결 정보가 없어요')
    expect(field).to_have_value('왜 하늘은 푸른색인가요')
    assert not page.evaluate('window.attempts')
    for value in ('offline-reject','offline-test'):
        button('AI 연결 설정')
        page.locator('.sa-settings input').fill(value)
        button('이번 대화에 적용')
        button('재시도')
        if value=='offline-reject':
            expect(alert).to_contain_text('인증이 거부')
    expect(page.locator('.sa-connect')).to_have_text('AI 연결됨')
    page.get_by_text('연결 복구 확인',exact=False).first.wait_for()
    assert page.evaluate("window.attempts===2 && !JSON.stringify(localStorage).includes('offline-test') && !JSON.stringify(sessionStorage).includes('offline-test')")
    print('PASS original star animation, service feedback, speech and offline AI retry',flush=True)
    b.close()
