// Explicitly opt in. This calls the existing production AI endpoint five times.
import {promptFor, parseJSON, validateLesson, assessStructure} from "../structured-core.mjs";
import {HTML_SYSTEM, HTML_REQUEST} from "../structured-baseline.mjs";
import {EXAMPLES} from "../structured-examples.mjs";

if(process.env.SSAM_LIVE_BENCHMARK!=="1")throw Error("실제 API 시험은 명시적으로 활성화해야 합니다.");
const endpoint="https://ssam-server-production.up.railway.app/v1/ai/chat";
const fields={geometry:"수학 · 도형",english:"영어",science:"과학"};
async function request(system,user){
  const start=Date.now();
  const r=await fetch(endpoint,{method:"POST",signal:AbortSignal.timeout(300000),
    headers:{"content-type":"application/json","x-ssam-device":"ssam-structured-benchmark"},
    // The currently deployed server reports usage on its long-response route.
    body:JSON.stringify({messages:[{role:"system",content:system},{role:"user",content:user}],reasoning_effort:"low",long:true})});
  if(!r.ok){const e=Error("HTTP "+r.status+" "+(await r.text()).slice(0,250));e.status=r.status;throw e;}
  const body=await r.text();let raw="",usage=null,done=false;
  for(const line of body.split("\n")){
    if(!line.startsWith("data:"))continue;
    const s=line.slice(5).trim();if(s==="[DONE]"){done=true;continue;}
    const j=JSON.parse(s);if(j.error)throw Error(j.error.message||"AI 오류");
    if(j.usage)usage=j.usage;
    const c=j.choices?.[0];if(c?.delta?.content)raw+=c.delta.content;
    if(c?.finish_reason&&c.finish_reason!=="stop")throw Error("응답 중단 "+c.finish_reason);
  }
  if(!done||!raw)throw Error("응답 미완료");
  return {raw,usage,ms:Date.now()-start,bytes:new TextEncoder().encode(raw).length};
}
const cases=[
  {example:EXAMPLES[0],variant:"A"},
  {example:EXAMPLES[0],variant:"B"},
  {example:EXAMPLES[3],variant:"B"},
  {example:EXAMPLES[4],variant:"B"},
  {example:EXAMPLES[0],variant:"HTML"}
];
const summary=[];
for(const {example,variant} of cases){
  if(process.env.SSAM_BENCH_CASES==="B"&&variant!=="B")continue;
  if(process.env.SSAM_BENCH_CASES==="G"&&(variant!=="B"||example.profile!=="geometry"))continue;
  const name=example.profile+"-"+variant;
  try{
    const html=variant==="HTML";
    const result=await request(html?HTML_SYSTEM:promptFor(example.profile,variant),
      html?HTML_REQUEST+"\n원문 문제\n"+example.source:"원문 문제\n"+example.source+"\n분야 선택 "+fields[example.profile]);
    const {raw,usage,ms,bytes}=result;
    let lesson=null,validation="HTML";
    if(!html){
      try{lesson=validateLesson(parseJSON(raw));validation=lesson.review?"판독 확인 필요":"통과";}
      catch(e){validation=e.message;}
    }
    const row={name,usage,ms,bytes,validation,...(lesson&&!lesson.review?{structure:assessStructure(lesson)}:{})};
    summary.push(row);
    console.log("BENCH_RESULT "+JSON.stringify(row));
    if(lesson)console.log("BENCH_LESSON "+JSON.stringify({name,lesson}));
    else if(!html)console.log("BENCH_INVALID "+JSON.stringify({name,raw:raw.slice(0,12000)}));
  }catch(e){
    summary.push({name,error:e.message});console.log("BENCH_ERROR "+JSON.stringify({name,error:e.message}));
    if([401,403,429].includes(e.status)||e.name==="TimeoutError")break;
  }
}
console.log("BENCH_SUMMARY "+JSON.stringify(summary));
if(summary.some(x=>x.error||(!x.name.endsWith("HTML")&&x.validation!=="통과")))process.exitCode=1;
