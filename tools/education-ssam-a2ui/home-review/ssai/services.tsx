/** SSAI extensions for the original OpenUI thread. No second composer or chat view. */
import React, {useLayoutEffect, useState} from 'react'
import {createPortal} from 'react-dom'
import {useThread, useThreadList} from '@openuidev/react-ui'
import './services.css'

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
   const next=C.turn(id,messages,text,action,value)
   if(!next)return false
   replace(next)
   return true
  }catch{showError('기기 저장 공간을 확인해 주세요. 대화를 저장하지 못했어요.');return true}
 }
 return send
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
