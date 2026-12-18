"use client";
import {useEffect,useMemo,useRef,useState} from "react";
import {StaticSurface} from "@/components/app/static-surface";
import {useGenerativeUIRuntime} from "@copilotkit/react-core/v2/generative-ui";
import {CATALOG_ID} from "@/a2ui/catalog/ids";
import type {A2UIOp} from "@/lib/run-store";
import sample from "./ssam-sample.json";
import {MotionMascot} from "./motion-mascot";

type Course=(typeof sample.courses)[number];
type Profile={school:string;grade:string};
type Saved={index:number;books:string[];exam:boolean};
type Node={id:string;component:string;[key:string]:unknown};
const subjects=["전체","수학","영어","국어","과학","사회","역사","도덕","기술·가정","정보","기타"];
const grades=["초1","초2","초3","초4","초5","초6","중1","중2","중3","고1","고2","고3"];
const icons:Record<string,string>={"수학":"calculator","영어":"languages","국어":"book-open","과학":"flask-conical","사회":"globe","역사":"landmark","도덕":"scale","기술·가정":"wrench","정보":"code","기타":"sparkles"};
const STORAGE="ssam-a2ui-demo-saved-v1";
const action=(name:string,context:Record<string,unknown>={})=>({event:{name,context}});
const path=(p:string)=>({"@path":p});
function readSaved():Saved[]{try{return JSON.parse(localStorage.getItem(STORAGE)||"[]")}catch{return []}}
function writeSaved(s:Saved[]){try{localStorage.setItem(STORAGE,JSON.stringify(s))}catch{}}
function construct(profile:Profile,view:string,subject:string,index:number,selected:string[],exam:boolean,saved:Saved[],notice:string,version:number){
 const nodes:Node[]=[];
 const node=(component:string,props:Record<string,unknown>={},id?:string)=>{const key=id??"n"+nodes.length;nodes.push({id:key,component,...props});return key};
 const text=(s:string,props:Record<string,unknown>={})=>node("Text",{text:s,...props});
 const heading=(s:string,eyebrow?:string,subtitle?:string)=>node("Heading",{text:s,...(eyebrow?{eyebrow}:{}),...(subtitle?{subtitle}:{})});
 const col=(children:string[],props:Record<string,unknown>={})=>node("Column",{children,gap:2,...props});
 const row=(children:string[],props:Record<string,unknown>={})=>node("Row",{children,gap:2,align:"center",...props});
 const card=(children:string[],props:Record<string,unknown>={})=>node("Card",{children,gap:3,...props});
 const btn=(label:string,name:string,context:Record<string,unknown>={},props:Record<string,unknown>={})=>node("Button",{label,onClick:action(name,context),size:"md",color:"primary",...props});
 const image=(url:string,description:string,props:Record<string,unknown>={})=>node("Image",{url,description,fit:"contain",frame:false,radius:"md",...props});
 const badge=(label:string)=>node("Badge",{label,color:"secondary"});
 const section=(title:string,children:string[],description?:string)=>node("Section",{title,children,...(description?{description}:{})});
 const info=(label:string,value:string)=>col([text(label,{color:"secondary",size:"xs"}),text(value,{fontWeight:"semibold",size:"sm"})],{gap:1});
 const data:Record<string,unknown>={school:profile.school,grade:[profile.grade],books:selected,exam};
 const children:string[]=[];
 const title=(value:string,size="xl")=>node("Title",{text:value,size,fontWeight:"semibold"});
 const caption=(value:string)=>node("Caption",{text:value,size:"md",color:"secondary"});
 if(view==="onboard"){
  children.push(heading("어디에서 공부하고 계세요?","쌤","학교와 학년만 선택해 주세요. 데모 강의는 고2 예시입니다."));
  children.push(card([node("TextField",{label:"학교",placeholder:"학교 이름",value:path("/school")}),node("ChoicePicker",{label:"학년",options:grades,value:path("/grade"),variant:"mutuallyExclusive",displayStyle:"chips"}),btn("나에게 맞는 쌤 찾기","profile",{school:path("/school"),grade:path("/grade")},{variant:"primary",block:true}),btn("취소","home")]));
 }else if(view==="detail"){
  const c=sample.courses[index];if(!c)throw Error("Unknown course");
  children.push(btn("‹ 추천 쌤","home",{},{variant:"borderless"}),heading(c.title,c.subject+" · AI 전문 쌤",c.pitch));
  children.push(card([node("Grid",{columns:2,children:[info("교육과정",c.duration),info("학습 시간",c.daily),info("추천 대상",c.target),info("성취 목표",c.goal)]})],{variant:"soft"}));
  children.push(section("이 쌤만의 공부법",[node("Callout",{title:"질문으로 발견하는 수업",text:c.method,icon:"sparkles"})]));
  children.push(section("이렇게 공부합니다",[node("Timeline",{items:c.plan.map(p=>({title:p.title,time:p.period,description:p.content}))}),node("Accordion",{items:c.plan.map(p=>({title:p.title,text:p.content})),multiple:false})]));
  const coverCards=c.books.filter(b=>b.cover).map(b=>card([image(b.cover,b.title+" 실제 표지",{aspectRatio:"3:4",height:"140px",lightbox:true}),text(b.title,{fontWeight:"semibold",size:"sm",maxLines:3}),text(b.publisher,{color:"secondary",size:"xs"}),text(b.role,{color:"secondary",size:"xs"})],{variant:"outline",size:"sm"}));
  const bookControls=[...(coverCards.length?[node("Carousel",{children:coverCards.map(child=>node("CarouselItem",{children:[child],width:"148px"})),visibleItems:2,showArrows:true,gap:2,label:"교재 표지 둘러보기"})]:[image("/hitel-room/education/ssam-demo/ssam-assets/subject-"+index+".svg",c.subject+" 학습 일러스트 (교재 표지 미확보)",{aspectRatio:"3:1",height:"88px"}),text("이 과목의 교재 표지는 아직 확보되지 않았습니다.",{size:"xs",color:"secondary"})]),card([node("ChoicePicker",{label:"원하는 교재를 선택하세요",options:c.books.map(b=>({value:b.title,label:b.title,description:b.role+" · "+b.reason})),value:path("/books"),variant:"multipleSelection",displayStyle:"checkbox"})])];
  children.push(section("함께 공부할 교재",bookControls,"표지를 살펴보고 교재를 선택하세요. 표지를 누르면 크게 볼 수 있습니다."));
  children.push(section("우리 학교 족보",[card([node("CheckBox",{label:"학교별 기출문제 활용",value:path("/exam")}),text(profile.school+" · "+profile.grade+" · "+c.subject,{size:"sm"}),text(c.exam.strategy,{size:"sm",color:"secondary"}),btn("족보 확인","notice",{message:"이 데모에는 실제 족보 DB가 연결되어 있지 않습니다."},{variant:"borderless"})])]));
  children.push(btn("이 쌤으로 공부 시작하기","save",{index,books:path("/books"),exam:path("/exam")},{variant:"primary",block:true}));
 }else{
  children.push(row([col([text(profile.school+" · "+profile.grade,{fontWeight:"semibold",size:"sm"}),caption("겨울방학 · 예비 고3 준비")],{weight:1,gap:1}),btn("학교·학년 변경","onboard",{},{variant:"borderless",size:"sm",icon:"settings-2"})],{justify:"spaceBetween"}));
  children.push(row([btn("추천 쌤","home",{},{variant:view==="home"?"primary":"borderless",size:"md"}),btn("내 쌤 "+saved.length,"saved",{},{variant:view==="saved"?"primary":"borderless",size:"md"})],{role:"navigation",gap:1,padding:1,background:"#f0f1ed",radius:"lg"}));
  if(view==="saved"){
   if(!saved.length)children.push(card([text("아직 선택한 쌤이 없습니다."),btn("추천 쌤 만나보기","home",{},{variant:"primary"})]));
   for(const item of saved){const c=sample.courses[item.index];if(!c)continue;children.push(card([badge(c.subject),heading(c.title),text(item.books.join(" · ")||"선택 교재 없음",{size:"sm"}),node("Progress",{label:"학습 진도",value:0,caption:"학습 시작 전"}),row([btn("커리큘럼","open",{index:item.index,saved:true}),btn("AI 쌤 열기","tutor",{index:item.index},{variant:"primary"}),btn("삭제","delete",{index:item.index},{color:"danger",variant:"borderless"})],{wrap:"wrap"})]));}
  }else{
   children.push(row(subjects.map(s=>btn(s,"subject",{subject:s},{size:"sm",variant:subject===s?"soft":"borderless"})),{role:"toolbar",wrap:"nowrap",scrollable:true,gap:1,align:"center"}));
   const matches=sample.courses.map((c,i)=>({c,i})).filter(({c})=>subject==="전체"||c.subject===subject);
   const courseCard=({c,i}:{c:Course;i:number},featured=false)=>{
    const covers=c.books.filter(b=>b.cover).slice(0,featured?3:1);
    const meta=row([caption(c.subject+"  ·  "+c.duration),caption(c.daily)],{justify:"spaceBetween",gap:2});
    const art=covers.length?row(covers.map(b=>image(b.cover,b.title+" 표지",{width:featured?"94px":"70px",height:featured?"132px":"94px",radius:"sm",lightbox:true})),{justify:featured?"center":"start",gap:3,padding:featured?4:0,background:featured?"#eeeee8":"transparent",radius:"lg",role:"group"}):image("/hitel-room/education/ssam-demo/ssam-assets/subject-"+i+".svg",c.subject+" 학습 일러스트",{width:featured?"100%":"74px",height:featured?"120px":"84px",fit:"cover",radius:"md"});
    const cta=btn("커리큘럼 보기 · "+c.subject,"open",{index:i},{variant:featured?"primary":"borderless",size:featured?"lg":"sm",block:featured,icon:"arrow-up-right"});
    if(featured)return card([meta,title(c.title,"2xl"),art,text(c.pitch,{size:"sm"}),node("Divider",{color:"subtle"}),row([node("Icon",{name:"book-open",size:"sm"}),caption(c.books.length+"권의 추천 교재 · "+c.plan.length+"개 학습 단계")]),cta],{variant:"outline",radius:"xl",padding:4,gap:3});
    return card([row([art,col([caption(c.subject+" · "+c.duration),title(c.title,"lg"),text(c.pitch,{size:"sm",color:"secondary",maxLines:2}),cta],{weight:1,gap:1})],{align:"center",gap:3})],{variant:"outline",radius:"lg",padding:3,gap:2});
   };
   if(matches.length)children.push(col([row([title(subject==="전체"?"지금 만나볼 쌤":subject+" 추천 과정","xl"),caption("WINTER 26/27")],{justify:"spaceBetween"}),courseCard(matches[0]!,true)],{gap:3}));
   if(matches.length>1)children.push(col([title("다른 쌤도 만나보세요","xl"),...matches.slice(1).map(c=>courseCard(c))],{gap:3}));
  }
 }
 if(notice)children.push(card([text(notice),btn("확인","dismiss",{},{variant:"primary"})]));
 children.push(text("고2 화면 검토용 샘플입니다. 표지는 기존 카탈로그 또는 공개 서지 정보에서 확인한 ISBN과 연결하며, 학교별 교재 적합성과 원문·족보 보유 여부는 미검증입니다.",{size:"xs",color:"secondary"}));
 children.push(text("UI 데모 · 공식 A2UI Playground · AI 호출 없음",{size:"xs",color:"secondary"}));
 node("Column",{children,gap:5},"root");
 return [{version:"1.0",createSurface:{surfaceId:"ssam-demo-"+version,catalogId:CATALOG_ID,components:nodes,dataModel:data}}] as unknown as A2UIOp[];
}
export default function Page(){
 const runtime=useGenerativeUIRuntime();
 const [profile,setProfile]=useState<Profile>({school:"등촌고등학교",grade:"고2"});
 const [view,setView]=useState("home"),[subject,setSubject]=useState("전체"),[index,setIndex]=useState(0);
 const [reaction,setReaction]=useState(1),[sequence,setSequence]=useState(0);
 const reactTo=(value:number)=>{setReaction(value);setSequence(v=>v+1)};
 const [books,setBooks]=useState<string[]>([]),[exam,setExam]=useState(true),[saved,setSaved]=useState<Saved[]>([]),[notice,setNotice]=useState(""),[version,setVersion]=useState(0);
 useEffect(()=>{setSaved(readSaved());setVersion(v=>v+1)},[]);
 const handler=useRef<(name:string,ctx:Record<string,unknown>)=>void>(()=>{});
 handler.current=(name,ctx)=>{
  const i=Number(ctx.index);
  reactTo(name==="save"?5:name==="open"?3:name==="subject"?2:name==="onboard"?7:name==="notice"?6:name==="profile"?1:name==="delete"?6:1);
  if(name==="subject"&&subjects.includes(String(ctx.subject))){setSubject(String(ctx.subject));setView("home")}
  else if(name==="home"||name==="saved"||name==="onboard")setView(name);
  else if(name==="profile"){const school=String(ctx.school||"").trim(),grade=Array.isArray(ctx.grade)?String(ctx.grade[0]):"";if(school&&grades.includes(grade)){setProfile({school,grade});setView("home");setSubject("전체")}else setNotice("학교와 학년을 선택해 주세요.")}
  else if(name==="open"&&sample.courses[i]){const c=sample.courses[i],item=ctx.saved?saved.find(x=>x.index===i):undefined;setIndex(i);setBooks(item?.books??[c.books[0].title]);setExam(item?.exam??true);setView("detail")}
  else if(name==="save"&&sample.courses[i]){const allowed=sample.courses[i].books.map(b=>b.title),chosen=Array.isArray(ctx.books)?ctx.books.filter((b):b is string=>typeof b==="string"&&allowed.includes(b)):[];const next=[{index:i,books:chosen,exam:ctx.exam===true},...saved.filter(x=>x.index!==i)];setSaved(next);writeSaved(next);setView("saved")}
  else if(name==="delete"){const next=saved.filter(x=>x.index!==i);setSaved(next);writeSaved(next)}
  else if(name==="tutor"&&sample.courses[i])location.assign("/hitel-room/education/ssam-demo/v5/?course="+i);
  else if(name==="notice")setNotice(String(ctx.message||"데모입니다."));
  else if(name==="dismiss")setNotice("");
  setVersion(v=>v+1);window.scrollTo(0,0);
 };
 useEffect(()=>{if(!runtime)return;const original=runtime.forwardEvent;runtime.forwardEvent=async(event)=>{handler.current(event.name,event.context||{});return {ok:true,result:undefined}};return()=>{runtime.forwardEvent=original}},[runtime]);
 const ops=useMemo(()=>construct(profile,view,subject,index,books,exam,saved,notice,version),[profile,view,subject,index,books,exam,saved,notice,version]);
 return <main className="pg-root ssam-app min-h-[100dvh]"><div className="ssam-page mx-auto w-full max-w-[600px]" data-ssam-a2ui-demo="official"><a href="/hitel-room/education/ssam-demo/v5/">쌤 v5 · 홈과 1:1 수업 열기 →</a><div className="ssam-masthead"><MotionMascot reaction={reaction} sequence={sequence}/></div><div key={version} className="ssam-surface-transition" onChangeCapture={()=>reactTo(4)} onClickCapture={ev=>{const target=ev.target as HTMLElement;if(target.closest('[role="checkbox"],[role="radio"],input[type="checkbox"],input[type="radio"]'))reactTo(4)}}><StaticSurface key={version} ops={ops}/></div></div></main>;
}

