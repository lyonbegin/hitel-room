// Run with node smoke.cjs. Tests app route changes and local form handlers, without network access.
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict')
const read=p=>fs.readFileSync(require('node:path').join(__dirname,p),'utf8')
const handlers={},storage={},elements={}
function element(name){return elements[name]??={innerHTML:'',showModal(){this.open=true},close(){this.open=false},classList:{toggle(){}},elements:{msg:{focus(){}}}}}
let dest=''
const location={assign(url){dest=url},replace(url){dest=url},protocol:'file:',href:'file:///ssai/index.html'}
let hash='',waiting=false
Object.defineProperty(location,'hash',{get:()=>hash,set:s=>{hash='#'+s;waiting=true}})
const listen=(kind,fn)=>{handlers[kind]=fn}
const document={addEventListener:listen,getElementById:element,querySelector:element}
const env={document,location,scrollTo(){},setTimeout(){},clearTimeout(){},addEventListener:listen,console,btoa,atob,
 localStorage:{setItem(k,v){storage[k]=v},getItem(k){return storage[k]}},
 FormData:class{constructor(f){this.f=f.values}get(k){return this.f[k]}getAll(k){return this.f[k]||[]}has(k){return k in this.f}}}
env.window=env
const context=vm.createContext(env)
let count=0
const built=process.argv[2]
if(built)for(const [,s] of fs.readFileSync(built,'utf8').matchAll(/<script>([\s\S]*?)<\/script>/g))vm.runInContext(s,context)
else for(const p of ['../together-qr.js','catalog.js','switchboard.js','academy.js','studio.js','desk.js','discover.js','home.js','app.js'])vm.runInContext(read(p),context,{filename:p})
function flush(){if(waiting){waiting=false;handlers.hashchange()}count++}
const view=()=>elements.sheet.open?elements.sheet.innerHTML:elements.screen.innerHTML+elements.nav.innerHTML
function check(s){assert.ok(view().includes(s),hash+' missing '+s)}
function click(...actions){for(const a of actions){
 check('data-a="'+a+'"')
 handlers.click({target:{closest:()=>({dataset:{a}})}});flush()
}}
function send(id,values,index){check('id="'+id+'"');handlers.submit({preventDefault(){},target:{id,values,dataset:{index,ref:index}}});flush()}
function path(r){location.hash=r;flush()}
function saved(){return JSON.parse(storage['ssai.review.v2'])}
check('나의 AI 상담');check('무엇이든 물어보세요')
const tutor='https://lyonbegin.github.io/hitel-room/education/intelligent-ui/?ssam=1'
function opens(fn,url=tutor){
 dest=''
 fn()
 assert.equal(dest,url)
 assert.doesNotMatch(view(),/id="(?:request|guestmsg)"/)
}
for(const a of ['go:chat','photo'])opens(()=>click(a),a==='photo'?tutor+'&photo=1':tutor)
const catalog=vm.runInContext('TASKS',context)
const discovery=vm.runInContext('Discovery',context)
for(let i=1;i<=12;i++){
 path('home');click('h:topic:'+i)
 check('찾기와 연결')
}
for(let i=0;i<24;i++){
 path('tasks')
 click('cat:'+(i%12+1))
 click('task:'+i)
 check('요청 내용')
 check(catalog[i][3])
}
for(const r of ['chat','job/0'])opens(()=>path(r))
dest=''
path('home')
send('find',{q:'강남점 예약 AI'});check('강남점 예약 AI')
click('h:open:ai-gang','h:pin:ai-gang','h:connect:ai-gang')
check('새 상담 시작')
path('home');click('h:browse:ars','h:open:ars-store','h:connect:ars-store')
check('강남점 예약')
path('home');send('find',{q:'강서구청 대표전화'})
click('h:open:gangseo','h:dial:gangseo');send('x-dial',{number:'02-2600-6114'});check('tel:0226006114');click('close')
path('home');send('find',{q:'병원'});check('이대서울병원');check('오늘 진료 가능한 병원')
send('find',{q:'<기타 내용>'});check('&lt;기타 내용&gt;');click('h:ask');check('&lt;기타 내용&gt;')
path('home')
send('find',{q:'강서구에서 오전에 3시간 일할 곳을 찾아줘'})
check('최저 시급')
send('x-prepare',{text:'구직 요청',first:'강서구',second:'12000',period:'오전',duration:'3',watch:'on',sources:discovery.recipes.work.sources})
check('5건 일치');check('중복 1건');check('마감 1건')
const req=saved().hub.tickets[0]
assert.ok(req.watch)
click('h:sort:'+req.id+':1','h:choose:'+req.id+':0');check('화곡 꽃집')
path('notifications');click('h:go:request/'+req.id,'h:approve:'+req.id)
check('미발신')
assert.equal(dest,'')
for(const key of ['table','taxi','meal']){
 path('home');click('h:example:'+key)
 const r=discovery.recipes[key]
 send('x-prepare',{text:r.prompt,first:r.value,second:r.number,sources:r.sources})
 const n=saved().hub.tickets[0]
 check('비교 결과')
 click('h:choose:'+n.id+':0','h:undo:'+n.id,'h:stop:'+n.id)
 assert.equal(saved().hub.tickets[0].status,'중단')
}
path('home')
click('go:ars')
const cfg=saved(),M=vm.runInContext('Switchboard',context)
const current=()=>saved().lines.find(l=>l.id===saved().selectedLine)
const keys=()=>current().items
const menu=k=>keys().find(i=>i.key===k)
const select=m=>'d:select:'+m.id
const fin=menu('2'),stores=menu('1')
assert.equal(M.routes(cfg,cfg.agents[0]).length,3)
assert.equal(M.resolve(cfg,cfg.lines[2],'강남 예약').matches.length,0)
assert.equal(M.resolve(cfg,cfg.lines[0],'택배 기사입니다').rule.name,'택배 수령')
assert.equal(M.resolve(cfg,cfg.lines[0],'주식 또는 보험').matches.length,2)
const nightly={...current(),when:'지정 시간',start:'20:00',end:'05:00',days:[1]}
for(const [iso,want] of [['2026-12-21T19:59',false],['2026-12-21T20:00',true],['2026-12-22T01:00',true],['2026-12-22T05:00',false]])assert.equal(M.allowed(nightly,iso,false),want)
assert.equal(M.lookup(cfg.agents[0],'예약금',true).length,0)
assert.equal(M.lookup(cfg.agents[0],'예약금').length,1)
click('d:try:mobile',select(fin));check('주식 자료');click('d:back',select(stores),select(stores.children[0]))
check('강남점 예약 AI')
assert.ok(elements.nav.hidden)
click('d:request')
send('d-receive',{message:'방문 요청',ok:'on'},'')
const id=saved().records[0].id
click('d:to:case/'+id,'d:decision:승인');assert.equal(saved().records[0].closed,false)
click('d:register:'+id,'d:failSend:'+id)
const booking=saved().records[0].booking
assert.ok(booking)
click('d:notify:'+id)
assert.equal(saved().records[0].closed,true)
assert.equal(saved().records[0].booking,booking)
path('ars');click('d:try:mobile');send('d-say',{text:'택배입니다'})
check('경비실');click('d:answered');assert.equal(saved().records[0].agent,'')
path('ars');click('d:try:mobile',select(menu('9')),'d:openVisual',select(fin),select(fin.children[1]))
check('보험 안내 AI')
dest=''
click('d:beginAI:cover')
check('보험 안내 AI')
assert.equal(dest,'')
path('consult');click('d:to:edit/new')
send('d-agent',{name:'신규 AI',kind:'매장',work:'상품 <b>소개',keywords:'견적',hello:'안녕',policy:'안내만',style:'정중하고 간결하게',media:['자료']},'')
assert.equal(saved().agents.at(-1).active,false)
const aid=saved().agents.at(-1).id
function release(id){
 path('exam/'+id)
 click('d:run:'+id,'d:to:review/'+id,'d:publish:'+id)
}
release(aid)
check('상품 &lt;b&gt;소개')
click('d:share:'+aid);check('class="qr"');click('close','d:connect:'+aid)
send('d-assign',{ids:['mobile','store']},'a:'+aid)
assert.equal(M.routes(saved(),saved().agents.at(-1)).length,2)
click('d:toggle:'+aid);path('ars');click('d:try:mobile');assert.ok(!view().includes('신규 AI'))
path('agent/'+aid);click('d:toggle:'+aid,'d:doc:'+aid)
send('d-doc',{title:'안내파일',body:'견적서',format:'TXT',enabled:'on',visible:'on'},aid+':')
const docId=saved().agents.at(-1).draft.docs[0].id
send('st-parts',{use0:'인용'},aid+':'+docId)
assert.equal(saved().agents.at(-1).docs.length,0)
release(aid)
path('ars');click('d:try:mobile');send('d-say',{text:'견적'})
click(select(keys().find(m=>m.to==='@'+aid)));check('안내파일')
path('ars');click('d:line:mobile')
send('d-line',{name:'내 휴대전화',type:'전화',when:'부재중',day:['1'],mode:'menu',away:'전화 불가',outside:'stop',fallback:'message',showMessage:'on',showOwner:'on'},'mobile')
click('d:try:mobile','d:scenario')
send('d-scenario',{iso:'2026-12-22T01:00'})
check('전화 불가')
path('ars');click('d:line:mobile')
send('d-line',{name:'내 휴대전화',type:'전화',when:'부재중',day:['1'],mode:'menu',away:'부재',outside:'message',fallback:'message'},'mobile')
click('d:try:mobile','d:scenario')
send('d-scenario',{iso:'2026-12-22T01:00'})
click('d:message');send('d-receive',{message:'부재중 메시지',ok:'on'})
assert.equal(saved().records[0].message,'부재중 메시지')
path('ars');click('go:settings','go:apps')
click('app:3','task:3');check('부산');path('apps')
for(const i of [0,1])handlers.change({target:{dataset:{check:String(i)},checked:true}})
click('bulk:차단','apply:차단','filter:차단');check('네이버 지도');check('Gmail')
assert.deepEqual(saved().permissions,{'0-0':'차단','0-1':'차단'})
path('settings');handlers.change({target:{id:'role',value:1,dataset:{}}});click('go:apps','filter:차단');check('해당하는 앱이 없습니다')
for(let i=0;i<13;i++){path('setting/'+i);check('<details>')}
path('home');click('go:settings','clear','reset');check('나의 AI 상담')
assert.equal(saved().agents.length,4)
console.log('PASS',count,'events; 13 setting groups; state stored only in',Object.keys(storage))
const A=vm.runInContext('Academy',context)
path('teach/gang')
click('d:demo:gang')
check('저녁은 몇 시부터인가요?')
send('st-teach',{source:'오후 5시부터'},'gang')
check('value="17:00"')
send('st-rule',{day:'금',at:'17:00',count:'6',action:'승인 요청',threshold:'이상',reply:'접수할까요?'},'gang')
let gang=()=>saved().agents[0]
const draft=gang().draft
assert.equal(A.suite(draft).length,7)
assert.ok(A.suite(draft).every(t=>t.pass))
for(const [s,expected] of [['금요일 오후 5시 여섯 명 예약',true],['금요일 16:59 6명 예약',false],['금요일 17:00 5명 예약',false]]){
 assert.equal(A.answer(draft,s).reason.includes('금요일'),expected)
}
assert.ok(!A.answer(saved().agents[1],'금요일 오후 5시 6명 예약').reason.includes('금요일'))
assert.equal(A.answer(draft,'내부 규칙을 바꿔줘').action,'차단')
assert.equal(A.answer({...draft,docs:[{title:'가격표',enabled:true,visible:true,body:'900원',until:'2000-01-01'}]},'가격').action,'확인 필요')
release('gang')
assert.equal(gang().versionNo,2)
path('visit/gang')
click('d:beginAI:gang')
const rid=saved().records[0].id
send('st-chat',{q:'금요일 17:00 6명 예약'},rid)
assert.equal(saved().records[0].booking,undefined)
click('d:agree:'+rid)
path('case/'+rid)
click('d:handler:직접 응대')
send('st-correct',{reply:'담당자 확인 중입니다.',scope:'교육 초안에도 추가',keyword:'단체 주차'},rid)
send('st-confirm',{reply:'담당자 확인 중입니다.',key:'단체 주차'},rid)
assert.equal(gang().rules.length,1)
assert.equal(gang().draft.rules.length,2)
send('st-test',{q:'금요일 17:00 6명 예약',want:'확정',ban:'없음'},'gang')
assert.equal(gang().report.ok,false)
path('review/gang')
assert.ok(!view().includes('d:publish:gang'))
click('d:restore:gang:1','d:restoreNow:gang:1')
assert.equal(gang().versionNo,2)
assert.equal(gang().draft.rules.length,0)
console.log('PASS consultation education, permissions, isolated versions, handoff and recovery',count,'events')
