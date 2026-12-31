// 문제 사진과 글을 그대로 보내 HTML 수업 하나를 받고, 격리된 iframe에서 연다
import * as pdf from "pdfjs-dist";
import {call,photo,type Used} from "./core";
import system from "../html-system.txt" with {type:"text"};
import request from "../html-request.txt" with {type:"text"};
pdf.GlobalWorkerOptions.workerSrc="./pdf.worker.mjs";
type Lesson={name:string;at:number;effort:string;secs:number;won:number;html:string};
const $=<T extends HTMLElement=HTMLElement>(id:string)=>document.getElementById(id) as T;
const load=<X,>(k:string,d:X):X=>{try{return JSON.parse(localStorage.getItem(k)??"")??d}catch{return d}};
const keep=(k:string,v:unknown)=>{try{localStorage.setItem(k,JSON.stringify(v));return true}catch{return false}};
const base={system:system.trim(),request:request.trim()},text={...base,...load("html-text",{})};
let doc:pdf.PDFDocumentProxy|null=null,page=0,shot="",name="",busy:AbortController|null=null,lessons=load<Lesson[]>("html-lessons",[]),open=-1;
const sys=$<HTMLTextAreaElement>("system"),req=$<HTMLTextAreaElement>("request"),no=$<HTMLInputElement>("no"),effort=$<HTMLSelectElement>("effort"),num=$<HTMLInputElement>("page");
const fill=()=>{sys.value=text.system;req.value=text.request};fill();
const write=()=>{text.system=sys.value;text.request=req.value;keep("html-text",text)};sys.oninput=req.oninput=write;
$("reset").onclick=()=>{Object.assign(text,base);fill();write()};
const say=(t:string,bad=false)=>{$("state").textContent=t;$("state").className=bad?"err":""};
const ready=()=>{($("make") as HTMLButtonElement).disabled=!shot||!!busy;$("stop").hidden=!busy;const img=$<HTMLImageElement>("shot");img.hidden=!shot;if(shot)img.src=shot};
const jpeg=(w:number,h:number,draw:(k:CanvasRenderingContext2D)=>unknown)=>{const c=document.createElement("canvas");c.width=Math.round(w);c.height=Math.round(h);const k=c.getContext("2d")!;k.fillStyle="#fff";k.fillRect(0,0,c.width,c.height);return Promise.resolve(draw(k)).then(()=>c.toDataURL("image/jpeg",.88))};
let turn=0;
const go=async(i:number)=>{const mine=++turn;page=Math.max(0,Math.min(doc!.numPages-1,i));num.value=String(page+1);const g=await doc!.getPage(page+1),b=g.getViewport({scale:1}),v=g.getViewport({scale:Math.min(2000/Math.max(b.width,b.height),4)});const s=await jpeg(v.width,v.height,k=>g.render({canvasContext:k,viewport:v}).promise);if(mine===turn){shot=s;ready()}};
/** 번호가 붙고 무엇을 하라고 시키는 글이 있는 쪽을 찾는다. 글을 꺼낼 수 없는 PDF면 그대로 둔다 */
const hop=async(from:number)=>{for(let i=from;i<doc!.numPages;i++){const t=(await (await doc!.getPage(i+1)).getTextContent()).items as any[];let w="";for(const o of t)w+=o.str+(o.hasEOL?"\n":"");
  if(/^\s*(?:문제\s*)?\d{1,3}(?:\s*[.)]|[ \t])\s*\S/m.test(w)&&/구하시오|구하여라|계산하시오|정리하시오|고르시오|나타내시오|푸시오|하여라|하시오|것은\?|값은\?|①/.test(w.replace(/[ \t]/g,"")))return i}return -1};
$<HTMLInputElement>("file").onchange=async e=>{const f=(e.target as HTMLInputElement).files?.[0];if(!f)return;name=f.name;$("name").textContent=f.name;shot="";doc=null;turn++;ready();say("파일을 여는 중");
  try{if(f.type==="application/pdf"||/\.pdf$/i.test(f.name)){doc=await pdf.getDocument({data:await f.arrayBuffer(),cMapUrl:"./cmaps/",cMapPacked:true,standardFontDataUrl:"./standard_fonts/",isEvalSupported:false}).promise;$("count").textContent=`/ ${doc.numPages}쪽`;num.max=String(doc.numPages);const at=await hop(0);await go(Math.max(0,at));say(at<0?"문제가 있는 쪽을 찾지 못했어요. 쪽을 골라 주세요.":`${at+1}쪽에서 문제를 찾았어요.`)}
    else{const b=await createImageBitmap(f),k=Math.min(1,2000/Math.max(b.width,b.height));shot=await jpeg(b.width*k,b.height*k,c=>c.drawImage(b,0,0,b.width*k,b.height*k));say("")}}
  catch(x){say("파일을 열지 못했어요. "+(x as Error).message,true)}$("pages").hidden=!doc;ready()};
$("prev").onclick=()=>go(page-1);$("next").onclick=()=>go(page+1);num.onchange=()=>go(+num.value-1);
$("hop").onclick=async()=>{const i=await hop(page+1);if(i<0)say("뒤에는 문제가 있는 쪽을 찾지 못했어요.");else{await go(i);say(`${i+1}쪽에서 문제를 찾았어요.`)}};
/** 받은 글에서 HTML만 꺼낸다. 끝까지 오지 않았으면 빈 글 */
const pull=(raw:string)=>{const a=raw.search(/<!doctype html/i),z=raw.toLowerCase().lastIndexOf("</html>");return a<0||z<a?"":raw.slice(a,z+7)};
// 격리된 iframe에서는 저장소와 확인창이 막혀 단추가 멈출 수 있어 대신할 것을 넣고, 바깥으로 나가는 길은 모두 막는다
const guard=`<meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data: blob:; font-src data:; media-src data: blob:; form-action 'none'"><script>(()=>{const tell=m=>parent.postMessage({ssamLesson:String(m).slice(0,300)},"*");addEventListener("error",e=>tell(e.message||"그림이나 파일을 열지 못함"),true);addEventListener("unhandledrejection",e=>tell(e.reason&&e.reason.message||e.reason));
const shelf=()=>{const m=new Map;return{getItem:k=>m.has(String(k))?m.get(String(k)):null,setItem:(k,v)=>{m.set(String(k),String(v))},removeItem:k=>{m.delete(String(k))},clear:()=>m.clear(),key:i=>[...m.keys()][i]??null,get length(){return m.size}}};for(const k of ["localStorage","sessionStorage"]){const s=shelf();Object.defineProperty(window,k,{configurable:true,get:()=>s})}
window.confirm=()=>true;window.alert=t=>{const d=document.createElement("div");d.setAttribute("role","alert");d.textContent=t;d.style.cssText="position:fixed;left:12px;right:12px;bottom:12px;padding:12px 16px;background:#22284e;color:#fff;border-radius:8px;z-index:2147483647";document.body.append(d);setTimeout(()=>d.remove(),4000)};
const send=(f,b)=>{if(f.noValidate||b&&b.formNoValidate||f.reportValidity())f.dispatchEvent(new SubmitEvent("submit",{bubbles:true,cancelable:true,submitter:b||null}))};
addEventListener("click",e=>{const b=e.target.closest&&e.target.closest("button,input[type=submit]");if(b&&b.form&&b.type==="submit"&&!e.defaultPrevented){e.preventDefault();send(b.form,b)}});
addEventListener("keydown",e=>{const t=e.target;if(e.key==="Enter"&&!e.isComposing&&!e.defaultPrevented&&t.form&&t.tagName==="INPUT"&&!/^(submit|button|reset|checkbox|radio|range|file)$/.test(t.type)){e.preventDefault();const b=t.form.querySelector("button:not([type]),button[type=submit],input[type=submit]");b?b.click():send(t.form)}});})()</script>`;
const show=(i:number)=>{const l=lessons[i];if(!l)return;open=i;$("note").textContent="";$("bar").hidden=false;const f=document.createElement("iframe");f.title="AI가 만든 수업";f.setAttribute("sandbox","allow-scripts");f.referrerPolicy="no-referrer";f.srcdoc=l.html.replace(/<!doctype html[^>]*>/i,m=>m+guard);$("stage").replaceChildren(f);list()};
addEventListener("message",e=>{const f=$("stage").querySelector("iframe");if(f&&e.source===f.contentWindow&&typeof e.data?.ssamLesson==="string")$("note").textContent="수업 안에서 오류가 났어요: "+e.data.ssamLesson});
const list=()=>$("list").replaceChildren(...lessons.map((l,i)=>{const b=document.createElement("button");b.textContent=`${l.name} · ${l.effort} · ${l.secs}초 · 약 ${l.won}원`;b.setAttribute("aria-pressed",String(i===open));b.onclick=()=>{show(i);$("stage").scrollIntoView({block:"nearest"})};return b}));list();
$("again").onclick=()=>show(open);$("width").onclick=()=>{$("width").textContent=$("stage").classList.toggle("phone")?"넓게 보기":"폰 폭으로 보기"};
$("save").onclick=()=>{const l=lessons[open];if(!l)return;const a=document.createElement("a");a.href=URL.createObjectURL(new Blob([l.html],{type:"text/html"}));a.download="ssam-lesson.html";a.click();setTimeout(()=>URL.revokeObjectURL(a.href),5000)};
$("stop").onclick=()=>busy?.abort();
$("make").onclick=async()=>{const a=busy=new AbortController(),t=performance.now(),deep=effort.value,n=no.value.trim(),title=(doc?`${page+1}쪽`:name)+(n?` ${n}번`:"");let used:Used={in:0,out:0},size=0;ready();
  const secs=()=>Math.round((performance.now()-t)/1000),tick=()=>say(size?`HTML을 쓰는 중 · ${size.toLocaleString()}자 · ${secs()}초`:`문제를 읽고 생각하는 중 · ${secs()}초`);tick();const clock=setInterval(tick,1000);
  try{const raw=await call([{role:"system",content:text.system},photo(text.request+(n?`\n\n사진에서 ${n}번 문제만 다루십시오.`:""),[shot])],deep,s=>{size=s.length},a.signal,{long:true,used:u=>{used=u}});
    const html=pull(raw);if(!html)throw Error("완성된 HTML이 오지 않았어요. 받은 글: "+raw.slice(0,80));
    lessons=[{name:title,at:Date.now(),effort:deep,secs:secs(),won:Math.round((used.in*.1+used.out*.5)/1e6*1450*10)/10,html},...lessons].slice(0,12);let kept=keep("html-lessons",lessons);while(!kept&&lessons.length>1){lessons.pop();kept=keep("html-lessons",lessons)}
    clearInterval(clock);say(kept?"수업을 만들었어요.":"수업을 만들었어요. 브라우저 자리가 모자라 남기지 못했으니 HTML을 저장해 주세요.");show(0);$("stage").scrollIntoView({block:"nearest"})}
  catch(x){clearInterval(clock);say(a.signal.aborted?"멈췄어요.":"만들지 못했어요. "+(x as Error).message,!a.signal.aborted)}finally{busy=null;ready()}};
