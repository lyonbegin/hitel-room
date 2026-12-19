/* Executes the integrated mission screen/handler code with a deterministic calendar and
 * DOM/storage doubles. The 1:1 tutor return record is simulated, not an AI call. */
const assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path'),vm=require('node:vm'),{randomUUID}=require('node:crypto');
const source=fs.readFileSync(path.join(__dirname,'home-review','mission-journey.js'),'utf8');
const subs=['수학','영어','국어','과학'],ids=['c0743','c1001','c1002','c1003'];
const info=Object.fromEntries(ids.map((id,i)=>[id,{id,title:subs[i]+' 쌤',subject:subs[i],focus:'기본',book:'교재',weeks:['개념','응용','복습','시험']} ]));
const esc=x=>String(x).replace(/[&<>"']/g,c=>'&#'+c.charCodeAt(0)+';');
const local=new Map(),session=new Map(), key='ssam-weekly-mission-3';
const kv=m=>({getItem:k=>m.get(k)||null,setItem:(k,v)=>m.set(k,String(v)),removeItem:k=>m.delete(k)});
class Monday extends Date{constructor(...a){super(...(a.length?a:['2026-12-14T03:00:00Z']))}static now(){return +new Monday()}}
const url=new URL('https://test.invalid/home/?browse=1#missions');let launchURL='',handlers={},docHandlers={};
const location={get href(){return url.href},get hash(){return url.hash},set hash(v){url.hash=v},assign(v){launchURL=v}};
const root={innerHTML:'',hidden:true,querySelector:()=>null,addEventListener:(t,f)=>handlers[t]=f},nav={inert:true,setAttribute(){},removeAttribute(){}};
const doc={body:{classList:{add(){},remove(){}}},querySelector:s=>s==='nav .fallback'?{outerHTML:'<svg></svg>'}:s==='nav .tutor'?{href:'https://test.invalid/intelligent-ui/?ssam=1'}:nav,querySelectorAll:()=>[],addEventListener:(t,f)=>docHandlers[t]=f};
const C={courseInfo:id=>info[id],myCourses:()=>[],missionPicks:()=>ids,missionCover:()=>'<svg></svg>',ensureMine:()=>true,dailyPlan:()=>[{id:'day-1',date:'2026-12-14',topic:'개념',quantity:5,done:false}],updateDay(){},startMissionPick(){},openById(){}};
const inputs={'wm-text':{value:'매일 공부할게요'},'wm-money':{value:'20000'}};
const cx=vm.createContext({window:null,document:doc,location,URL,Date:Monday,Intl,crypto:{randomUUID},console,sessionStorage:kv(session),localStorage:kv(local),navigator:{},esc,
 $:id=>id==='section-view'?root:id==='myclass'?{hidden:true}:inputs[id]||null,SSAMCourseCatalog:C,SSAMLibrary:{c:ids.map((id,i)=>[id,'','중등',2,'',subs[i]])},enrolled:()=>[],data:[],readStore:(k,d)=>local.has(k)?JSON.parse(local.get(k)):d,writeStore:(k,v)=>local.set(k,JSON.stringify(v)),
 currentMobileRoute:()=>location.hash.startsWith('#missions')?'missions':'home',goMobileRoute(){},scrollTo(){},addEventListener(){},matchMedia:()=>({matches:true})});
cx.window=cx;vm.runInContext(source,cx);docHandlers.DOMContentLoaded();
const html=()=>root.innerHTML;
const state=()=>JSON.parse(local.get(key));
async function click(wm,val=''){const prev=location.hash;await handlers.click({target:{closest:()=>({dataset:{wm,val:String(val)}})}});if(prev!==location.hash)cx.drawMissionRoute()}
const title=t=>assert(html().includes('<h1>'+t+'</h1>'),t);
(async()=>{
 title('용돈미션');assert(html().includes('미션으로 공부할 쌤'));
 await click('toggle-plan',ids[0]);await click('toggle-plan',ids[1]);await click('level',3);await click('money',20000);await click('to-letter');title('용돈 조르기');
 await click('request');title('초대장 공유');assert(html().includes('#missions/invite/'));assert.equal(state().state,'pending');
 await click('go','invite');await click('respond');await click('level',2);await click('accept');title('조건 협의');await click('agree');title('응원 약속');assert.equal(state().state,'active');assert.equal(state().people[0].amount,20000);
 await click('go','home');assert(html().includes('오늘 과제 2개 남았어요'));
 await click('study','c0743-0');title('오늘의 공부');assert(html().includes('1:1 쌤과 이어서 공부하기'));assert(!html().includes('예시 학습 완료 기록'));
 await click('tutor-start','c0743-0');const entry=JSON.parse(session.get('ssam-week-tutor-v1'));assert.equal(entry.key,'c0743-0');assert(launchURL.includes('mission='+entry.attempt));
 // Only a matching tutor completion record enables the review request.
 session.set('ssam-week-tutor-v1-result',JSON.stringify({attempt:entry.attempt,threadId:'test'}));cx.drawMissionRoute();assert(html().includes('학습 결과 확인 요청'));
 await click('verify-study','c0743-0');assert(state().issue.key==='c0743-0');await click('go','family');await click('go','review');await click('resolve');assert(state().done['c0743-0']);
 cx.SSAMMissionJourney.completeStudy(ids[1]);assert(state().done['c1001-0']);assert.equal(cx.SSAMMissionJourney.linkedTasks(ids[1])[0].done,true);
 for(let i=1;i<=25;i++){await click('go','cases');await click('example',i);assert(html().includes('예시 '+i+' ·'),String(i));await click('exit');title('용돈미션')}
 await click('go','cases');await click('example',17);await click('pay',0);title('용돈 보내기');await click('sent');title('용돈 내역');await click('receive',0);title('용돈 수령');await click('exit');
 assert.equal(state().people[0].amount,20000);assert(state().done['c0743-0']);
 console.log('PASS_MISSION_INTEGRATION: setup, counteroffer, weekly activation, 1:1 tutor return/review, together study link and 25 isolated example states');
})().catch(e=>{console.error(e);process.exitCode=1});
