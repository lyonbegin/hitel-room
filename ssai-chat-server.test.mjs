import {createServer} from 'node:http';
import {once} from 'node:events';
import assert from 'node:assert/strict';
import {makeSSAIChat,SSAI_CHAT_PATH} from './ssai-chat-server.mjs';

const env={HITEL_PHOTO_OPENAI_API_KEY:'test-only-value',SSAI_CHAT_DAILY_LIMIT:'10',SSAI_CHAT_MINUTE_LIMIT:'10'};
const calls=[];
const app=makeSSAIChat({env,fetcher:async(url,options)=>{
  calls.push({url,headers:options.headers,body:JSON.parse(options.body)});
  return new Response('data: {"choices":[{"delta":{"content":"연결 확인"}}]}\n\ndata: [DONE]\n\n',{headers:{'Content-Type':'text/event-stream'}});
}});
const server=createServer(app);
server.listen(0,'127.0.0.1');await once(server,'listening');
const base='http://127.0.0.1:'+server.address().port+SSAI_CHAT_PATH,origin='https://lyonbegin.github.io';
const body={model:'gpt-6-luna',stream:true,reasoning_effort:'low',messages:[
  {role:'system',content:'OpenUI instruction'},
  {role:'user',content:'처음 질문'},
  {role:'assistant',content:'이전 답변'},
  {role:'user',content:[{type:'text',text:'사진 설명'},{type:'image_url',image_url:{url:'data:image/png;base64,YQ=='}}]}
]};
const post=(value=body,source=origin)=>fetch(base,{method:'POST',headers:{Origin:source,'Content-Type':'application/json'},body:JSON.stringify(value)});
try{
  let r=await fetch(base);assert.deepEqual(await r.json(),{service:'ssai-chat',version:1,ready:true});
  r=await fetch(base,{method:'OPTIONS',headers:{Origin:origin}});
  assert.equal(r.status,204);assert.equal(r.headers.get('Access-Control-Allow-Origin'),origin);
  r=await post(body,'https://other.invalid');assert.equal(r.status,403);
  r=await post({...body,model:'other-model'});assert.equal(r.status,400);
  r=await post({...body,messages:[{role:'system',content:'prompt'},{role:'user',content:[{type:'image_url',image_url:{url:'https://other.invalid/secret'}}]}]});assert.equal(r.status,400);
  assert.equal(calls.length,0);
  r=await post();assert.equal(r.status,200);
  const result=await r.text();assert.match(result,/연결 확인/);assert.match(result,/\[DONE\]/);assert(!result.includes(env.HITEL_PHOTO_OPENAI_API_KEY));
  assert.equal(calls.length,1);assert.equal(calls[0].url,'https://api.openai.com/v1/chat/completions');
  assert.equal(calls[0].headers.Authorization,'Bearer '+env.HITEL_PHOTO_OPENAI_API_KEY);
  assert.equal(calls[0].body.messages[2].content,'이전 답변');assert.equal(calls[0].body.messages[3].content[1].image_url.detail,'high');
  assert.equal(calls[0].body.max_completion_tokens,16000);
  delete env.HITEL_PHOTO_OPENAI_API_KEY;
  r=await post();assert.equal(r.status,503);
  assert.equal(calls.length,1);
  console.log('PASS server environment only, CORS, model limits, history, photo and stream');
}finally{server.close();await once(server,'close');}

