// 튜닝 도구의 작은 서버. 화면을 주고, 대화 요청을 쌤 서버로 넘긴다. API 키는 이 서버에도 화면에도 없다
const env=process.env,CODE=env.LAB_CODE??"",RELAY=env.RELAY??"https://ssam-server-production.up.railway.app",DEVICE=env.LAB_DEVICE??"tutor-lab";
if(CODE.length<8){console.error("LAB_CODE를 8자 넘게 정해 주세요. 없으면 누구나 API를 쓰게 되어 열지 않습니다.");process.exit(1)}
const key=new Bun.CryptoHasher("sha256").update("lab|"+CODE).digest("hex"),root=import.meta.dir+"/public/";
const same=(a:string,b:string)=>a.length===b.length&&crypto.timingSafeEqual?.(Buffer.from(a),Buffer.from(b))!==false&&a===b;
// 올린 교재는 이 서버에만 두고 최근 다섯 권만 남긴다. 다시 배포하면 지워진다
import {mkdirSync,readdirSync,statSync,unlinkSync} from "node:fs";
const shelf=(env.LAB_DATA??"/tmp/ssam-lab")+"/";mkdirSync(shelf,{recursive:true});
const books=()=>readdirSync(shelf).filter(n=>n.endsWith(".pdf")).sort((a,b)=>statSync(shelf+b).mtimeMs-statSync(shelf+a).mtimeMs);
const tries=new Map<string,number[]>();
const page=(m="")=>new Response(`<!doctype html><meta charset=utf-8><meta name=viewport content="width=device-width"><title>쌤 튜닝</title><body style="font:16px system-ui;display:grid;place-items:center;height:90vh"><form method=post action=/in><p>들어가는 말</p><input name=code autofocus aria-label="들어가는 말" style="font-size:18px;padding:8px"> <button style="font-size:18px;padding:8px 14px">열기</button><p>${m}</p></form>`,{status:m?401:200,headers:{"content-type":"text/html; charset=utf-8"}});
Bun.serve({port:Number(env.PORT??3100),hostname:"0.0.0.0",maxRequestBodySize:100_000_000,idleTimeout:255,async fetch(req,s){
  const u=new URL(req.url),ip=req.headers.get("x-real-ip")??s.requestIP(req)?.address??"";
  if(u.pathname==="/health")return new Response("ok");
  if(u.pathname==="/in"&&req.method==="POST"){
    const now=Date.now(),t=(tries.get(ip)??[]).filter(x=>now-x<600_000);if(t.length>=10)return page("잠시 뒤에 다시 해 주세요.");
    if(!same(String((await req.formData()).get("code")??"").trim(),CODE)){t.push(now);tries.set(ip,t);return page("말이 달라요.")}
    return new Response(null,{status:303,headers:{location:"/","set-cookie":`lab=${key}; Path=/; HttpOnly; SameSite=Strict; Max-Age=604800${req.headers.get("x-forwarded-proto")==="https"?"; Secure":""}`}})}
  if(!(req.headers.get("cookie")??"").split(/;\s*/).includes("lab="+key))return u.pathname==="/"?page():new Response("먼저 들어와 주세요",{status:401});
  if(u.pathname==="/api/chat"&&req.method==="POST"){
    s.timeout(req,0);
    try{const r=await fetch(RELAY+"/v1/ai/chat",{method:"POST",signal:req.signal,headers:{"content-type":"application/json",accept:"text/event-stream","x-ssam-device":DEVICE},body:await req.text()});
      return new Response(r.body,{status:r.status,headers:{"content-type":r.headers.get("content-type")??"text/plain","cache-control":"no-store","x-accel-buffering":"no"}})}
    catch(e){return Response.json({error:"쌤 서버에 닿지 못했어요: "+(e as Error).message},{status:502})}}
  if(u.pathname==="/api/books"){
    if(req.method==="GET"){const n=u.searchParams.get("name");if(!n)return Response.json(books());return books().includes(n)?new Response(Bun.file(shelf+n)):new Response("",{status:404})}
    if(req.method==="POST"){const n=(u.searchParams.get("name")??"").replace(/[^\p{L}\p{N} ._()-]/gu,"").replace(/\.pdf$/i,"").slice(0,80)||"교재",d=new Uint8Array(await req.arrayBuffer());
      if(new TextDecoder("latin1").decode(d.slice(0,1024)).indexOf("%PDF-")<0)return Response.json({error:"PDF가 아니에요"},{status:400});
      await Bun.write(shelf+n+".pdf",d);for(const o of books().slice(5))unlinkSync(shelf+o);return Response.json(books())}}
  if(req.method!=="GET")return new Response("",{status:405});
  const p=u.pathname==="/"?"index.html":decodeURIComponent(u.pathname.slice(1));if(p.includes(".."))return new Response("",{status:404});
  const f=Bun.file(root+p);return await f.exists()?new Response(f):new Response("없어요",{status:404});
}});
console.log("쌤 튜닝 도구가 열렸어요");
