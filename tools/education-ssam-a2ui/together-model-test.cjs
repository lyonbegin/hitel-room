/* Execute the actual Together event handlers in isolated, deterministic DOM-like state.
 * This complements browser QA; it verifies state/HTML generation, not layout or visual rendering. */
const assert=require('node:assert/strict'),fs=require('node:fs'),vm=require('node:vm'),path=require('node:path'),{randomUUID}=require('node:crypto');
const source=fs.readFileSync(path.join(__dirname,'home-review','together.js'),'utf8');
const subs=['수학','영어','국어','과학','사회','역사'],ids=['c0743','c1001','c1002','c1003','c1004','c1005'];
const info=Object.fromEntries(ids.map((id,i)=>[id,{id,title:subs[i]+' 쌤 · 개념 집중',subject:subs[i],focus:'핵심 개념',book:'교재 '+i,weeks:['개념','응용','복습','시험']} ]));
const esc=x=>String(x).replace(/[&<>"']/g,c=>'&#'+c.charCodeAt(0)+';');
const local=new Map(),session=new Map();
let missionCalls=[],dailyCalls=[],learnt=0;
function boot(url='https://test.invalid/home/?browse=1#together',stored=local,sess=session){
 const handlers={},root={innerHTML:'',hidden:true},inputs={},nav={inert:true,setAttribute(){},removeAttribute(){}};
 const location=new URL(url),body={classList:{add(){},remove(){}}};
 const doc={body,querySelector(s){return s==='nav .fallback'?{outerHTML:'<svg class="fallback"></svg>'}:nav},querySelectorAll(){return []},addEventListener(t,fn){(handlers[t]??=[]).push(fn)}};
 const kv=m=>({getItem:k=>m.get(k)||null,setItem:(k,v)=>m.set(k,String(v)),removeItem:k=>m.delete(k)});
 const C={myCourses:()=>[],courseInfo:id=>info[id],missionPicks:()=>ids.slice(0,4),missionCover:()=>'<svg></svg>',ensureMine(){},dailyPlan:()=>[{id:'today',date:new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Seoul'}).format(new Date())}],updateDay(id,d,v){dailyCalls.push([id,d,v])}};
 const cx=vm.createContext({window:null,document:doc,location,URL,crypto:{randomUUID},structuredClone,Date,Intl,console,setInterval:()=>0,clearInterval(){},setTimeout,clearTimeout,
   navigator:{clipboard:{writeText:async()=>{}}},sessionStorage:kv(sess),localStorage:kv(stored),scrollTo(){},profile:null,esc,$:id=>id==='section-view'?root:id==='myclass'?{hidden:true}:id==='sheet'?{addEventListener(){}}:inputs[id]??(inputs[id]={value:'',focus(){}}),
   SSAMLibrary:{c:ids.slice(1).map((id,i)=>[id,'','중등',2,'',subs[i+1]])},SSAMCourseCatalog:C,SSAMMissionJourney:{completeStudy:id=>missionCalls.push(id),openCourse:(...args)=>missionCalls.push(args)},
   readStore:(k,d)=>stored.has(k)?JSON.parse(stored.get(k)):d,writeStore:(k,v)=>stored.set(k,JSON.stringify(v)),enrolled:()=>[],saveCourses(){},markLearningActivity(){learnt++},
   currentMobileRoute:()=>location.hash.startsWith('#together')?'together':'home',goMobileRoute:r=>{location.hash=r},
   StudyQR:class{addData(){}make(){this.modules=[[true,false],[false,true]]}},data:[]});
 cx.window=cx;vm.runInContext(source,cx);cx.drawGroupRoute();
 async function click(a,v=''){
   const old=location.hash;await handlers.click[0]({target:{closest:()=>({dataset:{tg:a,v:String(v)}})}});
   if(location.hash!==old)cx.drawGroupRoute();
 }
 function submit(id,value){inputs[id==='tg-search-form'?'tg-query':'tg-entry']={value,focus(){}};const before=location.hash;handlers.submit[0]({target:{id},preventDefault(){}});if(location.hash!==before)cx.drawGroupRoute()}
 function change(value){handlers.change[0]({target:{id:'tg-sort',value}})}
 return {click,submit,change,html:()=>root.innerHTML,location,draw:()=>cx.drawGroupRoute()};
}
(async()=>{
 const a=boot(),click=a.click,html=a.html;
 assert(html().includes('수강료는 <em>함께</em> 나누고'));assert(html().includes('방 찾기'));assert(html().includes('내 공부방'));
 a.change('price');let prices=[...html().matchAll(/class="tg-rate"><small>5명일 때<\/small> <b>([\d,]+)원/g)].map(m=>+m[1].replace(/,/g,''));assert.deepEqual(prices,[...prices].sort((a,b)=>a-b));
 await click('filter','한 자리');assert.equal((html().match(/4\/5명/g)||[]).length,2);assert(!html().includes('3/5명'));
 await click('go','search');a.submit('tg-search-form','영어');assert(html().includes('검색 결과 1개'));assert(html().includes('영어 쌤'));
 await click('clear-search');await click('go','books');await click('filter','교과서');assert(html().includes('교과서'));assert(!html().includes('수능특강 ·'));
 await click('go','list');assert(html().includes('아직 참여한 공부방이 없어요'));
 await click('go','code');a.submit('tg-code-form','WRONG');assert(html().includes('초대 코드를 확인해 주세요.'));
 await click('fill-code');a.submit('tg-code-form','SSAM25');assert(html().includes('4/5명'));assert(html().includes('12,500원'));assert(html().includes('2,500원'));
 await click('join');assert(html().includes('오늘의 공부'));assert.equal(Object.keys(JSON.parse(local.get('ssam-study-rooms-2'))).length,1);
 await click('go','invite');assert(html().includes('SSAM25'));
 await click('go','room');await click('go','chat'); // Existing chat is still a route with a real form.
 assert(html().includes('공부방 메시지'));await click('go','room');assert(html().includes('용돈미션 연결'));
 await click('go','home');await click('go','choose');await click('pick','c0743');await click('mode','0');await click('period','7');await click('go','detail');assert(html().includes('7일 동안 모집해요.'));assert(html().includes('50,000원'));assert(html().includes('10,000원'));
 await click('join');await click('go','invite');
 const link=[...html().matchAll(/aria-label="초대 링크" value="([^"]+)"/g)][0][1].replace(/&#38;/g,'&');assert(link.endsWith('~7'));
 const visitor=boot(link,new Map(),new Map());assert(visitor.html().includes('7일 동안 모집해요.'));assert(visitor.html().includes('나를 포함한 인원'));
 await click('add');await click('go','study');for(let i=0;i<3;i++){await click('check',i);await click('check-confirm',i)}
 assert(html().includes('오늘 공부 완료'));assert.equal(learnt,3);assert(missionCalls.includes('c0743'));assert(dailyCalls.some(x=>x[0]==='c0743'&&x[2].done));assert(html().includes('intelligent-ui/'));
 await click('go','room');await click('go','manage');await click('expire');assert(html().includes('15,000원'));await click('pay');assert(html().includes('정산 완료'));
 const persisted=JSON.parse(local.get('ssam-study-rooms-2'));assert.equal(Object.keys(persisted).length,2);assert(Object.values(persisted).find(x=>x.course==='c0743').paid);
 const active=session.get('ssam-study-room-active-v2');const reload=boot('https://test.invalid/home/?browse=1#together/room');assert(reload.html().includes('수학 쌤'));assert.equal(session.get('ssam-study-room-active-v2'),active);
 await click('go','cases');for(const [prefix,n] of [['A',20],['B',35]])for(let i=1;i<=n;i++){await click('example',prefix+i);assert(html().includes(prefix+i+' · '),prefix+i);await click('go','cases')}
 await click('example','A17');assert(html().includes('6,667원'));await click('go','cases');await click('example','A13');assert(!html().includes('data-tg="pay"'));
 console.log('PASS_TOGETHER_MODEL: search, sort, filters, code, profile-safe offers, room creation, 7-day link, learning sync, settlement, reload, 55 legacy states');
})().catch(e=>{console.error(e);process.exitCode=1});
