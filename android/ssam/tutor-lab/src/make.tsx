// 문제마다 설계 → 화면을 만들어 두고, 바로 해 본다. 필요하면 생각 깊이가 다른 수업과 나란히 견준다
import {useEffect,useRef,useState,type ReactNode} from "react";
import * as C from "./core";
import base from "../lesson.json";
type Cell={state:"wait"|"design"|"build"|"fix"|"done"|"fail";design?:string;code?:string;secs?:number;used?:C.Used;note?:string;at?:number;flex?:boolean};
type Item=C.Problem&{key:string};
const DEPTH=["medium","high","xhigh"],MAX=20,SAVE="lessons";
const load=<X,>(k:string,d:X):X=>{try{return JSON.parse(localStorage.getItem(k)??"")??d}catch{return d}};
const keep=(k:string,v:unknown)=>{try{localStorage.setItem(k,JSON.stringify(v));return true}catch{return false}};
export const clean=(raw:string)=>{const t=raw.replace(/^\s*```.*$/gm,"").replace(/^\s*`*SSAM_\w+.*$/gm,""),i=t.search(/^\s*root\s*=/m);return i<0?"":t.slice(i).trim()};
/** 사람이 열어 보기 전에 빠진 이름과 끊긴 길을 찾는다 */
export function check(code:string){
  if(!code)return {scenes:0,sliders:0,bad:["화면이 없어요"]};
  const bare=code.replace(/"(?:[^"\\]|\\.)*"/g,'""'),bad:string[]=[],has=new Set([...bare.matchAll(/^\s*(\$?[A-Za-z_]\w*)\s*=(?!=)/gm)].map(m=>m[1]));
  const loops=new Set([...code.matchAll(/@Each\([^"]*?,\s*"(\w+)"/g)].map(m=>m[1]));
  const lost=new Set([...bare.matchAll(/(?<![\w.@$])(\$?[A-Za-z_]\w*)(?!\w)(?!\s*[(:])/g)].map(m=>m[1]).filter(n=>!has.has(n)&&!loops.has(n)&&!["true","false","null"].includes(n)));
  if(lost.size)bad.push("없는 이름 "+[...lost].slice(0,5).join(", "));
  const to=[...bare.matchAll(/@Set\(\$s,\s*(\d+)\)/g)].map(m=>+m[1]),scenes=to.length?Math.max(...to)+1:1;
  for(let i=1;i<scenes;i++)if(!to.includes(i))bad.push(`${i+1}번째 장면으로 가는 길이 없어요`);
  for(const k of ["pic","act"]){const m=bare.match(new RegExp(`^\\s*${k}\\s*=\\s*\\[([^\\]]*)\\]\\s*\\[\\$s\\]`,"m"));if(m&&m[1].split(",").length!==scenes)bad.push(`${k==="pic"?"그림":"만질 것"}이 ${m[1].split(",").length}개예요`)}
  const strange=[...new Set(code.match(/[\u3040-\u30ff\u3400-\u9fff]+/g)??[])];if(strange.length)bad.push("한글이 아닌 말 "+strange.slice(0,3).join(", "));
  const line=(n:string)=>bare.match(new RegExp(`^\\s*${n}\\s*=(?!=)(.*)$`,"m"))?.[1]??"",names=(k:string)=>(line(k).match(/\[([^\]]*)\]\s*\[\$s\]/)?.[1]??"").split(",").map(x=>x.trim()).filter(Boolean),deep=(n:string,seen=new Set<string>()):string=>{if(!n||seen.has(n))return "";seen.add(n);const t=line(n);return t+[...t.matchAll(/(?<![\w.@$])[A-Za-z_]\w*(?!\w)(?!\s*[(:])/g)].map(m=>deep(m[0],seen)).join(" ")};
  const pics=names("pic"),acts=names("act");acts.forEach((a,i)=>{for(const m of deep(a).matchAll(/Slider\(\s*(\$\w+)/g))if(pics[i]&&!new RegExp(`\\${m[1]}(?!\\w)`).test(deep(pics[i])))bad.push(`${i+1}번째 장면은 막대를 밀어도 그림이 그대로예요`)});
  if(!code.includes("@ToAssistant"))bad.push("마지막 답을 보내지 않아요");
  return {scenes,sliders:(bare.match(/Slider\(/g)??[]).length,bad}}
const cost=(u:C.Used)=>(u.in*.1+u.out*.5)/1e6*1450*(u.flex?.5:1),won=(u?:C.Used)=>u?Math.round((u.won??cost(u))*10)/10:0;
export function Make({shown,name,count,view,typed,find,show}:{shown:boolean;name:string;count:number;view:(i:number)=>Promise<C.Page>;typed:C.Problem[];find:string;show:(code:string,go:(t:string)=>void)=>ReactNode}){
  const [items,setItems]=useState<Item[]>(()=>load(SAVE+"-items",[])),[cells,setCells]=useState<Record<string,Cell>>(()=>load(SAVE,{})),[off,setOff]=useState<string[]>([]);
  const [pair,setPair]=useState<[string,string]>(["xhigh",""]),[text,setText]=useState<typeof base>(()=>({...base,...load("lesson-text",{})})),[open,setOpen]=useState(""),[busy,setBusy]=useState(""),[err,setErr]=useState(""),[says,setSays]=useState<Record<string,string>>({}),[again,setAgain]=useState(0);
  const stop=useRef<AbortController|null>(null),live=useRef(cells);live.current=cells;
  useEffect(()=>{const done=Object.fromEntries(Object.entries(cells).filter(([,c])=>c.state==="done"));if(!keep(SAVE,done)||!keep(SAVE+"-items",items))setErr("브라우저 자리가 모자라 결과를 남기지 못했어요. 결과 파일을 저장해 주세요.")},[cells,items]);
  useEffect(()=>{keep("lesson-text",text)},[text]);
  const all=[...items,...typed.map(t=>({...t,key:"t|"+t.no+t.start}))],picked=all.filter(o=>!off.includes(o.key)).slice(0,MAX),depths=[...new Set(pair)].filter(Boolean);
  const put=(id:string,c:Partial<Cell>)=>setCells(m=>({...m,[id]:{...(m[id]??{state:"wait"}),...c}}));
  const run=async(what:string,f:(s:AbortSignal)=>Promise<void>)=>{if(busy)return;const a=stop.current=new AbortController();setErr("");setBusy(what);try{await f(a.signal)}catch(e){if(!a.signal.aborted)setErr((e as Error).message)}finally{setBusy("")}};
  const look=()=>run("문제를 찾는 중",async s=>{let got:Item[]=[];setItems([]);setOff([]);
    for(let i=0;i<count&&got.length<MAX&&!s.aborted;i+=4){const n=[...Array(Math.min(4,count-i)).keys()].map(k=>i+k);setBusy(`${n[0]+1}~${n.at(-1)!+1}쪽에서 문제를 찾는 중`);const pages:C.Page[]=[];for(const k of n)pages.push(await view(k));
      const raw=await C.call([{role:"system",content:find+`\n이번에는 사진이 ${n.length}장입니다. 첫 사진이 ${n[0]+1}쪽이고 차례대로 이어집니다. 모든 쪽의 문제를 찾고, items마다 "page"에 그 문제가 시작하는 쪽 번호를 넣으세요.`},C.photo("이 쪽들의 문제를 찾아 주세요."+pages.map((q,k)=>C.hint({...q,words:q.words.slice(0,1500)},n[k])).join(""),pages.map(q=>q.shot))],"low",undefined,s);
      const list=C.readList(raw,n[0]);if(!list)throw Error("문제 목록을 읽지 못했어요");const at=JSON.parse(raw.slice(raw.indexOf("{"),raw.lastIndexOf("}")+1)).items.map((o:any)=>+o.page-1);
      list.forEach((o,k)=>{const page=n.includes(at[k])?at[k]:n[0];got.push({...o,page,key:`${name}|${page}|${o.no}`})});got=got.slice(0,MAX);setItems([...got])}
    if(!got.length)throw Error("이 PDF에서는 문제를 찾지 못했어요")});
  const one=async(o:Item,d:string,s:AbortSignal,flex:boolean)=>{const id=o.key+"|"+d,t=performance.now(),used={in:0,out:0,won:0},paid:boolean[]=[],more={long:true,flex,used:(u:C.Used)=>{used.in+=u.in;used.out+=u.out;used.won+=cost(u);paid.push(!!u.flex)}};
    try{put(id,{state:"design",note:undefined,at:Date.now(),flex});const plain=o.key.startsWith("t|"),pages=plain?[]:[await view(o.page)];if(!plain&&o.more&&o.page+1<count)pages.push(await view(o.page+1));
      const which=plain?`문제:\n${o.text}`:`${C.nameOf(o)} 문제 하나만 다룹니다. 이 문제는 '${o.start}'로 시작합니다.`+pages.map((q,i)=>C.hint(q,o.page+i)).join(""),shots=pages.map(q=>q.shot);
      const old=live.current[id]?.design,design=old&&live.current[id]?.state==="fail"?old:await C.call([{role:"system",content:text.design},C.photo("이 문제의 수업을 설계해 주세요.\n"+which,shots)],d,undefined,s,more);
      put(id,{state:"build",design});
      const code=clean(await C.call([{role:"system",content:C.fixed.ui+"\n\n"+text.build},C.photo(`수업 한 벌을 프로그램 하나로 만들어 주세요.\n${which}\n\n[설계]\n${design}`,shots)],d,undefined,s,more)),first=check(code);if(!code)throw Error("화면을 받지 못했어요");let best=code,k=first;
      if(first.bad.length){put(id,{state:"fix"});try{const b=clean(await C.call([{role:"system",content:C.fixed.ui+"\n\n"+text.build},{role:"user",content:`[설계]\n${design}\n\n[만든 프로그램]\n${code}\n\n[검사에서 나온 잘못]\n- ${first.bad.join("\n- ")}\n잘못을 모두 고치고, 나머지는 그대로 둔 프로그램 전체를 보내세요.`}],d,undefined,s,more)),n=check(b);if(b&&n.bad.length<first.bad.length){best=b;k=n}}catch(e){if(s.aborted)throw e}}
      put(id,{state:"done",flex:paid.every(Boolean),code:best,secs:Math.round((performance.now()-t)/1000),used,note:k.bad.join(" / ")})}
    catch(e){put(id,{state:"fail",secs:Math.round((performance.now()-t)/1000),used,note:s.aborted?"멈췄어요":(e as Error).message})}};
  const make=(only?:Item,d?:string)=>run("수업을 만드는 중",async s=>{const jobs=(only?[only]:picked).flatMap(o=>(d?[d]:depths).map(x=>[o,x] as const)).filter(([o,x])=>only||live.current[o.key+"|"+x]?.state!=="done");let n=0;const first=only??picked[0];if(!only&&first&&!open)setOpen(first.key);
    // 첫 문제는 바로 해 볼 수 있게 보통 속도로, 나머지는 그동안 값이 절반인 Flex로 만든다
    await Promise.all([...Array(6)].map(async()=>{while(n<jobs.length&&!s.aborted){const [o,x]=jobs[n++];await one(o,x,s,o!==first)}}))});
  const save=()=>{const o={book:name,at:new Date().toISOString(),prompts:text,lessons:all.flatMap(o=>DEPTH.filter(d=>cells[o.key+"|"+d]).map(d=>({problem:C.nameOf(o),page:o.page+1,start:o.start,text:o.text,depth:d,...cells[o.key+"|"+d]})))},a=document.createElement("a");a.href=URL.createObjectURL(new Blob([JSON.stringify(o,null,1)],{type:"application/json"}));a.download="ssam-lessons.json";a.click();setTimeout(()=>URL.revokeObjectURL(a.href),5000)};
  const cur=all.find(o=>o.key===open),left=picked.flatMap(o=>depths.map(d=>cells[o.key+"|"+d]?.state)).filter(x=>x!=="done").length;
  const word=(c?:Cell)=>!c?"–":(c.flex?"반값 · ":c.state==="done"?"":"바로 · ")+tell(c);
  const tell=(c:Cell)=>c.state==="design"?"쪼개고 설계하는 중":c.state==="build"?"그림과 화면을 만드는 중":c.state==="fix"?"검사하고 고치는 중":c.state==="wait"?"기다리는 중":c.state==="fail"?"실패: "+c.note:`${check(c.code!).scenes}장면 · 막대 ${check(c.code!).sliders} · ${c.secs}초 · ${won(c.used)}원`;
  return <section className="make" hidden={!shown} aria-label="수업 만들기">
    <div className="set"><button disabled={!!busy||!count} onClick={look}>PDF에서 문제 찾기 (최대 {MAX})</button>{[0,1].map(i=><label key={i}>{i?"견줄 깊이":"생각 깊이"} <select value={pair[i]} disabled={!!busy} onChange={e=>setPair(i?[pair[0],e.target.value]:[e.target.value,pair[1]])}>{i>0&&<option value="">없음</option>}{DEPTH.map(d=><option key={d}>{d}</option>)}</select></label>)}
      <button className="main" disabled={!!busy||!left} onClick={()=>make()}>수업 {left}벌 만들기</button><button disabled={!Object.keys(cells).length} onClick={save}>결과 파일 저장</button>
      <span role="status">{busy&&<>{busy}… <button onClick={()=>stop.current?.abort()}>멈추기</button></>}{err&&<em>{err}</em>}{!count&&!all.length&&"위에서 PDF를 올리세요."}</span></div>
    <details><summary>AI에게 보내는 글 고치기</summary>{(["design","build"] as const).map(k=><label key={k} className="long">{k==="design"?"① 문제를 쪼개고 설계하기":"② 설계를 그림과 화면으로 만들기"}<textarea value={text[k]} onChange={e=>setText({...text,[k]:e.target.value})}/></label>)}<button onClick={()=>setText(base)}>처음 글로</button></details>
    {all.length>0&&<table><thead><tr><th>문제</th>{depths.map(d=><th key={d}>{d}</th>)}</tr></thead><tbody>{all.map(o=><tr key={o.key} className={o.key===open?"on":""}><td><label><input type="checkbox" checked={!off.includes(o.key)} onChange={e=>setOff(e.target.checked?off.filter(x=>x!==o.key):[...off,o.key])}/> <b>{C.nameOf(o)}</b></label> <button onClick={()=>{setOpen(o.key);setSays({})}}>{o.start.slice(0,24)||"열기"}</button></td>
      {depths.map(d=>{const c=cells[o.key+"|"+d];return <td key={d}>{word(c)}{c?.state==="done"&&c.note&&<em> {c.note}</em>} {(c?.state==="done"||c?.state==="fail")&&<button disabled={!!busy} onClick={()=>make(o,d)}>다시</button>}</td>})}</tr>)}</tbody></table>}
    {cur&&<div className="pair">{depths.map(d=>{const c=cells[cur.key+"|"+d];return <div key={d}><div className="set"><b>{d}</b>{c?.code&&<button onClick={()=>setAgain(v=>v+1)}>처음부터</button>}</div>
      {c?.code?<div className="screen" key={cur.key+d+c.at+again}>{show(c.code,t=>setSays(v=>({...v,[d]:t})))}{says[d]&&<p className="me">{says[d]}</p>}</div>:<p>{word(c)}</p>}
      {c?.design&&<details><summary>설계 보기</summary><pre>{c.design}</pre></details>}</div>})}</div>}
  </section>}
