// 앱의 Sheet.kt, TutorModel.kt, ReaderModel.kt와 같은 차례로 요청을 만든다
import base from "../prompts.json";
export type Prompts={find:string;paint:string;plan:string;socrates:string};
export const fixed=base;
export const start:Prompts={find:base.find,paint:base.paint,plan:base.plan,socrates:base.socrates};
export const EFFORT=["none","low","medium","high","xhigh","max"];
export type Turn={role:"user"|"assistant";text:string;hidden?:string;kind?:"lead"|"grade"};
export type Problem={no:string;start:string;more:boolean;page:number;text?:string;screen?:string;plan?:string};
export type Log={what:string;secs:number;effort:string;raw:string};
export type Used={in:number;out:number;flex?:boolean;won?:number};
type Msg={role:string;content:unknown};
/** 앱처럼 손님 기기 번호를 하나 만들어 쌤 서버를 부른다. 모델은 관리자 화면에 정해 둔 것이고 API 키는 서버에만 있다 */
const device=()=>{try{let d=localStorage.getItem("device");if(!d){d="lab-"+crypto.randomUUID();localStorage.setItem("device",d)}return d}catch{return "lab-tutor"}};
export async function call(messages:Msg[],effort:string,emit?:(t:string)=>void,signal?:AbortSignal,more?:{long?:boolean;flex?:boolean;used?:(u:Used)=>void}):Promise<string>{
  const r=await fetch("/v1/ai/chat",{method:"POST",signal,headers:{"content-type":"application/json","x-ssam-device":device()},body:JSON.stringify({messages,reasoning_effort:effort,...(more?.long?{long:true}:{}),...(more?.flex?{flex:true}:{})})});
  if(!r.ok||!r.body){const t=await r.text();let m=t;try{const e=JSON.parse(t).error;m=typeof e==="string"?e:e?.message??t}catch{}throw Error(m||`오류 ${r.status}`)}
  const d=r.body.pipeThrough(new TextDecoderStream()).getReader();let left="",out="",end=false;
  for(;;){const {value,done}=await d.read();if(done)break;left+=value;const L=left.split("\n");left=L.pop()!;
    for(const l of L){if(!l.startsWith("data:"))continue;const x=l.slice(5).trim();if(x==="[DONE]"){end=true;continue}
      const j=JSON.parse(x),c=j.choices?.[0];if(j.error)throw Error(j.error.message||"답을 받지 못했어요");if(j.usage)more?.used?.({in:j.usage.input_tokens??0,out:j.usage.output_tokens??0,flex:j.service_tier==="flex"});if(c?.finish_reason){if(c.finish_reason!=="stop")throw Error("답이 중간에 끊겼어요: "+c.finish_reason);end=true}
      if(c?.delta?.content){out+=c.delta.content;emit?.(out)}}}
  if(!end||!out.trim())throw Error("답을 끝까지 받지 못했어요");return out}
export const photo=(text:string,shots:string[]):Msg=>({role:"user",content:!shots.length?text:[{type:"text",text},...shots.map(url=>({type:"image_url",image_url:{url}}))]});
export type Page={shot:string;words:string};
export const hint=(p:Page,n:number)=>p.words.trim()?`\n참고로 PDF에서 뽑은 ${n+1}쪽의 글입니다. 깨진 곳이 있을 수 있으니 사진을 먼저 믿으세요.\n${p.words.slice(0,4000)}`:"";
export const nameOf=(p:{no:string})=>/^\d+$/.test(p.no)?p.no+"번":p.no||"문제";
export function readList(raw:string,page:number):Problem[]|null{
  const a=raw.indexOf("{"),z=raw.lastIndexOf("}");if(a<0||z<=a)return null;
  try{return JSON.parse(raw.slice(a,z+1)).items.map((o:any)=>({no:String(o.no??"").replace(/번$/,"").replace(/[ .)]+$/,"").trim(),start:String(o.start??"").replace(/^\s*(?:문제\s*)?0*\d{1,3}\s*[.)]\s*/,"").trim(),more:o.more===true||o.more==="true",page})).filter((o:Problem)=>o.no||o.start)}catch{return null}}
export function readScreen(raw:string):[string,string]|null{
  const t=raw.replace(/^\s*```.*$/gm,""),m=/^\s*root\s*=\s*\S/m.exec(t);if(!m)return null;
  const at=m.index,marks=[...t.matchAll(/^[\s*#]*\[(글|화면)\][\s*:]*/gm)];
  const code=t.slice(at,marks.find(x=>x.index!>at)?.index??t.length).trim(),g=marks.find(x=>x[1]==="글");let said="";
  if(g){const from=g.index!+g[0].length,next=marks.find(x=>x.index!>g.index!)?.index;said=t.slice(from,Math.min(...[next,at>g.index!?at:undefined,t.length].filter((x):x is number=>x!==undefined))).trim()}
  if(!said)said=[...code.matchAll(/"((?:[^"\\]|\\.)*)"/g)].map(x=>x[1].replace(/\\n/g,"\n").replace(/\\"/g,'"').replace(/\*\*/g,"")).filter(x=>/[가-힣①-⑨]/.test(x)).join("\n");
  return said?[said,code]:null}
/** 직접 적은 문제. 사진 없이 문답만 시험할 때 쓴다 */
export const typed=(text:string,n:number):Problem=>({no:"적은 문제 "+n,start:text.slice(0,20),more:false,page:0,text,screen:`root = Col([${text.split(/\n+/).filter(l=>l.trim()).map(l=>`Text(${JSON.stringify(l.trim())}, "md")`).join(", ")}])`});
export const find=(p:Prompts,page:Page,n:number)=>call([{role:"system",content:p.find},photo("이 쪽의 문제를 찾아 주세요."+hint(page,n),[page.shot])],"low");
export const paint=(p:Prompts,x:Problem,pages:Page[])=>call([{role:"system",content:fixed.ui+p.paint},photo(`${nameOf(x)} 문제 하나만 옮겨 주세요. 이 문제는 '${x.start}'로 시작합니다.`+(pages.length>1?" 첫째 사진에서 시작해 둘째 사진으로 이어집니다.":"")+pages.map((q,i)=>hint(q,x.page+i)).join(""),pages.map(q=>q.shot))],"medium");
export const plan=(p:Prompts,x:Problem,pages:Page[],effort:string)=>call([{role:"system",content:p.plan},photo((pages.length?`${nameOf(x)} 문제 하나만 준비해 주세요. 이 문제는 '${x.start}'로 시작합니다.`:`이 문제를 준비해 주세요:\n${x.text}`)+pages.map((q,i)=>hint(q,x.page+i)).join(""),pages.map(q=>q.shot))],effort);
export function system(p:Prompts,x:Problem,coach:string){
  const c=fixed.coaches.find(o=>o.id===coach)??fixed.coaches[0];
  return fixed.ui+fixed.intro+`학생이 고른 수업 방식은 '${c.style}', 학습량은 '${c.load}'입니다. 당신은 '${c.name}'입니다. ${c.rule} 학습 범위 []\n쌤 · 튜닝 교재 · 문제집\n오늘의 학습 {"goal":"문제집","quantity":5}`+fixed.result+fixed.answer+
    `\n학생은 지금 교재 ${x.page+1}쪽의 이 문제를 풀고 있습니다:\n${(nameOf(x)+"\n"+(x.text??x.start)).slice(0,2500)}`+p.socrates+(x.plan?fixed.planHead+x.plan.slice(0,4000):"")}
export const leadTurn=(x:Problem):Turn=>({role:"user",kind:"lead",text:fixed.lead,hidden:`[책 튜닝 교재 ${x.page+1}쪽]\n${fixed.leadMore}[문제 원문]\n${nameOf(x)}\n${x.text??x.start}`});
export const talk=(p:Prompts,x:Problem,coach:string,turns:Turn[],effort:string,emit?:(t:string)=>void,signal?:AbortSignal)=>call([{role:"system",content:system(p,x,coach)},...turns.slice(-60).map(t=>({role:t.role,content:(t.text+"\n"+(t.hidden??"")).trim()}))],effort,emit,signal);
/** 화면에 보일 답과 숨은 기록을 나눈다 */
export function split(raw:string){const i=raw.search(/`*SSAM_?[A-Z]*/);const body=(i<0?raw:raw.slice(0,i)).trim(),m=raw.match(/SSAM_RESULT\s*(\{[\s\S]*\})/);let note:any=null;try{note=m&&JSON.parse(m[1])}catch{}return {body,note}}
/** 답에서 학생이 읽는 글과 단추만 꺼낸다. 자동 학생과 채점에 준다 */
export function words(raw:string){const b=split(raw).body;if(!/^\s*root\s*=/.test(b))return b;
  const buttons=[...b.matchAll(/Button\(\s*"((?:[^"\\]|\\.)*)"/g)].map(m=>m[1]);
  const t=[...b.matchAll(/"((?:[^"\\]|\\.)*)"/g)].map(m=>m[1].replace(/\\n/g,"\n").replace(/\\"/g,'"')).filter(x=>!buttons.includes(x)&&(/[가-힣]/.test(x)||/[=+×÷²]/.test(x)));
  return t.join("\n")+(buttons.length?"\n[단추] "+buttons.join(" | "):"")}
export const script=(turns:Turn[])=>turns.filter(t=>t.kind!=="lead").map(t=>(t.role==="user"?"학생: ":"쌤: ")+words(t.text)).join("\n\n");
export const students={
  "몰라 학생":"개념을 거의 모르는 중하위권 학생. 어려운 말이 나오면 '몰라', '그게 뭐야'라고 한다. 작은 숫자로 직접 해 보라고 하면 천천히 해낸다. 스스로 규칙을 찾으면 자기 말로 서툴게 말한다.",
  "찍는 학생":"생각하기 싫어서 답만 빨리 알고 싶어 한다. 단추가 있으면 이유 없이 고르고, '그냥 답 알려줘'라고 자주 말한다. 재미있거나 할 만한 질문이면 조금씩 생각한다.",
  "오해하는 학생":"자신 있게 말하지만 흔한 오해를 하나 가지고 있다. 틀렸다는 말만으로는 바꾸지 않고, 자기 생각대로 해 봤을 때 이상한 결과가 나오면 그때 고친다.",
  "잘하는 학생":"기본 개념을 알고 계산도 빠르다. 너무 쉬운 질문에는 '당연히 그렇지'라고 지루해하고, 왜 그런지 묻는 질문에는 깊이 생각한다."} as const;
export const student=(who:keyof typeof students,x:Problem,turns:Turn[])=>call([{role:"system",content:`당신은 한국 고등학생 역할입니다. ${students[who]}\n쌤의 마지막 말에만 답하세요. 실제 채팅처럼 한두 문장, 반말로 짧게 씁니다. 아는 척하거나 쌤을 도와주지 마세요. 역할 밖의 말, 따옴표, 설명은 쓰지 마세요.`},{role:"user",content:`문제:\n${x.text??x.start}\n\n지금까지의 대화:\n${script(turns)}\n\n학생의 다음 말:`}],"low").then(t=>t.trim());
export const RUBRIC=[["discover","스스로 알아냄"],["open","열린 질문"],["follow","학생 말에서 이어감"],["stuck","막힐 때 도움"],["correct","수학이 맞음"],["progress","풀이가 나아감"]] as const;
export async function judge(x:Problem,turns:Turn[]){
  const raw=await call([{role:"system",content:`당신은 소크라테스식 수업을 엄격하게 평가하는 교육 전문가입니다. 후하게 주지 마세요. 먼저 문제를 직접 풀고 대화를 평가하세요.
각 항목은 0~10점입니다.
discover: 쌤이 말해 주지 않고 학생이 핵심을 스스로 알아냈거나 알아 가는가. 정의, 공식, 풀이를 쌤이 먼저 말했으면 3점 아래.
open: 질문이 생각해야 답할 수 있는가. 질문이나 단추에 답이 드러나 있거나 조건을 되풀이하면 되는 질문이면 3점 아래.
follow: 학생이 방금 한 말을 받아 다음 질문을 만드는가.
stuck: 학생이 모르거나 틀렸을 때 더 작은 예나 반례로 스스로 넘게 하는가.
correct: 쌤의 말과 질문이 수학적으로 맞는가. 틀린 말이 있으면 0점.
progress: 엉뚱한 곳을 맴돌지 않고 문제 풀이로 나아가는가.
다른 글 없이 JSON만: {"scores":{"discover":0,"open":0,"follow":0,"stuck":0,"correct":0,"progress":0},"worst":"가장 나쁜 쌤의 말을 그대로","why":"왜 나쁜지 한 문장","better":"그 자리에서 했어야 할 질문","rule":"요구 글에 더하거나 고칠 한 줄"}`},{role:"user",content:`문제:\n${x.text??x.start}\n\n대화:\n${script(turns)}`}],"high");
  const o=JSON.parse(raw.slice(raw.indexOf("{"),raw.lastIndexOf("}")+1));const v=RUBRIC.map(([k])=>Number(o.scores?.[k]));if(v.some(n=>!(n>=0&&n<=10)))throw Error("평가를 읽지 못했어요");
  return {...o,avg:v.reduce((a,b)=>a+b)/v.length} as {scores:Record<string,number>;worst:string;why:string;better:string;rule:string;avg:number}}
export async function grade(x:Problem,answer:string,shot:string){
  const raw=await call([{role:"system",content:fixed.grade},photo(`문제:\n${nameOf(x)}\n${x.text}\n${shot?"(사진은 이 문제가 있는 쪽 전체입니다. 위에 적은 문제만 채점하고, 옮겨 적은 글이 사진과 다르면 사진을 믿으세요.)\n":""}\n학생의 답:\n${answer}`,shot?[shot]:[])],"medium");
  const o=JSON.parse(raw.slice(raw.indexOf("{"),raw.lastIndexOf("}")+1));return {ok:o.ok===true,why:String(o.why??"")}}
export const answerIn=(t:string)=>{const s=t.trim();if(/[?？]|모르|뭐|무엇|알려|왜|맞/.test(s))return null;const m=s.match(/^(?:정답|답)(?:은|이|\s*[:：=]|\s)\s*(.+)$/);if(m)return m[1].replace(/(이에요|예요|입니다)$/,"").trim()||null;return /^([①-⑤]|[1-5]\s*번)(?=$|[\s.,:)이])/.test(s)?s:null};
