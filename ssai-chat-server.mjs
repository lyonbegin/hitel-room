import {Readable} from 'node:stream';
import {pipeline} from 'node:stream/promises';

// SSAI uses the existing photo solver's server credential and model.
// The photo-solver route and its access-code policy stay unchanged.
const ORIGIN='https://lyonbegin.github.io';
const MODEL='gpt-6-luna';
const EFFORT=new Set(['none','low','medium','high','xhigh','max']);
const MAX_BODY=12_000_000;
const MAX_TEXT=480_000;
const IMAGE=/^data:image\/(jpeg|png|webp|gif);base64,[A-Za-z0-9+/=]+$/;
export const SSAI_CHAT_PATH='/api/ssai/chat';
export function makeSSAIChat({env=process.env,fetcher=globalThis.fetch,clock=Date.now}={}){
  let active=0;
  const requests=[];
  function limit(name,fallback){
    const value=Number(env[name]);
    return Number.isSafeInteger(value)&&value>0?value:fallback;
  }
  function clean(body){
    if(body?.model!==MODEL||body?.stream!==true||!Array.isArray(body.messages)
      ||body.messages.length<2||body.messages.length>61||body.messages[0]?.role!=='system'
      ||body.messages.at(-1)?.role!=='user'||!EFFORT.has(body.reasoning_effort))return null;
    let textSize=0,images=0;
    const messages=[];
    for(const [index,m] of body.messages.entries()){
      if(!m||!(index===0?m.role==='system':['user','assistant'].includes(m.role)))return null;
      if(typeof m.content==='string'){
        textSize+=m.content.length;messages.push({role:m.role,content:m.content});
      }else if(m.role==='user'&&Array.isArray(m.content)&&m.content.length<=4&&m.content.length>0){
        const content=[];
        for(const part of m.content){
          if(part?.type==='text'&&typeof part.text==='string'){
            textSize+=part.text.length;content.push({type:'text',text:part.text});
          }else if(part?.type==='image_url'&&typeof part.image_url?.url==='string'&&part.image_url.url.length<=3_200_000&&IMAGE.test(part.image_url.url)){
            if(++images>9)return null;
            content.push({type:'image_url',image_url:{url:part.image_url.url,detail:'high'}});
          }else return null;
        }
        messages.push({role:m.role,content});
      }else return null;
      if(textSize>MAX_TEXT)return null;
    }
    return {model:MODEL,messages,stream:true,reasoning_effort:body.reasoning_effort,max_completion_tokens:16000};
  }
  return async function ssaiChat(req,res){
    const fail=(status,code)=>{
      if(res.destroyed)return;
      if(res.headersSent){res.destroy();return;}
      res.writeHead(status,{'Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store'});
      res.end(JSON.stringify({error:{code}}));
    };
    const origin=req.headers.origin;
    if(origin&&origin!==ORIGIN)return fail(403,'ORIGIN_DENIED');
    if(origin){res.setHeader('Access-Control-Allow-Origin',ORIGIN);res.setHeader('Vary','Origin');}
    res.setHeader('Access-Control-Allow-Methods','GET, POST, OPTIONS');
    res.setHeader('Access-Control-Allow-Headers','Content-Type, Accept');
    if(req.method==='OPTIONS'){res.writeHead(204);res.end();return;}
    const key=env.HITEL_PHOTO_OPENAI_API_KEY;
    if(req.method==='GET'){
      res.writeHead(key?200:503,{'Content-Type':'application/json','Cache-Control':'no-store'});
      return res.end(JSON.stringify({service:'ssai-chat',version:1,ready:!!key}));
    }
    if(req.method!=='POST')return fail(405,'METHOD_NOT_ALLOWED');
    if(!key)return fail(503,'AI_NOT_CONFIGURED');
    if(!String(req.headers['content-type']||'').startsWith('application/json'))return fail(415,'JSON_ONLY');
    if(Number(req.headers['content-length'])>MAX_BODY)return fail(413,'REQUEST_TOO_LARGE');
    const now=clock();
    while(requests.length&&requests[0]<now-86_400_000)requests.shift();
    // Match the original pilot defaults; operators can adjust the bounded quota.
    if(requests.length>=limit('SSAI_CHAT_DAILY_LIMIT',30)
       ||requests.filter(t=>t>now-60000).length>=limit('SSAI_CHAT_MINUTE_LIMIT',5)
       ||active>=limit('SSAI_CHAT_CONCURRENCY',2))return fail(429,'TEST_LIMIT');
    // Reserve a slot before accepting the body to enforce concurrency.
    active++;requests.push(now);
    const controller=new AbortController();
    const timer=setTimeout(()=>controller.abort(),85000);
    const closed=()=>controller.abort();
    res.on('close',closed);
    try{
      let raw,size=0;const parts=[];
      try{
        for await(const chunk of req){
          size+=chunk.length;if(size>MAX_BODY)return fail(413,'REQUEST_TOO_LARGE');
          parts.push(chunk);
        }
        raw=JSON.parse(Buffer.concat(parts).toString('utf8'));
      }catch{return fail(400,'BAD_JSON');}
      const payload=clean(raw);
      if(!payload)return fail(400,'INVALID_REQUEST');
      const upstream=await fetcher('https://api.openai.com/v1/chat/completions',{
        method:'POST',redirect:'error',signal:controller.signal,
        headers:{'Content-Type':'application/json','Accept':'text/event-stream','Authorization':'Bearer '+key},
        body:JSON.stringify(payload)
      });
      if(!upstream.ok){await upstream.body?.cancel();return fail(upstream.status,'OPENAI_UPSTREAM_ERROR');}
      if(!upstream.body||!upstream.headers.get('content-type')?.includes('text/event-stream')){
        await upstream.body?.cancel();return fail(502,'INVALID_UPSTREAM_STREAM');
      }
      res.writeHead(200,{'Content-Type':'text/event-stream; charset=utf-8','Cache-Control':'no-cache, no-transform','X-Accel-Buffering':'no'});
      res.flushHeaders();
      await pipeline(Readable.fromWeb(upstream.body),res,{signal:controller.signal});
    }catch{fail(502,'OPENAI_CONNECTION_ERROR');}
    finally{clearTimeout(timer);res.off('close',closed);active--;}
  };
}
export const ssaiChat=makeSSAIChat();

