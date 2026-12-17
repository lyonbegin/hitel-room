"""Browser smoke test using the exact upstream sample program and simulated inference."""
import base64,json,os,pathlib,sys
from urllib.parse import urljoin,urlparse
from playwright.sync_api import sync_playwright
base=sys.argv[1].rstrip('/')+'/'
upstream=pathlib.Path(sys.argv[2])
program=(upstream/'src/app/gallery/programs.ts').read_text().split('id: "svg"')[1].split('code: `',1)[1].split('`',1)[0]
origin=urlparse(base).scheme+'://'+urlparse(base).netloc
demo=urljoin(base,'intelligent-ui/')
evidence=os.getenv('SOLVER_EVIDENCE')
with sync_playwright() as p:
    exe=os.getenv('CHROMIUM_EXECUTABLE')
    b=p.chromium.launch(headless=True,args=['--no-sandbox'],**({'executable_path':exe} if exe else {}))
    pg=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True)
    pg.add_init_script("try { localStorage.setItem('hitel-photo-dev-api-key-v1','sk-local-test-only-000000000000') } catch {}")
    errors=[];pg.on('pageerror',lambda e:errors.append(str(e)))
    records=[];photo_requests=[]
    fixture="https://upload.wikimedia.org/hitel-test-fixture.png"
    png=base64.b64decode('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jR1sAAAAASUVORK5CYII=')
    def route(r):
        u=r.request.url
        if u.startswith(origin+'/'):return r.continue_()
        if u=='https://api.openai.com/v1/chat/completions':
            if r.request.method=='OPTIONS':return r.fulfill(status=204,headers={'Access-Control-Allow-Origin':'*','Access-Control-Allow-Methods':'POST, OPTIONS','Access-Control-Allow-Headers':'Content-Type, Accept, Authorization'})
            assert r.request.headers.get('authorization')=='Bearer sk-local-test-only-000000000000'
            records.append(r.request.post_data_json)
            chunks=[program[i:i+64] for i in range(0,len(program),64)]
            body=''.join('data: '+json.dumps({'choices':[{'delta':{'content':s}}]})+'\n\n' for s in chunks)+'data: [DONE]\n\n'
            return r.fulfill(status=200,headers={'Access-Control-Allow-Origin':'*','Content-Type':'text/event-stream'},body=body)
        if u.startswith('https://en.wikipedia.org/api/rest_v1/page/summary/'):
            photo_requests.append(u)
            return r.fulfill(status=200,headers={'Access-Control-Allow-Origin':'*','Content-Type':'application/json'},body=json.dumps({'thumbnail':{'source':fixture}}))
        if u.startswith('https://en.wikipedia.org/api/rest_v1/page/media-list/'):
            return r.fulfill(status=200,headers={'Access-Control-Allow-Origin':'*','Content-Type':'application/json'},body='{"items":[]}')
        if 'wikipedia.org/w/api.php' in u or 'wikimedia.org/w/api.php' in u:
            return r.fulfill(status=200,headers={'Access-Control-Allow-Origin':'*','Content-Type':'application/json'},body='{"query":{"pages":[]}}')
        if u==fixture:return r.fulfill(status=200,content_type='image/png',body=png)
        return r.abort()
    pg.route('**/*',route)
    pg.goto(base+'?screen=groupPhotoSolve',wait_until='domcontentloaded')
    pg.locator('#hitel-official-openui').wait_for()
    frame=pg.frame_locator('#hitel-official-openui')
    frame.get_by_text('What can I help with?',exact=True).wait_for()
    print('PASS_FIFTH_MENU_OFFICIAL_IFRAME')
    pg.goto(demo,wait_until='domcontentloaded')
    pg.wait_for_function('window.HITEL_OFFICIAL_OPENUI_INSPECT')
    info=pg.evaluate('HITEL_OFFICIAL_OPENUI_INSPECT()')
    assert info['components']==55 and info['functions']==59 and not info['gallery'],info
    pg.get_by_role('button',name='Build an IKEA KALLAX').wait_for()
    assert pg.get_by_role('button',name='Plan a dinner menu').count()==1
    if evidence:pg.screenshot(path=os.path.join(evidence,'official-openui-home.png'),full_page=True)
    pg.get_by_role('button',name='Build an IKEA KALLAX').click()
    pg.get_by_text('Turn the crank',exact=True).wait_for(timeout=20000)
    slider=pg.get_by_role('slider')
    slider.wait_for()
    before=pg.locator('g[transform^="rotate("]').first.get_attribute('transform')
    slider.press('ArrowRight')
    pg.wait_for_function("(before)=>document.querySelector('g[transform^=\"rotate(\"]').getAttribute('transform')!==before",arg=before)
    after=pg.locator('g[transform^="rotate("]').first.get_attribute('transform')
    assert before!=after and len(records)==1
    assert records[0]['model']=='gpt-6-luna'
    assert records[0]['messages'][0]['content']==(upstream/'src/generated/system-prompt.txt').read_text()
    assert 'HtmlView' in records[0]['messages'][0]['content']
    print('PASS_ORIGINAL_OPENUI_STREAM_AND_SVG_STATE',before,after)
    if evidence:pg.screenshot(path=os.path.join(evidence,'official-openui-interactive.png'),full_page=True)
    pg.goto(demo+'gallery/',wait_until='domcontentloaded')
    pg.get_by_text('Primitives, composed by the model',exact=True).wait_for()
    assert pg.evaluate('HITEL_OFFICIAL_OPENUI_INSPECT().gallery')
    area=pg.locator('#svg')
    area.get_by_role('slider').wait_for()
    before=area.locator('g[transform^="rotate("]').first.get_attribute('transform')
    area.get_by_role('slider').press('ArrowRight')
    assert area.locator('g[transform^="rotate("]').first.get_attribute('transform')!=before
    pg.get_by_role('link',name='A retro arcade game',exact=True).wait_for()
    pg.locator('img[src="'+fixture+'"]').first.wait_for(state='visible',timeout=15000)
    assert photo_requests,'upstream SearchImage did not call Wikipedia'
    assert pg.locator('img[src="'+fixture+'"]').count()>0
    assert not errors,errors
    print('PASS_UNCHANGED_UPSTREAM_GALLERY_AND_SEARCH_IMAGE',len(photo_requests))
    if evidence:pg.screenshot(path=os.path.join(evidence,'official-openui-gallery.png'),full_page=False)
    b.close()
