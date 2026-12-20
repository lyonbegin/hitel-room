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
    def clean():
        assert not page.locator('.sa-connect,.sa-settings,input[type=password],.foot5 [role=alert]').count()
        for item in ('개인 API 키','AI 연결 설정','재시도','그대로 보관돼요'):
            expect(page.locator('body')).not_to_contain_text(item)
    expect(page.locator('.status5')).to_contain_text('전송 안 됨')
    expect(field).to_have_value('왜 하늘은 푸른색인가요')
    assert not page.evaluate('window.attempts')
    clean()
    for value in ('offline-reject','offline-test'):
        page.evaluate("v=>localStorage.setItem('hitel-photo-dev-api-key-v1',v)",value)
        button('보내기')
        if value=='offline-reject':
            page.wait_for_function('window.attempts===1')
            expect(field).to_have_value('왜 하늘은 푸른색인가요')
            clean()
    page.get_by_text('연결 복구 확인',exact=False).first.wait_for()
    clean()
    assert page.evaluate('window.attempts===2')
    print('PASS original star, no credential prompts or retry banner, intact drafts and existing transport',flush=True)
    b.close()
