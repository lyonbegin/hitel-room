(function(root){
"use strict";
const finite=n=>typeof n==="number"&&Number.isFinite(n), P=(x,y)=>[x,y], plus=(a,b)=>P(a[0]+b[0],a[1]+b[1]), minus=(a,b)=>P(a[0]-b[0],a[1]-b[1]), times=(a,k)=>P(a[0]*k,a[1]*k), dot=(a,b)=>a[0]*b[0]+a[1]*b[1], cross=(a,b)=>a[0]*b[1]-a[1]*b[0], norm=a=>Math.hypot(...a), clamp=(x,min,max)=>Math.min(max,Math.max(min,x)), rad=d=>d*Math.PI/180, deg=r=>r*180/Math.PI;
const wrap=x=>((x+180)%360+360)%360-180;
function projection(v,a,b){let u=minus(b,a),d=dot(u,u);if(d<1e-12)throw Error("밑변의 양 끝점이 같습니다.");return plus(a,times(u,dot(minus(v,a),u)/d))}
function angle(v,a,b){let u=minus(a,v),w=minus(b,v);if(norm(u)*norm(w)<1e-10)throw Error("각을 이루는 점이 겹칩니다.");return deg(Math.acos(clamp(dot(u,w)/(norm(u)*norm(w)),-1,1)))}
function area(pts){return Math.abs(pts.reduce((s,p,i)=>s+cross(p,pts[(i+1)%pts.length]),0))/2}
const own=(o,k)=>Object.prototype.hasOwnProperty.call(o,k), id=k=>typeof k==="string"&&/^[A-Za-z][A-Za-z0-9_]{0,39}$/.test(k), plain=o=>o&&typeof o==="object"&&!Array.isArray(o), fail=m=>{throw Error(m)}, check=(b,m)=>{if(!b)fail(m)}, str=(x,max=1000)=>typeof x==="string"&&x.length>0&&x.length<=max;
const ARITY={xy:2,polar:3,mix:3,foot:3,add:2,sub:2,mul:2,div:2,abs:1,sqrt:1,sin:1,cos:1,dist:2,angle:3,height:3,area:-1,eq:2,near:3,and:-1,or:-1,not:1,acted:1};
function makeContext(lesson,values,events=new Set()){
 const stack=new Set(),cache=new Map();
 function ev(e){
  if(finite(e))return e;
  if(typeof e==="string"){
   if(own(values,e))return values[e];
   if(cache.has(e))return cache.get(e);
   if(stack.has(e))fail("순환 참조 "+e);
   let spec=own(lesson.points,e)?lesson.points[e]:own(lesson.metrics,e)?lesson.metrics[e]:undefined;
   if(spec===undefined)fail("정의되지 않은 이름 "+e);
   stack.add(e);const v=ev(spec);stack.delete(e);cache.set(e,v);return v;
  }
  if(!Array.isArray(e)||!own(ARITY,e[0]))fail("지원하지 않는 수식");
  const [op,...args]=e;
  if(op==="acted")return events.has(args[0]);
  const x=args.map(ev), [a,b,c]=x;
  let v;
  switch(op){
   case "xy":v=P(a,b);break;
   case "polar":v=plus(a,P(b*Math.cos(rad(c)),b*Math.sin(rad(c))));break;
   case "mix":v=plus(a,times(minus(b,a),c));break;
   case "foot":v=projection(a,b,c);break;
   case "add":v=a+b;break;case "sub":v=a-b;break;case "mul":v=a*b;break;case "div":v=a/b;break;case "abs":v=Math.abs(a);break;case "sqrt":v=Math.sqrt(a);break;case "sin":v=Math.sin(rad(a));break;case "cos":v=Math.cos(rad(a));break;
   case "dist":v=norm(minus(a,b));break;case "angle":v=angle(a,b,c);break;case "height":v=norm(minus(a,projection(a,b,c)));break;case "area":v=area(x);break;
   case "eq":v=typeof a===typeof b&&a===b;break;case "near":v=Math.abs(a-b)<=c;break;case "and":v=x.every(Boolean);break;case "or":v=x.some(Boolean);break;case "not":v=!a;break;default:fail("잘못된 수식");
  }
  if(Array.isArray(v)){check(v.length===2&&v.every(finite),"좌표 오류");return v}
  check(finite(v)||typeof v==="boolean","계산 결과가 유한하지 않습니다.");return v;
 }
 return {ev,point:n=>{const v=ev(n);check(Array.isArray(v),"점 참조 오류 "+n);return v},num:e=>{const v=ev(e);check(finite(v),"수치 참조 오류");return v}};
}
const COLORS=["blue","green","amber","purple","muted","ink"];
function validate(L){
 if(L?.v===2&&L.kind==="review")fail("수업 생성 확인 필요: "+String(L.reason||"원문 또는 표현 장치를 확인해 주세요.").slice(0,500));
 check(plain(L)&&L.v===2&&L.kind==="geometry","지원 계약: v=2, kind=geometry");
 check(Array.isArray(L.view)&&L.view.length===4&&L.view.every(finite)&&L.view[2]>L.view[0]&&L.view[3]>L.view[1],"그림 좌표 범위 오류");
 check(str(L.title,160)&&str(L.source,6000)&&plain(L.teaching)&&str(L.teaching.intent)&&str(L.teaching.goal),"원문·수업 목표가 필요합니다.");
 for(let key of ["vars","points","metrics","objects"])check(plain(L[key])&&Object.keys(L[key]).length<=80,key+" 형식 오류");
 let names=new Set(),vars={};
 for(let [k,v] of Object.entries(L.vars)){check(id(k)&&!names.has(k)&&plain(v)&&[v.initial,v.min,v.max].every(finite)&&v.min<=v.initial&&v.initial<=v.max&&v.max>v.min,"변수 오류 "+k);names.add(k);vars[k]=v.initial;}
 for(let [k,v] of [...Object.entries(L.points),...Object.entries(L.metrics)]){check(id(k)&&!names.has(k),"이름 중복 "+k);names.add(k);}
 function expr(e,depth=0){
  check(depth<=12,"수식 깊이 초과");
  if(finite(e)){check(Math.abs(e)<=1e7,"수치 범위 초과");return}
  if(typeof e==="string"){check(names.has(e),"정의되지 않은 이름 "+e);return}
  check(Array.isArray(e)&&e.length>=2&&e.length<=17&&own(ARITY,e[0]),"지원하지 않는 수식 "+String(e));
  let [op,...a]=e,n=ARITY[op];check(n===-1?a.length>=(op==="area"?3:1):a.length===n,"수식 인수 오류 "+op);
  if(op==="acted"){check(id(a[0]),"행동 이름 오류");return}
  a.forEach(x=>expr(x,depth+1));
 }
 for(let e of [...Object.values(L.points),...Object.values(L.metrics)])expr(e);
 let ctx=makeContext(L,vars);for(let k of Object.keys(L.points))ctx.point(k);for(let k of Object.keys(L.metrics))ctx.ev(k);
 function point(p){check(typeof p==="string"&&own(L.points,p),"점 이름 오류 "+p)}
 function pointarr(a,n){check(Array.isArray(a)&&(n===undefined?a.length>=3&&a.length<=12:a.length===n),"점 목록 오류");a.forEach(point)}
 for(let [k,o] of Object.entries(L.objects)){
  check(id(k)&&plain(o)&&(!o.color||COLORS.includes(o.color)),"표현 객체 오류 "+k);
  if(o.when!==undefined)expr(o.when);
  if(o.label!==undefined)check(typeof o.label==="string"&&o.label.length<=100,"그림 라벨 오류");
  if(o.measure!==undefined)check(typeof o.measure==="boolean","측정 표시 오류");if(o.radius!==undefined&&o.type==="angle")check(finite(o.radius)&&o.radius>=12&&o.radius<=70,"각 표시 반지름 오류");
  switch(o.type){
   case "point":point(o.p);break;
   case "circle":point(o.center);expr(o.radius);break;
   case "arc":point(o.center);point(o.a);point(o.b);break;
   case "segment":pointarr(o.p,2);break;
   case "polygon":pointarr(o.p);break;
   case "angle":pointarr(o.p,3);break;
   case "altitude":pointarr(o.p,3);break;
   case "rectangles":expr(o.width);check(str(o.widthLabel,60)&&Array.isArray(o.rows)&&o.rows.length>=1&&o.rows.length<=8,"직사각형 표현 오류");o.rows.forEach(r=>{check(plain(r)&&str(r.label,100)&&COLORS.includes(r.color),"직사각형 행 오류");expr(r.height)});break;
   default:fail("지원하지 않는 표현 "+o.type);
  }
 }
 function setOK(s){if(s===undefined)return;check(plain(s),"변수 설정 오류");for(let [k,v] of Object.entries(s)){check(own(L.vars,k)&&finite(v)&&v>=L.vars[k].min&&v<=L.vars[k].max,"변수 범위 오류 "+k)}}
 function showOK(s){check(Array.isArray(s)&&s.length>0&&s.length<=80&&s.every(k=>own(L.objects,k)),"그림 표시 목록 오류")}
 check(plain(L.original),"원문 그림 오류");showOK(L.original.show);setOK(L.original.set);
 check(Array.isArray(L.steps)&&L.steps.length>=1&&L.steps.length<=15,"단계 수 오류");
 const actionIds=new Set();
 for(let s of L.steps){check(plain(s)&&str(s.title,150)&&str(s.say)&&str(s.q)&&str(s.discover)&&str(s.feedback)&&Array.isArray(s.hints)&&s.hints.length>=1&&s.hints.length<=5&&s.hints.every(h=>str(h)),"수업 단계 정보 오류");showOK(s.show);setOK(s.set);
  check(Array.isArray(s.actions)&&s.actions.length<=8,"조작 목록 오류");
  let local=new Set();
  for(let a of s.actions){check(plain(a)&&id(a.id)&&!local.has(a.id)&&str(a.label,120)&&own(L.vars,a.var),"조작 필드 오류");local.add(a.id);actionIds.add(a.id);
   if(a.type==="drag"){point(a.point);check(plain(a.path),"경로 오류");if(a.path.type==="segment"){point(a.path.a);point(a.path.b);check(L.vars[a.var].min>=0&&L.vars[a.var].max<=1,"선분 변수는 0~1") }else if(a.path.type==="circle"){point(a.path.center)}else fail("지원하지 않는 경로");if(a.snap)check(Array.isArray(a.snap)&&a.snap.length===2&&a.snap.every(finite)&&a.snap[0]>=L.vars[a.var].min&&a.snap[0]<=L.vars[a.var].max&&a.snap[1]>=0,"스냅 오류");}
   else if(a.type==="pick"||a.type==="toggle"){check(Array.isArray(a.options)&&a.options.length>=2&&a.options.length<=8,"선택지 오류");for(let o of a.options){check(plain(o)&&str(o.label,100)&&finite(o.value)&&o.value>=L.vars[a.var].min&&o.value<=L.vars[a.var].max&&(!o.object||own(L.objects,o.object)),"조작 선택 오류")}}
   else if(a.type!=="range")fail("지원하지 않는 조작 "+a.type);
   if(a.step!==undefined)check(finite(a.step)&&a.step>0,"조작 간격 오류");
  }
  if(s.gate!==undefined)expr(s.gate);
  if(s.read!==undefined){check(Array.isArray(s.read)&&s.read.length<=8,"측정 항목 오류");for(let r of s.read){check(plain(r)&&str(r.label,100)&&(r.unit===undefined||typeof r.unit==="string"&&r.unit.length<=12),"측정 표시 오류");expr(r.value)}}
  check(plain(s.answer)&&["action","choice","number","text"].includes(s.answer.type),"답 유형 오류");
  if(s.answer.type==="action")check(s.gate!==undefined,"행동 답은 완료 조건이 필요합니다.");
  if(s.answer.type==="choice")check(Array.isArray(s.answer.options)&&s.answer.options.length>=2&&s.answer.options.length<=8&&s.answer.options.every(o=>str(o,200))&&Number.isInteger(s.answer.correct)&&s.answer.correct>=0&&s.answer.correct<s.answer.options.length,"객관식 오류");
  if(s.answer.type==="text")check(Array.isArray(s.answer.accept)&&s.answer.accept.length>=1&&s.answer.accept.every(x=>str(x,200)),"텍스트 답 오류");
  if(s.answer.type==="number"){expr(s.answer.value);if(s.answer.tolerance!==undefined)check(finite(s.answer.tolerance)&&s.answer.tolerance>=0,"허용 오차 오류");}
 }
 function acts(e){if(Array.isArray(e)){if(e[0]==="acted")check(actionIds.has(e[1]),"정의되지 않은 행동 "+e[1]);else e.slice(1).forEach(acts)}}
 for(let s of L.steps){acts(s.gate);if(s.gate){const local=new Set(s.actions.map(a=>a.id));const inspect=e=>{if(Array.isArray(e)){if(e[0]==="acted")check(local.has(e[1]),"현재 단계에 없는 행동 "+e[1]);else e.slice(1).forEach(inspect)}};inspect(s.gate);}}
 const vv={...vars,...(L.original.set||{})};const oc=makeContext(L,vv);for(let k of Object.keys(L.points))oc.point(k);
 let vv2={...vars};for(let s of L.steps){Object.assign(vv2,s.set||{});let sc=makeContext(L,vv2);for(let k of Object.keys(L.points))sc.point(k);for(let r of s.read||[])sc.num(r.value);if(s.answer.type==="number")sc.num(s.answer.value);if(s.gate!==undefined)sc.ev(s.gate);}
 return L;
}
function initial(L){return Object.fromEntries(Object.entries(L.vars).map(([k,v])=>[k,v.initial]))}
function store(L){validate(L);let values=initial(L),events=new Set(),index=0,entries=new Map();
 function enter(i,reset=false){check(Number.isInteger(i)&&i>=0&&i<L.steps.length,"단계 범위");if(reset){values=initial(L);entries.clear()}else if(i!==index+1&&entries.has(i))values={...entries.get(i)};index=i;events.clear();Object.assign(values,L.steps[i].set||{});entries.set(i,{...values});return ctx()}
 function ctx(){return makeContext(L,values,events)}
 function apply(a,val){check(own(L.vars,a.var)&&finite(val),"조작 값 오류");let v=L.vars[a.var];val=clamp(val,v.min,v.max);if(a.snap&&Math.abs(val-a.snap[0])<=a.snap[1])val=a.snap[0];if(Math.abs(val-values[a.var])>1e-9||a.type==="pick"||a.type==="toggle")events.add(a.id);values[a.var]=val;return ctx()}
 return {enter,ctx,apply,get values(){return {...values}},get events(){return new Set(events)},get index(){return index},ready(){let g=L.steps[index].gate;return g===undefined||Boolean(ctx().ev(g))}};
}
function mathNumber(value){
 let x=String(value).normalize("NFKC").trim().replace(/\s+/g,"").replace(/−/g,"-").replace(/×/g,"*").replace(/루트/g,"√").replace(/sqrt\((\d+(?:\.\d+)?)\)/gi,"√$1").replace(/(?:cm2|mm2|m2|cm|mm|m|도|°|제곱센티미터|제곱미터|센티미터|미터)$/i,"");
 if(!x)return NaN;
 let r=x.match(/^([+-]?(?:\d+(?:\.\d+)?|\.\d+)?)\*?√(\d+(?:\.\d+)?)(?:\/([+-]?\d+(?:\.\d+)?))?$/);
 if(r){let a=r[1]==="-"?-1:r[1]===""||r[1]==="+"?1:Number(r[1]),b=r[3]?Number(r[3]):1;return b!==0?a*Math.sqrt(Number(r[2]))/b:NaN}
 let f=x.match(/^([+-]?\d+(?:\.\d+)?)\/([+-]?\d+(?:\.\d+)?)$/);
 if(f)return Number(f[2])!==0?Number(f[1])/Number(f[2]):NaN;
 return /^[+-]?(?:\d+(?:\.\d+)?|\.\d+)$/.test(x)?Number(x):NaN;
}
function correct(a,value,c){if(a.type==="action")return true;if(a.type==="choice")return Number(value)===a.correct;
 if(a.type==="number"){let n=mathNumber(value);return finite(n)&&Math.abs(n-c.num(a.value))<=(a.tolerance??1e-6)}
 let norm=s=>String(s).normalize("NFKC").replace(/\s+/g,"").replace(/−/g,"-").toLowerCase();return a.accept.some(x=>norm(x)===norm(value));
}
root.SSAMCore={validate,makeContext,initial,store,correct,mathNumber,plus,minus,times,dot,cross,norm,rad,deg,clamp,wrap,angle,projection,area};
})(typeof module!=="undefined"?module.exports:globalThis);
