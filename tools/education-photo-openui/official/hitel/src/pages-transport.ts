// Browser transport for static GitHub Pages. Keep original renderers and language specification.
// Reuses the upstream endpoint implementations; only server-only fetch headers/CORS are adapted at build.
import { GET as wiki } from "./app/api/wiki/route";
import { GET as photos } from "./app/api/image-search/route";
import { GET as street } from "./app/api/street-route/route";
import instructions from "./generated/system-prompt.txt";
import { withBase } from "./lib/base-path";

const nativeFetch = window.fetch.bind(window);
import { demo } from "./demo";
export const EFFORTS=["none","low","medium","high","xhigh","max"] as const;
type Effort=typeof EFFORTS[number];
const effortKey="hitel-life-reasoning-effort-v1";
let currentEffort:Effort="low";
export function getEffort():Effort{
  try{const v=localStorage.getItem(effortKey);if(EFFORTS.includes(v as Effort))currentEffort=v as Effort;}catch{}
  return currentEffort;
}
export function setEffort(level:Effort){
  if(!EFFORTS.includes(level))return;
  currentEffort=level;try{localStorage.setItem(effortKey,level);}catch{}
}
const prompt="당신은 HITEL 한국 생활·여행 비서입니다. 사용자 언어로 답하고, 교통·숙박·맛집·쇼핑·쿠폰·접근성·전화 예약을 도와주세요. 조건이 부족하면 한 가지씩 물어보세요. 실시간 조회나 통화, 예약, 결제 권한이 없습니다. 확인되지 않은 영업정보·혜택을 만들거나 처리 완료로 표시하지 마세요. 네이버 지도 검색 링크와 통화용 문구를 제공하세요. 출력은 OpenUI 프로그램입니다.";
const jsonError=(message:string,status:number)=>Response.json({error:{message}},{status});

async function chat(req:Request):Promise<Response>{
  let data:any;
  try{data=await req.json();}catch{return jsonError("Invalid request",400);}
  const messages=Array.isArray(data?.messages)?data.messages.flatMap((m:any)=>{
    if(!m||!["user","assistant"].includes(m.role))return [];
    if(typeof m.content==="string")return [{role:m.role,content:m.content}];
    if(!Array.isArray(m.content))return [];
    if(m.role==="assistant")return [{role:m.role,content:m.content.map((p:any)=>typeof p?.text==="string"?p.text:"").join("")}];
    const content=m.content.flatMap((p:any)=>{
      if(typeof p?.text==="string")return [{type:"text",text:p.text}];
      if(p?.type==="input_image"&&typeof p.image_url==="string"&&/^data:image\/(jpeg|png|webp|gif);base64,[A-Za-z0-9+/=]+$/.test(p.image_url))
        return [{type:"image_url",image_url:{url:p.image_url,detail:"high"}}];
      return [];
    });
    return content.length?[{role:m.role,content}]:[];
  }).slice(-60):[];
  if(!messages.length)return jsonError("No conversation messages",400);
  let response:Response;
  try {
    response=(window as any).liveAgent ? await nativeFetch("/api/life-chat",{
      method:"POST",headers:{"Content-Type":"application/json"},
      body:JSON.stringify({messages:[{role:"system",content:instructions+"\n"+prompt},...messages],reasoning_effort:getEffort()}),signal:req.signal
    }):demo(messages);
  }catch{return jsonError("API 연결 오류",502)}
  if(!response.ok)return jsonError("OpenAI API HTTP "+response.status,response.status);
  if(!response.body)return jsonError("OpenAI returned no response stream",502);
  const reader=response.body.getReader(),decoder=new TextDecoder(),encoder=new TextEncoder(),id="msg_"+Date.now();
  const body=new ReadableStream<Uint8Array>({
    async start(controller){
      const emit=(event:any)=>controller.enqueue(encoder.encode("data: "+JSON.stringify(event)+"\n\n"));
      let text="",buffer="";
        let streamingProgram=new URLSearchParams(location.search).get("ssam")!=="1";
        const output=(delta:string)=>emit({type:"response.output_text.delta",item_id:id,output_index:0,content_index:0,delta});
      try{
        emit({type:"response.output_item.added",item:{id,type:"message",role:"assistant",content:[],status:"in_progress"},output_index:0});
        const consume=(line:string)=>{
          if(!line.startsWith("data:"))return;
          const raw=line.slice(5).trim();if(!raw||raw==="[DONE]")return;
          let event:any;try{event=JSON.parse(raw);}catch{return;}
          if(event.error)throw Error("OpenAI stream error");
          const delta=event.choices?.[0]?.delta?.content;
          if(typeof delta!=="string"||!delta)return;
          text+=delta;
          if(streamingProgram)output(delta);
          else if(/(?:^|\n)\s*[a-zA-Z_]\w*\s*=\s*[A-Z]\w*\s*\(/.test(text)){
            streamingProgram=true;output(text);
          }
        };
        while(true){
          const {value,done}=await reader.read();
          buffer+=done?decoder.decode():decoder.decode(value,{stream:true});
          const parts=buffer.split("\n");buffer=parts.pop()||"";parts.forEach(consume);
          if(done){if(buffer)consume(buffer);break;}
        }
        if(!text.trim())throw Error("OpenAI returned an empty response");
        if(!streamingProgram){
          text='root = Col([answer])\nanswer = Text('+JSON.stringify(text)+')';
          output(text);
        }
        emit({type:"response.output_text.done",item_id:id,output_index:0,content_index:0,text});
        emit({type:"response.completed"});
        controller.close();
      }catch(e){try{controller.error(e);}catch{}}
      finally{await reader.cancel().catch(()=>{});reader.releaseLock();}
    },
    cancel(){return reader.cancel().catch(()=>{});}
  });
  return new Response(body,{headers:{"Content-Type":"text/event-stream; charset=utf-8","Cache-Control":"no-cache"}});
}

const endpoints=new Map<string,(req:Request)=>Promise<Response>>([
  [withBase("/api/chat"),chat],[withBase("/api/wiki"),wiki],
  [withBase("/api/image-search"),photos],[withBase("/api/street-route"),street],
]);
// No proxy service, no Railway. Only the upstream demo's four same-origin routes are intercepted.
window.fetch=(input:RequestInfo|URL,init?:RequestInit)=>{
  const url=new URL(input instanceof Request?input.url:String(input),location.href);
  const handler=url.origin===location.origin?endpoints.get(url.pathname):undefined;
  if(!handler)return nativeFetch(input,init);
  return handler(new Request(input instanceof Request?input:url.href,init));
};
