// Run with node smoke.cjs. Tests app route changes and local form handlers, without network access.
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict')
const read=p=>fs.readFileSync(require('node:path').join(__dirname,p),'utf8')
const handlers={},storage={},elements={}
function element(name){return elements[name]??={innerHTML:'',showModal(){this.open=true},close(){this.open=false},classList:{toggle(){}},elements:{msg:{focus(){}}}}}
let dest=''
const location={assign(url){dest=url},replace(url){dest=url},protocol:'file:',href:'file:///ssai/index.html'}
let hash='',waiting=false
Object.defineProperty(location,'hash',{get:()=>hash,set:s=>{hash='#'+s;waiting=true}})
const listeners={}
const listen=(kind,fn)=>{(listeners[kind]??=[]).push(fn);handlers[kind]=e=>listeners[kind].forEach(f=>f(e))}
const document={addEventListener:listen,getElementById:element,querySelector:element}
const env={document,location,sessionStorage:{setItem(){}},scrollTo(){},setTimeout(){},clearTimeout(){},addEventListener:listen,console,btoa,atob,
 localStorage:{removeItem(k){delete storage[k]},setItem(k,v){storage[k]=v},getItem(k){return storage[k]}},
 FormData:class{constructor(f){this.f=f.values}get(k){return this.f[k]}getAll(k){return this.f[k]||[]}has(k){return k in this.f}}}
env.window=env
const context=vm.createContext(env)
let count=0
const built=process.argv[2]
if(built)for(const [,s] of fs.readFileSync(built,'utf8').matchAll(/<script>([\s\S]*?)<\/script>/g))vm.runInContext(s,context)
else for(const p of ['../together-qr.js','catalog.js','switchboard.js','academy.js','studio.js','desk.js','discover.js','dialogue.js','examples.js','home.js','app.js'])vm.runInContext(read(p),context,{filename:p})
function flush(){if(waiting){waiting=false;handlers.hashchange()}count++}
const view=()=>elements.sheet.open?elements.sheet.innerHTML:elements.screen.innerHTML+elements.nav.innerHTML
function check(s){assert.ok(view().includes(s),hash+' missing '+s)}
function click(...actions){for(const a of actions){
 check('data-a="'+a+'"')
 handlers.click({target:{closest:()=>({dataset:{a}})}});flush()
}}
function mock(kind,value){
 const selector='[data-go],[data-chat],[data-lang],[data-action]'
 const dataset={[kind]:value}
 handlers.click({preventDefault(){},target:{closest:s=>s===selector?{dataset}:null}});flush()
}
function send(id,values,index){check('id="'+id+'"');handlers.submit({preventDefault(){},target:{id,values,dataset:{index,ref:index}}});flush()}
function path(r){location.hash=r;flush()}
function saved(){return JSON.parse(storage['ssai.review.v2'])}
check('AI 크루');check('무엇을 해 드릴까요?');check('인천공항');check('전화 통역');check('media/man.jpg')
const tutor='./chat/?ssam=1'
const C=vm.runInContext('SSAIChat',context)
const catalog=vm.runInContext('TASKS',context)
const discovery=vm.runInContext('Discovery',context)
function opens(fn,expected=tutor){
 dest=''
 fn()
 assert.equal(dest,expected)
}
function arrival(fn,include=''){
 dest=''
 fn()
 assert.ok(dest.startsWith(tutor+'&thread='),dest)
 const id=dest.split('&thread=')[1]
 assert.ok(C.valid(id))
 C.begin(id)
 const messages=()=>JSON.parse(storage['ssai-chat:v2:messages:'+id])
 const first=messages()
 assert.equal(first[0].role,'user')
 assert.ok(first[0].content.includes(include),include+' / '+first[0].content)
 assert.equal(first[1].role,'assistant')
 C.begin(id)
 assert.deepEqual(first,messages())
 return {id,messages,turn:(q,a,v)=>C.turn(id,messages(),q,a,v)}
}
opens(()=>click('go:chat'))
opens(()=>mock('action','photo'),tutor+'&photo=1')
opens(()=>send('find',{q:''}),tutor+'&voice=1')
for(const r of ['chat','job/0'])opens(()=>path(r))
const examples=vm.runInContext('SSAIExamples',context)
assert.equal(examples.length,17)
assert.equal(new Set(examples.flatMap(row=>row[3])).size,102)
for(const i of examples.keys()){
 for(const [j,text] of examples[i][3].entries()){
  path('home')
  const invoke=()=>handlers.click({target:{closest:s=>s==='[data-a]'?{dataset:{a:'h:sample:'+i+'-'+j}}:null}})
  if(i===13)opens(invoke,tutor+'&photo=1')
  else arrival(invoke,text)
 }
}
console.log('PASS 102 unique home prompts')
const scenes={route:'인천공항',ride:'택시',home:'집에',night:'야식',translate:'통역',proxy:'대신 전화',bus:'막차',trip:'산책',apps:'필요한 앱'}
for(const [id,include] of Object.entries(scenes)){
 path('home');arrival(()=>mock('go',id),include)
}
path('home');mock('action','lang');mock('lang','1');check('Incheon Airport');mock('action','lang');mock('lang','0')
for(let i=0;i<24;i++){
 path('tasks');click('cat:'+(i%12+1))
 arrival(()=>click('task:'+i),catalog[i][3])
}
path('home')
const chat=arrival(()=>send('find',{q:'강남점 예약 AI'}),'강남점 예약 AI')
chat.turn('금요일 17시 6명 예약')
chat.turn('동의하고 접수 요청','consent')
assert.equal(saved().records[0].intent,'금요일 17시 6명 예약')
const ar=arrival(()=>send('find',{q:'ARS 목록을 보여줘'}),'ARS')
ar.turn('강남점 전화','open','ars-store')
ar.turn('2번')
assert.ok(ar.messages().at(-1).content.includes('오전 11시'))
const contact=arrival(()=>send('find',{q:'강서구청 대표전화'}),'강서구청')
assert.ok(contact.messages().at(-1).content.includes('02-2600-6114'))
arrival(()=>send('find',{q:'<기타 내용>'}),'<기타 내용>')
const req=arrival(()=>send('find',{q:'강서구에서 오전에 3시간 일할 곳을 찾아줘'}),'3시간')
assert.ok(req.messages()[1].content.includes('5건 일치'))
req.turn('계속 확인','watch')
req.turn('가까운 순','sort','other')
req.turn('3번 업체 문의 문구')
assert.match(req.messages().at(-1).content,/마곡 문구점/)
req.turn('문의','choose','0')
assert.match(saved().hub.tickets[0].choice,/화곡 꽃집/)
req.turn('승인 체험','approve')
assert.equal(saved().hub.tickets[0].status,'체험 완료')
path('home');mock('action','history');mock('chat',req.id);assert.ok(dest.endsWith('&thread='+req.id))
for(const key of ['table','taxi','meal']){
 path('home')
 const sample=arrival(()=>send('find',{q:discovery.recipes[key].prompt}),discovery.recipes[key].prompt)
 sample.turn('선택','choose','0');sample.turn('취소','undo');sample.turn('중단','stop')
 assert.equal(saved().hub.tickets[0].status,'중단')
}
path('home')

const M=vm.runInContext('Switchboard',context)
function installOwnerFixtures(){
 // Existing routing/approval scenarios use four actual owner IDs, not public demo IDs.
 const data=JSON.parse(JSON.stringify(M.seed()).replace(/"(@?)(gang|busan|cover|stock)"/g,'"$1own-$2"'))
 const next={...saved(),...data}
 C.persist(next)
 handlers.storage({key:'ssai.review.v2',newValue:JSON.stringify(next)})
}
path('agents')
assert.equal(saved().agents.length,0)
check('아직 만든 크루가 없어요')
for(const text of ['예시 크루','체험 모드','전체 지식 자료 보기','응대 현황','미연결'])assert.ok(!view().includes(text))
click('d:to:consult')
check('수학 과외 크루 만들기')
assert.ok(!view().includes('예시 크루'))
path('ars')
check('내 크루 만들기')
const legacy=M.seed(),custom=M.advisor('user1','내 가게','매장','포장','포장')
legacy.agents.push(custom)
legacy.lines[0].items[0].children.push(M.item('3','포장','@user1'))
legacy.records.push({agent:'user1',message:'포장 요청'})
const migrated=M.ownerState(legacy)
assert.equal(migrated.agents.length,1)
assert.equal(migrated.agents[0].id,'user1')
assert.equal(migrated.records[0].message,'포장 요청')
assert.equal(M.routes(migrated,custom).length,1)
assert.equal(migrated.lines[1].direct,'')
assert.ok(!migrated.lines.some(l=>M.flatten(l.items).some(m=>['@gang','@cover','@stock','@busan'].includes(m.to))))
assert.equal(JSON.stringify(M.ownerState(migrated)),JSON.stringify(migrated))
console.log('PASS empty My Crew, no demo routes, migrated owner records and nested assignments')
installOwnerFixtures()
click('go:ars')
const cfg=saved()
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
click('d:beginAI:own-cover')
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
path('home');mock('action','setup');click('go:settings','clear','reset');check('AI 크루')
assert.equal(saved().agents.length,0)
installOwnerFixtures()
console.log('PASS',count,'events; 13 setting groups; isolated SSAI history')
const A=vm.runInContext('Academy',context)
path('teach/own-gang')
click('d:demo:own-gang')
check('저녁은 몇 시부터인가요?')
send('st-teach',{source:'오후 5시부터'},'own-gang')
check('value="17:00"')
send('st-rule',{day:'금',at:'17:00',count:'6',action:'승인 요청',threshold:'이상',reply:'접수할까요?'},'own-gang')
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
release('own-gang')
assert.equal(gang().versionNo,2)
path('visit/own-gang')
click('d:beginAI:own-gang')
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
send('st-test',{q:'금요일 17:00 6명 예약',want:'확정',ban:'없음'},'own-gang')
assert.equal(gang().report.ok,false)
path('review/own-gang')
assert.ok(!view().includes('d:publish:own-gang'))
click('d:restore:own-gang:1','d:restoreNow:own-gang:1')
assert.equal(gang().versionNo,2)
assert.equal(gang().draft.rules.length,0)
console.log('PASS consultation education, permissions, isolated versions, handoff and recovery',count,'events')

// Receive -> category -> original Action thread -> exact originating channel.
path('settings');click('clear','reset');path('ars')
click('d:newCrew:mobile')
check('내 휴대전화')
check('수학 과외 크루 만들기')
click('d:crewStart:mobile:0-0')
const ct=saved().hub.tickets[0]
assert.equal(dest,tutor+'&thread='+ct.id)
C.begin(ct.id)
const beforeCrew=saved()
assert.equal(beforeCrew.agents.length,0)
assert.ok(C.crewPrompt(ct.id).includes('수학 과외'))
let cm=C.turn(ct.id,[],'한빛 수학')
cm=C.turn(ct.id,cm,'수업료는 월 30만 원입니다.')
const fields=saved().hub.tickets[0].crew
assert.equal(fields.owner,'한빛 수학')
assert.ok(C.finishCrew(ct.id,{...fields,name:''}).error)
assert.equal(saved().agents.length,0)
const made=C.finishCrew(ct.id,fields)
const doneCrew=saved(),newCrew=doneCrew.agents.at(-1)
assert.equal(made.url,'../?crew='+newCrew.id+'#ars')
assert.equal(newCrew.active,true)
assert.equal(newCrew.listed,false)
assert.equal(M.routes(doneCrew,newCrew).map(l=>l.id).join(','),'mobile')
assert.equal(M.resolve(doneCrew,doneCrew.lines[0],'수학 과외 문의').matches[0].to,'@'+newCrew.id)
assert.equal(M.resolve(doneCrew,doneCrew.lines[0],'택배입니다').rule.to,'answer')
assert.deepEqual(doneCrew.lines.slice(1),beforeCrew.lines.slice(1))
assert.equal(C.finishCrew(ct.id,fields).url,'../#agents')
assert.equal(saved().agents.length,1)
const fresh=C.create(doneCrew,'맞춤 크루',{key:'general',crew:{line:'',kind:'교육'}})
C.persist(doneCrew)
assert.equal(C.crewProposal(fresh.id,JSON.stringify({...fields,name:'한빛 영어',line:'store',created:'fake',reply:'첫인사를 확인하세요.'})),'첫인사를 확인하세요.')
const edited=C.fromStorage().hub.tickets[0].crew
assert.equal(edited.line,'')
assert.equal(edited.created,undefined)
assert.ok(C.finishCrew(fresh.id,edited).url.startsWith('../#agent/'))
assert.equal(M.routes(saved(),saved().agents.at(-1)).length,0)
console.log('PASS crew chat, explicit approval, no duplicate, isolated routing, preserved personal rules and standalone crew')
