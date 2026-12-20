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
const env={document,location,scrollTo(){},setTimeout(){},clearTimeout(){},addEventListener:listen,console,
 localStorage:{setItem(k,v){storage[k]=v},getItem(k){return storage[k]}},
 FormData:class{constructor(f){this.f=f.values}get(k){return this.f[k]}getAll(k){return this.f[k]||[]}has(k){return k in this.f}}}
env.window=env
const context=vm.createContext(env)
let count=0
const built=process.argv[2]
if(built)for(const [,s] of fs.readFileSync(built,'utf8').matchAll(/<script>([\s\S]*?)<\/script>/g))vm.runInContext(s,context)
else for(const p of ['../together-qr.js','catalog.js','app.js'])vm.runInContext(read(p),context,{filename:p})
function flush(){if(waiting){waiting=false;handlers.hashchange()}count++}
const view=()=>elements.sheet.open?elements.sheet.innerHTML:elements.screen.innerHTML+elements.nav.innerHTML
function check(s){assert.ok(view().includes(s),hash+' missing '+s)}
function click(...actions){for(const a of actions){
 check('data-a="'+a+'"')
 handlers.click({target:{closest:()=>({dataset:{a}})}});flush()
}}
function send(id,values,index){check('id="'+id+'"');handlers.submit({preventDefault(){},target:{id,values,dataset:{index}}});flush()}
function path(r){location.hash=r;flush()}
function saved(){return JSON.parse(storage['ssai.review.v1'])}
check('나의 AI 상담');check('근처 맛집')
const tutor='https://lyonbegin.github.io/hitel-room/education/intelligent-ui/?ssam=1'
function opens(fn,url=tutor){
 dest=''
 fn()
 assert.equal(dest,url)
 assert.doesNotMatch(view(),/id="(?:request|guestmsg)"/)
}
check('href="'+tutor+'"')
for(const a of ['go:chat','photo'])opens(()=>click(a),a==='photo'?tutor+'&photo=1':tutor)
const homeTasks=[...view().matchAll(/data-a="(task:[0-9]+)"/g)]
assert.equal(homeTasks.length,13)
for(const [,a] of homeTasks)opens(()=>click(a))
click('go:tasks')
for(let i=0;i<24;i++)opens(()=>click('task:'+i))
for(let i=1;i<=12;i++){
 click('cat:'+i)
 opens(()=>click('task:'+(i-1)))
 opens(()=>click('task:'+(i+11)))
}
path('home');opens(()=>send('find',{q:'가상의 직접 요청'}))
send('find',{q:'부산행'});check('부산행 기차')
opens(()=>click('custom'));opens(()=>click('task:3'))
for(const r of ['chat','job/0'])opens(()=>path(r))
for(const r of ['notifications','jobs']){
 path(r);opens(()=>click('go:job/0'));opens(()=>click('go:chat'))
}
click('approve:0');check('미발신')
click('go:ars','try:0');opens(()=>click('route:voice'))
click('try:0','route:menu','openlink','pick:0')
opens(()=>click('begin:new'));opens(()=>click('media:채팅'));opens(()=>click('media:음성'))
click('media:영상')
assert.ok(elements.nav.hidden);check('카메라')
click('handoff','go:consult','go:session/1','join:직접 응대')
check('중지되었습니다');opens(()=>click('go:chat'));click('join:AI 응대','end');check('종료되었습니다')
click('go:consult','go:agents','go:edit/new')
send('agentform',{role:'0',name:'새 상담사',work:'제품 <b>상담',hello:'안녕하세요',docs:'공개 자료',media:['영상'],allow:'안내만'},-1)
check('제품 &lt;b&gt;상담')
click('share:3');check('class="qr"');click('close','go:visual','visible:3','testmenu','pick:3','begin:new','finish','go:consult')
click('go:ars','go:rules','key:4')
send('key',{target:'a3'},4);click('try:0','route:a3','openlink');check('새 상담사')
click('go:ars','channel:1','try:1','route:a1','openlink');opens(()=>click('begin:new'))
click('finish','go:consult','go:settings','go:apps')
click('app:3');opens(()=>click('task:3'))
for(const i of [0,1])handlers.change({target:{dataset:{check:String(i)},checked:true}})
click('bulk:차단','apply:차단','filter:차단');check('네이버 지도');check('Gmail')
assert.deepEqual(saved().permissions,{'0-0':'차단','0-1':'차단'})
path('settings');handlers.change({target:{id:'role',value:1,dataset:{}}});click('go:apps','filter:차단');check('해당하는 앱이 없습니다')
for(let i=0;i<13;i++){path('setting/'+i);check('<details>')}
path('preview/1');opens(()=>click('begin:new'));click('media:자료');check('찾아오는 길')
path('home');click('go:settings','clear','reset');check('나의 AI 상담')
assert.equal(saved().agents.length,3)
console.log('PASS',count,'events; 13 setting groups; state stored only in',Object.keys(storage))
