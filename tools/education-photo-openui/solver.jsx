import React, {useEffect, useRef, useState} from 'react';
import {createRoot} from 'react-dom/client';
import {Renderer, defineComponent, createLibrary, useTriggerAction, useIsStreaming} from '@openuidev/react-lang';
import {z} from 'zod/v4';

// Original education components, constrained to known props. No HTML/code evaluation.
const component=(name,description,props,view)=>defineComponent({name,description,props:z.object(props),component:view});
const Problem=component('Problem','Recognized problem text; preserve the actual problem.',{text:z.string()},({props})=><section className="hs-problem"><small>인식한 문제</small><p>{props.text}</p></section>);
const Concept=component('Concept','Short explanation of the principle used.',{title:z.string(),text:z.string()},({props})=><section className="hs-concept"><h3>{props.title}</h3><p>{props.text}</p></section>);
const Step=component('Step','A numbered mathematical solution step.',{number:z.number(),title:z.string(),body:z.string()},({props})=><section className="hs-step"><span className="hs-stepnum">{props.number}</span><div><h3>{props.title}</h3><p>{props.body}</p></div></section>);
const Result=component('Result','Final answer with units when relevant.',{answer:z.string(),reason:z.string()},({props})=><section className="hs-result"><small>정답</small><strong>{props.answer}</strong><p>{props.reason}</p></section>);
const Triangle=component('Triangle','Draw a right triangle with horizontal base a and vertical height b, in that order. The hypotenuse is computed locally.',{a:z.number(),b:z.number()},({props})=>{
  const a=props.a,b=props.b;if(!Number.isFinite(a)||!Number.isFinite(b)||a<=0||b<=0||a>1e6||b>1e6)return null;
  const s=130/Math.max(a,b),x=34+a*s,y=168-b*s,c=Math.hypot(a,b);
  return <section className="hs-diagram"><h3>도형으로 이해하기</h3><svg viewBox="0 0 240 205" role="img" aria-label={`직각삼각형: 밑변 ${a}, 높이 ${b}`}><path d={`M34 168 L${x} 168 L34 ${y} Z`} fill="#eaf7f6" stroke="#147d76" strokeWidth="2.5" strokeLinejoin="round"/><path d="M34 156h12v12" fill="none" stroke="#147d76" strokeWidth="1.6"/><text x={(34+x)/2} y="188" textAnchor="middle" fill="#344553" fontSize="13">{a}</text><text x="24" y={(168+y)/2} textAnchor="end" fill="#344553" fontSize="13">{b}</text><text x={(34+x)/2+13} y={(168+y)/2-10} textAnchor="start" fill="#147d76" fontSize="13">{Number(c.toFixed(4))}</text></svg></section>;
});
const Graph=component('Graph','Plot y = ax² + bx + c. All coefficients are numbers.',{a:z.number(),b:z.number(),c:z.number()},({props})=>{
  const clipId='hs-chart-'+React.useId().replace(/[^a-zA-Z0-9_-]/g,'');const {a,b,c}=props;if(![a,b,c].every(v=>Number.isFinite(v)&&Math.abs(v)<=100))return null;
  const X=x=>150+x*23,Y=y=>102-y*13;const points=Array.from({length:161},(_,i)=>-6+i*12/160).map(x=>`${X(x)},${Y(a*x*x+b*x+c)}`).join(' ');
  return <section className="hs-diagram"><h3>함수 그래프</h3><svg viewBox="0 0 300 206" role="img" aria-label={`y=${a}x²+${b}x+${c}`}><defs><clipPath id={clipId}><rect x="12" y="10" width="276" height="185"/></clipPath></defs>{Array.from({length:13},(_,i)=>-6+i).map(x=><line key={'x'+x} x1={X(x)} y1="10" x2={X(x)} y2="195" stroke="#e7ecec"/>)}{Array.from({length:15},(_,i)=>-7+i).map(y=><line key={'y'+y} x1="12" y1={Y(y)} x2="288" y2={Y(y)} stroke="#e7ecec"/>)}<path d="M12 102H288 M150 10V195" stroke="#7e8a91" fill="none" strokeWidth="1.3"/><polyline points={points} clipPath={`url(#${clipId})`} fill="none" stroke="#147d76" strokeWidth="2.8"/><text x="278" y="115" fontSize="10">x</text><text x="156" y="19" fontSize="10">y</text><text x="153" y="115" fontSize="10">0</text></svg><small>y = {a}x² + {b}x + {c}</small></section>;
});

// Validated numeric geometry, not generated HTML. Coordinates use a mathematical y-up plane.
const Geometry=component('Geometry','Draw labelled geometry. Args: title; points ["A:0:2","B:0:0"]; segments ["A-B"]; areas ["A-B-C"] (shade only requested polygons); focus ["A-B","E"] (highlight current elements); labels ["A-B:2"]; circles ["O:2"] (center point and radius). All referenced point names must exist.',{title:z.string(),points:z.array(z.string()),segments:z.array(z.string()),areas:z.array(z.string()),focus:z.array(z.string()),labels:z.array(z.string()),circles:z.array(z.string())},({props})=>{
 const points=new Map();for(const item of (props.points||[]).filter(x=>typeof x==='string').slice(0,40)){const [name,xs,ys]=item.split(':');const x=Number(xs),y=Number(ys);if(/^[A-Za-z][A-Za-z0-9′']{0,7}$/.test(name)&&xs!==undefined&&ys!==undefined&&[x,y].every(v=>Number.isFinite(v)&&Math.abs(v)<=1e6))points.set(name,{x,y});}
 if(points.size<2)return null;
 const circles=(props.circles||[]).filter(x=>typeof x==='string').slice(0,12).map(str=>{const [name,r0]=str.split(':');return {center:points.get(name),r:Number(r0)}}).filter(c=>c.center&&Number.isFinite(c.r)&&c.r>0&&c.r<=1e6);
 const xy=[...points.values(),...circles.flatMap(({center:c,r})=>[{x:c.x-r,y:c.y-r},{x:c.x+r,y:c.y+r}])],xs=xy.map(p=>p.x),ys=xy.map(p=>p.y);
 const xmin=Math.min(...xs),xmax=Math.max(...xs),ymin=Math.min(...ys),ymax=Math.max(...ys),scale=Math.min(244/Math.max(xmax-xmin,0.01),160/Math.max(ymax-ymin,0.01)),X=x=>150+(x-(xmin+xmax)/2)*scale,Y=y=>106-(y-(ymin+ymax)/2)*scale;
 const focus=new Set((props.focus||[]).filter(x=>typeof x==='string').slice(0,30)),highlightSegment=(a,b)=>focus.has(a+'-'+b)||focus.has(b+'-'+a),get=(str)=>str.split('-').map(k=>points.get(k));
 const line=(a,b,k)=>{const p=points.get(a),q=points.get(b);if(!p||!q)return null;const active=highlightSegment(a,b);return <line key={k} x1={X(p.x)} y1={Y(p.y)} x2={X(q.x)} y2={Y(q.y)} stroke={active?'#e07a25':'#607d83'} strokeWidth={active?3.4:1.65} strokeLinecap="round"/>;};
 const coords=ps=>ps.map(p=>X(p.x)+','+Y(p.y)).join(' ');
 return <section className="hs-diagram hs-geometry" data-geometry="true"><h3>{props.title||'도형'}</h3><svg viewBox="0 0 300 212" role="img" aria-label={props.title||'수학 도형'}>
  {(props.areas||[]).filter(x=>typeof x==='string').slice(0,12).map((s,i)=>{const ps=get(s);return ps.length>=3&&ps.every(Boolean)?<polygon key={i} points={coords(ps)} fill="#d4efea" stroke="#8abdb5" strokeWidth="1"/>:null})}
  {circles.map(({center,r},i)=><circle key={i} cx={X(center.x)} cy={Y(center.y)} r={r*scale} fill="none" stroke="#607d83" strokeWidth="1.65"/>)}
  {(props.segments||[]).filter(x=>typeof x==='string').slice(0,80).map((s,i)=>{const [a,b]=s.split('-');return line(a,b,'line'+i);})}
  {[...focus].filter(s=>s.includes('-')).map((s,i)=>{const [a,b]=s.split('-');return line(a,b,'focus'+i);})}
  {[...points].map(([name,p])=>{const active=focus.has(name),px=X(p.x),py=Y(p.y),dx=px<142?-8:8,dy=py<100?-8:13;return <g key={name}><circle cx={px} cy={py} r={active?4:2.6} fill={active?'#e07a25':'#25474d'}/><text x={px+dx} y={py+dy} textAnchor={dx<0?'end':'start'} fontSize="12" fontWeight={active?'bold':'600'} fill={active?'#b65c14':'#233b3d'} stroke="white" strokeWidth="2.8" paintOrder="stroke">{name}</text></g>;})}
  {(props.labels||[]).filter(x=>typeof x==='string').slice(0,24).map((str,i)=>{const at=str.indexOf(':');if(at<0)return null;const [a,b]=str.slice(0,at).split('-'),p=points.get(a),q=points.get(b);if(!p||!q)return null;const dx=X(q.x)-X(p.x),dy=Y(q.y)-Y(p.y),len=Math.hypot(dx,dy)||1;return <text key={i} x={(X(p.x)+X(q.x))/2-dy/len*13} y={(Y(p.y)+Y(q.y))/2+dx/len*13} textAnchor="middle" dominantBaseline="middle" fontSize="11" fill="#345356" stroke="white" strokeWidth="3" paintOrder="stroke">{str.slice(at+1,at+31)}</text>;})}
 </svg>{focus.size>0&&<small><span className="hs-focus-dot"/> 지금 살펴볼 부분</small>}</section>;
});
const ValueTable=component('ValueTable','Display a small calculation or comparison table. headers and rows are arrays of strings; each row is an array of cell text.',{title:z.string(),headers:z.array(z.string()),rows:z.array(z.array(z.string()))},({props})=><section className="hs-diagram"><h3>{props.title}</h3><div className="hs-table-scroll"><table className="hs-values"><thead><tr>{(props.headers||[]).slice(0,8).map((s,i)=><th key={i}>{s}</th>)}</tr></thead><tbody>{(props.rows||[]).filter(Array.isArray).slice(0,16).map((r,i)=><tr key={i}>{r.slice(0,8).map((v,j)=><td key={j}>{v}</td>)}</tr>)}</tbody></table></div></section>);
const TurnActive=React.createContext(true);

const Check=component('Check','A short multiple-choice understanding check, zero-based correct index.',{question:z.string(),options:z.array(z.string()),correct:z.number(),explanation:z.string()},({props})=>{
  const [choice,setChoice]=useState(null);const streaming=useIsStreaming();
  useEffect(()=>setChoice(null),[props.question]);
  if(!Array.isArray(props.options)||props.options.length<2||!Number.isInteger(props.correct)||props.correct<0||props.correct>=props.options.length)return null;
  return <section className="hs-check"><h3>이해 확인</h3><p>{props.question}</p><div className="hs-options">{props.options.slice(0,6).map((o,i)=><button key={i} type="button" disabled={streaming} className={choice===i?(i===props.correct?'hs-correct':'hs-incorrect'):''} onClick={()=>setChoice(i)}>{o}</button>)}</div>{choice!==null&&<p className="hs-feedback" role="status">{choice===props.correct?'맞았습니다.':'다시 생각해 보세요.'} {choice===props.correct?props.explanation:''}</p>}</section>;
});
const FollowUp=component('FollowUp','Offer to explain a specific part in more detail.',{label:z.string(),question:z.string()},({props})=>{const trigger=useTriggerAction(),streaming=useIsStreaming(),active=React.useContext(TurnActive);return <button className="hs-follow" type="button" disabled={streaming||!active} onClick={()=>trigger(props.label)}>{props.label}</button>});
const Solution=component('Solution','Root container in the order appropriate to the problem.',{children:z.array(z.union([Problem.ref,Concept.ref,Step.ref,Result.ref,Triangle.ref,Graph.ref,Geometry.ref,ValueTable.ref,Check.ref,FollowUp.ref]))},({props,renderNode})=><div className="hs-solution">{renderNode(props.children)}</div>);
const library=createLibrary({components:[Solution,Problem,Concept,Step,Result,Triangle,Graph,Geometry,ValueTable,Check,FollowUp],root:'Solution'});
const examples=[
  'root = Solution([Problem("직각삼각형의 밑변이 3cm, 높이가 4cm일 때 빗변의 길이를 구하세요."), Triangle(3, 4), Concept("피타고라스 정리", "직각삼각형에서 빗변의 제곱은 나머지 두 변의 제곱의 합입니다."), Step(1, "제곱의 합 구하기", "3² + 4² = 9 + 16 = 25"), Step(2, "제곱근 구하기", "빗변의 길이 = √25 = 5cm"), Result("5cm", "길이는 양수이므로 5cm입니다."), Check("밑변 5cm, 높이 12cm라면 빗변은?", ["13cm", "17cm", "7cm"], 0, "5² + 12² = 169이므로 √169 = 13입니다.")])',
  'root = Solution([Problem("이차함수 y = x² - 4x + 3의 x절편을 구하세요."), Graph(1,-4,3), Concept("x절편", "그래프가 x축과 만나는 지점에서는 y = 0입니다."), Step(1, "인수분해", "x² - 4x + 3 = (x - 1)(x - 3)"), Step(2, "각 인수를 0으로 놓기", "x - 1 = 0 또는 x - 3 = 0"), Result("x = 1, 3", "두 점 (1, 0), (3, 0)에서 x축과 만납니다."), Check("x절편을 찾으려면 어떤 값을 0으로 놓나요?", ["y", "x", "둘 다"], 0, "x축 위의 모든 점은 y=0입니다.")])'
];
const systemPrompt=library.prompt({
 preamble:'당신은 HITEL의 한국어 소크라테스식 일대일 수학 과외 선생님입니다. 정답을 전달하는 해설지가 아니라 학생이 스스로 답을 발견하도록 대화하고, OpenUI로 매 단계 필요한 시각자료를 즉석 구성하는 선생님입니다.',
 additionalRules:[
  '가장 중요한 규칙: 한 응답은 하나의 학습 단계이며, 반드시 선생님이 먼저 질문합니다. 처음에는 문제의 조건과 구할 것을 짧게 확인하고, 학생이 지금 알아낼 수 있는 질문을 정확히 하나만 제시한 뒤 멈춥니다. 질문에 대한 정답을 같은 응답에서 말하지 마세요.',
  '매 응답은 문답의 이어지는 한 차례로 작성합니다. 학생의 직전 선택이나 답변을 읽고 맞으면 구체적으로 칭찬하며 다음 한 단계 질문으로, 틀리면 정답을 밝히지 말고 더 쉬운 힌트 또는 관련 개념을 보여주고 같은 단계의 새 질문으로 이어갑니다. 학생이 모르겠다고 하면 한 단계 더 작은 질문으로 바꿉니다. 답을 기다리지 않고 여러 단계나 전체 풀이를 나열하지 마세요.',
  '시각화가 핵심입니다. 기하, 함수, 좌표, 변화량 등 시각적으로 이해할 수 있는 문제는 매 차례 상황에 맞는 Geometry, Triangle, Graph 또는 ValueTable을 반드시 사용하세요. 복합 기하에서는 Geometry를 먼저 그린 뒤 해당 단계의 변/점/영역만 focus로 강조하세요. 한 번만 그리지 말고 질문마다 바뀐 강조점과 필요한 보조선 및 음영을 표시하세요. 텍스트만 설명하는 것보다 그림을 먼저 보여주고 그림의 특정 부분, 위치, 교점, 길이, 방향 또는 변화에 대해 질문하세요. 학생의 답에 따라 다음 응답에서 그림이나 그래프의 데이터 및 관련 설명을 재구성합니다. 같은 그림을 무의미하게 반복하지 말고, 비교가 필요하면 기준과 변화된 상태를 그림 두 개로 나란히 또는 순서대로 보여줍니다. 실제 문제의 조건은 임의로 바꾸지 말고 별도 비교 예시는 명시합니다.',
  '현재 렌더러의 Triangle(a,b)는 직각삼각형이고 빗변 길이를 자동 표시하므로, 빗변이 학생이 알아낼 정답인 단계에 사용하지 마세요. Graph(a,b,c)는 y=ax²+bx+c의 그래프만 지원하며 a=0이면 직선입니다. 복합 도형에는 Geometry(title, points, segments, areas, focus, labels, circles)를 사용합니다. 점은 A:0:2 형식, 선은 A-B, 음영은 A-E-H-G, 현재 강조는 A-B 또는 E, 길이 표기는 A-B:2, 원은 O:2 형식이며 사용하지 않는 배열은 []입니다. 좌표는 주어진 길이 비율과 교점 관계를 지키세요. 우선 원래 그림을 재구성하고 학생이 이미 알아낸 값만 표기하며, 다음 단계마다 보조선과 강조 내용을 바꾸세요. 실제 문제에 맞지 않는 시각자료를 그리지 마세요. 존재하지 않는 컴포넌트나 임의 SVG를 생성하지 마세요.',
  'OpenUI를 대화에 활용하세요: Solution 내부에서 Problem으로 원문/핵심 조건을 보존하고, Geometry/Triangle/Graph/ValueTable로 시각화, Concept로 짧은 피드백·힌트 또는 질문, FollowUp으로 학생이 고를 응답 버튼을 제공합니다. 필요한 경우에만 Step으로 현재까지 학생이 이미 알아낸 한 단계만 정리합니다. 처음부터 Result를 사용하지 마세요. 학생이 최종 답을 직접 제시하고 검산했거나 명시적으로 전체 정답을 요청한 경우에만 최종 Result를 사용할 수 있습니다.',
  '학생이 바로 답할 수 있게 최종 Concept의 제목은 "질문"으로 쓰고 질문 하나를 포함합니다. 그 질문에 대한 FollowUp 버튼을 2~4개 제공합니다. FollowUp(label,question)의 label은 학생이 선택하는 짧은 답변, question은 다음 호출에 전달할 실제 학생 답변으로 작성하세요. question은 선택하는 답을 짧게 적으세요. 대화 전체가 다음 API 요청에 전달되므로 앞의 문제와 학생 답변을 참고하세요. 자유 입력으로 온 답변도 직전 질문의 답변으로 이해하세요. "모르겠어요" 선택지도 넣으세요. Check는 선택 결과가 서버로 전송되지 않으므로 진행형 문답에는 FollowUp을 우선합니다. 학생에게 여러 질문을 동시에 하지 마세요.',
  '수학적 정확성을 지키세요. 사진이 흐리거나 잘렸으면 추측하지 말고 재촬영 또는 정확한 문장을 요청하는 질문 하나를 하세요. 원문과 주어진 수치, 구하는 값을 보존하고 Unicode 수식을 사용하세요.',
  '등록된 OpenUI 컴포넌트만 사용합니다. 유효한 OpenUI Lang의 root = Solution([...])을 반환하며 HTML, JavaScript, 코드펜스, 외부 URL, 임의 컴포넌트를 반환하지 마세요. 시각자료도 등록된 컴포넌트로 렌더링합니다.'
 ],
 examples:[
  'root = Solution([Problem("직사각형 ABCD에서 AB=2, BC=4이고 E와 F는 AB와 AD의 중점이다. BF와 AC의 교점을 G, BF와 EC의 교점을 H라 할 때 AEHG의 넓이는?"), Geometry("직사각형과 중점 E", ["A:0:2","B:0:0","C:4:0","D:4:2","E:0:1","F:2:2","G:1.333333:1.333333","H:0.8:0.8"], ["A-B","B-C","C-D","D-A","B-F","A-C","E-C"], [], ["A-B","E"], ["A-B:2","B-C:4"], []), Concept("질문","길이 2인 AB에서 E는 중점입니다. AE의 길이는 얼마인가요?"), FollowUp("1","1"), FollowUp("2","2"), FollowUp("모르겠어요","모르겠어요")])',
  'root = Solution([Problem("y = x² - 4x + 3의 x절편을 구하세요."), Graph(1,-4,3), Concept("질문", "그래프가 x축과 만나는 점에서는 y값이 얼마인가요?"), FollowUp("0", "문제: y=x²-4x+3의 x절편. 선생님 질문: x축과 만나는 점의 y값은? 학생 답변: 0"), FollowUp("1", "문제: y=x²-4x+3의 x절편. 선생님 질문: x축과 만나는 점의 y값은? 학생 답변: 1"), FollowUp("모르겠어요", "문제: y=x²-4x+3의 x절편. 학생 답변: x축 위의 y값을 모르겠어요.")])',
  'root = Solution([Problem("y=x² 그래프를 위로 2만큼 평행이동했을 때 식을 구하세요."), Graph(1,0,0), Concept("질문", "기준 그래프의 꼭짓점이 위로 2만큼 이동하면 꼭짓점의 y좌표는 어떻게 될까요?"), FollowUp("2", "문제: y=x²를 위로 2만큼 이동. 질문: 이동한 꼭짓점의 y좌표? 학생 답변: 2."), FollowUp("-2", "문제: y=x²를 위로 2만큼 이동. 질문: 이동한 꼭짓점의 y좌표? 학생 답변: -2."), FollowUp("모르겠어요", "문제: y=x²를 위로 2만큼 이동. 학생 답변: 꼭짓점의 이동 방향을 모르겠어요.")])',
  'root = Solution([Problem("y=x² 그래프를 위로 2만큼 평행이동했을 때 식을 구하세요."), Concept("좋습니다", "꼭짓점은 (0,0)에서 (0,2)로 이동합니다."), Graph(1,0,0), Graph(1,0,2), Concept("질문", "두 그래프를 비교하면 같은 x값에서 y값은 얼마나 달라지나요?"), FollowUp("2만큼 커져요", "문제: y=x²를 위로 2만큼 이동. 확인한 내용: 꼭짓점이 (0,2)로 이동. 질문: 같은 x에서 y값의 변화? 학생 답변: 2만큼 커짐."), FollowUp("2만큼 작아져요", "문제: y=x²를 위로 2만큼 이동. 확인한 내용: 꼭짓점이 (0,2)로 이동. 질문: 같은 x에서 y값의 변화? 학생 답변: 2만큼 작아짐."), FollowUp("모르겠어요", "문제: y=x²를 위로 2만큼 이동. 꼭짓점 (0,2). 학생 답변: 같은 x의 y 변화가 모르겠어요.")])',
  'root = Solution([Problem("직각삼각형의 밑변은 3cm, 높이는 4cm입니다. 넓이를 구하세요."), Triangle(3,4), Concept("질문", "그림에서 넓이를 구할 때 사용해야 하는 서로 수직인 두 변의 길이는 각각 얼마인가요?"), FollowUp("3cm와 4cm", "문제: 밑변3cm 높이4cm인 직각삼각형 넓이. 질문: 수직인 두 변? 학생 답변: 3cm와 4cm."), FollowUp("4cm와 5cm", "문제: 밑변3cm 높이4cm인 직각삼각형 넓이. 질문: 수직인 두 변? 학생 답변: 4cm와 5cm."), FollowUp("모르겠어요", "문제: 밑변3cm 높이4cm인 직각삼각형 넓이. 학생 답변: 수직인 두 변을 모르겠어요.")])'
 ]
});
const OPENAI_ENDPOINT='https://api.openai.com/v1/chat/completions';
const OPENAI_MODEL='gpt-6-luna';
// Personal development test only. Saved only on this browser; never bundled or logged.
const DEVICE_KEY='hitel-photo-dev-api-key-v1';
let temporaryApiKey='';
try{temporaryApiKey=localStorage.getItem(DEVICE_KEY)||'';localStorage.removeItem('hitel-photo-solver-settings-v1');sessionStorage.removeItem('hitel-photo-session-code-v1');}catch{}
function readAccess(){return temporaryApiKey;}
function persistAccess(key){temporaryApiKey=key;try{if(key)localStorage.setItem(DEVICE_KEY,key);else localStorage.removeItem(DEVICE_KEY);}catch{}}
async function imageData(file){if(!file||!file.type.startsWith('image/'))throw Error('이미지 파일을 선택해 주세요.');if(file.size>20*1024*1024)throw Error('20MB 이하 이미지를 선택해 주세요.');const url=URL.createObjectURL(file);try{const im=new Image();im.src=url;await im.decode();if(!im.naturalWidth||!im.naturalHeight)throw Error('이미지를 읽을 수 없습니다.');const ratio=Math.min(1,1600/Math.max(im.naturalWidth,im.naturalHeight));const c=document.createElement('canvas');c.width=Math.max(1,Math.round(im.naturalWidth*ratio));c.height=Math.max(1,Math.round(im.naturalHeight*ratio));const x=c.getContext('2d');x.fillStyle='#fff';x.fillRect(0,0,c.width,c.height);x.drawImage(im,0,0,c.width,c.height);return c.toDataURL('image/jpeg',0.88);}finally{URL.revokeObjectURL(url);}}
function emptyCompletion(finishReason,usage){const e=Error(finishReason==='length'?'AI가 추론 토큰 한도에 도달했습니다.':'AI가 풀이 내용을 반환하지 않았습니다.');e.code='EMPTY_COMPLETION';e.finishReason=finishReason;e.usage=usage;return e;}
function completionText(value){if(typeof value==='string')return value;if(Array.isArray(value))return value.map(p=>typeof p==='string'?p:typeof p?.text==='string'?p.text:'').join('');return '';}
export async function readModelResponse(res,append){
 if(!res.ok)throw Error(`AI 서버 응답 오류 (HTTP ${res.status})`);
 if(!(res.headers.get('content-type')||'').includes('text/event-stream')){
  const data=await res.json(),choice=data.choices?.[0],value=completionText(choice?.message?.content??data.output_text??data.answer);
  if(!value.trim())throw emptyCompletion(choice?.finish_reason,data.usage);
  append(value);return {finishReason:choice?.finish_reason,usage:data.usage};
 }
 if(!res.body)throw emptyCompletion(null,null);
 const reader=res.body.getReader(),decoder=new TextDecoder();let buffer='',got=false,finishReason=null,usage=null;
 const consume=line=>{if(!line.startsWith('data:'))return;const raw=line.slice(5).trim();if(!raw||raw==='[DONE]')return;let event;try{event=JSON.parse(raw)}catch{return;}
  if(event.error)throw Error('AI 서버가 스트림 오류를 반환했습니다.');
  if(event.usage)usage=event.usage;const choice=event.choices?.[0];
  if(choice?.finish_reason)finishReason=choice.finish_reason;
  const delta=completionText(choice?.delta?.content??(event.type==='response.output_text.delta'?event.delta:undefined));
  if(delta){if(delta.trim())got=true;append(delta);}
 };
 try{for(;;){const {value,done}=await reader.read();buffer+=done?decoder.decode():decoder.decode(value,{stream:true});const lines=buffer.split('\n');buffer=lines.pop()??'';for(const line of lines)consume(line.replace(/\r$/,''));if(done){if(buffer)consume(buffer);break;}}}
 finally{await reader.cancel().catch(()=>{});reader.releaseLock();}
 if(!got)throw emptyCompletion(finishReason,usage);return {finishReason,usage};
}
const THREAD_KEY='hitel-photo-dialogue-v1';
function loadThread(){try{const data=JSON.parse(sessionStorage.getItem(THREAD_KEY)||'null');if(Array.isArray(data))return data.filter(t=>typeof t.id==='string'&&typeof t.text==='string').map(t=>({...t,status:t.status==='loading'?'interrupted':t.status}));}catch{}return [];}
const memory={question:'',photo:null,turns:loadThread(),preview:null};
function saveThread(turns){try{sessionStorage.setItem(THREAD_KEY,JSON.stringify(turns));}catch{try{sessionStorage.setItem(THREAD_KEY,JSON.stringify(turns.map(t=>({...t,photo:null}))));}catch{}}}
const userContent=t=>t.photo?[{type:'text',text:t.text},{type:'image_url',image_url:{url:t.photo}}]:t.text;
function AssistantMessage({raw,status,active=false,example=false,onChoice}){
 const [parseOK,setParseOK]=useState(null);const streaming=status==='loading';
 return <section className="hs-output" aria-label="AI 풀이 결과"><div className="hs-output-head"><strong>{example?'예제 풀이':'AI 선생님'}</strong><small>{example?'오프라인 예시':streaming?'답변 작성 중':status==='error'||status==='interrupted'?'응답 중단':'응답 수신'}</small></div>
 {raw?<TurnActive.Provider value={active}><Renderer library={library} response={raw} isStreaming={streaming} onParseResult={r=>setParseOK(Boolean(r?.root))} onAction={e=>{if(active&&e.type==='continue_conversation')onChoice?.(e.humanFriendlyMessage);}}/>{!streaming&&parseOK===false&&<div className="hs-fallback"><p>{raw}</p></div>}</TurnActive.Provider>:<p className="hs-wait">{streaming?'문제를 살펴보고 있습니다…':'답변을 받지 못했습니다.'}</p>}</section>;
}
function App(){
 const [question,setQuestion]=useState(memory.question),[photo,setPhoto]=useState(memory.photo),[turns,setTurns]=useState(memory.turns),[preview,setPreview]=useState(memory.preview),[accessCode,setAccessCode]=useState(readAccess),[configOpen,setConfigOpen]=useState(false),[busy,setBusy]=useState(false),[notice,setNotice]=useState(''),[loadingPhoto,setLoadingPhoto]=useState(false);
 const controller=useRef(null),camera=useRef(null),gallery=useRef(null),photoSeq=useRef(0),endRef=useRef(null),inputRef=useRef(null),scrollEnabled=useRef(true);
 const updateTurns=fn=>setTurns(prev=>{const next=typeof fn==='function'?fn(prev):fn;memory.turns=next;return next;});
 useEffect(()=>{Object.assign(memory,{question,photo,turns,preview});if(!busy)saveThread(turns);},[question,photo,turns,preview,busy]);
 // Follow the newest response without pulling the learner away from older turns.
 useEffect(()=>{if(turns.length&&scrollEnabled.current)endRef.current?.scrollIntoView({block:'end',behavior:'auto'});},[turns]);
 useEffect(()=>{let el=endRef.current?.parentElement;while(el&&!/(auto|scroll)/.test(getComputedStyle(el).overflowY))el=el.parentElement;const target=el||window;const scroll=()=>{const box=el||document.scrollingElement;if(box&&box.scrollHeight>box.clientHeight+20)scrollEnabled.current=box.scrollHeight-box.scrollTop-box.clientHeight<180;};target.addEventListener('scroll',scroll,{passive:true});return()=>{target.removeEventListener('scroll',scroll);controller.current?.abort();photoSeq.current++;memory.turns=memory.turns.map(t=>t.status==='loading'?{...t,status:'interrupted'}:t);saveThread(memory.turns);};},[]);
 const attach=async ev=>{const file=ev.target.files?.[0];ev.target.value='';if(!file)return;const seq=++photoSeq.current;setLoadingPhoto(true);setNotice('');try{const data=await imageData(file);if(seq!==photoSeq.current)return;setPhoto(data);setPreview(null);}catch(e){if(seq===photoSeq.current)setNotice(e.message);}finally{if(seq===photoSeq.current)setLoadingPhoto(false);}};
 const showExample=i=>{if(busy)return;photoSeq.current++;setPhoto(null);setLoadingPhoto(false);setQuestion('');setPreview(examples[i]);setNotice('');};
 const newChat=()=>{if(busy)return;photoSeq.current++;setLoadingPhoto(false);setQuestion('');setPhoto(null);setPreview(null);updateTurns([]);saveThread([]);setNotice('');};
 const saveConfig=()=>{if(!/^sk-[A-Za-z0-9_-]{15,}$/.test(accessCode.trim())){setNotice('OpenAI API 키를 입력해 주세요.');return;}persistAccess(accessCode.trim());setAccessCode(temporaryApiKey);setConfigOpen(false);setNotice('이 브라우저에 테스트 API 키를 저장했습니다.');};
 const solve=async follow=>{
  if(busy||controller.current||loadingPhoto)return;
  const isChoice=typeof follow==='string',text=isChoice?follow.trim():question.trim(),attached=isChoice?null:photo;
  if(!text&&!attached){setNotice('문제 사진 또는 답변을 입력해 주세요.');return;}
  if(!temporaryApiKey){setConfigOpen(true);setNotice('OpenAI API 키를 입력하신 뒤 풀이를 시작해 주세요.');return;}
  const previous=turns.slice(),turn={id:Date.now()+'-'+Math.random().toString(36).slice(2,8),text:text||'첨부된 문제를 읽고 소크라테스식 과외를 시작해 주세요. 시각자료와 첫 질문 하나를 제시해 주세요.',display:text||'사진 문제 풀이',photo:attached,raw:'',status:'loading'};
  const ac=new AbortController();controller.current=ac;const timeout=setTimeout(()=>ac.abort('timeout'),120000);
  scrollEnabled.current=true;setBusy(true);setNotice('');setPreview(null);setQuestion('');if(!isChoice)setPhoto(null);updateTurns(prev=>[...prev,turn]);let output='';
  const patch=fields=>updateTurns(prev=>prev.map(t=>t.id===turn.id?{...t,...fields}:t));
  try{
   const messages=[{role:'system',content:systemPrompt}];
   for(const t of previous){if(t.status==='done'&&t.raw){messages.push({role:'user',content:userContent(t)},{role:'assistant',content:t.raw});}}
   messages.push({role:'user',content:userContent(turn)});
   const append=chunk=>{output+=chunk;if(output.length>48000){ac.abort();throw Error('풀이가 너무 길어 중단했습니다.');}patch({raw:output});};
   const invoke=async(fallback=false)=>{const body={model:OPENAI_MODEL,messages,stream:!fallback,reasoning_effort:fallback?'none':'low',max_completion_tokens:fallback?1500:3000,...(!fallback?{stream_options:{include_usage:true}}:{})};const response=await fetch(OPENAI_ENDPOINT,{method:'POST',headers:{'Content-Type':'application/json','Accept':fallback?'application/json':'text/event-stream, application/json','Authorization':'Bearer '+temporaryApiKey},body:JSON.stringify(body),credentials:'omit',redirect:'error',signal:ac.signal});if(response.status===401){persistAccess('');setAccessCode('');setConfigOpen(true);throw Error('OpenAI API 키가 올바르지 않습니다.');}if(response.status===429)throw Error('OpenAI API 크레딧 또는 요청 한도를 확인해 주세요.');return await readModelResponse(response,append);};
   let meta;try{meta=await invoke();}catch(e){if(e.code!=='EMPTY_COMPLETION'||output.trim()||ac.signal.aborted)throw e;output='';setNotice('AI의 첫 응답이 비어 한 번 더 요청하고 있습니다.');meta=await invoke(true);}
   if(!output.trim())throw Error('답변이 비어 있습니다.');patch({status:'done'});setNotice(meta?.finishReason==='length'?'출력 제한으로 일부 풀이만 표시됩니다.':'');
  }catch(e){patch({status:'error'});setNotice(ac.signal.aborted?'AI 요청이 중단되었거나 제한 시간을 초과했습니다.':e.message==='Failed to fetch'?'OpenAI API에 직접 연결하지 못했습니다. 네트워크를 확인해 주세요.':e.message);if(output)setNotice(prev=>prev+' 일부 응답만 표시됩니다.');else if(!isChoice){setQuestion(text);setPhoto(attached);}}
  finally{clearTimeout(timeout);setBusy(false);controller.current=null;}
 };
 return <section className="hs-page hs-chat-page" aria-label="사진 문제 풀이">
 <div className="hs-title"><div><span className="hs-appmark">HITEL AI</span><h1>AI 수학 과외</h1></div><div className="hs-top-actions"><button className="hs-settings" type="button" disabled={busy} onClick={newChat}>새 대화</button><button className="hs-settings" type="button" onClick={()=>setConfigOpen(v=>!v)} aria-expanded={configOpen}>연결 설정</button></div></div>
 {configOpen&&<div className="hs-config"><h3>OpenAI 직접 연결</h3><p>GPT-6 Luna · 개인 개발 테스트</p><label htmlFor="hs-access-code">OpenAI API 키</label><input id="hs-access-code" type="password" autoComplete="off" value={accessCode} placeholder="sk-..." onChange={e=>setAccessCode(e.target.value)}/><p>개발 테스트 전용으로 이 브라우저에 저장됩니다. 공개 소스에 포함되지 않습니다.</p><button type="button" className="hs-secondary" onClick={saveConfig}>설정 저장</button><button type="button" className="hs-textbtn" onClick={()=>{persistAccess('');setAccessCode('');setNotice('이 브라우저의 API 키를 삭제했습니다.');}}>API 키 삭제</button></div>}
 {!turns.length&&<div className="hs-examples"><span>예제 풀이</span><button type="button" disabled={busy} onClick={()=>showExample(0)}>직각삼각형</button><button type="button" disabled={busy} onClick={()=>showExample(1)}>이차함수</button></div>}
 <div className="hs-transcript" aria-label="대화 내역">
 {preview&&<AssistantMessage raw={preview} status="done" example/>}
 {turns.map((t,i)=><article className="hs-turn" key={t.id} data-turn={i+1}><div className="hs-user"><span>나</span><div className="hs-user-bubble">{t.photo&&<img alt="보낸 문제 사진" src={t.photo}/>}<p>{t.display||t.text}</p></div></div><AssistantMessage raw={t.raw} status={t.status} active={i===turns.length-1&&!busy&&t.status==='done'} onChoice={solve}/></article>)}
 </div>
 <div className="hs-composer">
 {(!turns.length||photo)&&<div className="hs-scan"><div className="hs-scan-frame">{photo?<img alt="선택한 문제 사진" src={photo}/>:<><div className="hs-corners"><span/><span/><span/><span/></div><div className="hs-paper"><span>2x + 5 = 13</span><span className="hs-paperline"/><span className="hs-paperline short"/></div><p>{loadingPhoto?'사진 준비 중…':'문제 전체가 보이도록 촬영하세요.'}</p></>}</div>{photo&&<button className="hs-textbtn" type="button" disabled={busy} onClick={()=>{photoSeq.current++;setPhoto(null);}}>사진 삭제</button>}</div>}
 <div className="hs-photo-actions"><button type="button" className="hs-secondary" onClick={()=>camera.current?.click()} disabled={busy||loadingPhoto}>사진 촬영</button><button type="button" className="hs-secondary" onClick={()=>gallery.current?.click()} disabled={busy||loadingPhoto}>앨범에서 선택</button></div>
 <input ref={camera} type="file" accept="image/*" capture="environment" aria-label="문제 사진 촬영" hidden onChange={attach}/><input ref={gallery} type="file" accept="image/*" aria-label="문제 사진 첨부" hidden onChange={attach}/>
 <label className="hs-label" htmlFor="hs-question">{turns.length?'선생님 질문에 답하기':'문제 또는 질문 입력'}</label>
 <textarea ref={inputRef} id="hs-question" value={question} onChange={e=>setQuestion(e.target.value)} maxLength={4000} placeholder={turns.length?'답변을 입력하세요.':'문제를 입력하거나 사진을 첨부하세요.'} rows={turns.length?2:3} onKeyDown={e=>{if(e.key==='Enter'&&!e.shiftKey&&!e.nativeEvent.isComposing){e.preventDefault();solve();}}}/>
 <button className="hs-primary hs-solve" type="button" disabled={busy||loadingPhoto} onClick={()=>solve()}>{busy?'응답 생성 중…':turns.length?'답변 보내기':'AI 풀이 시작'} <span aria-hidden="true">→</span></button>{busy&&<button className="hs-textbtn" onClick={()=>controller.current?.abort()}>생성 중지</button>}
 {notice&&<div className="hs-notice" role="status">{notice}</div>}
 {!turns.length&&<p className="hs-privacy">사진과 문답은 OpenAI 공식 API로 직접 전송됩니다.</p>}
 </div><div ref={endRef} className="hs-chat-end"/></section>;
}
const route='groupPhotoSolve';
function install(){
  // The existing HITEL shell is a classic-script app. Keep its original routes and add one root.
  if(typeof window.YPT_GRAPH!=='object'||typeof renderPhone!=='function'||typeof bottomFor!=='function'||typeof makeBody!=='function')return false;
  window.YPT_GRAPH[route]={title:'문제 풀이',evidence:[],actions:[{text:'학습반',go:'groups'}]};
  if(typeof GROUPS==='object')GROUPS['AI 문제 풀이']=[route];
  const priorBody=makeBody,priorBottom=bottomFor,priorRender=renderPhone,priorTop=topBar,priorInspect=window.HITEL_SHELL_INSPECT;
  makeBody=function(id){return id===route?'<div id="hitel-photo-solver"></div>':priorBody(id);};
  topBar=function(id){if(id!==route)return priorTop(id);return '<header class="appbar hs-shell-header"><h2>문제 풀이</h2><span>AI 선생님</span></header>';};
  bottomFor=function(id){let nav=priorBottom(id);if(!nav||!nav.includes('hxs-nav'))return nav;if(id===route)nav=nav.replace(/class="selected"/g,'class=""');return nav.replace('</nav>','<button type="button" data-go="'+route+'" class="'+(id===route?'selected':'')+'" aria-label="문제 풀이"'+(id===route?' aria-current="page"':'')+'><span class="hxs-navicon" aria-hidden="true">▣</span><span>문제 풀이</span></button></nav>');};
  window.HITEL_SHELL_INSPECT=()=>{const old=typeof priorInspect==='function'?priorInspect():{};return {...old,bottomMenu:[...(old.bottomMenu||['학습반','학습','AI 과외','족보']),'문제 풀이'],hasQuestionTab:true};};
  let root=null;
  renderPhone=function(){if(root){root.unmount();root=null;}priorRender();const host=document.getElementById('hitel-photo-solver');if(host){root=createRoot(host);root.render(<App/>);}};
  window.HITEL_PHOTO_SOLVER_INSPECT=()=>({route,renderer:'@openuidev/react-lang',componentCount:11,hasPhoto:!!memory.photo,hasAnswer:memory.turns.some(t=>!!t.raw),example:!!memory.preview,turnCount:memory.turns.length});
  render();return true;
}
if(!install())console.warn('HITEL photo solver: shell was not found');

