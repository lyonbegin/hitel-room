# 앱 없이 게임 화면을 띄워 찍는다: view.py 날수 장면들 [다시쓰기]
import sys,json,os
from playwright.sync_api import sync_playwright
days=int(sys.argv[1]);shots=sys.argv[2].split(',');SV=f'/tmp/w/bake/save{days}.json';W=int(os.environ.get('VW','393'))
INIT="""window.__sv=%s;window.Ssam={load:()=>window.__sv||'',save:t=>{window.__out=t},ready:()=>{},ask:(id,s,q,o)=>{const n=JSON.parse(o).length;setTimeout(()=>G9answer(id,Math.floor(Math.random()*n),5,''),1)},hearts:()=>{},open:()=>{},spend:()=>true,heart:()=>{},share:()=>{},meet:()=>{},cur:()=>{},pick:()=>{},lost:t=>console.error('LOST',t),halt:()=>{}};"""
kinds=[11,0,1,35,12,24,48,13,72,2,3,4,5,6,7,8]
w=dict(hearts=300,villages=[dict(id='a',name='쎈 공통수학1'),dict(id='b',name='개념원리'),dict(id='c',name='블랙라벨'),dict(id='d',name='우리 학교 족보')],mons=[dict(id=f'm{i}',trait=i%4,kind=k,village='abcd'[i%4],key=f'k{i}') for i,k in enumerate(kinds)],lands=[dict(id=f'l{i}',village='abcd'[i%4]) for i in range(12)])
URL='file:///home/claude/ssam/android/ssam/app/src/main/assets/village/index.html'
with sync_playwright() as p:
    b=p.chromium.launch(args=['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist','--allow-file-access-from-files'])
    def page(sv):
        g=b.new_page(viewport={'width':W,'height':851},device_scale_factor=2);g.set_default_timeout(280000);g.on('pageerror',lambda e:print('ERR',(e.stack or str(e))[:500]));g.on('console',lambda m:m.type in('error','warning') and 'ReadPixels' not in m.text and print(m.type,m.text[:900]));g.add_init_script(INIT%json.dumps(sv));g.goto(URL,wait_until='commit');g.wait_for_function('window.G9&&window.sim',timeout=120000);return g
    if not os.path.exists(SV) or len(sys.argv)>3:
        g=page('');g.evaluate("""([w,d])=>{G9.hide(1);G9.sync(JSON.stringify(w));const s=sim,e=s.day+d;let k=0;while(s.day<e&&k++<4e5){while(s.Q.length){const x=s.Q.shift();let i=0;if(x.v)x.v.forEach((v,k)=>{if(v>x.v[i])i=k});if(Math.random()<.25)i=Math.floor(Math.random()*x.o.length);x.ok({i,p:x.o.map((_,k)=>k==i?1:0)})}s.tick(1);if(Math.floor(s.clock)%60==0)G9.books()}G9.save()}""",[w,days]);open(SV,'w').write(g.evaluate('window.__out'));g.close();print('저장본',os.path.getsize(SV)//1024)
    g=page(open(SV).read());g.evaluate("w=>G9.sync(JSON.stringify(w))",w)
    H=os.environ.get('HOUR')
    if H:g.evaluate("h=>{G9.hide(1);const s=sim;let k=0;while(Math.floor(s.clock/60)!=h&&k++<3e3){while(s.Q.length){const x=s.Q.shift();x.ok({i:0,p:x.o.map((_,k)=>k?0:1)})}s.tick(1)}G9.save()}",int(H));sv=g.evaluate('window.__out');g.close();g=page(sv);g.evaluate("w=>G9.sync(JSON.stringify(w))",w)
    for s in shots:
        if s=='all':g.evaluate("""()=>G9.screen('all',JSON.stringify([{id:'a',name:'쎈 공통수학1',sub:'3/8',steps:4,done:false,wait:false,size:9},{id:'b',name:'개념원리',sub:'오늘 끝',steps:2,done:true,wait:false,size:9},{id:'c',name:'블랙라벨',sub:'0/5',steps:-1,done:false,wait:false,size:9},{id:'d',name:'우리 학교 족보',sub:'1/4',steps:1,done:false,wait:true,size:9}]),40)""")
        elif s[0]=='m':g.evaluate("([i,k])=>{G9.screen('full',null,30);G9.at(i);const c=G9.S().c.filter(c=>c.n>0&&S_v(c)==i)[k]||G9.S().c.find(c=>c.n>0);G9.view&&G9.view(c)}".replace('S_v(c)==i','1'),[s[1],int(s[2:] or 0)])
        else:g.evaluate("([i,h])=>{G9.screen('full',null,30);G9.at(i);window.__h=h;if(h)G9.time?.(h)}",[s[1],.75 if s[0]=='n' else 0])
        g.wait_for_timeout(int(os.environ.get('WAIT','9000')));g.screenshot(path=f'/tmp/w/bake/g_{s}.png',timeout=240000);print('찍음',s,flush=True)
