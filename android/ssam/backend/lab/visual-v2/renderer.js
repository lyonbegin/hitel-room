(function(root){
"use strict";
const C=root.SSAMCore,NS="http://www.w3.org/2000/svg",COL={blue:"#4263eb",green:"#0c967e",amber:"#c27520",purple:"#8958c8",muted:"#91a3b9",ink:"#253a54"},pAdd=C.plus,pSub=C.minus,pMul=C.times;
const fmt=n=>Math.abs(n-Math.round(n))<1e-7?String(Math.round(n)):Number(n.toFixed(3)).toString(), own=(o,k)=>Object.prototype.hasOwnProperty.call(o,k);
function element(tag,attrs={},txt){let n=document.createElementNS(NS,tag);for(let [k,v] of Object.entries(attrs))n.setAttribute(k,String(v));if(txt!==undefined)n.textContent=txt;return n}
function draw(svg,L,ctx,show,actions=[],onPick=()=>{}){
 svg.replaceChildren();let W=480,H=370,[x0,y0,x1,y1]=L.view||[-6,-6,6,6],scale=Math.min((W-70)/(x1-x0),(H-70)/(y1-y0)),cx=(x0+x1)/2,cy=(y0+y1)/2;
 const map=([x,y])=>[W/2+(x-cx)*scale,H/2-(y-cy)*scale],unmap=([x,y])=>[cx+(x-W/2)/scale,cy-(y-H/2)/scale], pt=k=>map(ctx.point(k));
 const append=(tag,a,t)=>{let n=element(tag,a,t);svg.append(n);return n}, line=(a,b,color,w=2,d="")=>append("line",{x1:a[0],y1:a[1],x2:b[0],y2:b[1],stroke:color,"stroke-width":w,"stroke-linecap":"round","stroke-dasharray":d}), text=(p,t,color=COL.ink,dx=0,dy=0,size=14)=>append("text",{x:p[0]+dx,y:p[1]+dy,fill:color,"font-size":size,"font-weight":650,"text-anchor":"middle","dominant-baseline":"middle","paint-order":"stroke",stroke:"#f8faff","stroke-width":3,"stroke-linejoin":"round"},t), circle=(p,r,color,attrs={})=>append("circle",{cx:p[0],cy:p[1],r,fill:color,...attrs});
 const shapes=show.map(k=>[k,L.objects[k]]).filter(([k,o])=>o.when===undefined||ctx.ev(o.when)), rect=shapes.find(([k,o])=>o.type==="rectangles");
 function arc(v,a,b,r,color){let u=Math.atan2(a[1]-v[1],a[0]-v[0]),w=Math.atan2(b[1]-v[1],b[0]-v[0]),d=C.rad(C.wrap(C.deg(w-u))),at=t=>pAdd(v,[r*Math.cos(t),r*Math.sin(t)]),s=at(u),e=at(u+d);append("path",{d:"M "+s.join(" ")+" A "+r+" "+r+" 0 0 "+(d>0?1:0)+" "+e.join(" "),fill:"none",stroke:color,"stroke-width":2.8,"stroke-linecap":"round"});return at(u+d/2)}
 function altitude(o,color){let [v,a,b]=o.p.map(k=>ctx.point(k)),f=C.projection(v,a,b),pv=map(v),pf=map(f),pa=map(a),pb=map(b),u=pSub(b,a),k=C.dot(pSub(f,a),u)/C.dot(u,u);
  if(k<0)line(pa,pf,color,1.5,"5 4");if(k>1)line(pb,pf,color,1.5,"5 4");line(pv,pf,color,2.7,"5 4");let len=C.norm(pSub(pv,pf));if(len>1){let uu=pMul(pSub(pb,pa),8/C.norm(pSub(pb,pa))),vv=pMul(pSub(pv,pf),8/len);append("polyline",{points:[pAdd(pf,uu),pAdd(pAdd(pf,uu),vv),pAdd(pf,vv)].map(p=>p.join(",")).join(" "),stroke:color,fill:"none","stroke-width":1.5})}if(o.measure)text(pMul(pAdd(pv,pf),.5),fmt(C.norm(pSub(v,f))),color,0,-10);
 }
 // Original figure remains visible next to the equivalent rectangles.
 if(rect){
  const o=rect[1],gWidth=ctx.num(o.width),heights=o.rows.map(r=>ctx.num(r.height));if(gWidth<=0||heights.some(h=>h<0))throw Error("넓이 표현에 음수 또는 0인 폭이 있습니다.");
  let total=heights.reduce((s,h)=>s+h,0),s=Math.min(.54*scale,195/gWidth,230/Math.max(total,.01)),w=gWidth*s,x=365-w/2,y=70+(230-total*s)/2;
  // All rectangles use one scale, with the proportional source geometry shown on the left.
  let factor=s/scale;let group=append("g",{transform:"translate("+(125-W*factor/2)+" "+(185-H*factor/2)+") scale("+factor+")"});
  // draw the source diagram in an independent nested SVG to reuse the same renderer.
  let mini=element("svg",{x:0,y:0,width:480,height:370,viewBox:"0 0 480 370"});group.append(mini);
  draw(mini,L,ctx,show.filter(k=>L.objects[k].type!=="rectangles"),[],onPick);
  text([125,47],"원래 도형",COL.ink,0,0,13);text([365,47],"넓이가 같은 표현",COL.ink,0,0,13);
  line([x,y-11],[x+w,y-11],COL.amber,2);text([x+w/2,y-22],o.widthLabel,COL.amber,0,0,13);
  for(let [i,r] of o.rows.entries()){let h=heights[i]*s,col=COL[r.color];append("rect",{x,y,width:w,height:h,fill:col,"fill-opacity":.24,stroke:col,"stroke-width":2});text([x+w/2,y+h/2],r.label,col,0,0,13);text([x+w+14,y+h/2],r.heightLabel||fmt(heights[i]),col,0,0,12);y+=h}
  text([365,335],"공통 밑변 × 높이의 합",COL.ink,0,0,12);
  return {map,unmap};
 }
 const layers={polygon:0,circle:1,arc:2,segment:3,altitude:4,angle:5,point:6};
 shapes.sort((a,b)=>layers[a[1].type]-layers[b[1].type]);
 for(let [k,o] of shapes){let col=COL[o.color]||COL.ink;
  if(o.type==="polygon"){append("polygon",{points:o.p.map(pt).map(p=>p.join(",")).join(" "),fill:col,"fill-opacity":.18,stroke:col,"stroke-width":1.5});}
  else if(o.type==="circle"){circle(pt(o.center),ctx.num(o.radius)*scale,"none",{stroke:col,"stroke-width":1.8});}
  else if(o.type==="arc"){let v=pt(o.center),a=pt(o.a),b=pt(o.b);arc(v,a,b,C.norm(pSub(v,a)),col);}
  else if(o.type==="segment"){let [a,b]=o.p.map(pt);line(a,b,col,o.measure?2.7:2.2);if(o.measure){let mid=pMul(pAdd(a,b),.5),delta=pSub(b,a),len=C.norm(delta),off=len?[-delta[1]/len*14,delta[0]/len*14]:[0,0];text(pAdd(mid,off),(o.label?o.label+" ":"")+fmt(C.norm(pSub(ctx.point(o.p[0]),ctx.point(o.p[1])))),col);}}
  else if(o.type==="angle"){let [a,v,b]=o.p.map(pt),r=o.radius||25,m=arc(v,a,b,r,col);if(o.measure){let offset=pMul(pSub(m,v),1.48);text(pAdd(v,offset),fmt(C.angle(...o.p.map(ctx.point)))+"°",col,0,0,13);}}
  else if(o.type==="altitude")altitude(o,col);
  else if(o.type==="point"){let p=pt(o.p);circle(p,4,col,{stroke:"white","stroke-width":1.4});text(p,o.label||o.p,col,0,-14);}
 }
 for(let a of actions){
  if(a.type==="drag"){let p=pt(a.point);
   if(a.path.type==="circle"){let cc=ctx.point(a.path.center),rr=C.norm(pSub(ctx.point(a.point),cc)),v=L.vars[a.var],pts=[];for(let i=0;i<=64;i++){let z=C.rad(v.min+(v.max-v.min)*i/64);pts.push(map(pAdd(cc,[rr*Math.cos(z),rr*Math.sin(z)])))}append("polyline",{points:pts.map(q=>q.join(",")).join(" "),fill:"none",stroke:COL.amber,"stroke-width":2.3,"stroke-dasharray":"5 5","stroke-opacity":.65,"pointer-events":"none"})}
   else if(a.path.type==="segment"){let p0=ctx.point(a.path.a),p1=ctx.point(a.path.b),v=L.vars[a.var],d=pSub(p1,p0);line(map(pAdd(p0,pMul(d,v.min))),map(pAdd(p0,pMul(d,v.max))),COL.amber,2.5,"5 5").setAttribute("pointer-events","none")}
   circle(p,15,"transparent",{stroke:COL.amber,"stroke-width":2,"stroke-dasharray":"4 3","data-drag":a.id});circle(p,6,COL.amber,{"pointer-events":"none"});}
  if(a.type==="pick"){for(let o of a.options){let obj=L.objects[o.object];if(!obj||!show.includes(o.object))continue;if(obj.type==="segment"){let [p,q]=obj.p.map(pt);if(ctx.ev(a.var)===o.value)line(p,q,COL.amber,4.3);let n=line(p,q,"transparent",24);n.setAttribute("data-pick",a.id);n.setAttribute("data-value",o.value)}else if(obj.type==="point"){circle(pt(obj.p),17,"transparent",{"data-pick":a.id,"data-value":o.value})}}}
 }
 return {map,unmap};
}
function mount(rootEl,L){
 C.validate(L);
 const $=id=>rootEl.querySelector('[data-ui="'+id+'"]'), host=$("diagram"),orig=$("originalDiagram"), state=C.store(L);let at=0,unlocked=0,passed=false,hintIndex=0,transform,drag=null,answerInput,actionsById={},currentHints=[];
 const node=(tag,t,cls)=>{let n=document.createElement(tag);if(t!==undefined)n.textContent=t;if(cls)n.className=cls;return n};
 const button=(t,fn,cls)=>{let b=node("button",t,cls);b.type="button";b.onclick=fn;return b};
 const status=(t,err=false)=>{$("feedback").textContent=t;$("feedback").className="feedback"+(err?" warn":"")};
 function nav(){let n=$("nav");n.replaceChildren();L.steps.forEach((s,i)=>{let b=button((i+1)+" "+s.title,()=>enter(i),i===at?"selected":"");b.disabled=i>unlocked;n.append(b)})}
 function syncControls(){for(let input of $("controls").querySelectorAll("input[data-var]"))input.value=state.values[input.dataset.var];for(let b of $("controls").querySelectorAll("button[data-var]"))b.classList.toggle("selected",state.values[b.dataset.var]===Number(b.dataset.value))}
 function finish(){if(passed)return;passed=true;unlocked=Math.max(unlocked,Math.min(at+1,L.steps.length-1));status(L.steps[at].feedback);$("next").hidden=false;$("next").textContent=at===L.steps.length-1?"수업 다시 시작":"다음";nav();}
 function update(){let s=L.steps[at],c=state.ctx();transform=draw(host,L,c,s.show,s.actions);$("readout").replaceChildren();for(let r of s.read||[]){let div=node("div",undefined,"measure");div.append(node("small",r.label),node("strong",fmt(c.num(r.value))+(r.unit||"")));$("readout").append(div)}
  let ready=state.ready();if(passed&&!ready){passed=false;$("next").hidden=true;status("");}
  for(let b of $("answer").querySelectorAll("button,input"))b.disabled=!ready||passed;
  $("gate").textContent=ready?"":"그림에서 먼저 관계를 살펴보세요.";
  if(s.answer.type==="action"&&ready&&!passed)finish();
  syncControls();
 }
 function apply(a,v){if(passed){passed=false;$("next").hidden=true;status("")}state.apply(a,v);update()}
 function submit(v){if(!state.ready()||passed)return;let s=L.steps[at];if(C.correct(s.answer,v,state.ctx())){finish();update()}else status(s.hints[Math.min(hintIndex++,s.hints.length-1)],true)}
 function makeControls(s){$("controls").replaceChildren();actionsById=Object.fromEntries(s.actions.map(a=>[a.id,a]));for(let a of s.actions){
  if(a.type==="drag"||a.type==="range"){let box=node("label",undefined,"range");box.append(node("span",a.label+(a.type==="drag"?" · 그림을 직접 움직이거나 손잡이 사용":"")));let input=node("input");input.type="range";input.min=L.vars[a.var].min;input.max=L.vars[a.var].max;input.step=a.step||"any";input.value=state.values[a.var];input.dataset.var=a.var;input.setAttribute("aria-label",a.label);input.oninput=()=>apply(a,Number(input.value));box.append(input);$("controls").append(box)}
  else{let box=node("div",undefined,"options");box.append(node("small",a.label));for(let o of a.options){let b=button(o.label,()=>apply(a,o.value));b.dataset.var=a.var;b.dataset.value=o.value;box.append(b)}$("controls").append(box)}
 }}
 function enter(i,reset=false){at=i;passed=false;drag=null;hintIndex=0;state.enter(i,reset);let s=L.steps[i];$("stepCount").textContent=(i+1)+" / "+L.steps.length;$("heading").textContent=s.title;$("teacher").textContent=s.say;$("question").textContent=s.q;$("progress").style.width=(i/L.steps.length*100)+"%";$("next").hidden=true;$("prev").disabled=i===0;status("");$("answer").replaceChildren();answerInput=null;
  if(s.answer.type==="choice"){s.answer.options.forEach((o,j)=>$("answer").append(button(o,()=>submit(j))))}
  else if(["number","text"].includes(s.answer.type)){answerInput=node("input");answerInput.type="text";answerInput.placeholder="답을 적어 주세요";answerInput.setAttribute("aria-label","학생의 답");answerInput.onkeydown=e=>{if(e.key==="Enter")submit(answerInput.value)};$("answer").append(answerInput,button("확인",()=>submit(answerInput.value),"primary"))}
  makeControls(s);update();nav();
 }
 function loc(e){let m=host.getScreenCTM();if(!m)return null;let q=host.createSVGPoint();q.x=e.clientX;q.y=e.clientY;q=q.matrixTransform(m.inverse());return transform.unmap([q.x,q.y])}
 host.onpointerdown=e=>{let pick=e.target.closest("[data-pick]");if(pick){let a=actionsById[pick.getAttribute("data-pick")];if(a)apply(a,Number(pick.getAttribute("data-value")));return}
  let h=e.target.closest("[data-drag]");if(!h)return;let a=actionsById[h.getAttribute("data-drag")];if(!a)return;let p=loc(e);if(!p)return;drag={a,id:e.pointerId,prev:p,value:state.values[a.var]};host.setPointerCapture(e.pointerId);e.preventDefault();
 };
 host.onpointermove=e=>{if(!drag||e.pointerId!==drag.id)return;let p=loc(e);if(!p)return;let a=drag.a,c=state.ctx(),v;if(a.path.type==="segment"){let u=c.point(a.path.a),d=pSub(c.point(a.path.b),u);v=C.dot(pSub(p,u),d)/C.dot(d,d)}else{let center=c.point(a.path.center),d1=pSub(drag.prev,center),d2=pSub(p,center);v=drag.value+C.wrap(C.deg(Math.atan2(d2[1],d2[0])-Math.atan2(d1[1],d1[0])));drag.value=C.clamp(v,L.vars[a.var].min,L.vars[a.var].max);drag.prev=p}apply(a,v)};
 host.onpointerup=host.onpointercancel=host.onlostpointercapture=()=>{drag=null};
 $("hint").onclick=()=>{let hs=L.steps[at].hints;status(hs[Math.min(hintIndex++,hs.length-1)],true)};
 $("prev").onclick=()=>{if(at>0)enter(at-1)};
 $("next").onclick=()=>{if(!passed)return;if(at===L.steps.length-1){unlocked=0;enter(0,true)}else enter(at+1)};
 $("title").textContent=L.title;$("source").textContent=L.source;$("goal").textContent=L.teaching.goal;$("intent").textContent=L.teaching.intent;
 let originalCtx=C.makeContext(L,{...C.initial(L),...(L.original.set||{})});draw(orig,L,originalCtx,L.original.show);
 enter(0,true);return {state,enter,update};
}
root.SSAMRenderer={draw,mount};
})(globalThis);
