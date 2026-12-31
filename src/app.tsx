import {useEffect,useRef,useState} from "react";
import {createRoot} from "react-dom/client";
import {ThemeProvider,library} from "@openuidev/intelligent-ui-library";
import {Renderer} from "@openuidev/react-lang";
import * as pdf from "pdfjs-dist";
import * as C from "./core";
pdf.GlobalWorkerOptions.workerSrc="./pdf.worker.mjs";
const T={find:"문제 찾기",paint:"문제 화면",plan:"문답 계획",socrates:"문답 규칙"} as const;
type Saved={name:string;p:C.Prompts};type Run={at:string;rule:string;who:string;no:string;effort:string;coach:string;r:Awaited<ReturnType<typeof C.judge>>;turns:C.Turn[]};
const load=<X,>(k:string,d:X):X=>{try{return JSON.parse(localStorage.getItem(k)??"")??d}catch{return d}};
const keep=(k:string,v:unknown)=>{try{localStorage.setItem(k,JSON.stringify(v))}catch{}};
const Ui=({code,live,go}:{code:string;live?:boolean;go?:(t:string)=>void})=>/^\s*root\s*=/.test(code)?<ThemeProvider mode="light"><Renderer response={code} library={library} isStreaming={live} onAction={(e:any)=>{const m=e.humanFriendlyMessage??e.message??e.params?.message;if(m)go?.(m)}}/></ThemeProvider>:<p className="plain">{code}</p>;
function App(){
  const doc=useRef<pdf.PDFDocumentProxy|null>(null),cache=useRef(new Map<number,C.Page>()),stop=useRef<AbortController|null>(null),end=useRef<HTMLDivElement>(null);
  const [books,setBooks]=useState<string[]>([]),[name,setName]=useState(""),[count,setCount]=useState(0),[page,setPage]=useState(0),[shot,setShot]=useState("");
  const [list,setList]=useState<C.Problem[]>([]),[at,setAt]=useState(-1),[turns,setTurns]=useState<C.Turn[]>([]),[part,setPart]=useState(""),[draft,setDraft]=useState("");
  const [busy,setBusy]=useState(""),[err,setErr]=useState(""),[logs,setLogs]=useState<C.Log[]>([]),[tab,setTab]=useState<string>("socrates");
  const [p,setP]=useState<C.Prompts>(()=>({...C.start,...load("p",{})})),[saved,setSaved]=useState<Saved[]>(()=>load("saved",[])),[rule,setRule]=useState("지금 글");
  const [effort,setEffort]=useState("low"),[deep,setDeep]=useState("high"),[usePlan,setUsePlan]=useState(true),[coach,setCoach]=useState("concept"),[who,setWho]=useState<keyof typeof C.students>("몰라 학생"),[n,setN]=useState(5),[runs,setRuns]=useState<Run[]>(()=>load("runs",[]));
  useEffect(()=>keep("p",p),[p]);useEffect(()=>keep("runs",runs.slice(0,40)),[runs]);useEffect(()=>{end.current?.scrollIntoView({block:"end"})},[turns,part]);
  const [served,setServed]=useState(false),[key,setKey]=useState(""),[model,setModel]=useState(C.own.model),[writing,setWriting]=useState(false),[own,setOwn]=useState("");C.own.key=served?"":key.trim();C.own.model=model.trim();
  useEffect(()=>{fetch("./api/books").then(async r=>{const b=await r.json();if(r.ok&&Array.isArray(b)){setBooks(b);setServed(true)}}).catch(()=>{})},[]);
  const add=()=>{const t=own.trim();if(!t)return;setList(l=>[...l,C.typed(t,l.filter(o=>o.no.startsWith("적은")).length+1)]);setOwn("");setWriting(false)};
  const x=list[at];
  const job=async(what:string,f:(s:AbortSignal)=>Promise<void>)=>{if(busy)return;const a=stop.current=new AbortController();setBusy(what);setErr("");try{await f(a.signal)}catch(e){if(!a.signal.aborted)setErr((e as Error).message)}finally{setBusy("");setPart("")}};
  const timed=async(what:string,e:string,f:()=>Promise<string>)=>{const t=performance.now(),raw=await f();setLogs(l=>[{what,secs:Math.round((performance.now()-t)/100)/10,effort:e,raw},...l].slice(0,60));return raw};
  const view=async(i:number):Promise<C.Page>=>{const h=cache.current.get(i);if(h)return h;const g=await doc.current!.getPage(i+1),b=g.getViewport({scale:1}),v=g.getViewport({scale:Math.min(2000/Math.max(b.width,b.height),4)});
    const c=document.createElement("canvas");c.width=Math.round(v.width);c.height=Math.round(v.height);const k=c.getContext("2d")!;k.fillStyle="#fff";k.fillRect(0,0,c.width,c.height);await g.render({canvasContext:k,viewport:v}).promise;
    let words="";for(const o of (await g.getTextContent()).items as any[])words+=o.str+(o.hasEOL?"\n":"");const r={shot:c.toDataURL("image/jpeg",.88),words};cache.current.set(i,r);return r};
  const open=(f:File|string)=>job("PDF를 여는 중",async()=>{let data:ArrayBuffer;if(typeof f==="string"){const r=await fetch("./api/books?name="+encodeURIComponent(f));if(!r.ok)throw Error("보관한 책이 없어졌어요");data=await r.arrayBuffer()}else{data=await f.arrayBuffer();if(served){const r=await fetch("./api/books?name="+encodeURIComponent(f.name),{method:"POST",body:data});if(r.ok)setBooks(await r.json());else throw Error("책을 보관하지 못했어요")}}
    doc.current=await pdf.getDocument({data,cMapUrl:"./cmaps/",cMapPacked:true,standardFontDataUrl:"./standard_fonts/",isEvalSupported:false}).promise;cache.current.clear();setName(typeof f==="string"?f:f.name);setCount(doc.current.numPages);setPage(0);setList([]);setAt(-1);setTurns([]);setShot((await view(0)).shot)});
  const go=(i:number)=>job("쪽을 여는 중",async()=>{setPage(i);setList([]);setAt(-1);setTurns([]);setShot((await view(i)).shot)});
  const look=()=>job("문제를 찾는 중",async()=>{const g=await view(page),raw=await timed("문제 찾기","low",()=>C.find(p,g,page)),l=C.readList(raw,page);if(!l)throw Error("문제 목록을 읽지 못했어요");setList(l);setAt(-1);if(!l.length)throw Error("이 쪽에는 문제가 없대요")});
  const ready=async(i:number,again=false)=>{const y=list[i],plain=y.no.startsWith("적은");const g=plain?[]:[await view(y.page)];if(!plain&&y.more&&y.page+1<count)g.push(await view(y.page+1));let z={...y};
    const [a,b]=await Promise.all([plain||y.screen&&!again?null:timed("문제 화면","medium",()=>C.paint(p,y,g)),!usePlan||y.plan&&!again?null:timed("문답 계획",deep,()=>C.plan(p,y,g,deep))]);
    if(a){const s=C.readScreen(a);if(!s)throw Error("문제의 화면을 읽지 못했어요: "+a.slice(0,80));z.text=s[0];z.screen=s[1]}if(b)z.plan=b.trim();setList(l=>l.map((o,k)=>k===i?z:o));return z};
  const say=async(y:C.Problem,ts:C.Turn[],s:AbortSignal)=>{const raw=await timed("쌤의 답",effort,()=>C.talk(p,usePlan?y:{...y,plan:undefined},coach,ts,effort,setPart,s));const next=[...ts,{role:"assistant",text:raw} as C.Turn];setTurns(next);setPart("");return next};
  const begin=(i:number,again=false)=>job("문제를 준비하는 중",async s=>{setAt(i);setTurns([]);const y=await ready(i,again);setBusy("쌤이 첫 질문을 생각하는 중");const l=[C.leadTurn(y)];setTurns(l);await say(y,l,s)});
  const send=(t:string)=>{if(!t.trim()||!x||busy)return;setDraft("");job("쌤이 생각하는 중",async s=>{const a=C.answerIn(t),l=[...turns,{role:"user",text:t} as C.Turn];setTurns(l);
    if(a){const v=await C.grade(x,a,x.no.startsWith("적은")?"":(await view(x.page)).shot);if(v.ok)setTurns([...l,{role:"assistant",kind:"grade",text:"맞았어! "+v.why}]);else{const m=[...turns,{role:"user",text:t,hidden:`[앱이 채점한 결과: 틀림. ${v.why} 정답과 풀이는 말하지 말고, 틀린 곳의 개념을 더 쉬운 다른 질문 하나로 다시 물으세요.]`} as C.Turn];await say(x,m,s)}}
    else await say(x,l,s)})};
  const auto=()=>job("자동 시험",async s=>{if(!x)return;setBusy("문제를 준비하는 중");const y=await ready(at);let l=[C.leadTurn(y)];setTurns(l);setBusy("쌤의 첫 질문");l=await say(y,l,s);
    for(let i=0;i<n&&!s.aborted;i++){setBusy(`자동 시험 ${i+1}/${n}: ${who}`);l=[...l,{role:"user",text:await C.student(who,y,l)}];setTurns(l);l=await say(y,l,s)}
    if(s.aborted)return;setBusy("평가하는 중");const r=await C.judge(y,l);setRuns(q=>[{at:new Date().toLocaleTimeString("ko"),rule,who,no:C.nameOf(y),effort:effort+(usePlan?"+계획 "+deep:""),coach,r,turns:l},...q]);setTab("runs")});
  const rate=()=>job("평가하는 중",async()=>{const r=await C.judge(x,turns);setRuns(q=>[{at:new Date().toLocaleTimeString("ko"),rule,who:"직접",no:C.nameOf(x),effort,coach,r,turns},...q]);setTab("runs")});
  return <><header><b>쌤 튜닝</b><label className="file">PDF 올리기<input type="file" accept="application/pdf" aria-label="PDF 올리기" onChange={e=>e.target.files?.[0]&&open(e.target.files[0])}/></label>{books.length>0&&<select aria-label="올려 둔 책" value="" disabled={!!busy} onChange={e=>e.target.value&&open(e.target.value)}><option value="">올려 둔 책</option>{books.map(b=><option key={b}>{b}</option>)}</select>}
    {count>0&&<><span className="book">{name}</span><button disabled={!!busy||page<1} onClick={()=>go(page-1)} aria-label="앞쪽">‹</button><input className="num" type="number" min={1} max={count} value={page+1} aria-label="쪽" onChange={e=>{const v=+e.target.value-1;if(v>=0&&v<count)go(v)}}/><span>/ {count}쪽</span><button disabled={!!busy||page>=count-1} onClick={()=>go(page+1)} aria-label="뒤쪽">›</button><button className="main" disabled={!!busy} onClick={look}>이 쪽 문제 찾기</button></>}
    <button onClick={()=>setWriting(v=>!v)} aria-expanded={writing}>문제 직접 적기</button>{!served&&<><label>API 키 <input type="password" name="api-key" autoComplete="off" value={key} onChange={e=>setKey(e.target.value)} placeholder="저장하지 않아요" aria-label="API 키"/></label><label>모델 <input className="model" value={model} onChange={e=>setModel(e.target.value)} aria-label="모델"/></label></>}<span className="state" role="status">{busy&&<>{busy}… <button onClick={()=>{stop.current?.abort()}}>멈추기</button></>}{err&&<em>{err}</em>}</span></header>
  {writing&&<div className="write"><textarea aria-label="문제 글" value={own} onChange={e=>setOwn(e.target.value)} placeholder="문제와 보기를 적으세요"/><button className="main" onClick={add}>문제 넣기</button></div>}<main><nav aria-label="문제">{list.map((o,i)=><button key={i} className={i===at?"on":""} disabled={!!busy} onClick={()=>begin(i)}><b>{C.nameOf(o)}</b> {o.start.slice(0,18)}</button>)}{shot&&<img src={shot} alt={`${page+1}쪽 원본`}/>}{!shot&&<p>PDF를 올리고 쪽을 고른 다음 문제를 찾으세요.</p>}</nav>
  <section className="phone" aria-label="강좌 대화"><div className="talk">{x?.screen&&<div className="problem"><Ui code={x.screen}/></div>}
    {turns.filter(t=>t.kind!=="lead").map((t,i)=>t.role==="user"?<div key={i} className="me">{t.text}</div>:<div key={i} className="you"><Ui code={C.split(t.text).body} go={send}/></div>)}
    {part&&<div className="you"><Ui code={C.split(part).body} live/></div>}<div ref={end}/></div>
    <form onSubmit={e=>{e.preventDefault();send(draft)}}><input value={draft} onChange={e=>setDraft(e.target.value)} placeholder="네 생각을 말해 보세요" aria-label="학생의 말" disabled={!x}/><button className="main" disabled={!!busy||!draft.trim()}>보내기</button></form></section>
  <section className="tune"><div className="set">
    <label>생각 깊이 <select value={effort} onChange={e=>setEffort(e.target.value)}>{C.EFFORT.map(e=><option key={e}>{e}</option>)}</select></label>
    <label><input type="checkbox" checked={usePlan} onChange={e=>setUsePlan(e.target.checked)}/> 문답 계획</label><label>계획 깊이 <select value={deep} onChange={e=>setDeep(e.target.value)}>{C.EFFORT.map(e=><option key={e}>{e}</option>)}</select></label>
    <label>쌤 <select value={coach} onChange={e=>setCoach(e.target.value)}>{C.fixed.coaches.map(c=><option key={c.id} value={c.id}>{c.name}</option>)}</select></label>
    <button disabled={!!busy||!x} onClick={()=>begin(at)}>대화 다시</button><button disabled={!!busy||!x} onClick={()=>begin(at,true)}>문제와 계획도 다시</button></div>
    <div className="set"><label>자동 학생 <select value={who} onChange={e=>setWho(e.target.value as any)}>{Object.keys(C.students).map(k=><option key={k}>{k}</option>)}</select></label><label>주고받기 <input className="num" type="number" min={1} max={12} value={n} onChange={e=>setN(Math.max(1,Math.min(12,+e.target.value||1)))}/></label><button className="main" disabled={!!busy||!x} onClick={auto}>자동 시험하고 평가</button><button disabled={!!busy||turns.length<3} onClick={rate}>지금 대화 평가</button></div>
    <div className="tabs" role="tablist">{[...Object.entries(T),["see","쌤의 계획"],["runs",`결과 ${runs.length}`],["log","기록"]].map(([k,v])=><button key={k} role="tab" aria-selected={tab===k} onClick={()=>setTab(k)}>{v}</button>)}</div>
    {tab in T&&<><textarea aria-label={T[tab as keyof typeof T]} value={p[tab as keyof C.Prompts]} onChange={e=>{setP({...p,[tab]:e.target.value});setRule("고치는 중")}}/>
      <div className="set"><select aria-label="저장한 글" value="" onChange={e=>{const v=e.target.value;if(v==="앱"){setP(C.start);setRule("앱에 있는 글")}else{const s=saved.find(o=>o.name===v);if(s){setP(s.p);setRule(s.name)}}}}><option value="">불러오기 ({rule})</option><option value="앱">앱에 있는 글</option>{saved.map(s=><option key={s.name}>{s.name}</option>)}</select>
      <button onClick={()=>{const k=`${saved.length+1}번 글 ${new Date().toLocaleTimeString("ko",{hour:"2-digit",minute:"2-digit"})}`,l=[{name:k,p},...saved];setSaved(l);keep("saved",l);setRule(k)}}>이름 붙여 저장</button>{JSON.stringify(p)!==JSON.stringify(C.start)&&<span>앱의 글과 달라요</span>}</div></>}
    {tab==="see"&&<pre>{x?.plan??"문제를 열면 쌤이 세운 계획이 보여요."}</pre>}
    {tab==="runs"&&<div className="runs">{runs.length>0&&<table><thead><tr><th>글</th><th>학생</th><th>문제</th><th>깊이</th><th>평균</th>{C.RUBRIC.map(([k,v])=><th key={k}>{v}</th>)}</tr></thead><tbody>{runs.map((r,i)=><tr key={i}><td>{r.rule}</td><td>{r.who}</td><td>{r.no}</td><td>{r.effort}</td><td><b>{r.r.avg.toFixed(1)}</b></td>{C.RUBRIC.map(([k])=><td key={k} className={r.r.scores[k]<5?"low":""}>{r.r.scores[k]}</td>)}</tr>)}</tbody></table>}
      {runs.map((r,i)=><details key={i} open={i===0}><summary>{r.at} {r.no} {r.who} {r.r.avg.toFixed(1)}점</summary><p><b>가장 나쁜 말</b> {r.r.worst}</p><p><b>까닭</b> {r.r.why}</p><p><b>더 나은 질문</b> {r.r.better}</p><p><b>고칠 한 줄</b> {r.r.rule}</p><pre>{C.script(r.turns)}</pre></details>)}{!runs.length&&<p>자동 시험을 하면 여기에 점수가 쌓여요.</p>}</div>}
    {tab==="log"&&<div className="runs">{logs.map((l,i)=><details key={i}><summary>{l.what} · {l.secs}초 · {l.effort}</summary><pre>{l.raw}</pre></details>)}</div>}
  </section></main></>}
createRoot(document.getElementById("app")!).render(<App/>);
