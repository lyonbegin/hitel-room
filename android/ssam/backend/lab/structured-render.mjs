const NS = "http://www.w3.org/2000/svg";
export function el(tag, text, cls) {
  const n = document.createElement(tag);
  if (text !== undefined && text !== null) n.textContent = String(text);
  if (cls) n.className = cls;
  return n;
}
function svg(tag, attrs = {}, text) {
  const n = document.createElementNS(NS, tag);
  for (const [k, v] of Object.entries(attrs)) n.setAttribute(k, String(v));
  if (text !== undefined) n.textContent = String(text);
  return n;
}
function canvas(label) {
  return svg("svg", {viewBox:"0 0 360 240", role:"img", "aria-label":label});
}
function line(s, x1, y1, x2, y2, color="#5369b6", width=2, dash="") {
  s.append(svg("line", {x1,y1,x2,y2,stroke:color,"stroke-width":width,
    "stroke-linecap":"round",...(dash ? {"stroke-dasharray":dash} : {})}));
}
function label(s, x, y, value, color="#26364d", size=13) {
  s.append(svg("text", {x,y,fill:color,"font-size":size,"font-family":"system-ui,sans-serif",
    "text-anchor":"middle","dominant-baseline":"middle"}, value));
}
function dot(s, x, y, color="#395dd8", r=5) { s.append(svg("circle", {cx:x,cy:y,r,fill:color})); }
function button(t, fn, cls="") {
  const b=el("button",t,cls); b.type="button"; b.addEventListener("click",fn); return b;
}
function range(parent, min, max, value, step, name, change) {
  const row=el("div",null,"range"), lab=el("label",name), input=el("input"), out=el("output",value);
  input.type="range"; input.min=min; input.max=max; input.step=step; input.value=value;
  input.setAttribute("aria-label",name);
  input.oninput=()=>{out.textContent=input.value;change(Number(input.value));};
  row.append(lab,input,out); parent.append(row);
}
function diagonals(host, scene) {
  const art=canvas("두 대각선과 그 사이의 각"), caption=el("p","각도 손잡이를 움직여 보세요.","stage-caption");
  host.append(art,caption);
  let heights=scene.heights===true, current=scene.angle, split=false, selected=-1, saved=null;
  const comparison=el("div",null,"compare-draw");comparison.hidden=true;
  const showComparison=()=>{
    if(!saved)return;
    const card=(title,artwork)=>{
      const box=el("div");box.append(el("small",title),artwork);return box;
    };
    const now=art.cloneNode(true);now.setAttribute("aria-hidden","true");
    comparison.replaceChildren(card("저장한 각 "+saved.angle+"°",saved.art.cloneNode(true)),card("현재 각 "+current+"°",now));
  };
  const paint=angle=>{
    current=angle;
    art.replaceChildren();
    const scale=155/Math.max(scene.ac,scene.bd), cx=180, cy=116;
    const a=angle*Math.PI/180, u=[Math.cos(a),-Math.sin(a)];
    const A=[cx-scene.ac*scale*.55,cy], C=[cx+scene.ac*scale*.45,cy];
    const B=[cx+u[0]*scene.bd*scale*.43,cy+u[1]*scene.bd*scale*.43];
    const D=[cx-u[0]*scene.bd*scale*.57,cy-u[1]*scene.bd*scale*.57];
    // Fit the drawing without changing angles or the length ratio.
    const pts=[A,B,C,D], xs=pts.map(p=>p[0]), ys=pts.map(p=>p[1]);
    const minX=Math.min(...xs),maxX=Math.max(...xs),minY=Math.min(...ys),maxY=Math.max(...ys);
    const k=Math.min(1,260/(maxX-minX),164/(maxY-minY));
    const fit=([x,y])=>[180+(x-(minX+maxX)/2)*k,117+(y-(minY+maxY)/2)*k];
    const [p,b,c,d]=pts.map(fit), o=fit([cx,cy]);
    art.append(svg("polygon",{points:[p,b,c,d].map(v=>v.join(",")).join(" "),fill:"#c9dcf8",stroke:"#40578c","stroke-width":2.5}));
    if(split){
      const points=[p,b,c,d], colors=["#a4c5f5","#b0e5d6","#f4d5a3","#d8c5f5"];
      for(let i=0;i<4;i++){
        const triangle=svg("polygon",{points:[points[i],points[(i+1)%4],o].map(v=>v.join(",")).join(" "),
          fill:colors[i],stroke:i===selected?"#283c72":"#fff","stroke-width":i===selected?3:1.5,
          role:"button",tabindex:"0","aria-label":"ABCD"[i]+"와 "+"ABCD"[(i+1)%4]+"가 있는 삼각형"});
        const choose=()=>{selected=i;paint(current);};
        triangle.addEventListener("click",choose);
        triangle.addEventListener("keydown",e=>{if(e.key==="Enter"||e.key===" "){e.preventDefault();choose();}});
        art.append(triangle);
      }
    }
    line(art,...p,...c,"#395dd8",3); line(art,...b,...d,"#138572",3);
    const radius=18, end=[o[0]+radius*Math.cos(a),o[1]-radius*Math.sin(a)];
    art.append(svg("path",{d:"M "+(o[0]+radius)+" "+o[1]+" A "+radius+" "+radius+" 0 0 0 "+end.join(" "),
      fill:"none",stroke:"#a65d19","stroke-width":2}));
    if(heights){
      line(art,b[0],b[1],b[0],o[1],"#b56b23",2,"5 4");
      line(art,d[0],d[1],d[0],o[1],"#b56b23",2,"5 4");
      dot(art,b[0],o[1],"#b56b23",3);dot(art,d[0],o[1],"#b56b23",3);
    }
    dot(art,...o,"#23344e",4);
    for (const [pt,n,dx,dy] of [[p,"A",-13,0],[b,"B",0,-13],[c,"C",13,0],[d,"D",0,13]]) label(art,pt[0]+dx,pt[1]+dy,n);
    if(split&&selected>=0)label(art,180,15,"△"+"ABCD"[selected]+"O"+"ABCD"[(selected+1)%4],"#314b9b",13);
    label(art,70,219,"AC = "+scene.ac,"#395dd8",14);
    label(art,180,219,"BD = "+scene.bd,"#138572",14);
    label(art,295,219,angle+"°","#26364d",15);
    showComparison();
  };
  paint(scene.angle);
  range(host,10,170,Math.max(10,Math.min(170,scene.angle)),1,"끼인각",paint);
  const toggle=button(heights?"높이 접기":"AC에 내린 높이 보기",()=>{heights=!heights;toggle.textContent=heights?"높이 접기":"AC에 내린 높이 보기";paint(current);});
  const pieces=button("네 삼각형으로 나누기",()=>{split=!split;selected=-1;pieces.textContent=split?"삼각형 접기":"네 삼각형으로 나누기";paint(current);});
  const compare=button("현재 각 저장하고 비교",()=>{
    saved={angle:current,art:art.cloneNode(true)};comparison.hidden=false;showComparison();
  });
  const actions=el("div",null,"actions");actions.append(toggle,pieces,compare);host.append(actions,comparison);
}
function plot(pairs) {
  const s=canvas("선택한 대응을 좌표에 표시한 그래프"), xs=pairs.map(p=>p[0]), ys=pairs.map(p=>p[1]);
  const loX=Math.min(0,...xs),hiX=Math.max(0,...xs),loY=Math.min(0,...ys),hiY=Math.max(0,...ys);
  const X=x=>42+(x-loX)/(hiX-loX||1)*282, Y=y=>198-(y-loY)/(hiY-loY||1)*166;
  line(s,35,Y(0),333,Y(0),"#60738c",1.5);line(s,X(0),205,X(0),22,"#60738c",1.5);
  label(s,342,Y(0),"x");label(s,X(0),12,"y");
  for (const [x,y] of pairs) {dot(s,X(x),Y(y));label(s,X(x)+12,Y(y)-11,"("+x+", "+y+")","#314b9b",11);}
  return s;
}
function mapping(host, scene, experiment) {
  const title=el("p",experiment?"값을 바꾸고 관찰 결과를 비교해 보세요.":"입력을 선택하고 연결된 출력을 살펴보세요.","stage-caption");
  const chips=el("div",null,"chips"), display=el("div"), graph=el("div",null,"plot");
  host.append(title,chips,display);
  let chosen=0;
  const paint=()=>{
    chips.replaceChildren();
    scene.pairs.forEach(([x],i)=>chips.append(button(String(x),()=>{chosen=i;paint();},i===chosen?"selected":"")));
    const [x,y]=scene.pairs[chosen], s=canvas(experiment?"변인과 관찰값":"입력과 출력의 대응");
    s.append(svg("rect",{x:22,y:70,width:105,height:85,rx:16,fill:"#dce6ff",stroke:"#91a6df"}));
    s.append(svg("rect",{x:233,y:70,width:105,height:85,rx:16,fill:"#d6f2e9",stroke:"#8bcbbb"}));
    label(s,74,91,experiment?scene.labels[0]:"입력","#445b92",12);
    label(s,74,126,x,"#263e89",23);
    label(s,286,91,experiment?scene.labels[1]:"출력","#357666",12);
    label(s,286,126,y,"#18594b",23);
    line(s,135,112,222,112,"#7084bc",3);line(s,212,104,222,112,"#7084bc",3);line(s,212,120,222,112,"#7084bc",3);
    display.replaceChildren(s);
  };
  paint();
  if (!experiment) {
    const toggle=button("좌표로 확인하기",()=>{graph.hidden=!graph.hidden;toggle.textContent=graph.hidden?"좌표로 확인하기":"좌표 접기";});
    graph.hidden=true;graph.append(plot(scene.pairs));host.append(toggle,graph);
  }
}
function bars(host, scene) {
  const art=canvas("같은 크기의 전체를 나눈 막대");host.append(art);
  let amount=1;
  const base=scene.parts[0];
  const paint=()=>{
    art.replaceChildren();
    scene.parts.forEach((den,row)=>{
      const y=24+row*(185/scene.parts.length), h=Math.min(42,140/scene.parts.length);
      for(let i=0;i<den;i++){
        const width=320/den, x=20+i*width, fraction=Math.max(0,Math.min(1,amount/base*den-i));
        art.append(svg("rect",{x,y,width,height:h,fill:"#e1e9f6"}));
        if(fraction>0)art.append(svg("rect",{x,y,width:width*fraction,height:h,fill:"#6385e2"}));
        art.append(svg("rect",{x,y,width,height:h,fill:"none",stroke:"#fff","stroke-width":1.5}));
      }
      label(art,180,y+h+12,"전체를 "+den+"등분","#485d7d",12);
    });
  };
  paint();range(host,0,base,amount,1,"첫 막대의 색칠 칸 수",v=>{amount=v;paint();});
}
function numberline(host,s) {
  const art=canvas("수직선 위의 이동 점");host.append(art);
  const paint=v=>{
    art.replaceChildren();const X=n=>22+(n-s.min)/(s.max-s.min)*316;
    line(art,18,118,342,118,"#526787",2);
    const stride=Math.max(1,Math.ceil((s.max-s.min)/12));
    for(let n=Math.ceil(s.min);n<=s.max;n+=stride){line(art,X(n),111,X(n),125,"#526787",1.5);label(art,X(n),143,n);}
    if(Number.isFinite(s.from)){
      line(art,X(s.from),118,X(v),118,"#6385e2",8);
      dot(art,X(s.from),118,"#18594b",6);
      label(art,180,190,"기준 "+s.from+" · 현재 거리 "+Number(Math.abs(v-s.from).toFixed(4)),"#18594b",15);
    }
    dot(art,X(v),118,"#395dd8",8);label(art,X(v),85,v,"#395dd8",18);
  };
  paint(s.value);range(host,s.min,s.max,s.value,Math.max(.1,(s.max-s.min)/100),"점 위치",paint);
}
function balance(host,s) {
  const board=el("div"), text=(n)=>String(n).replace("-","−");
  host.append(el("p","양쪽에 같은 조작을 해 보세요.","stage-caption"),board);
  let sub=0,div=1;
  const paint=()=>{
    board.replaceChildren();
    const row=el("div",null,"balance-row");
    const left=el("div",null,"balance-side"),right=el("div",null,"balance-side");
    const term=(s.coefficient===1?"":s.coefficient)+"x"+(s.offset>0?" + "+s.offset:s.offset<0?" − "+Math.abs(s.offset):"");
    left.append(el("small","왼쪽"),el("b",div===1?"("+term+" − ("+text(sub)+"))":"("+term+" − ("+text(sub)+")) ÷ "+div));
    right.append(el("small","오른쪽"),el("b",div===1?text(s.right)+" − ("+text(sub)+")": "("+text(s.right)+" − ("+text(sub)+")) ÷ "+div));
    row.append(left,el("b","="),right);board.append(row);
    const result=el("p","오른쪽 계산값 "+text((s.right-sub)/div),"stage-caption");board.append(result);
  };
  paint();
  range(host,-12,12,0,1,"양쪽에서 뺄 수",v=>{sub=v;paint();});
  range(host,1,12,1,1,"양쪽을 나눌 수",v=>{div=v;paint();});
}
function shape(host,s,onPick) {
  const art=canvas("점을 선택할 수 있는 도형"),out=el("p","점을 선택해 보세요.","stage-caption");
  host.append(art,out);let active=-1;
  const use=button("선택한 점을 답에 넣기",()=>{if(active>=0)onPick(s.points[active][2]);});
  use.disabled=true;host.append(use);
  const pos=p=>[35+p[0]*2.9,199-p[1]*1.65];
  const paint=()=>{
    art.replaceChildren();
    for(const [a,b] of s.edges)line(art,...pos(s.points[a]),...pos(s.points[b]),"#617ab6",2.5);
    s.points.forEach((p,i)=>{
      const [x,y]=pos(p),g=svg("g",{role:"button",tabindex:"0","aria-label":p[2],"aria-pressed":i===active});
      g.append(svg("circle",{cx:x,cy:y,r:13,fill:"transparent"}));
      dot(g,x,y,i===active?"#12836f":"#395dd8",i===active?8:5);label(g,x,y-17,p[2]);
      const select=()=>{active=i;use.disabled=false;out.textContent="선택한 점 · "+p[2];paint();};
      g.addEventListener("click",select);g.addEventListener("keydown",e=>{if(e.key==="Enter"||e.key===" "){e.preventDefault();select();}});
      art.append(g);
    });
  };paint();
}
function tiles(host, items, evidence, onPick) {
  let list=items.map((t,i)=>({t,i})), selected=-1, dragging=-1;
  if(!evidence){
    let seed=Array.from(items.join("|")).reduce((n,c)=>(n*31+c.codePointAt(0))>>>0,17);
    for(let i=list.length-1;i>0;i--){seed=(Math.imul(seed,1664525)+1013904223)>>>0;const j=seed%(i+1);[list[i],list[j]]=[list[j],list[i]];}
    if(list.every((v,i)=>v.i===i))list.push(list.shift());
  }
  const area=el("div");host.append(el("p",evidence?"근거가 되는 구절을 골라 보세요.":"조각을 끌거나 화살표로 순서를 바꿔 보세요.","stage-caption"),area);
  const use=button(evidence?"선택한 구절을 답에 넣기":"배열을 답에 넣기",()=>{
    if(evidence){const item=list.find(x=>x.i===selected);if(item)onPick(item.t);}
    else onPick(list.map(x=>x.t).join(" "));
  });use.disabled=evidence;host.append(use);
  const move=(from,to)=>{if(from<0||to<0||from>=list.length||to>=list.length)return;const [v]=list.splice(from,1);list.splice(to,0,v);paint();};
  const paint=()=>{
    area.replaceChildren();
    list.forEach((item,i)=>{
      const row=el("div",null,"tilelist");
      const b=button(item.t,()=>{selected=item.i;use.disabled=false;paint();},selected===item.i?"selected":"");
      if(!evidence){b.draggable=true;b.ondragstart=()=>{dragging=i;};b.ondragover=e=>e.preventDefault();b.ondrop=e=>{e.preventDefault();move(dragging,i);dragging=-1;};}
      row.append(b);
      if(!evidence) row.append(button("↑",()=>move(i,i-1)),button("↓",()=>move(i,i+1)));
      area.append(row);
    });
  };
  paint();
}
export function renderScene(host,s,onPick=()=>{}) {
  host.replaceChildren();host.className="stage";
  switch(s.type) {
    case "diagonals": return diagonals(host,s);
    case "mapping": return mapping(host,s,false);
    case "experiment": return mapping(host,s,true);
    case "bars": return bars(host,s);
    case "numberline": return numberline(host,s);
    case "balance": return balance(host,s);
    case "shape": return shape(host,s,onPick);
    case "tiles": case "evidence": return tiles(host,s.items,s.type==="evidence",onPick);
    case "table": {
      const table=el("table",null,"gridtable");
      s.rows.forEach((r,i)=>{const tr=el("tr");r.forEach(v=>{const td=el(i?"td":"th");const b=button(v,()=>{table.querySelectorAll("button").forEach(x=>x.classList.remove("selected"));b.classList.add("selected");});td.append(b);tr.append(td);});table.append(tr);});host.append(table);return;
    }
  }
}
