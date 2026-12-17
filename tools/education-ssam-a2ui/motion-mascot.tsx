"use client";
import {useEffect,useRef,useState} from "react";
import type {Rive,StateMachineInput} from "@rive-app/canvas";
const base="/hitel-room/education/ssam-demo/ssam-assets/";
const labels=[
 ["천천히 살펴보세요.","필요한 공부를 골라 보세요."],
 ["반가워요!","오늘도 새로운 공부를 시작해 볼까요?"],
 ["이 과목은 어떨까요?","나에게 맞는 쌤을 함께 찾아봐요."],
 ["이렇게 공부해 볼까요?","커리큘럼과 교재를 차근차근 확인해 보세요."],
 ["좋은 선택이에요!","선택하신 교재와 함께 준비할게요."],
 ["나만의 쌤이 생겼어요!","새로운 교육과정을 저장했습니다."],
 ["괜찮아요, 천천히.","데모에서 가능한 기능을 살펴보세요."],
 ["준비됐어요!","학교와 학년을 선택해 주세요."]
];
export function MotionMascot({reaction,sequence}:{reaction:number;sequence:number}){
 const canvas=useRef<HTMLCanvasElement>(null);
 const player=useRef<Rive|null>(null),inputs=useRef<Record<string,StateMachineInput>>({});
 const current=useRef(reaction),timer=useRef<ReturnType<typeof setTimeout>|null>(null);
 const [loaded,setLoaded]=useState(false),[failure,setFailure]=useState(false),[actual,setActual]=useState(-1);
 const reduce=useRef(false);
 const apply=(value:number)=>{if(inputs.current.reaction){inputs.current.reaction!.value=value;setActual(value)}};
 current.current=reaction;
 useEffect(()=>{let disposed=false;const mq=window.matchMedia("(prefers-reduced-motion: reduce)");reduce.current=mq.matches;
  import("@rive-app/canvas").then(({Rive,RuntimeLoader,Layout,Fit,Alignment})=>{
   if(disposed||!canvas.current)return;
   RuntimeLoader.setWasmUrl(base+"rive.wasm");
   const instance=new Rive({src:base+"ssam.riv",canvas:canvas.current,stateMachines:"SSAM Reaction",autoplay:true,layout:new Layout({fit:Fit.Contain,alignment:Alignment.Center}),onLoad:()=>{
     if(disposed)return;
     instance.resizeDrawingSurfaceToCanvas();
     inputs.current=Object.fromEntries((instance.stateMachineInputs("SSAM Reaction")??[]).map(x=>[x.name,x]));
     if(!inputs.current.reaction){setFailure(true);return}
     setLoaded(true);apply(reduce.current?0:current.current);
   },onLoadError:()=>{if(!disposed)setFailure(true)}});
   player.current=instance;
  }).catch(()=>{if(!disposed)setFailure(true)});
  const resize=()=>player.current?.resizeDrawingSurfaceToCanvas();window.addEventListener("resize",resize);
  return()=>{disposed=true;window.removeEventListener("resize",resize);if(timer.current)clearTimeout(timer.current);player.current?.cleanup();player.current=null;inputs.current={}};
 },[]);
 useEffect(()=>{if(!loaded)return;if(timer.current)clearTimeout(timer.current);apply(reduce.current?0:reaction);
  if(reaction!==0)timer.current=setTimeout(()=>apply(0),reaction===5?2300:2100);
  return()=>{if(timer.current)clearTimeout(timer.current)};
 },[reaction,sequence,loaded]);
 useEffect(()=>{const follow=(ev:PointerEvent)=>{if(!canvas.current||reduce.current)return;const r=canvas.current.getBoundingClientRect(),clamp=(x:number)=>Math.max(-1,Math.min(1,x));
  if(inputs.current.lookX)inputs.current.lookX!.value=clamp((ev.clientX-r.left-r.width/2)/140);
  if(inputs.current.lookY)inputs.current.lookY!.value=clamp((ev.clientY-r.top-r.height/2)/180);
 };window.addEventListener("pointermove",follow,{passive:true});return()=>window.removeEventListener("pointermove",follow)},[]);
 const [title,sub]=labels[reaction]??labels[0]!;
 return <div className="ssam-mascot relative flex items-center justify-between overflow-hidden rounded-2xl border border-[#e0ded5] bg-[#f6f4ee] px-4 py-1" data-ssam-rive={loaded?"ready":failure?"error":"loading"} data-reaction={actual} data-event={reaction} aria-label="쌤 Rive 캐릭터">
  <div className="relative z-10 min-w-0"><div className="text-[10px] font-semibold tracking-wide text-[#62756c]">SSAM · STUDY COMPANION</div><div key={sequence} className="ssam-mascot-caption mt-1 text-[16px] font-semibold leading-snug text-[#2d2d2d]">{title}</div><div className="mt-1 text-xs text-[#68746e]">{sub}</div>{failure&&<div role="status" className="text-xs">캐릭터 로딩 실패</div>}</div>
  <canvas ref={canvas} width={300} height={200} className="h-[106px] w-[159px] shrink-0" aria-hidden="true"/>
 </div>;
}
