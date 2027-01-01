(function(root){
"use strict";
async function generate({endpoint="/v1/ai/chat",prompt,question="",image="",effort="medium",device="ssam-visual-lab",signal,fetchImpl=fetch}){
 if(!question.trim()&&!image)throw Error("문제 글 또는 사진을 입력해 주세요.");
 let content=image?[{type:"text",text:question||"첨부 문제를 읽어 수업 JSON을 설계하세요."},{type:"image_url",image_url:{url:image}}]:question;
 let r=await fetchImpl(endpoint,{method:"POST",headers:{"content-type":"application/json","x-ssam-device":device},body:JSON.stringify({messages:[{role:"system",content:prompt},{role:"user",content}],reasoning_effort:effort,usage:true,json:true,long:true}),signal});
 if(!r.ok)throw Error("API HTTP "+r.status+" "+(await r.text()).slice(0,350));
 let raw="",usage=null,completed=false;
 if((r.headers.get("content-type")||"").includes("application/json")){let j=await r.json();if(j.error)throw Error(j.error.message||String(j.error));if(j.choices){raw=j.choices[0]?.message?.content||"";usage=j.usage;completed=true}else if(j.v===2){raw=JSON.stringify(j);completed=true}}
 else{if(!r.body)throw Error("API 응답 본문이 없습니다.");let reader=r.body.getReader(),decoder=new TextDecoder(),buf="";
  function parse(line){if(!line.startsWith("data:"))return;let d=line.slice(5).trim();if(!d)return;if(d==="[DONE]"){completed=true;return}let j=JSON.parse(d);if(j.error)throw Error(j.error.message||String(j.error));if(j.usage)usage=j.usage;let ch=j.choices?.[0];if(ch?.delta?.content)raw+=ch.delta.content;if(ch?.finish_reason){if(ch.finish_reason!=="stop")throw Error("API 응답 중단: "+ch.finish_reason);completed=true}}
  while(true){let {done,value}=await reader.read();buf+=decoder.decode(value||new Uint8Array(),{stream:!done});let lines=buf.split(/\r?\n/);buf=lines.pop();for(let l of lines)parse(l);if(done){if(buf.trim())parse(buf);break}}
 }
 if(!completed||!raw.trim())throw Error("완전한 JSON 응답을 받지 못했습니다.");
 let json;try{json=JSON.parse(raw.trim().replace(/^\x60{3}(?:json)?\s*/i,"").replace(/\s*\x60{3}$/,""))}catch{throw Error("API의 응답이 JSON 형식이 아닙니다.")}
 return {lesson:json,raw,usage,bytes:new TextEncoder().encode(raw).length};
}
root.SSAMApi={generate};
})(typeof module!=="undefined"?module.exports:globalThis);
