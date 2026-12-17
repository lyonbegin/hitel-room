// Browser transport for static GitHub Pages. Original renderers and prompts are unchanged.
// Reuses the upstream endpoint implementations; only server-only fetch headers/CORS are adapted at build.
import { GET as wiki } from "./app/api/wiki/route";
import { GET as photos } from "./app/api/image-search/route";
import { GET as street } from "./app/api/street-route/route";
import instructions from "./generated/system-prompt.txt";
import { withBase } from "./lib/base-path";

const nativeFetch = window.fetch.bind(window);
const keyName = "hitel-photo-dev-api-key-v1";
const model = "gpt-6-luna"; // User's existing low-cost development model.
const jsonError=(message:string,status:number)=>Response.json({error:{message}},{status});

async function chat(req:Request):Promise<Response>{
  let data:any;
  try{data=await req.json();}catch{return jsonError("Invalid request",400);}
  const messages=Array.isArray(data?.messages)?data.messages.flatMap((m:any)=>{
    if(!m||!["user","assistant"].includes(m.role))return [];
    const content=typeof m.content==="string"?m.content:Array.isArray(m.content)?m.content.map((p:any)=>typeof p?.text==="string"?p.text:"").join(""):"";
    return [{role:m.role,content}];
  }).slice(-60):[];
  if(!messages.length)return jsonError("No conversation messages",400);
  let key="";
  try{key=localStorage.getItem(keyName)||"";}catch{}
  if(!key)return jsonError("기존 개인 API 연결을 먼저 열어 주세요.",401);
  let response:Response;
  try{
    response=await nativeFetch("https://api.openai.com/v1/chat/completions",{
      method:"POST",headers:{"Content-Type":"application/json","Authorization":"Bearer "+key,"Accept":"text/event-stream"},
      body:JSON.stringify({model,messages:[{role:"system",content:instructions},...messages],stream:true,reasoning_effort:"low",max_completion_tokens:16000}),
      credentials:"omit",redirect:"error",signal:req.signal
    });
  }catch(e){return jsonError(req.signal.aborted?"Request canceled":"OpenAI API connection failed",502);}
  if(!response.ok)return jsonError("OpenAI API HTTP "+response.status,response.status);
  if(!response.body)return jsonError("OpenAI returned no response stream",502);
  const reader=response.body.getReader(),decoder=new TextDecoder(),encoder=new TextEncoder(),id="msg_"+Date.now();
  const body=new ReadableStream<Uint8Array>({
    async start(controller){
      const emit=(event:any)=>controller.enqueue(encoder.encode("data: "+JSON.stringify(event)+"\n\n"));
      let text="",buffer="";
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
          emit({type:"response.output_text.delta",item_id:id,output_index:0,content_index:0,delta});
        };
        while(true){
          const {value,done}=await reader.read();
          buffer+=done?decoder.decode():decoder.decode(value,{stream:true});
          const parts=buffer.split("\n");buffer=parts.pop()||"";parts.forEach(consume);
          if(done){if(buffer)consume(buffer);break;}
        }
        if(!text.trim())throw Error("OpenAI returned an empty response");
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
