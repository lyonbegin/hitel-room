import React,{useState,useEffect,useLayoutEffect} from 'react';
import {createPortal} from 'react-dom';
import {useThread,useThreadList} from '@openuidev/react-ui';
import {connected} from './pages-transport';
import './plan.css';

const read=(id:string)=>{try{return JSON.parse(localStorage.getItem('ssam:plan:'+id)||'null')}catch{return null}};
let library:Promise<any[]>|undefined;
function catalog(){
 return library??=new Promise((resolve,reject)=>{
  const tag=document.createElement('script');
  tag.src='../ssam-demo/home-review/library.js';
  tag.onload=()=>resolve((window as any).SSAMLibrary.c);
  tag.onerror=()=>{library=undefined;reject(Error('강좌 목록을 불러오지 못했어요. 새로고침해 주세요.'))};
  document.head.append(tag)
 })
}
function rank(plan:any,rows:any[]){
 const grade=plan.grade?.match(/([초중고])([1-6])/),level=grade?.[1]+'등';
 const tokens=(plan.title+' '+(plan.topic||'')+' '+(plan.detail||'')).split(/[^가-힣a-zA-Z0-9]+/).filter(x=>x.length>1);
 const priority=plan.goal==='문제집'?'교재완성':plan.goal;
 const pool=rows.filter(r=>!plan.subject||r[5]===plan.subject);
 const exact=pool.filter(r=>!grade||r[2]===level&&(!r[3]||r[3]===+grade[2])||r[2]==='공통·미지정');
 const score=(r:any[])=>{
  const [id,title,l,g,t,s,goals,kind,f]=r;
  return (l===level?14:0)+(grade&&g===+grade[2]?15:0)+(goals.includes(priority)?28:0)+(title.includes(priority)?8:0)
   +tokens.reduce((v,x)=>v+(title.includes(x)||f.includes(x)?15:title.includes(x.slice(0,2))?4:0),0)
   +(/중간|기말|모의고사|기출/.test(title)&&/내신|수능/.test(plan.goal)?5:0)
   +(!grade&&l==='공통·미지정'?4:0)
 };
 const result=(exact.length?exact:pool).map(r=>({id:r[0],name:r[1].replace('공통·미지정 ',''),subject:r[5],focus:r[8],score:score(r),match:!!exact.length})).sort((a,b)=>b.score-a.score);
 const used=new Set(),diverse=result.filter(c=>{const key=c.subject+c.focus;if(used.has(key))return false;used.add(key);return true});
 const ordered=[...diverse,...result.filter(c=>!diverse.includes(c))],i=(plan.page*3)%Math.max(1,ordered.length);
 return [...ordered.slice(i),...ordered.slice(0,i)].slice(0,Math.min(3,ordered.length))
}
function revise(p:any,text:string,rows:any[]){
 const subject=[...new Set<string>(rows.map(r=>r[5]))].sort((a,b)=>b.length-a.length).find(x=>text.includes(x));
 const minutes=Number(text.match(/(\d+)\s*분/)?.[1]||0);
 const quantity=Number(text.match(/(\d+)\s*(문제|개|문항)/)?.[1]||0);
 const g=text.match(/(초|중|고)(?:등학교|학교|등)?\s*([1-6])/);
 const goal=['내신','수능','선행','심화','기초','복습','문제집','개념'].find(x=>text.includes(x));
 if(subject&&subject!==p.subject){p.subject=subject;p.title=subject+' 수업';p.units=[];p.topic=''}
 if(g&&(g[1]==="초"||+g[2]<=3)){if(g[1]+g[2]!==p.grade){p.units=[];p.topic=""}p.grade=g[1]+g[2]}
 if(goal)p.goal=goal==='기초'?'개념':goal;
 if(minutes>0&&minutes<=180)p.minutes=minutes;
 if(quantity>0&&quantity<=100)p.quantity=quantity;
 p.detail=text.slice(0,300);
 p.page=/다른|새로운|다시 추천/.test(text)?p.page+1:0;p.stage='explore';p.choice='';
 return p
}
const context=(p:any)=>[p.grade,p.subject,p.goal,p.minutes+'분씩',p.quantity&&p.quantity+'문제씩'].filter(Boolean).join(' · ');
function localTurn(messages:any[],text:string,answer:string){
 return [...messages,{id:crypto.randomUUID(),role:'user',content:text},
  {id:crypto.randomUUID(),role:'assistant',content:'root = Col([answer])\nanswer = Text('+JSON.stringify(answer)+')'}]
}
export function usePlan(error:(s:string)=>void){
 const id=useThreadList(s=>s.selectedThreadId);
 const messages=useThread(s=>s.messages),setMessages=useThread(s=>s.setMessages),process=useThread(s=>s.processMessage);
 const busy=useThread(s=>s.isLoadingMessages||s.isRunning);
 const [rows,setRows]=useState<any[]>([]),[host,setHost]=useState<HTMLElement|null>(null);
 const stored=id&&read(id),plan=stored&&stored.id===id?stored:null,last=messages.at(-1)?.id;
 useEffect(()=>{
  if(!plan)return;
  let alive=true;
  catalog().then(data=>{if(alive)setRows(data)}).catch(e=>error(e.message));
  return ()=>{alive=false}
 },[id]);
 function send(text:string,action='',value=''){
  if(!id||!plan||plan.id!==id)return false;
  if(!rows.length||busy){error('수업을 준비하고 있어요. 잠시 후 다시 시도해 주세요.');return false}
  let p={...plan},answer='';
  if(action==='choose'){
   if(p.stage!=='explore')return false;
   const picked=rank(p,rows).find(c=>c.id===value);
   if(!picked)return false;
   if(p.subject!==picked.subject){p.subject=picked.subject;p.units=[]}
   p.choice=value;p.stage='review';p.name=picked.name;
   answer=p.name+' 수업을 골랐어요. '+context(p)+' 조건으로 시작할까요?'
  }else if(action==='confirm'){
   if(!p.choice||p.stage!=='review'||!p.options?.some((c:any)=>c.id===p.choice)||!rows.some(r=>r[0]===p.choice&&r[5]===p.subject))return false;
   p.stage='confirmed';answer='선택한 수업을 나의 수업에 연결할게요.'
  }else{
   if(action!=='first')revise(p,text,rows);
   if(action==='more'){p.page=plan.page+1;p.detail=plan.detail}
   if(action==='reset'){p.page=0;p.subject='';p.grade=plan.grade;p.goal='전체 강좌';p.title='새 수업';p.units=[];p.topic='';p.detail='';p.quantity=0;p.minutes=20}
   const options=rank(p,rows);
   p.options=options;
   answer=(!p.subject?'어떤 과목을 공부할까요? ':!p.grade?'몇 학년인지 알려주시면 수업을 더 좁힐 수 있어요. ':'')+
    (options[0]?.match===false?'같은 학년의 강좌가 없어 다른 학년 예시를 가져왔어요. ': '')+
    (action==='more'?'다른 강좌를 골라 봤어요. ':action==='reset'?'새로 시작할게요. ':'')+
    '아래에서 강좌를 고르거나 원하는 단원과 하루 공부 시간을 알려 주세요.';
  }
  try{
   p.lastRequest=text;
   localStorage.setItem('ssam:plan:'+id,JSON.stringify(p));
   history.replaceState(null,'','?ssam=1&thread='+encodeURIComponent(id));
   if(action==='confirm')sessionStorage.setItem('ssam:enroll:'+id,p.choice)
  }catch{error('대화를 저장할 공간이 부족해요.');return false}
  if(connected()&&!['choose','confirm'].includes(action)){
   void process({role:'user',content:text});
  }else{
   const next=localTurn(messages,text,answer);setMessages(next);
   localStorage.setItem('oiu:v2:messages:'+id,JSON.stringify(next))
  }
  if(action==='confirm')location.assign('../ssam-demo/home-review/?browse=1&plan='+encodeURIComponent(id)+'#my-class');
  return true
 }
 useEffect(()=>{
  if(!plan||busy||!rows.length||!id||messages.length||plan.options)return;
  const key='ssam:start:'+id;
  if(sessionStorage.getItem(key)==='1'){sessionStorage.removeItem(key);send(plan.request,'first')}
 },[id,busy,rows,messages.length]);
 useLayoutEffect(()=>{
  if(!plan||!id||!messages.length||busy)return;
  history.replaceState(null,'','?ssam=1&thread='+encodeURIComponent(id));
  const root=document.getElementById('root')!,tail=document.createElement('div');
  tail.className='plan-tail';
  function locate(){
    const list=root.querySelector('.openui-agent-thread-messages')||root.querySelector('.openui-agent-thread-scroll-area');
    if(list&&list.lastElementChild!==tail)list.append(tail);
    if(list)setHost(tail)
  }
  locate();const observer=new MutationObserver(locate);observer.observe(root,{subtree:true,childList:true});
  return ()=>{observer.disconnect();tail.remove()}
 },[id,last,busy,!!plan]);
 useLayoutEffect(()=>{
  if(!host?.isConnected||busy||!plan)return;
  const frame=requestAnimationFrame(()=>{
    const sc=host.closest('.openui-agent-thread-scroll-area'),q=sc?.querySelectorAll('.openui-agent-thread-message-user,.openui-shell-thread-message-user');
    const el=q?.[q.length-1];if(el&&sc)sc.scrollTop+=el.getBoundingClientRect().top-sc.getBoundingClientRect().top-16
  });
  return ()=>cancelAnimationFrame(frame)
 },[host,busy,last]);
 if(!plan)return {send:null,controls:null,retryText:""};
 const button=(label:string,a:string,value='',utterance=label)=><button type="button" key={a+value+label} onClick={()=>send(utterance,a,value)}>{label}</button>;
 const controls=host?.isConnected&&!busy&&messages.length&&rows.length?createPortal(
 <section className="plan-tools" aria-label="수업 선택">
   <small>{connected()?'맞춤 수업':'교과 목록에서 추천 · AI 미연결'}</small>
   <strong>{context(plan)}</strong>
   {plan.stage==='review'?<>
    <b>{plan.name}</b>
    <p>{plan.units?.length?plan.units.join(' · '):'핵심 개념 확인 · 대표 문제 연습 · 오답 복습'}</p>
    <div className="plan-final">{button('이 수업으로 확정','confirm')}</div>
   </>:plan.stage==='confirmed'?<a href="../ssam-demo/home-review/?browse=1#my-class">나의 수업 보기</a>:
   <div className="plan-list">{plan.options?.map((x:any)=>button(x.name,'choose',x.id,x.name+' 수업으로 할래요.'))}</div>}
   <div className="plan-actions">
    {!plan.subject&&['수학','국어','영어','과학','역사'].map(x=>button(x,'refine'))}
    {button(plan.minutes===15?'30분씩으로 변경':'15분씩으로 변경','time','','하루 '+(plan.minutes===15?30:15)+'분으로 바꿔 주세요.')}
    {button('기초부터','base','','기초 개념부터 공부할래요.')}
    {button('다른 강좌','more','','다른 강좌를 추천해 주세요.')}
    {button('새로 정하기','reset','','처음부터 새 수업을 정할래요.')}
   </div>
 </section>,host):null;
 return {send,controls,retryText:plan.lastRequest||plan.request}
}
