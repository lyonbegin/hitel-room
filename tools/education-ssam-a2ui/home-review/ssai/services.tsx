/** SSAI extensions for the original OpenUI thread. No second composer or chat view. */
import React, {useLayoutEffect, useState} from 'react'
import {createPortal} from 'react-dom'
import {useThread, useThreadList} from '@openuidev/react-ui'
import './services.css'
import {canSend} from './pages-transport'

const {SSAIChat:C, Discovery:D} = window as any
const requested=new URLSearchParams(location.search).get('thread')
if(requested) C.begin(requested)

export function useServices(showError:(msg:string)=>void){
 const messages=useThread(s=>s.messages), replace=useThread(s=>s.setMessages)
 const id=useThreadList(s=>s.selectedThreadId)
 const busy=useThread(s=>s.isRunning||s.isLoadingMessages)
 function send(text:string,action='',value=''){
  if(busy)return true
  try{
   if(!id&&!messages.length&&text){
    const s=C.fromStorage()
    if(s&&(D.pathFor(text)!=='general'||C.phone(text)||/상담사|ARS|병원|강서구청/i.test(text))){
     const t=C.create(s,text)
     C.persist(s)
     location.replace('?ssam=1&thread='+t.id)
     return true
    }
   }
   if(!id)return false
   if(canSend()&&C.find(C.fromStorage(),id)?.crew)return false
   const next=C.turn(id,messages,text,action,value)
   if(!next)return false
   replace(next)
   return true
  }catch{showError('기기 저장 공간을 확인해 주세요. 대화를 저장하지 못했어요.');return true}
 }
 return send
}

function CrewPlan({t,s}:{t:any,s:any}){
 const c=t.crew, line=s.lines.find((l:any)=>l.id===c.line)
 const [error,setError]=useState('')
 const [progress,setProgress]=useState(false)
 if(c.created)return <section className="ssai-services"><div className="sa-options">
  <a href={'../#agent/'+c.created}>내 크루 관리</a><a href="../#ars">받기</a>
 </div></section>
 function finish(e:React.FormEvent<HTMLFormElement>){
  e.preventDefault()
  if(progress)return
  const fields=Object.fromEntries(new FormData(e.currentTarget))
  setProgress(true)
  try{
   const result=C.finishCrew(t.id,fields,(e.nativeEvent as SubmitEvent).submitter?.getAttribute('value')!=='alone')
   if(result.url){location.replace(result.url);return}
   setError(result.error)
  }catch{setError('기기 저장 공간을 확인하고 다시 시도해 주세요.')}
  setProgress(false)
 }
 return <section className="ssai-services" aria-label="크루 설정">
  <div className="sa-context"><strong>내 크루 만들기</strong>{line?' · '+line.name+'에 연결':''}
   <small>{canSend()?'액션 대화로 설정을 조정하세요.':'기기 내 단계별 입력 · 아래에서 직접 수정할 수 있어요.'}</small>
  </div>
  <details className="crew-plan" open={!!c.facts}>
   <summary>{c.name} 설정 확인</summary>
   <form onSubmit={finish}>
    <label>크루 이름<input name="name" required maxLength={32} defaultValue={c.name}/></label>
    <label>가게 또는 담당자<input name="owner" maxLength={64} defaultValue={c.owner}/></label>
    <label>담당 문의<textarea name="work" required maxLength={300} defaultValue={c.work}/></label>
    <label>연결 키워드 · 쉼표로 구분<input name="keywords" required maxLength={180} defaultValue={c.keywords}/></label>
    <label>고객에게 할 첫인사<textarea name="hello" required maxLength={400} defaultValue={c.hello}/></label>
    <label>고객에게 공개할 안내 내용<textarea name="facts" maxLength={900} defaultValue={c.facts}/></label>
    <small>이 기기에서 수신을 시험합니다. 접수는 담당자 승인 후 처리하고, 홈에는 공개하지 않아요.</small>
    {line?.mode==='direct'&&<small>연결하면 바로 연결 대신 용건과 번호로 크루를 선택합니다. 기존 크루도 유지됩니다.</small>}
    {error&&<span role="alert">{error}</span>}
    <div className="sa-options">
     {(!c.line||line)&&<button className="sa-primary" disabled={progress} type="submit">{line?'크루 만들고 받기에 연결':'내 크루 만들기'}</button>}
     {c.line&&<button type="submit" disabled={progress} value="alone">연결 없이 만들기</button>}
    </div>
   </form>
  </details>
  <div className="sa-options"><a href={c.line?'../#ars':'../#consult'}>{c.line?'연결하지 않고 받기로':'크루 목록으로'}</a></div>
 </section>
}

export function Services({send}:{send:ReturnType<typeof useServices>}){
 const threadId=useThreadList(s=>s.selectedThreadId)
 const messages=useThread(s=>s.messages), busy=useThread(s=>s.isRunning||s.isLoadingMessages)
 const [host,setHost]=useState<Element|null>(null)
 const id=messages.at(-1)?.id
 useLayoutEffect(()=>{
  if(!threadId||!messages.length||busy)return
  history.replaceState(null,'','?ssam=1&thread='+encodeURIComponent(threadId))
  const root=document.getElementById('root')!
  // A portal to a stable tail keeps service controls below newly appended turns.
  const tail=document.createElement('div')
  tail.className='ssai-tail'
  function locate(){
   const list=root.querySelector('.openui-agent-thread-messages')||root.querySelector('.openui-agent-thread-scroll-area')
   if(list&&list.lastElementChild!==tail)list.append(tail)
   if(list)setHost(tail)
  }
  locate()
  const observer=new MutationObserver(locate)
  observer.observe(root,{subtree:true,childList:true})
  return ()=>{observer.disconnect();tail.remove()}
 },[threadId,id,busy])
 useLayoutEffect(()=>{
  if(!host||busy)return
  // Keep the current question and the start of a long result together on mobile.
  let raf=requestAnimationFrame(()=>{
   const scroll=host.closest('.openui-agent-thread-scroll-area')
   const question=scroll?.querySelectorAll('.openui-agent-thread-message-user,.openui-shell-thread-message-user')
   const last=question?.[question.length-1]
   if(scroll&&last&&host.querySelector('.ssai-services')){
    const reveal=()=>{if(last.isConnected)scroll.scrollTop+=last.getBoundingClientRect().top-scroll.getBoundingClientRect().top-12}
    reveal()
    raf=requestAnimationFrame(reveal)
   }
  })
  return ()=>cancelAnimationFrame(raf)
 },[host,id,busy])
 if(!threadId||busy||!host?.isConnected||!messages.length)return null
 const s=C.fromStorage(), t=C.find(s,threadId)
 if(!t)return null
 if(t.crew)return createPortal(<CrewPlan key={threadId+id} t={t} s={s}/>,host)
 const target=C.byId(s,t.target),r=D.recipes[t.key],work=t.key==='work'
 const finished=t.stopped||t.status==='체험 완료'
 const results=!['call','general'].includes(t.key)&&!C.missing(t)
 const button=(label:string,action:string,arg='',style='')=>
  <button type="button" className={style} key={action+arg} onClick={()=>send(label,action,arg)}>{label}</button>
 const external=(text:string,url:string)=><a href={url} target="_blank" rel="noopener noreferrer">{text} ↗</a>
 const record=s.records.find((r:any)=>r.id===t.record)
 const number=C.phone(t.phone||'')
 const query=encodeURIComponent(t.text)
 const task=!['call','general'].includes(t.key)
 const progressLabel=t.stopped?'중단됨':finished?'체험 완료':t.choice?'승인 확인':results?'결과 준비됨':'조건 확인 중'
 const progressSteps=[
  {label:'요청 이해',done:true},
  {label:results?'비교·연결 완료':'조건 확인',done:results},
  {label:t.stopped?'요청 중단':finished?'후속 처리 완료':'선택·후속 질문',done:finished}
 ]
 return createPortal(<section className="ssai-services" aria-label="대화 속 서비스">
  {task&&<div className="sa-progress" aria-label="업무 진행 상태">
   <div className="sa-progress-head"><strong>한 대화에서 진행</strong><span>{progressLabel}</span></div>
   <ol>{progressSteps.map((step,i)=>{
    const current=!step.done&&(i===1||i===2&&results)
    return <li key={step.label} className={step.done?'sa-done':current?'sa-current':''}>
     <i aria-hidden="true">{step.done?'✓':i+1}</i><span>{step.label}</span>
    </li>})}</ol>
   <small>기기 안 예시 데이터 · 실제 외부 조회와 실행은 하지 않아요</small>
  </div>}
  {t.status==='승인 대기'?<div className="sa-options">{button('선택 취소','undo')}{button('승인 체험','approve','','sa-primary')}</div>:
   !finished&&results?<div>
    <div className="sa-sources"><b>비교 예시</b> {t.sources.join(' · ')}</div>
    {t.key!=='table'&&<div className="sa-options">
     {button(work?'시급 높은 순':'낮은 금액순','sort','price',t.sort==='other'?'':'sa-on')}
     {button(work||t.key==='rent'?'가까운 순':'빠른 순','sort','other',t.sort==='other'?'sa-on':'')}
    </div>}
    <div className="sa-list">{D.results(t).rows.map((x:any,i:number)=>
     <button type="button" key={x.name} onClick={()=>send(x.name+' '+r.action,'choose',String(i))}>
      <span><b>{x.name}</b><small>{x.desc}</small>{work&&<small>{x.from.join(' · ')}</small>}</span>
      <span><b>{D.money(x.price)}</b><small>{r.action} ›</small></span>
     </button>)}</div>
    <div className="sa-options">{work&&button(t.watch?'계속 확인 해제':'이 조건 계속 확인','watch')}{work&&button('3번 업체 문의 문구')}{button('요청 중단','stop')}</div>
   </div>:null}
  {t.directory&&<div className="sa-list">{C.contacts(s,t.directory).map((x:any)=>
   <button key={x.id} onClick={()=>send(x.name,'open',x.id)}><span><b>{x.name}</b><small>{x.phone||x.detail}</small></span><span>›</span></button>)}</div>}
  {target?.type==='ars'&&<div className="sa-options">{C.ars(s,t).map((x:any)=>button(x.key+'번 '+x.title,'menu',x.id))}</div>}
  {record&&<div className="sa-sources">상담 접수 · {record.mode}</div>}
  {target&&<div className="sa-context"><strong>{target.name}</strong><small>{target.detail}</small></div>}
  <div className="sa-options">
   {target?.type==='ai'&&t.advisorRequest&&!target.offline&&button('동의하고 접수 요청','consent','','sa-primary')}
   {number&&<a className="sa-primary" href={'tel:'+number}>전화 걸기 · {t.phone}</a>}
   {target?.url&&external('공식 안내',target.url)}
   {target&&button(s.hub.pinned.includes(target.id)?'즐겨찾기 해제':'즐겨찾기','pin')}
   {t.key==='general'&&!t.target&&!t.directory&&!t.legacy&&<>
    {external('웹에서 보기','https://search.naver.com/search.naver?query='+query)}
    {external('지도에서 보기','https://map.naver.com/p/search/'+query)}
   </>}
  </div>

 </section>,host)
}
