import React,{useEffect,useRef,useState} from "react"
import {connectionInfo,setTemporaryKey} from "./pages-transport"

// SSAM Reaction inputs, in the order compiled into ssam-v5.riv.
const poses=["idle","welcome","explore","explain","select","celebrate","encourage","ready"]
export function useReaction({threadId,latest,running,failed,loading,voice,panel,pending,photos,feedback,error,focus,text,typing,welcome}:any){
 const [pulse,show]=useState(0)
 const id=latest?.id, assistant=latest?.role==="assistant"
 const previous=useRef({threadId,id,running})
 useEffect(()=>{
   const last=previous.current
   previous.current={threadId,id,running}
   let timer=0
   function flash(value:number){
     clearTimeout(timer)
     show(value)
     timer=window.setTimeout(()=>show(0),1950)
   }
   show(0)
   if(!threadId||!id||!assistant||loading||running||failed)return
   if(last.running||last.id!==id||last.threadId!==threadId){
     const C=(window as any).SSAIChat
     const t=C.find(C.fromStorage(),threadId)
     flash(t?.stopped?6:t?.status==="체험 완료"?5:4)
   }
   function receive(e:Event){
     const d=(e as CustomEvent).detail
     if(!d||d.threadId!==threadId||d.messageId!==id)return
     const value=({correct:5,solved:5,complete:5,missionConfirmed:5,completed:1,incorrect:6,retry:6,hint:4} as Record<string,number>)[d.result]
     if(typeof value==="number")flash(value)
   }
   const events=["ssam:lesson-result","ssam-evaluation","ssai:result"]
   events.forEach(k=>window.addEventListener(k,receive))
   return ()=>{clearTimeout(timer);events.forEach(k=>window.removeEventListener(k,receive))}
 },[threadId,id,assistant,loading,running,failed])
 if(voice==="mic")return 7
 if(voice==="read")return 3
 if(running)return assistant?3:2
 if(error||failed)return 6
 if(pending||panel||photos.length)return 2
 if(feedback||pulse)return feedback||pulse
 if(text)return typing?4:6
 return focus?4:welcome?1:0
}

export function usePlayer(canvas:React.RefObject<HTMLCanvasElement|null>,state:number,root:string,lookX:number,lookY:number){
 const player=useRef<any>(null)
 const [ready,ok]=useState(false)
 useEffect(()=>{
   const el=canvas.current!
   const motion=matchMedia("(prefers-reduced-motion: reduce)")
   let disposed=false, generation=0
   const resize=()=>{if(el.clientWidth&&el.clientHeight)player.current?.resizeDrawingSurfaceToCanvas(3)}
   const observer=new ResizeObserver(resize)
   const visibility=()=>{if(document.hidden)player.current?.pause();else player.current?.play()}
   const refresh=()=>{
     const token=++generation
     observer.disconnect()
     ok(false)
     player.current?.cleanup()
     player.current=null
     if(motion.matches)return
     const load=()=>{
       if(disposed||token!==generation)return
       const r=(window as any).rive
       if(!r)return
       r.RuntimeLoader.setWasmUrl(root+"ssam-assets/rive.wasm")
       player.current=new r.Rive({canvas:el,src:root+"ssam-assets/ssam-v5.riv",autoplay:true,stateMachines:"SSAM Reaction",
         onLoad(){
           if(disposed||token!==generation)return
           const p=player.current
           if(!p?.stateMachineInputs("SSAM Reaction")?.some((i:any)=>i.name==="reaction"))return
           resize();observer.observe(el);ok(true);visibility()
         },
         onLoadError(){if(!disposed&&token===generation)ok(false)}
       })
     }
     if((window as any).rive)load()
     else {
       const script=document.createElement("script")
       script.src=root+"home-review/rive.js";script.onload=load;document.head.append(script)
     }
   }
   refresh()
   motion.addEventListener("change",refresh)
   document.addEventListener("visibilitychange",visibility)
   return ()=>{disposed=true;observer.disconnect();motion.removeEventListener("change",refresh);document.removeEventListener("visibilitychange",visibility);player.current?.cleanup();player.current=null}
 },[root])
 useEffect(()=>{
   if(!ready||!player.current)return
   for(const input of player.current.stateMachineInputs("SSAM Reaction")||[]){
     if(input.name==="reaction"){
       input.value=state
       canvas.current!.dataset.pose=poses[input.value]
     }else if(input.name==="lookX")input.value=lookX
     else if(input.name==="lookY")input.value=lookY
   }
 },[ready,state,lookX,lookY])
 return ready
}

export function Connection(){
 const dialog=useRef<HTMLDialogElement>(null)
 const [info,update]=useState(connectionInfo)
 useEffect(()=>{
   const sync=()=>update(connectionInfo())
   window.addEventListener("ssai:connection",sync)
   window.addEventListener("storage",sync)
   return ()=>{window.removeEventListener("ssai:connection",sync);window.removeEventListener("storage",sync)}
 },[])
 return <><button type="button" className="sa-connect" aria-label="AI 연결 설정" onClick={()=>{update(connectionInfo());dialog.current?.showModal()}}>{info.label}</button>
 <dialog ref={dialog} className="sa-settings" aria-label="AI 연결 설정" onClose={()=>dialog.current?.querySelector("form")?.reset()}>
  <form onSubmit={e=>{
    e.preventDefault()
    const field=e.currentTarget.querySelector("input")!
    if(!field.value.trim())return
    setTemporaryKey(field.value.trim());field.value="";dialog.current?.close()
  }}>
   <strong>AI 연결 설정</strong>
   <p>{info.detail}</p>
   <p>자유 대화와 사진 분석은 OpenAI API를 사용하며 비용이 발생할 수 있어요. 질문과 대화 내용, 첨부 사진은 전송할 때 OpenAI로 전달돼요.</p>
   <label>개인 API 키<input type="password" autoComplete="off" spellCheck={false} required placeholder="이 화면에서만 사용" /></label>
   <small>입력한 키는 저장하지 않아요. 새로고침하거나 채팅을 나가면 사라져요. 기존 연결 정보는 변경되지 않아요.</small>
   {info.temporary&&<button type="button" onClick={()=>setTemporaryKey("")}>임시 키 해제</button>}
   <div><button type="button" onClick={()=>dialog.current?.close()}>닫기</button><button type="submit">이번 대화에 적용</button></div>
  </form>
 </dialog></>
}
