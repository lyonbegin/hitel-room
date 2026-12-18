import React,{useEffect,useRef,useState} from "react";
import {useThread,useThreadList} from "@openuidev/react-ui";
import {createPortal} from "react-dom";
import "./tutor-v5.css";

export const v5=new URLSearchParams(location.search).get("ssam")==="5";
const source=v5?(window.frameElement as HTMLElement|null)?.dataset:undefined;
let initial=source?.context?.slice(0,240)||"";
export const lessonContext=()=>initial;
const contextKey=(id:string)=>"ssam-context:"+id;
const resumeKey=(label:string)=>"ssam-resume:"+label;
function read(k:string){try{return localStorage.getItem(k)||""}catch{return ""}}
function save(k:string,v:string){try{localStorage.setItem(k,v)}catch{}}
const stopAudio=()=>window.dispatchEvent(new Event("ssam-stop-audio"));

export function TutorHeader(){
  const {threads,selectedThreadId:id,selectThread,switchToNewThread,isLoadingThreads}=useThreadList();
  const {isRunning,cancelMessage}=useThread();
  const [context,setContext]=useState(initial);
  const list=useRef<HTMLDialogElement>(null);
  const restored=useRef(false);
  useEffect(()=>{
    if(restored.current||isLoadingThreads||id||source?.resume!=="true"||!initial)return;
    const saved=source?.thread||read(resumeKey(initial));
    if(!saved||!threads.length)return;
    restored.current=true;
    if(threads.some(t=>t.id===saved))selectThread(saved);
  },[threads,id,isLoadingThreads,selectThread]);
  useEffect(()=>{
    if(id&&parent!==window)parent.postMessage({type:"ssam-thread",id,context},location.origin);
    if(id&&context){save(contextKey(id),context);save(resumeKey(context),id)}
  },[id,context]);
  useEffect(()=>{
    const area=window.visualViewport;
    if(!area)return;
    const resize=()=>document.body.style.setProperty("--visible",area.height+"px");
    resize();area.addEventListener("resize",resize);
    return ()=>area.removeEventListener("resize",resize);
  },[]);
  function leave(){
    stopAudio();
    if(isRunning)cancelMessage();
    if(parent!==window)parent.postMessage("ssam-close",location.origin);
    else location.assign("../ssam-demo/v5/");
  }
  function change(next?:string){
    if(isRunning)return;
    restored.current=true;stopAudio();list.current?.close();
    if(window.frameElement)(window.frameElement as any).ssamQuiz=undefined;
    initial=next?read(contextKey(next)):"";setContext(initial);
    if(next)selectThread(next);else switchToNewThread();
    window.dispatchEvent(new Event("ssam-clear"));
  }
  return createPortal(<header className="v5-head">
    <div><button aria-label="뒤로" onClick={leave}>‹</button><strong>1:1 쌤</strong>
    <button aria-label="새 대화" disabled={isRunning} onClick={()=>change()}>＋</button>
    <button disabled={isRunning} onClick={()=>{stopAudio();list.current?.showModal()}}>목록</button></div>
    {context&&<details><summary>{context}</summary>선택한 학습 범위입니다. 문항 원문은 사진으로 첨부하세요.</details>}
    <dialog ref={list} aria-label="대화 목록"><button onClick={()=>list.current?.close()}>닫기</button>
      {threads.length===0&&<p>저장된 대화가 없습니다.</p>}
      {threads.map(t=><button key={t.id} onClick={()=>change(t.id)}>{t.title||"사진 질문"}</button>)}
    </dialog>
  </header>,document.body);
}

export function useVoice(text:string,setText:(s:string)=>void,report:(s:string)=>void){
  const [mode,setMode]=useState("");
  const current=useRef<any>(null),epoch=useRef(0);
  const release=useRef(()=>{});
  const before=useRef("");
  async function meter(token:number){
    if(!navigator.mediaDevices?.getUserMedia||!window.AudioContext)return;
    let stream:MediaStream|undefined,ctx:AudioContext|undefined,raf=0;
    const clean=()=>{
      cancelAnimationFrame(raf);
      stream?.getTracks().forEach(t=>t.stop());
      if(ctx&&ctx.state!=="closed")void ctx.close();
      document.body.style.removeProperty("--volume");
    };
    try{
      stream=await navigator.mediaDevices.getUserMedia({audio:true});
      if(epoch.current!==token){clean();return}
      release.current=clean;
      ctx=new AudioContext();const analyser=ctx.createAnalyser();analyser.fftSize=512;
      ctx.createMediaStreamSource(stream).connect(analyser);
      const samples=new Uint8Array(analyser.fftSize);
      function paint(){
        if(epoch.current!==token)return;
        analyser.getByteTimeDomainData(samples);
        const rms=Math.sqrt(samples.reduce((s,n)=>s+(n-128)**2,0)/samples.length);
        document.body.style.setProperty("--volume",String(Math.min(1,rms/28)));
        raf=requestAnimationFrame(paint);
      }
      paint();
    }catch{clean()}
  }
  function silence(){release.current();release.current=()=>{}}
  function stop(){
    epoch.current++;silence();
    const r=current.current;current.current=null;
    r?.abort();
    if(v5)window.speechSynthesis?.cancel();
    setMode("");
  }
  useEffect(()=>{
    if(!v5)return;
    window.addEventListener("ssam-stop-audio",stop);
    window.addEventListener("pagehide",stop);
    const hide=()=>{if(document.hidden)stop()};
    document.addEventListener("visibilitychange",hide);
    return ()=>{
      window.removeEventListener("ssam-stop-audio",stop);
      window.removeEventListener("pagehide",stop);
      document.removeEventListener("visibilitychange",hide);
      stop();
    };
  },[]);
  function listen(){
    if(current.current){current.current.stop();return}
    stop();report("");
    const API=(window as any).SpeechRecognition||(window as any).webkitSpeechRecognition;
    if(!API)return report("이 브라우저에서는 음성 인식을 지원하지 않습니다. 글로 입력해 주세요.");
    const token=epoch.current;
    try{
      const r=new API();current.current=r;r.lang="ko-KR";r.interimResults=true;
      before.current=text;const prefix=text.trimEnd();
      r.onresult=(e:any)=>{
        if(epoch.current!==token)return;
        const phrase=Array.from(e.results,(part:any)=>part[0].transcript).join("");
        setText([prefix,phrase].filter(Boolean).join(" "));
      };
      r.onerror=(e:any)=>{
        if(epoch.current!==token)return;
        report(e.error==="not-allowed"?"마이크 권한을 확인해 주세요.":"음성을 확인하지 못했습니다. 입력한 글을 확인해 주세요.");
        stop();
      };
      r.onend=()=>{if(epoch.current===token){epoch.current++;silence();current.current=null;setMode("")}};
      r.onstart=()=>{if(epoch.current===token)void meter(token)};r.start();setMode("listening");
    }catch{stop();report("마이크를 시작하지 못했습니다. 글로 입력해 주세요.")}
  }
  function speak(){
    if(mode==="reading")return stop();
    stop();report("");
    const rows=document.querySelectorAll<HTMLElement>(".openui-agent-thread-message-assistant,.openui-shell-thread-message-assistant,[data-message-role=assistant]");
    const answer=rows[rows.length-1]?.innerText.trim();
    if(!answer||!window.speechSynthesis)return report("읽을 수 있는 답변이 없습니다.");
    const token=epoch.current;
    const voice=new SpeechSynthesisUtterance(answer);voice.lang="ko-KR";
    voice.onend=()=>{if(token===epoch.current)setMode("")};
    voice.onerror=()=>{if(token===epoch.current){setMode("");report("음성 재생을 시작할 수 없습니다.")}};
    setMode("reading");window.speechSynthesis.speak(voice);
  }
  return {mode,listen,speak,stop,cancel:()=>{stop();setText(before.current)}};
}

function loadScript(file:string){
  return new Promise<void>((resolve,reject)=>{
    const tag=document.createElement("script");
    tag.src="../ssam-demo/v5/"+file;
    tag.onload=()=>resolve();tag.onerror=reject;
    document.head.append(tag);
  });
}
let runtime:Promise<void>|undefined;
export function TutorReaction({text,photos,mode,focused,menu,pending}:{
  text:string;photos:number;mode:string;focused:boolean;menu:boolean;pending:boolean
}){
  const {messages,isRunning,threadError,isLoadingMessages,processMessage,setMessages}=useThread();
  const id=useThreadList(s=>s.selectedThreadId);
  const canvas=useRef<HTMLCanvasElement>(null),player=useRef<any>(null);
  const [feedback,setFeedback]=useState(0);
  const last=messages[messages.length-1];
  const welcome=!messages.length&&!isRunning&&!isLoadingMessages&&!initial&&!id;
  useEffect(()=>{
    let disposed=false;
    runtime??=loadScript("character.js").then(()=>loadScript("rive.js")).catch(()=>{});
    runtime.then(()=>{
      if(disposed||!canvas.current)return;
      const init=(window as any).ssamCharacter;
      if(!init){
        canvas.current.hidden=true;
        canvas.current.parentElement!.dataset.fallback="쌤";
        return;
      }
      player.current=init(canvas.current,"../ssam-demo/ssam-assets/");
      player.current.react(Number(canvas.current.closest(".v5-reaction")?.getAttribute("data-state")));
    });
    return ()=>{disposed=true;player.current?.dispose()};
  },[]);
  useEffect(()=>{
    setFeedback(0);
    if(!id||isRunning||threadError||isLoadingMessages)return;
    const receive=(event:Event)=>{
      const d=(event as CustomEvent).detail;
      if(!d||d.threadId!==id||!d.messageId||d.messageId!==last?.id||last?.role!=="assistant")return;
      if(["correct","solved","complete"].includes(d.result))setFeedback(5);
      else if(["incorrect","retry","hint"].includes(d.result))setFeedback(6);
    };
    window.addEventListener("ssam-evaluation",receive);
    return ()=>window.removeEventListener("ssam-evaluation",receive);
  },[id,last?.id,isRunning,threadError,isLoadingMessages]);
  useEffect(()=>{
    if(!feedback)return;
    const timer=setTimeout(()=>setFeedback(0),1900);return()=>clearTimeout(timer);
  },[feedback]);
  const [past,setPast]=useState(false),[paused,setPaused]=useState(false),[finished,setFinished]=useState(false);
  const previous=useRef(false),graded=useRef(""),[mark,setMark]=useState("");
  useEffect(()=>{
    const onScroll=(ev:Event)=>{
      const target=ev.target;
      if(target instanceof HTMLElement&&target.querySelector(".openui-agent-thread-message-user,.openui-shell-thread-message-user"))
        setPast(target.scrollHeight-target.scrollTop-target.clientHeight>80);
    };
    document.addEventListener("scroll",onScroll,true);setPast(false);setMark("");
    return ()=>document.removeEventListener("scroll",onScroll,true);
  },[id]);
  useEffect(()=>{
    setPaused(false);
    if(!text)return;
    const timer=setTimeout(()=>setPaused(true),1400);
    return ()=>clearTimeout(timer);
  },[text]);
  useEffect(()=>{
    const justEnded=previous.current&&!isRunning;previous.current=isRunning;
    if(!justEnded||threadError||last?.role!=="assistant"||!id)return;
    setFinished(true);
    const timer=setTimeout(()=>setFinished(false),750);
    return ()=>{clearTimeout(timer);setFinished(false)};
  },[id,isRunning,threadError,last?.id]);
  const quiz=(window.frameElement as any)?.ssamQuiz;
  function checkAnswer(){
    if(!quiz||!text.trim()||isRunning||isLoadingMessages||mode)return;
    const key=[id,quiz.id,text.trim()].join("|");
    if(graded.current===key)return;
    graded.current=key;
    const right=text.trim()===quiz.answer;
    setFeedback(right?5:6);setMark(right?"정답이에요.":quiz.hint);
    parent.postMessage({type:"ssam-grade",id:quiz.id,answer:text.trim()},location.origin);
  }
  useEffect(()=>{graded.current="";setMark("")},[text]);
  const reaction=mode==="listening"?7:mode==="reading"?3:menu||pending||photos?2:feedback?feedback:text?paused?6:4:focused&&!isRunning?4:
    isRunning?last?.role==="assistant"?3:2:threadError?6:finished?4:welcome?1:0;
  useEffect(()=>{player.current?.react(reaction,menu||photos?1:0,focused||text?1:0)},[reaction,menu,photos,focused,text]);
  const retryAt=useRef(0);
  function retry(){
    if(isRunning||isLoadingMessages||last?.role!=="user")return;
    const now=Date.now();if(now-retryAt.current<1200)return;retryAt.current=now;
    setMessages(messages.slice(0,-1));
    void processMessage({role:"user",content:last.content});
  }
  return <div className={"v5-reaction "+(past?"past ":"")+(mode?"voice":welcome&&!focused&&!text&&!photos&&!menu&&!pending?"greeting":"")} data-state={reaction}>
    <span><canvas ref={canvas} width={300} height={200} aria-label="쌤"/></span>
    {quiz&&!mode&&!isRunning&&<button type="button" disabled={!text.trim()} onClick={checkAnswer}>연습 답 확인</button>}
    <div role="status">{mark}{welcome&&!focused&&!text&&!photos&&!menu&&!pending&&!mode?"무엇이든 물어보세요":mode==="listening"?"듣는 중…":mode==="reading"?"설명을 읽고 있어요":isRunning?
      last?.role==="assistant"?"답변을 작성하고 있어요":"답변을 기다리고 있어요":threadError?
      <>연결과 API 설정을 확인해 주세요. {last?.role==="user"&&<button onClick={retry}>다시 보내기</button>}</>:null}</div>
  </div>;
}
