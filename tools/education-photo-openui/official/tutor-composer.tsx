import {usePlan} from './plan';
import tutorQuestions from "./tutor-questions.json";
import React, {useEffect, useLayoutEffect, useRef, useState} from "react";
import {useThread, useThreadList, IconButton, GenUIUserMessage, type Message} from "@openuidev/react-ui";
import {ArrowUp, Camera, ImagePlus, Plus, Square, X} from "lucide-react";
import {EFFORTS, getEffort, setEffort} from "./pages-transport";
import "./tutor-composer.css";
// The pinned SDK has its own safe multimodal user-message renderer.
// Its auto-GenUI user-message override handles only strings, so use the
// official multimodal renderer for array content and keep GenUI for text.
import {UserMessageContent} from "../node_modules/@openuidev/react-ui/dist/components/AgentInterface/UserMessageContent.js";
export function TutorUserMessage({message}:{message:Message}){
  if(message.role!=="user"||typeof message.content==="string")return <GenUIUserMessage message={message}/>;
  return <div className="openui-agent-thread-message-user"><div className="openui-agent-thread-message-user__content" data-multiline><UserMessageContent message={message}/></div></div>;
}

type Photo = {name:string; url:string};
const MAX_PHOTOS=3;
const EFFORT_LABELS:Record<string,string>={
  none:"바로 답변",low:"빠르게",medium:"차근차근",high:"자세히",xhigh:"깊이 있게",max:"최대한 자세히"
};
const EFFORT_GUIDE:Record<string,string>={
  none:"짧고 바로 핵심만 답해요. 가장 빨라요.",
  low:"기본 추천 · 필요한 설명을 빠르게 답해요.",
  medium:"풀이 순서를 나눠 차근차근 설명해요.",
  high:"예시와 자세한 풀이를 포함해 답변이 길어질 수 있어요.",
  xhigh:"개념과 풀이를 깊이 있게 설명해 답변 시간이 더 걸려요.",
  max:"가능한 한 자세히 설명해 답변 길이와 시간이 가장 길 수 있어요."
};
function effortLabel(level:string){return EFFORT_LABELS[level]||level}
function failureMessage(error:unknown){
  const message=String((error as {message?:unknown})?.message||error||"");
  if(/network|fetch|connection failed|연결 실패|네트워크|timeout|시간 초과|5\d\d/i.test(message))return "네트워크 연결을 확인해 주세요. 일시적인 오류일 수도 있어요.";
  if(/인증|설정|401|403|api[\s_-]?key|개인 API/i.test(message))return "AI 연결 설정을 확인해 주세요. 연결 정보가 없거나 올바르지 않을 수 있어요.";
  return "AI 응답을 가져오지 못했어요. 잠시 후 다시 시도해 주세요.";
}
async function preparePhoto(file:File):Promise<Photo>{
  if(!file.type.startsWith("image/")&&!/\.(heic|heif|jpg|jpeg|png|webp|gif)$/i.test(file.name))
    throw Error("이미지 파일을 선택해 주세요.");
  const src=URL.createObjectURL(file);
  try{
    const img=new Image(); img.src=src;
    await img.decode();
    const canvas=document.createElement("canvas");
    const ratio=Math.min(1,1920/Math.max(img.naturalWidth,img.naturalHeight));
    canvas.width=Math.max(1,Math.round(img.naturalWidth*ratio));
    canvas.height=Math.max(1,Math.round(img.naturalHeight*ratio));
    const ctx=canvas.getContext("2d");
    if(!ctx)throw Error("사진을 처리할 수 없습니다.");
    ctx.fillStyle="#fff";ctx.fillRect(0,0,canvas.width,canvas.height);
    ctx.drawImage(img,0,0,canvas.width,canvas.height);
    let quality=.86,url=canvas.toDataURL("image/jpeg",quality);
    while(url.length>480000&&quality>.45){quality-=.09;url=canvas.toDataURL("image/jpeg",quality);}
    while(url.length>480000&&Math.max(canvas.width,canvas.height)>800){
      const next=document.createElement("canvas");next.width=Math.round(canvas.width*.82);next.height=Math.round(canvas.height*.82);
      next.getContext("2d")!.drawImage(canvas,0,0,next.width,next.height);
      canvas.width=next.width;canvas.height=next.height;ctx.drawImage(next,0,0);
      url=canvas.toDataURL("image/jpeg",quality);
    }
    if(!url.startsWith("data:image/jpeg;base64,")||url.length>480000)throw Error("사진 크기가 너무 큽니다.");
    return {name:file.name||"문제 사진",url};
  }finally{URL.revokeObjectURL(src);}
}

export function TutorComposer(){return v5?<Lesson/>:<Original/>}
function Original(){
  const processMessage=useThread(s=>s.processMessage);
  const cancelMessage=useThread(s=>s.cancelMessage);
  const running=useThread(s=>s.isRunning);
  const loading=useThread(s=>s.isLoadingMessages);
  const threadId=useThreadList(s=>s.selectedThreadId);
  const [text,setText]=useState("");
  const [photos,setPhotos]=useState<Photo[]>([]);
  const [effort,setLevel]=useState(getEffort);
  const [menu,setMenu]=useState(false);
  const [pending,setPending]=useState(false);
  const [error,setError]=useState("");
  const textarea=useRef<HTMLTextAreaElement>(null);
  const camera=useRef<HTMLInputElement>(null),album=useRef<HTMLInputElement>(null),menuRef=useRef<HTMLDivElement>(null);
  const generation=useRef(0);
  useEffect(()=>{generation.current++;setText("");setPhotos([]);setMenu(false);setError("");setPending(false);},[threadId]);
  useEffect(()=>{
    if(!menu)return;
    const close=(e:PointerEvent)=>{if(!menuRef.current?.contains(e.target as Node))setMenu(false);};
    const escape=(e:KeyboardEvent)=>{if(e.key==="Escape")setMenu(false);};
    document.addEventListener("pointerdown",close);document.addEventListener("keydown",escape);
    return ()=>{document.removeEventListener("pointerdown",close);document.removeEventListener("keydown",escape);};
  },[menu]);
  useLayoutEffect(()=>{if(textarea.current){textarea.current.style.height="0px";textarea.current.style.height=Math.max(32,textarea.current.scrollHeight)+"px";}},[text]);
  async function choose(e:React.ChangeEvent<HTMLInputElement>){
    const files=Array.from(e.target.files||[]);e.target.value="";setMenu(false);
    if(!files.length||running||loading||pending)return;
    const available=MAX_PHOTOS-photos.length;
    if(available<=0){setError("사진은 한 번에 3장까지 첨부할 수 있습니다.");return;}
    const gen=generation.current;
    setPending(true);setError(files.length>available?"사진은 한 번에 3장까지 첨부할 수 있습니다.":"");
    try{
      const result=await Promise.allSettled(files.slice(0,available).map(preparePhoto));
      if(gen!==generation.current)return;
      const ready=result.flatMap(r=>r.status==="fulfilled"?[r.value]:[]);
      setPhotos(old=>[...old,...ready].slice(0,MAX_PHOTOS));
      if(result.some(r=>r.status==="rejected"))setError("읽을 수 없는 사진이 있습니다. JPG 또는 PNG로 다시 선택해 주세요.");
    }finally{if(gen===generation.current)setPending(false);}
  }
  function submit(){
    if(running||loading||pending||(!text.trim()&&!photos.length))return;
    const prompt=text.trim();
    const content=photos.length
      ? [{type:"text" as const,text:prompt||"사진 속 문제를 함께 풀어 주세요."},...photos.map(p=>({type:"binary" as const,mimeType:"image/jpeg",url:p.url,filename:p.name}))]
      : prompt;
    void processMessage({role:"user",content});
    setText("");setPhotos([]);setError("");setMenu(false);
  }
  return <div className="openui-agent-thread-composer hitel-tutor-composer">
    <div className="hitel-tutor-input-frame">
      <div className="hitel-effort">
        <label htmlFor="hitel-reasoning-effort">설명 수준 <strong>{effortLabel(effort)}</strong></label>
        <input id="hitel-reasoning-effort" aria-label="설명 수준" aria-valuetext={effortLabel(effort)} aria-describedby="hitel-effort-guide" type="range" min="0" max={EFFORTS.length-1} step="1" value={EFFORTS.indexOf(effort)}
          onChange={e=>{const level=EFFORTS[Number(e.target.value)];setEffort(level);setLevel(level);}}/>
        <div className="hitel-effort-labels">{EFFORTS.map(l=><button key={l} type="button" className={l===effort?"active":""} aria-pressed={l===effort} title={EFFORT_GUIDE[l]} onClick={()=>{setEffort(l);setLevel(l);}}>{effortLabel(l)}</button>)}</div>
        <p id="hitel-effort-guide" className="hitel-attachment-status">{EFFORT_GUIDE[effort]}</p>
      </div>
      {photos.length>0&&<div className="hitel-photo-previews">{photos.map((p,i)=><div className="hitel-photo-preview" key={p.name+i}><img src={p.url} alt={p.name}/><button type="button" aria-label={p.name+" 삭제"} onClick={()=>setPhotos(old=>old.filter((_,k)=>k!==i))}><X size={15}/></button></div>)}</div>}
      {error&&<p role="alert" className="hitel-attachment-status">{error}</p>}
      {pending&&<p role="status" className="hitel-attachment-status">사진 준비 중…</p>}
      <div className="openui-agent-thread-composer__input-wrapper">
        <textarea ref={textarea} value={text} rows={1} className="openui-agent-thread-composer__input" aria-label="쌤에게 질문" placeholder="쌤에게 질문하세요…"
          onChange={e=>setText(e.target.value)} onKeyDown={e=>{if(e.key==="Enter"&&!e.shiftKey&&!e.nativeEvent.isComposing&&e.nativeEvent.keyCode!==229){e.preventDefault();submit();}}}/>
        <div className="openui-agent-thread-composer__action-bar">
          <div className="hitel-plus-anchor" ref={menuRef}>
            <IconButton size="small" variant="secondary" icon={<Plus size="1.15em"/>} aria-label="사진 첨부" aria-expanded={menu} disabled={running||loading||pending} onClick={()=>setMenu(v=>!v)}/>
            {menu&&<div className="hitel-attachment-menu" role="group" aria-label="사진 첨부 선택">
              <button type="button" onClick={()=>{camera.current?.click();setMenu(false);}}><Camera size={19}/>카메라 촬영</button>
              <button type="button" onClick={()=>{album.current?.click();setMenu(false);}}><ImagePlus size={19}/>사진 앨범</button>
            </div>}
            <input ref={camera} type="file" accept="image/*" capture="environment" data-testid="camera-input" hidden onChange={choose}/>
            <input ref={album} type="file" accept="image/*" multiple data-testid="album-input" hidden onChange={choose}/>
          </div>
          <IconButton onClick={running?cancelMessage:submit} icon={running?<Square size="1em" fill="currentColor"/>:<ArrowUp size="1em"/>} size="small" variant="primary"
            disabled={!running&&(loading||pending||(!text.trim()&&!photos.length))} aria-label={running?"응답 중지":"보내기"} className="openui-agent-thread-composer__submit-button"/>
        </div>
      </div>
    </div>
  </div>;
}

import {createPortal} from "react-dom";
import {Mic,ChevronLeft,Volume2,Check} from "lucide-react";
const params=new URLSearchParams(location.search),v5=params.get("ssam")==="1";
const root="../ssam-demo/",reduce=matchMedia("(prefers-reduced-motion: reduce)").matches;
if(v5){
 document.documentElement.classList.add("lesson5");document.documentElement.lang="ko";document.title="1:1 쌤";
 for(const font of ["noto-sans-kr","roboto"]){let l=document.createElement("link");l.rel="stylesheet";l.href=root+"home-review/"+font+"/index.css";document.head.append(l)}
}
function Buddy({state,small,x,y}:{state:number,small:boolean,x:number,y:number}){
 const canvas=useRef<HTMLCanvasElement>(null),player=useRef<any>(null),[ready,ok]=useState(false);
 useEffect(()=>{
 if(reduce)return;
 let dead=false;
 const load=()=>{const r=(window as any).rive;if(dead||!r)return;
 r.RuntimeLoader.setWasmUrl(root+"ssam-assets/rive.wasm");
 player.current=new r.Rive({canvas:canvas.current,src:root+"ssam-assets/ssam-v5.riv",autoplay:true,stateMachines:"SSAM Reaction",onLoad:()=>{if(!dead){player.current?.resizeDrawingSurfaceToCanvas(3);ok(true)}}})};
 if((window as any).rive)load();else{let script=document.createElement("script");script.src=root+"home-review/rive.js";script.onload=load;document.head.append(script)}
 return ()=>{dead=true;player.current?.cleanup()}
 },[]);
 useEffect(()=>{if(!ready)return;let p=player.current;let i=p.stateMachineInputs("SSAM Reaction")?.find((x:any)=>x.name==="reaction");if(i)i.value=state;
 for(const item of p.stateMachineInputs("SSAM Reaction")||[]){
   if(item.name==="lookX")item.value=x;
   if(item.name==="lookY")item.value=y;
 }
 small&&state===0?p.pause():p.play();if(!small)requestAnimationFrame(()=>player.current?.resizeDrawingSurfaceToCanvas(3))},[state,ready,small,x,y]);
 return <div className="buddy5" data-state={state}><canvas ref={canvas} width="600" height="400" style={{visibility:ready?"visible":"hidden"}} data-loaded={String(ready)}/>{!ready&&<svg viewBox="0 0 60 60"><path fill="#5049a6" d="M9 21Q5 1 24 8Q49 -1 49 17Q67 37 46 42Q29 65 19 45Q-5 42 9 21"/><circle fill="#b6e95e" cx="46" cy="10" r="5"/><path stroke="white" fill="none" strokeWidth="3" d="M22 23v5m14-5v5m-11 6q4 5 9 0"/></svg>}</div>
}
function Lesson(){
  const hub=(window as any).SSAMLearning;
  const [lesson,setLesson]=useState(()=>hub?.context());
  const sent=useRef(false);
 function invalidate(){
   sent.current=false;
   delete (window as any).__ssamAttempt;
   delete (window as any).__ssamOutcome;
 }
  const processMessage=useThread(s=>s.processMessage);
  const cancelMessage=useThread(s=>s.cancelMessage);
  const running=useThread(s=>s.isRunning);
  const loading=useThread(s=>s.isLoadingMessages);
  const threadId=useThreadList(s=>s.selectedThreadId);
  const [text,setText]=useState("");
  const [photos,setPhotos]=useState<Photo[]>([]);
  const [effort,setLevel]=useState(getEffort);
  const [menu,setMenu]=useState(false);
  const [pending,setPending]=useState(false);
  const [error,setError]=useState("");
  const textarea=useRef<HTMLTextAreaElement>(null);
  const camera=useRef<HTMLInputElement>(null),album=useRef<HTMLInputElement>(null),menuRef=useRef<HTMLDivElement>(null);
  const generation=useRef(0);

 const messages=useThread(s=>s.messages),replace=useThread(s=>s.setMessages),failed=useThread(s=>s.threadError);
 const threads=useThreadList(s=>s.threads),select=useThreadList(s=>s.selectThread),fresh=useThreadList(s=>s.switchToNewThread);
 const incoming=[params.get("course"),params.get("unit")].filter(Boolean).join(" · ");
 const [panel,P]=useState(params.has("photo")?"photo":""),[level,L]=useState(getEffort),[context,C]=useState(incoming);
 const [typing,T]=useState(false);
 const [scope,Scope]=useState(params.get("scope")||"");
 const sourceKey="ssam:thread-source:";
 const [quizChoice,Q]=useState<number|null>(null),[quizChecked,QCheck]=useState(false),[quizIndex,QIndex]=useState(0);
 const questionMap=tutorQuestions as Record<string,{course:string;unit:string;question:string;choices:string[];answer:number;explanation:string}>;
 const scopedQuestions=scope.split(",").map(id=>questionMap[id]).filter(Boolean);
 const quiz=scopedQuestions[quizIndex];
 const quizTimer=useRef<number>(0);
 useEffect(()=>()=>clearTimeout(quizTimer.current),[]);
 function checkQuiz(){
   if(!quiz||quizChoice===null)return;
   QCheck(true);signal(quizChoice===quiz.answer?5:6);
   clearTimeout(quizTimer.current);quizTimer.current=window.setTimeout(()=>signal(0),1250);
 }
 useEffect(()=>{
   if(threadId&&context&&messages.length)try{sessionStorage.setItem(sourceKey+threadId,JSON.stringify({context,scope}))}catch{}
 },[threadId,context,scope,messages.length]);
 useEffect(()=>{
   if(!text){T(false);return}
   T(true);const timer=window.setTimeout(()=>T(false),700);
   return ()=>clearTimeout(timer);
 },[text]);

 const [feedback,signal]=useState(0);
 const [voice,V]=useState(""),[focus,F]=useState(false),[past,H]=useState(false);
 const box=useRef<HTMLDivElement>(null),rec=useRef<any>(null),audio=useRef<any>(null),last=useRef<any>(null),meter=useRef<any>(null);

 const plan=usePlan(setError);
 const key="ssam:draft:"+ (threadId||context||"free");
 const welcome=!messages.length&&(!context||!!lesson)&&!loading, speak=voice==="read",hearing=voice==="mic";
 const latest=messages.at(-1),answer=latest?.role==="assistant";
 useEffect(()=>{
   const requested=params.get("thread");
   if(requested){
     try{const saved=JSON.parse(sessionStorage.getItem(sourceKey+requested)||"{}");C(saved.context||incoming);Scope(saved.scope||params.get("scope")||"")}catch{}
     select(requested);
   }
 },[]);
 useEffect(()=>{
   if(!threadId||running||failed||latest?.role!=="assistant")return;
   const user=[...messages].reverse().find(m=>m.role==="user");
   if(!user)return;
   const textOf=(content:any):string=>typeof content==="string"?content:Array.isArray(content)?content.filter(x=>x.type==="text").map(x=>x.text||"").join("\\n"):"";
   const question=textOf(user.content),answerText=textOf(latest.content);
   if(!answerText)return;
   if(lesson&&sent.current){
     const receipt=(window as any).__ssamOutcome;
     sent.current=false;
     if(receipt?.token===lesson.token&&receipt.attempt===(window as any).__ssamAttempt){
       hub.update(lesson,threadId,latest.id,receipt.result);
       invalidate();
     }
   }
   try{
     const storageKey="ssam-learning-events-v1";
     const old=JSON.parse(localStorage.getItem(storageKey)||"[]");
     const id=threadId+":"+latest.id;
     if(old.some((x:any)=>x.id===id))return;
     const event={...(lesson?{teacher:lesson.teacher,courseId:lesson.courseId,optional:lesson.optional,uid:lesson.uid,lessonGroup:lesson.g}:{}),id,type:"dialogue",at:Date.now(),threadId,title:context||"자유 질문",subject:"1:1 쌤",source:"1:1 쌤 대화",question,answer:answerText,scope};
     localStorage.setItem(storageKey,JSON.stringify([event,...old].slice(0,60)));
   }catch{}
 },[threadId,latest?.id,running,failed,context,scope]);

 useEffect(()=>{
   if(!threadId||!latest||running||failed)return;
   let timer:number;
   function confirmed(e:any){
     const d=e.detail;
     if(d?.threadId!==threadId||d.messageId!==latest.id)return;
     const mood=({correct:5,retry:6,hint:4,solved:5,completed:1,missionConfirmed:5} as any)[d.result];
     if(typeof mood!=="number")return;
     signal(mood);clearTimeout(timer);timer=window.setTimeout(()=>signal(0),1250)
   }
   window.addEventListener("ssam:lesson-result",confirmed);
   return ()=>{window.removeEventListener("ssam:lesson-result",confirmed);clearTimeout(timer);signal(0)}
 },[threadId,latest?.id,running,failed]);
 useEffect(()=>{function esc(e:KeyboardEvent){if(e.key==="Escape")P("")}
 document.addEventListener("keydown",esc);return ()=>document.removeEventListener("keydown",esc)},[]);
 function silence(){
 let r=rec.current;rec.current=null;r?.abort();window.speechSynthesis?.cancel();audio.current?.();audio.current=null;document.querySelector<HTMLElement>(".buddy5")?.style.removeProperty("transform");V("")
 }
 useLayoutEffect(()=>{
 let el=document.documentElement,v=visualViewport;
 function size(){el.style.setProperty("--vh5",(v?.height||innerHeight)+"px");el.style.setProperty("--top5",(v?.offsetTop||0)+"px");el.style.setProperty("--foot5",(box.current?.offsetHeight||136)+"px")}
 const obs=new ResizeObserver(size);obs.observe(box.current!);size();v?.addEventListener("resize",size);v?.addEventListener("scroll",size);
 const leave=()=>{invalidate();silence();cancelMessage()};
 const visibility=()=>{if(document.hidden)silence()};document.addEventListener("visibilitychange",visibility);
 const scroll=(e:any)=>{let t=e.target;if(t.classList?.contains("openui-agent-thread-scroll-area"))H(t.scrollHeight-t.scrollTop-t.clientHeight>90)};
 document.addEventListener("scroll",scroll,true);window.addEventListener("pagehide",leave);
 return ()=>{silence();obs.disconnect();v?.removeEventListener("resize",size);v?.removeEventListener("scroll",size);document.removeEventListener("scroll",scroll,true);document.removeEventListener("visibilitychange",visibility);window.removeEventListener("pagehide",leave)}
 },[]);
 useLayoutEffect(()=>{generation.current++;setPending(false);setError("");H(false);
 try{let d=JSON.parse(sessionStorage.getItem(key)||"{}");setText(d.text||"");setPhotos(d.photos||[])}catch{setText("");setPhotos([])}
 },[key]);
 useEffect(()=>{if(!failed)return;invalidate();if(last.current){setText(last.current.text);setPhotos(last.current.photos)}else if(plan.retryText)setText(plan.retryText)},[failed]);
 useEffect(()=>{if(text||photos.length)try{sessionStorage.setItem(key,JSON.stringify({text,photos}))}catch{try{sessionStorage.setItem(key,JSON.stringify({text}))}catch{}}else try{sessionStorage.removeItem(key)}catch{}},[text,photos,key]);
 function stopReply(){
   invalidate();cancelMessage();
   if(last.current){setText(last.current.text);setPhotos(last.current.photos)}
 }
 function change(id?:string){
 invalidate();cancelMessage();QIndex(0);Q(null);QCheck(false);clearTimeout(quizTimer.current);
 if(lesson){setLesson(null);history.replaceState(null,"",location.pathname+"?ssam=1")}
 silence();generation.current++;H(false);last.current=null;P("");C("");Scope("");
 if(id){
   try{const saved=JSON.parse(sessionStorage.getItem(sourceKey+id)||"{}");C(saved.context||"");Scope(saved.scope||"")}catch{}
   history.replaceState(null,"","?ssam=1&thread="+encodeURIComponent(id));select(id);
 }else{fresh();setText("");setPhotos([]);setError("");history.replaceState(null,"",location.pathname+"?ssam=1")}
 }
 function read(){
 silence();if(speak)return;
 let s=Array.from(document.querySelectorAll<HTMLElement>(".openui-shell-thread-message-assistant__content, .openui-agent-thread-message-assistant__content")).at(-1)?.innerText;
 if(!s||!window.speechSynthesis)return setError("이 브라우저에서는 읽어 주기를 사용할 수 없습니다.");
 let u=new SpeechSynthesisUtterance(s);u.lang="ko-KR";const gen=generation.current;u.onstart=()=>{if(gen===generation.current)V("read")};u.onboundary=()=>{if(!reduce&&meter.current&&!rec.current)for(let i of meter.current.children)i.animate([{transform:"scaleY(1)"},{transform:"scaleY("+ (1+Math.random()*4)+")"},{transform:"scaleY(1)"}],260)};
 u.onend=u.onerror=()=>{if(gen===generation.current&&!rec.current)V("")};speechSynthesis.speak(u)
 }
 function listen(){
 silence();setError("");
 let S=(window as any).SpeechRecognition||(window as any).webkitSpeechRecognition;
 if(!S)return setError("음성 인식을 지원하지 않습니다. 키보드 받아쓰기를 이용해 주세요.");
 const r=rec.current=new S(),old=text; r.lang="ko-KR";r.interimResults=true;r.continuous=true;
 r.onstart=async()=>{if(rec.current!==r)return;V("mic");
 try{let stream=await navigator.mediaDevices.getUserMedia({audio:true});let stop=()=>stream.getTracks().forEach(t=>t.stop());if(rec.current!==r)return stop();
 audio.current=stop;let ctx=new AudioContext(),a=ctx.createAnalyser();a.fftSize=64;ctx.createMediaStreamSource(stream).connect(a);let buf=new Uint8Array(32),frame=0;
 function tick(){a.getByteFrequencyData(buf);if(meter.current&&!reduce){meter.current.parentElement.querySelector(".buddy5").style.transform="scale("+(1+Math.max(...buf)/3000)+")"}if(meter.current&&!reduce)[...meter.current.children].forEach((e,i)=>e.style.height=4+buf[i]*.14+"px");frame=requestAnimationFrame(tick)}tick();audio.current=()=>{cancelAnimationFrame(frame);stop();ctx.close()}}catch{}};
 r.onresult=(e:any)=>{if(rec.current===r)setText(old+Array.from(e.results,(x:any)=>x[0].transcript).join(""))};
 r.onerror=()=>{if(rec.current===r){setText(old);setError("마이크 권한과 연결을 확인한 뒤 다시 말씀해 주세요.");silence()}};
 r.onend=()=>{if(rec.current===r)silence()};r.undo=()=>{setText(old);silence()};try{r.start()}catch{silence();setError("마이크를 시작할 수 없습니다.")}
 }
  useLayoutEffect(()=>{if(textarea.current){textarea.current.style.height="0px";textarea.current.style.height=Math.max(32,textarea.current.scrollHeight)+"px";}},[text]);
  async function choose(e:React.ChangeEvent<HTMLInputElement>){
    const files=Array.from(e.target.files||[]);e.target.value="";P("");
    if(!files.length||running||loading||pending)return;
    const available=MAX_PHOTOS-photos.length;
    if(available<=0){setError("사진은 한 번에 3장까지 첨부할 수 있습니다.");return;}
    const gen=generation.current;
    setPending(true);setError(files.length>available?"사진은 한 번에 3장까지 첨부할 수 있습니다.":"");
    try{
      const result=await Promise.allSettled(files.slice(0,available).map(preparePhoto));
      if(gen!==generation.current)return;
      const ready=result.flatMap(r=>r.status==="fulfilled"?[r.value]:[]);
      setPhotos(old=>[...old,...ready].slice(0,MAX_PHOTOS));
      if(result.some(r=>r.status==="rejected"))setError("읽을 수 없는 사진이 있습니다. JPG 또는 PNG로 다시 선택해 주세요.");
    }finally{if(gen===generation.current)setPending(false);}
  }
  function submit(){
    if(hearing||running||loading||pending||(!text.trim()&&!photos.length))return;
    const prompt=text.trim();
    const content=photos.length
      ? [{type:"text" as const,text:prompt||"사진 속 문제를 함께 풀어 주세요."},...photos.map(p=>({type:"binary" as const,mimeType:"image/jpeg",url:p.url,filename:p.name}))]
      : prompt;
    silence();P("");last.current={text,photos};
    if(plan.send&&!photos.length&&!failed){
      if(plan.send(prompt)){setText("");setError("")}
      return
    }
    if(failed&&latest?.role==="user")replace(messages.slice(0,-1));
    const prefix=context&&!messages.length?"[학습 자료: "+context+(scope?"; 문항 범위 "+scope:"")+"] ":"";
    if(prefix&&Array.isArray(content))content[0].text=prefix+content[0].text;
    if(lesson){invalidate();sent.current=true;(window as any).__ssamAttempt=crypto.randomUUID()}
    void processMessage({role:"user",content:typeof content==="string"?prefix+content:content});
    setText("");setPhotos([]);setError("");
 }
 const mood=hearing?7:speak?3:running?(answer?3:2):failed||error?6:pending||panel||photos.length?2:feedback||(text?(typing?4:6):focus?4:welcome?1:0);
 const status=hearing?"듣는 중":speak?"설명을 읽고 있어요":pending?"사진 준비 중…":running?(answer?"답변을 작성하고 있어요":"생각 중…"):"";
 return createPortal(<div className="lesson-ui" data-thread={threadId} data-message={latest?.id}>
 {plan.controls}<header><button aria-label="뒤로" onClick={()=>{silence();invalidate();cancelMessage();if(lesson){location.href=root+"home-review/?browse=1"+lesson.back;return}if(document.referrer.startsWith(location.origin+"/")&&history.length>1)history.back();else location.href=root+"home-review/"}}><ChevronLeft/></button><b>1:1 쌤</b><button aria-label="새 대화" onClick={()=>change()}><Plus size={21}/></button><button aria-label="대화 목록" onClick={()=>P("list")}>목록</button></header>
 {context&&<button className="source5" onClick={()=>P("book")}>{context}　›</button>}
 <div className={"actor5 "+(voice?"sound":welcome&&!failed?"hello":past&&mood===0?"tiny":"mini")}><Buddy small={past&&!voice&&!welcome} state={mood} x={panel||photos.length?1:0} y={focus||text?1:0}/>
 {welcome&&!voice&&!failed&&<h1 style={lesson?{fontSize:18,maxWidth:"85vw",whiteSpace:"normal",lineHeight:1.5,textAlign:"center",wordBreak:"keep-all"}:undefined}>{lesson?lesson.teacher+"쌤 · "+lesson.request:"무엇이든 물어보세요"}</h1>}
 {voice&&<div className="wave5" ref={meter}>{Array.from({length:32},(_,i)=><i key={i}/>)}</div>}</div>
 <div className="foot5" ref={box}>
 <div className="status5" role="status">{status}{answer&&!running&&!hearing&&<button onClick={read}><Volume2 size={16}/>{speak?"중지":"읽어 주기"}</button>}</div>
 {failed&&<div role="alert"><p>{failureMessage(failed)}</p><p>작성한 질문과 사진은 그대로 보관돼요.</p><button onClick={submit}>재시도</button></div>}
 {error&&<div role="alert">{error}</div>}
 <div className="entry5">
 {photos.length>0&&<div className="hitel-photo-previews">{photos.map((p,i)=><div className="hitel-photo-preview" key={i}><img src={p.url} alt={p.name}/><button aria-label={p.name+" 삭제"} onClick={()=>setPhotos(photos.filter((_,k)=>i!==k))}><X size={14}/></button></div>)}</div>}
 <textarea ref={textarea} rows={1} value={text} aria-label="쌤에게 질문" placeholder={welcome?"쌤에게 질문하세요…":"제가 생각한 방법은…"} readOnly={hearing} onFocus={()=>F(true)} onBlur={()=>F(false)} onChange={e=>setText(e.target.value)} onKeyDown={e=>{if(e.key==="Enter"&&!e.shiftKey&&!e.nativeEvent.isComposing&&e.nativeEvent.keyCode!==229){e.preventDefault();submit()}}}/>
 <div className="row5">{hearing?<><button onClick={()=>rec.current?.undo()}>취소</button><button onClick={()=>rec.current?.stop()}>녹음 종료</button></>:<>
 <button className="level5" aria-haspopup="dialog" onClick={()=>{L(effort);P("effort")}}>설명　{effortLabel(effort)}</button>
 <button aria-label="마이크" disabled={running} onClick={listen}><Mic size={21}/></button>
 <button aria-label="사진 첨부" disabled={running||pending} onClick={()=>P("photo")}><Plus size={24}/></button>
 <button className="send5" aria-label={running?"응답 중지":"보내기"} disabled={!running&&(loading||pending||(!text.trim()&&!photos.length))} onClick={running?stopReply:submit}>{running?<Square size={14} fill="currentColor"/>:<ArrowUp size={20}/>}</button></>}</div></div></div>
 <input hidden type="file" ref={camera} accept="image/*" capture="environment" onChange={choose}/><input hidden ref={album} type="file" accept="image/*" multiple onChange={choose}/>
 {panel&&<div className="veil5" onClick={()=>P("")}><section role="dialog" aria-modal="true" aria-labelledby="lesson-panel-title" onClick={e=>e.stopPropagation()}><button className="close5" aria-label="닫기" onClick={()=>P("")}><X size={20}/></button>
 {panel==="effort"?<><h2 id="lesson-panel-title">설명 수준</h2><input aria-label="설명 수준" aria-valuetext={effortLabel(level)} aria-describedby="effort-guide" type="range" min="0" max={EFFORTS.length-1} value={EFFORTS.indexOf(level)} onChange={e=>L(EFFORTS[+e.target.value])}/><div className="steps5">{EFFORTS.map(l=><button key={l} aria-pressed={level===l} title={EFFORT_GUIDE[l]} onClick={()=>L(l)}>{effortLabel(l)}</button>)}</div><p id="effort-guide" role="status">{EFFORT_GUIDE[level]}</p><button className="apply5" onClick={()=>{setEffort(level);setLevel(level);P("")}}>적용</button></>:panel==="photo"?<><h2 id="lesson-panel-title">사진 첨부</h2><button onClick={()=>{camera.current?.click();P("")}}><Camera/>카메라 촬영</button><button onClick={()=>{album.current?.click();P("")}}><ImagePlus/>사진 앨범</button></>:panel==="book"?<><h2 id="lesson-panel-title">수업 자료</h2><p>{context}</p>{scope&&<p>선택 문항 · {scopedQuestions.length}개</p>}
 {quiz&&<div className="quiz5"><p>{quizIndex+1} / {scopedQuestions.length} · {quiz.unit}</p><b>{quiz.question}</b>
 {quiz.choices.map((v,i)=><button key={i} aria-pressed={quizChoice===i} disabled={quizChecked} onClick={()=>Q(i)}>{v}</button>)}
 {quizChecked?<><p role="status">{quizChoice===quiz.answer?"정답이에요. ":"다시 살펴봐요. "}{quiz.explanation}</p>
 <button onClick={()=>{Q(null);QCheck(false);QIndex((quizIndex+1)%scopedQuestions.length)}}>{quizIndex+1<scopedQuestions.length?"다음 문항":"처음부터 다시"}</button></>:
 <button disabled={quizChoice===null} onClick={checkQuiz}>답 확인</button>}</div>}
 <button onClick={()=>P("")}>대화로 돌아가기</button></>:<><h2 id="lesson-panel-title">대화 목록</h2>{!threads.length&&<p>저장된 대화가 없습니다.</p>}{threads.map(t=><button key={t.id} onClick={()=>change(t.id)}>{t.title||"사진 질문"}{t.id===threadId&&<Check size={16}/>}</button>)}</>}
 </section></div>}</div>,document.body)
}
