"use client";
import {useEffect,useRef} from "react";
import animation from "./mascot.json";
export function MotionMascot(){
 const el=useRef<HTMLDivElement>(null);
 useEffect(()=>{let disposed=false;let player:{destroy:()=>void}|undefined;
  const mq=window.matchMedia("(prefers-reduced-motion: reduce)");
  import("lottie-web").then(({default:lottie})=>{if(disposed||!el.current)return;const item=lottie.loadAnimation({container:el.current,renderer:"svg",loop:true,autoplay:!mq.matches,animationData:JSON.parse(JSON.stringify(animation))});player=item;if(mq.matches)item.goToAndStop(0,true);});
  return()=>{disposed=true;player?.destroy()};
 },[]);
 return <div className="relative mb-5 flex items-center justify-between overflow-hidden rounded-2xl border border-[#d9e5e0] bg-[#edf4f0] px-5 py-2" aria-label="쌤 캐릭터 애니메이션">
  <div className="min-w-0"><div className="text-[11px] font-semibold tracking-wide text-[#537b6b]">SSAM · STUDY COMPANION</div><div className="mt-1 text-[18px] font-semibold leading-snug text-[#234c41]">오늘도 한 걸음.</div><div className="mt-1 text-xs text-[#527064]">나에게 맞는 공부를 찾아보세요.</div></div>
  <div ref={el} data-ssam-lottie="local" className="h-[108px] w-[128px] shrink-0" aria-hidden="true"/>
 </div>;
}
