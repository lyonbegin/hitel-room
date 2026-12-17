"use client";
import {useEffect,useRef,useState} from "react";
import {StaticSurface} from "@/components/app/static-surface";
import {useGenerativeUIRuntime} from "@copilotkit/react-core/v2/generative-ui";
import {expressProcessor,openExpressStream,messagesOf,surfaceOf} from "@/agent/express";
import catalog from "@/a2ui/export/catalog.json";
import {CATALOG_ID} from "@/a2ui/catalog/ids";
import type {A2UIOp} from "@/lib/run-store";

const KEY="hitel-photo-dev-api-key-v1";
const PROFILE="ssam-profile-v1";
const SAVED="ssam-selected-course-v1";
const SUBJECTS=["전체","수학","영어","국어","과학","사회","역사","도덕","기술·가정","정보","기타"];
const BASE="/hitel-room/education/";
const date=()=>new Intl.DateTimeFormat("sv-SE",{timeZone:"Asia/Seoul"}).format(new Date());
type Profile={school:string,grade:string};
type CaseRow={academy:string,course:string,description:string,subject_group:string,source_scope:string,evidence_status:string,report_date:string};
type Node={id:string,component:string,[k:string]:unknown};
const POLICY="당신은 한국 교육시장 최고의 전문 AI 선생님 상품을 창의적으로 기획하고 실제 앱 화면으로 구성하는 교육 기획자입니다. 서비스 이름은 쌤. 학생은 학교와 학년만 최초 입력합니다. 현재 한국 날짜, 학사 시기, 학교·학년, 과목 및 실제 학원 조사 사례를 참고하십시오. 학원 사례는 과거 참고 자료이며 제휴 또는 현재 개강으로 주장하지 마십시오. 각각의 쌤이 자신만의 교육 목표와 교육 전략, 구체적인 매력, 특색 있는 강의를 최대한 어필하게 하십시오. 획일적 4단계 계획, 고정 기간, 고정 카드 배치, 미리 지정한 교재를 사용하지 마십시오. 현재 시기와 학생에게 맞게 선행, 복습, 내신, 문제집 완성, 특강 등 적절한 과정과 기간을 자율 결정하십시오. 과목별 실제 유명 문제집·교재를 아는 범위에서 약 5종 제시하고 각 교재의 역할과 학습 범위를 연결하십시오. 가상의 교재명, 확인되지 않은 페이지나 문항 번호, 족보 보유 건수, 학교별 시험 범위는 만들어내지 마십시오. 교재는 추천 후보이며 DB 보유·원문 접근권 검증 전이라고 표시하십시오. 족보는 학생 학교·학년·과목 기준으로 조회할 후보 조건을 명시하고 현재 보유 여부를 단정하지 마십시오. 전체 탭은 주요 과목별 서로 다른 매력적 쌤을 제시하고, 과목 탭은 해당 과목에 집중하십시오. 선택 가능한 쌤, 상세 커리큘럼, 교재·족보 선택과 학습 시작을 실제 작동하는 A2UI 이벤트로 연결하십시오. 모바일 우선. 안내와 화면 본문은 한국어. 실제 소크라테스식 과외는 기존 마지막 메뉴에서 실행됩니다.";
const FORMAT="Reply with exactly one <a2ui> block using the SDK's syntax. Root first, each parent before its children. Use only official 121 catalog components, no server-only macros FlightCard/ProductCard/WeatherReport and no Blueprint. Use the catalog's actual properties. Use the richest fitting components and compose freely; the education screen may need more than 20 nodes. No arbitrary HTML/JS. For buttons and cards use actual event bindings: select_teacher with context {teacher: '쌤 이름', subject:'과목'}, select_book with {book:'정확한 교재명'}, select_exam with {exam:'족보 조회 조건'}, start_study with {teacher:'쌤 이름',subject:'과목'}, find_exams with {}. Do not emit other action names, hrefs, or external navigation. For an event follow-up regenerate the entire surface with its chosen context. No prose outside the block. Every required property must be present, even after optional arguments. Use _ for skipped positional arguments. Section(eyebrow?, title, description?, children) MUST include a nonempty array of defined child IDs, e.g. sec = Section(_, \"추천 쌤\", _, [card1, card2]); never omit children. Check every component against the exact signatures below before replying.";
const read=(key:string)=>{try{return JSON.parse(localStorage.getItem(key)||"null")}catch{return null}};
const store=(key:string,v:unknown)=>{try{localStorage.setItem(key,JSON.stringify(v))}catch{}};
const cacheKey=(p:Profile,s:string)=>"ssam-a2ui-v1:"+JSON.stringify([p.school,p.grade,s,date()]);
function ensure(nodes:Node[]){
 if(!nodes.length||!nodes.some(n=>n.id==="root"))throw Error("A2UI root 누락");
 const ids=new Set<string>();
 for(const n of nodes){if(typeof n.id!=="string"||ids.has(n.id)||!Object.hasOwn(catalog.components,n.component))throw Error("A2UI 컴포넌트 오류: "+n.component);ids.add(n.id)}
}
function toOps(nodes:Node[],data:Record<string,unknown>):A2UIOp[]{
 ensure(nodes);
 return [{version:"1.0",createSurface:{surfaceId:"ssam-"+crypto.randomUUID(),catalogId:CATALOG_ID,components:nodes,dataModel:data}}] as unknown as A2UIOp[];
}
async function* deltas(res:Response){
 if(!res.body)throw Error("API 응답 스트림 없음");
 const reader=res.body.getReader();const dec=new TextDecoder();let buf="",done=false;
 try{for(;;){const next=await reader.read();buf+=dec.decode(next.value,{stream:!next.done});const lines=buf.split(/\r?\n/);buf=lines.pop()||"";
 for(const line of lines){if(!line.startsWith("data:"))continue;const payload=line.slice(5).trim();if(payload==="[DONE]"){done=true;continue}if(!payload)continue;const j=JSON.parse(payload);if(j.error)throw Error(j.error.message||"API 오류");if(j.choices?.[0]?.finish_reason==="length")throw Error("AI 출력 토큰 한도 도달");const value=j.choices?.[0]?.delta?.content;if(typeof value==="string")yield value}
 if(next.done)break;
 }if(!done)throw Error("AI 스트림이 완결되지 않았습니다.");}finally{reader.releaseLock()}
}
export default function Home(){
 const runtime=useGenerativeUIRuntime();
 const [profile,setProfile]=useState<Profile|null>(null),[school,setSchool]=useState(""),[grade,setGrade]=useState("");
 const [subject,setSubject]=useState("전체"),[ops,setOps]=useState<A2UIOp[]|null>(null),[busy,setBusy]=useState(false),[status,setStatus]=useState(""),[error,setError]=useState(""),[selected,setSelected]=useState<Record<string,unknown>>({});
 const [ready,setReady]=useState(false);
 const abort=useRef<AbortController|null>(null),serial=useRef(0),caseCache=useRef<CaseRow[]|null>(null);
 const actionRef=useRef<(event:{name:string,context?:Record<string,unknown>})=>Promise<void>>(async()=>{});
 const profileRef=useRef<Profile|null>(null),subjectRef=useRef("전체"),selectedRef=useRef<Record<string,unknown>>({});
 useEffect(()=>{const p=read(PROFILE);if(p?.school&&p?.grade){setSchool(p.school);setGrade(p.grade);setProfile(p);profileRef.current=p;}setReady(true);return()=>abort.current?.abort()},[]);
 async function generate(p:Profile,s:string,context:Record<string,unknown>={},force=false){
  const n=++serial.current;abort.current?.abort();const ctrl=new AbortController();abort.current=ctrl;
  setError("");setStatus("");setBusy(false);
  const initial=Object.keys(context).length===0;
  if(initial&&!force){const cached=read(cacheKey(p,s));if(cached?.length){setOps(cached);return}}
  let key="";try{key=localStorage.getItem(KEY)||""}catch{}
  if(!key){setError("기존 AI 쌤 API 연결 정보가 없습니다. 마지막 문제 풀이 페이지에서 먼저 연결해 주십시오.");return}
  if(initial)setOps(null);
  setBusy(true);setStatus("학원 사례와 교재 추천 조건을 확인하는 중");
  try{
   if(!caseCache.current){const r=await fetch("./academy-courses.json",{signal:ctrl.signal});if(!r.ok)throw Error("학원 조사 자료를 읽을 수 없습니다.");caseCache.current=await r.json()}
   const cases=caseCache.current!;
   const relevant=s==="전체"?cases:cases.filter(c=>c.subject_group.includes(s)||c.course.includes(s)||c.description.includes(s));
   const sources=relevant.length>=5?relevant:cases;
   const id="ssam-"+crypto.randomUUID();
   const proc=expressProcessor(id);
   const prompt=POLICY+"\n\n"+FORMAT+"\n\n"+proc.promptSnippet;
   const user=JSON.stringify({student:{school:p.school,grade:p.grade},date:date(),subject:s,academy_research:sources,selection:context,content_availability:"교재 카탈로그와 학교별 족보 DB의 보유·원문 여부는 이 프리뷰에서는 아직 조회하지 않습니다."});
   type Msg={role:"system"|"user"|"assistant",content:string};
   const messages:Msg[]=[{role:"system",content:prompt},{role:"user",content:user}];
   let output:A2UIOp[]|undefined;
   for(let attempt=0;attempt<3;attempt++){
    if(ctrl.signal.aborted)return;
    setStatus(attempt===0?"Luna MAX (xhigh) · 교육과정과 화면 생성 중":"Luna MAX (xhigh) · UI 문법 자동 수정 중 ("+attempt+"/2)");
    const res=await fetch("https://api.openai.com/v1/chat/completions",{method:"POST",headers:{"Content-Type":"application/json","Authorization":"Bearer "+key},body:JSON.stringify({model:"gpt-6-luna",reasoning_effort:"xhigh",max_completion_tokens:24000,stream:true,messages}),signal:ctrl.signal});
    if(!res.ok){let message="HTTP "+res.status;try{message=(await res.json()).error?.message||message}catch{}throw Error(message)}
    const compiler=openExpressStream("ssam-"+crypto.randomUUID());
    const result:ReturnType<typeof messagesOf>=[];let raw="",validationError="";
    const feed=(parts:ReturnType<typeof compiler.feed>)=>{const bad=parts.find(x=>x.type==="error");if(bad?.type==="error")throw Error(String(bad.error));result.push(...messagesOf(parts))};
    // Keep reading the complete original answer even after the compiler rejects a statement.
    // The next model call needs the full answer and exact compiler error to repair the same curriculum.
    for await(const chunk of deltas(res)){
     raw+=chunk;
     if(!validationError){try{feed(compiler.feed(chunk))}catch(e){validationError=String(e)}}
     if(n===serial.current)setStatus("Luna MAX (xhigh) · "+(attempt?"자동 수정":"화면 구성")+" ("+raw.length.toLocaleString()+"자)");
    }
    try{
     if(validationError)throw Error(validationError);
     feed(compiler.close());
     if(!raw.includes("<a2ui>")||!raw.includes("</a2ui>"))throw Error("Incomplete A2UI block");
     const compiled=surfaceOf(result);
     output=toOps(compiled.components as Node[],compiled.data);
     break;
    }catch(e){
     let message=String(e);
     // Like the official Playground, recompile the entire response for precise line/error diagnostics.
     try{expressProcessor("diagnostic-"+crypto.randomUUID()).parseResponse(raw)}catch(ex){message=String(ex)}
     if(attempt===2)throw Error("A2UI 화면 검증 실패 (자동 수정 2회): "+message);
     messages.push({role:"assistant",content:raw},{role:"user",content:"The official A2UI compiler rejected your previous response: "+message+"\nRepair the entire A2UI block, preserving the curriculum and all meaningful content. Use exactly the SDK signatures, supply every required field and reference existing child IDs. Section(_, title, _, [child1, child2]) is valid only if all listed children are defined. Return exactly one complete <a2ui> block. Do not explain."});
    }
   }
   if(!output)throw Error("A2UI 출력 없음");
   if(n!==serial.current)return;
   setOps(output);if(initial)store(cacheKey(p,s),output);
   setStatus("AI 생성 완료");
  }catch(e){if(n===serial.current&&!ctrl.signal.aborted){setError(e instanceof Error?e.message:String(e));setStatus("")}}
  finally{if(n===serial.current)setBusy(false)}
 }
 function chooseSubject(s:string){setSubject(s);subjectRef.current=s;selectedRef.current={};setSelected({});if(profileRef.current)void generate(profileRef.current,s)}
 function submit(e:React.FormEvent){e.preventDefault();const p={school:school.trim(),grade};if(!p.school||!p.grade)return;store(PROFILE,p);profileRef.current=p;setProfile(p);chooseSubject("전체")}
 function edit(){abort.current?.abort();serial.current++;setBusy(false);setProfile(null);profileRef.current=null;setOps(null);setError("");setStatus("")}
 useEffect(()=>{if(ready&&profileRef.current)void generate(profileRef.current,"전체")},[ready]);
 actionRef.current=async(event)=>{
   const p=profileRef.current;if(!p)return;const ctx=event.context||{};
   if(!["select_teacher","select_book","select_exam","start_study","find_exams"].includes(event.name))throw Error("지원하지 않는 동작");
   if(event.name==="find_exams"){window.parent.location.href=BASE+"?screen=bankSchoolPractice";return}
   const next={...selectedRef.current,...ctx};selectedRef.current=next;setSelected(next);
   if(event.name==="start_study"){store(SAVED,{profile:p,subject:subjectRef.current,selection:next});window.parent.location.href=BASE+"?screen=groupPhotoSolve";return}
   await generate(p,subjectRef.current,{...next,event:event.name},true);
 };
 useEffect(()=>{if(!runtime)return;const prior=runtime.forwardEvent;runtime.forwardEvent=async(event,agentId)=>{try{await actionRef.current(event);return {ok:true} as Awaited<ReturnType<typeof prior>>}catch(e){setError(String(e));return prior(event,agentId)}};return()=>{runtime.forwardEvent=prior}},[runtime]);
 if(!ready)return <main className="p-5">쌤을 불러오는 중</main>;
 return <main className="mx-auto min-h-[100dvh] max-w-[780px] px-4 py-4" data-ssam="home">
  {!profile?<form className="space-y-5 pt-5" onSubmit={submit}>
   <h1 className="text-3xl font-semibold">쌤</h1><p className="text-lg font-medium">나에게 맞는 쌤을 만나보세요.</p>
   <label className="block space-y-2"><span>학교</span><input required maxLength={80} value={school} onChange={e=>setSchool(e.target.value)} placeholder="학교 이름을 입력해 주세요" className="w-full rounded-xl border px-4 py-3"/></label>
   <label className="block space-y-2"><span>학년</span><select required value={grade} onChange={e=>setGrade(e.target.value)} className="w-full rounded-xl border px-4 py-3"><option value="">학년 선택</option>{["초1","초2","초3","초4","초5","초6","중1","중2","중3","고1","고2","고3"].map(x=><option key={x}>{x}</option>)}</select></label>
   <button className="w-full rounded-xl bg-primary py-3 text-primary-foreground" type="submit">나에게 맞는 쌤 찾기</button>
  </form>:<>
   <header className="flex items-center justify-between gap-2"><div><h1 className="text-2xl font-semibold">쌤</h1><p className="text-sm text-muted-foreground">{profile.school} · {profile.grade}</p></div><button onClick={edit} className="rounded-lg border px-3 py-2 text-sm">학교·학년 변경</button></header>
   <nav aria-label="과목" className="my-4 flex gap-2 overflow-x-auto pb-2">{SUBJECTS.map(s=><button key={s} aria-pressed={s===subject} onClick={()=>chooseSubject(s)} className={"shrink-0 rounded-full border px-4 py-2 text-sm "+(s===subject?"bg-primary text-primary-foreground":"bg-card")}>{s}</button>)}</nav>
   {busy&&<div role="status" className="mb-3 flex items-center gap-3 text-sm"><span>{status}</span><button className="underline" onClick={()=>{abort.current?.abort();serial.current++;setBusy(false);setStatus("생성 중지")}}>중지</button></div>}
   {error&&<div role="alert" className="mb-4 rounded-lg border border-red-300 p-3 text-sm"><p>{error}</p><button className="mt-2 underline" onClick={()=>generate(profile,subject,selected,true)}>다시 시도</button></div>}
   {ops&&<StaticSurface key={JSON.stringify(ops[0])} ops={ops}/>}
   {!busy&&!error&&!ops&&<button className="rounded-lg border p-3" onClick={()=>generate(profile,subject,{},true)}>쌤 추천 받기</button>}
   {!busy&&ops&&<button className="mt-4 text-sm text-muted-foreground underline" onClick={()=>{selectedRef.current={};setSelected({});generate(profile,subject,{},true)}}>새로운 쌤 추천받기</button>}
   <p className="mt-5 text-xs text-muted-foreground">교재 추천은 실제 보유 자료와 대조하기 전이며, 족보는 기존 족보 메뉴에서 확인하실 수 있습니다.</p>
  </>}
 </main>
}
