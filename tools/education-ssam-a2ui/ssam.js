(()=>{
"use strict";
const API="https://api.openai.com/v1/chat/completions", MODEL="gpt-6-luna", EFFORT="xhigh";
const KEY="hitel-photo-dev-api-key-v1", PROFILE="ssam-profile-v1", SAVED="ssam-selected-course-v1", MY="ssam-my-courses-v2", BASE="/hitel-room/education/";
const SUBJECTS=["전체","수학","영어","국어","과학","사회","역사","도덕","기술·가정","정보","기타"];
const CORE=["수학","영어","국어","과학","사회","역사"];
const GRADES=["초1","초2","초3","초4","초5","초6","중1","중2","중3","고1","고2","고3"];
const ICONS={"수학":"∑","영어":"Aa","국어":"한","과학":"◎","사회":"▦","역사":"史","도덕":"◇","기술·가정":"⚙","정보":"⌘","기타":"✦"};
const root=document.querySelector("#app");
const read=(k,f=null)=>{try{return JSON.parse(localStorage.getItem(k)||"null")??f}catch{return f}};
const save=(k,v)=>{try{localStorage.setItem(k,JSON.stringify(v))}catch{}};
const today=()=>new Intl.DateTimeFormat("sv-SE",{timeZone:"Asia/Seoul"}).format(new Date());
const season=()=>{const m=Number(today().slice(5,7));return m===12||m===1||m===2?"겨울방학·새 학년 준비":m===7||m===8?"여름방학·2학기 준비":m===4||m===5||m===10?"학교 내신 준비":m===6||m===11?"학기말·시험 대비":"새 학기 학습"};
const state={profile:read(PROFILE),subject:"전체",tab:"recommend",view:"home",data:new Map(),course:null,books:new Set(),useExam:true,busy:false,error:"",progress:"",request:0,controller:null,academy:null};
if(!state.profile?.school||!GRADES.includes(state.profile?.grade))state.profile=null;
const cacheKey=(p,s)=>"ssam-content-v2:"+JSON.stringify([p.school,p.grade,s,today()]);
const str=(v,max=300)=>typeof v==="string"?v.trim().slice(0,max):"";
function e(tag,cls,content){const el=document.createElement(tag);if(cls)el.className=cls;if(content!==undefined)el.textContent=String(content);return el}
function add(parent,...children){for(const child of children)if(child)parent.append(child);return parent}
function button(label,cls,fn){const b=e("button",cls,label);b.type="button";b.addEventListener("click",fn);return b}
function section(title,sub){const s=e("div","detail-section");s.append(e("h2","",title));if(sub)s.append(e("p","",sub));return s}
function heading(title,sub,action){const h=e("div","section-head"),t=e("div");add(t,e("h2","",title),sub&&e("p","",sub));return add(h,t,action)}
function navigate(screen){const url=BASE+"?screen="+encodeURIComponent(screen);if(window.parent!==window)window.parent.location.href=url;else location.href=url}
function scrollTop(){window.scrollTo(0,0)}
function cleanCourse(c){
 if(!c||typeof c!=="object")return null;
 const subject=str(c.subject,20);if(!SUBJECTS.includes(subject)||subject==="전체")return null;
 const title=str(c.title,90),pitch=str(c.pitch,220),method=str(c.method,700);
 if(!title||!pitch||!method)return null;
 const plan=(Array.isArray(c.plan)?c.plan:[]).slice(0,14).map(x=>({period:str(x?.period,60),title:str(x?.title,100),content:str(x?.content,400)})).filter(x=>x.title&&x.content);
 const books=(Array.isArray(c.books)?c.books:[]).slice(0,10).map(x=>({title:str(x?.title,120),role:str(x?.role,70),reason:str(x?.reason,280)})).filter(x=>x.title&&x.reason);
 const uniqueBooks=books.filter((b,i)=>books.findIndex(x=>x.title===b.title)===i).slice(0,5);
 if(!plan.length||!uniqueBooks.length)return null;
 const exam=c.exam&&typeof c.exam==="object"?c.exam:{};
 return {subject,title,pitch,method,duration:str(c.duration,60),daily:str(c.daily,60),target:str(c.target,110),goal:str(c.goal,200),plan,books:uniqueBooks,exam:{scope:str(exam.scope,160),strategy:str(exam.strategy,350)}};
}
function parseContent(raw,subject){
 const txt=raw.trim().replace(/^```(?:json)?\s*/i,"").replace(/\s*```$/,"");
 const obj=JSON.parse(txt);if(!Array.isArray(obj.courses))throw Error("응답에 courses 배열이 없습니다.");
 const courses=obj.courses.map(cleanCourse).filter(Boolean).filter(c=>subject==="전체"||c.subject===subject).filter((c,i,a)=>a.findIndex(x=>x.subject===c.subject&&x.title===c.title)===i).slice(0,16);
 if(!courses.length)throw Error("유효한 추천 쌤이 없습니다.");
 return {headline:str(obj.headline,110),intro:str(obj.intro,220),courses};
}
const POLICY="당신은 대한민국 교육과정을 잘 아는 교육 상품 기획 전문가입니다. 학생의 학교·학년·한국 현재 날짜와 학사 시기, 선택 과목, 실제 학원 조사 사례를 바탕으로 학생과 학부모가 정말 선택할 만한 AI 선생님 '쌤'을 기획하십시오. 실제 인기 학원 강의처럼 각 쌤의 전문성, 교육 철학, 구체적인 매력, 성취 목표와 차별화된 방법을 자유롭게 구성하십시오. 획일적인 기본-유형-응용-복습 4단계나 고정 기간을 강요하지 않습니다. 기간·차시·단원·주제를 실제 학습 목표에 맞게 직접 설계하십시오. 학년과 시점에 적합한 실제 유명 교재 5종을 아는 범위에서 제시하고 역할과 활용 범위를 각각 설명하십시오. 실제 교재명이 불확실하면 지어내지 말고 확실한 후보만 제안하십시오. 해당 학년·과목에 맞지 않는 교재를 추천하지 마십시오. 족보는 학생 학교·학년·과목·학기 등 검색 조건과 활용 방법을 제안하되 실제 보유량이나 학교의 확정 시험범위를 추측하지 마십시오. 학원 사례는 과거 조사 자료이며 제휴나 현재 개강으로 주장하지 마십시오. 모든 수업은 AI 쌤이 학생에게 질문하고 직관적 시각 자료를 활용하는 소크라테스식 문답으로 진행한다는 전제입니다. 화면 디자인·HTML·Markdown·A2UI·컴포넌트는 작성하지 마십시오. 오직 교육 콘텐츠 JSON만 반환하십시오. 모든 값은 한국어 문자열이며 UI 동작, 색상, 코드, URL을 생성하지 마십시오.";
const FORMAT="Return exactly one JSON object matching this content schema: {\"headline\":\"현재 시기에 적합한 짧은 추천 제목\",\"intro\":\"학생에게 맞춰 추천한 이유\",\"courses\":[{\"subject\":\"수학|영어|국어|과학|사회|역사|도덕|기술·가정|정보|기타 중 하나\",\"title\":\"개성 있고 구체적인 쌤 이름\",\"pitch\":\"이 쌤을 선택할 이유, 짧고 강한 소개\",\"target\":\"어떤 학생에게 적합한지\",\"duration\":\"학습 기간\",\"daily\":\"권장 학습 시간 또는 빈도\",\"goal\":\"구체적 성취 목표\",\"method\":\"이 쌤만의 구체적인 수업 전략\",\"plan\":[{\"period\":\"차시 또는 기간\",\"title\":\"실제 학습 주제\",\"content\":\"공부할 내용과 학습 성취\"}],\"books\":[{\"title\":\"실제 유명 교재명과 해당 학년/권\",\"role\":\"교재 역할\",\"reason\":\"해당 커리큘럼에서 활용할 범위와 이유\"}],\"exam\":{\"scope\":\"학교·학년·과목·시험 등의 조회 조건\",\"strategy\":\"기출문제 활용 전략\"}}]}. Return JSON only. Required fields must be present. For 전체, create one compelling course for each of 수학, 영어, 국어, 과학, 사회, 역사 as appropriate to the grade, without inventing school-specific subjects. For a specific subject, create 2 distinct courses for that subject if sensible. Each course should have about five actual book alternatives and a meaningful ordered plan of as many stages as appropriate. No component definitions, no DSL, no markdown.";
async function* stream(res){
 if(!res.body)throw Error("API 응답 스트림 없음");
 const reader=res.body.getReader(),dec=new TextDecoder();let buf="",complete=false;
 try{while(true){const r=await reader.read();buf+=dec.decode(r.value,{stream:!r.done});const lines=buf.split(/\r?\n/);buf=lines.pop()||"";
 for(const line of lines){if(!line.startsWith("data:"))continue;const data=line.slice(5).trim();if(data==="[DONE]"){complete=true;continue}if(!data)continue;const j=JSON.parse(data);if(j.error)throw Error(j.error.message||"API 오류");if(j.choices?.[0]?.finish_reason==="length")throw Error("AI 출력 한도 도달");const t=j.choices?.[0]?.delta?.content;if(typeof t==="string")yield t}if(r.done)break}
 if(!complete&&buf.trim()==="data: [DONE]")complete=true;if(!complete)throw Error("AI 응답 스트림이 완료되지 않았습니다.");
 }finally{reader.releaseLock()}
}
function cancel(){state.request++;state.controller?.abort();state.controller=null;state.busy=false}
function loadCache(s){const cached=read(cacheKey(state.profile,s));if(cached?.courses?.length){state.data.set(s,cached);return cached}return null}
function activeData(){return state.data.get(state.subject)||((state.subject!=="전체"&&state.data.get("전체")?.courses.some(c=>c.subject===state.subject))?state.data.get("전체"):null)}
async function generate(subject,force=false){
 cancel();const token=state.request;state.error="";state.progress="";
 if(!force&&(state.data.has(subject)||loadCache(subject))){render();return}
 if(!force&&subject!=="전체"&&state.data.get("전체")?.courses.some(c=>c.subject===subject)){render();return}
 if(!state.profile)return;
 let key="";try{key=localStorage.getItem(KEY)||""}catch{}
 if(!key){state.error="기존 OpenAI 연결 정보가 없습니다. 문제 풀이 메뉴에서 사용하는 연결 정보를 확인해 주세요.";render();return}
 const ctrl=new AbortController();state.controller=ctrl;state.busy=true;state.progress="학원 사례와 학생의 학습 조건을 확인하고 있습니다.";render();
 try{
  if(!state.academy){const r=await fetch("./academy-courses.json",{signal:ctrl.signal});if(!r.ok)throw Error("학원 조사 자료를 읽을 수 없습니다.");state.academy=await r.json()}
  const relevant=subject==="전체"?state.academy:state.academy.filter(x=>[x.subject_group,x.course,x.description].some(v=>typeof v==="string"&&v.includes(subject)));
  const context={student:state.profile,date:today(),season:season(),subject,academy_research:relevant.length>=5?relevant:state.academy,content_availability:"교재 DB와 족보 DB의 원문·보유 여부는 현재 검증하지 않습니다."};
  const messages=[{role:"system",content:POLICY+"\n\n"+FORMAT},{role:"user",content:JSON.stringify(context)}];
  const body={model:MODEL,reasoning_effort:EFFORT,max_completion_tokens:24000,stream:true,response_format:{type:"json_object"},messages};
  const request=()=>fetch(API,{method:"POST",headers:{"Content-Type":"application/json",Authorization:"Bearer "+key},body:JSON.stringify(body),signal:ctrl.signal});
  state.progress="Luna 최고 추론 수준으로 맞춤 교육과정을 기획하고 있습니다.";updateProgress();
  let res=await request();
  if(!res.ok){const err=await res.json().catch(()=>({}));const msg=err.error?.message||"HTTP "+res.status;
   if(res.status===400&&(/response_format|json_object/i.test(msg))){delete body.response_format;res=await request()}else throw Error(msg)}
  if(!res.ok){const err=await res.json().catch(()=>({}));throw Error(err.error?.message||"HTTP "+res.status)}
  let raw="";
  for await(const chunk of stream(res)){raw+=chunk;if(token===state.request){state.progress="추천 쌤과 교재를 정리하고 있습니다. ("+raw.length.toLocaleString()+"자)";updateProgress()}}
  const result=parseContent(raw,subject);
  if(token!==state.request)return;
  state.data.set(subject,result);save(cacheKey(state.profile,subject),result);
 }catch(err){if(token===state.request&&!ctrl.signal.aborted)state.error=err instanceof Error?err.message:String(err)}
 finally{if(token===state.request){state.busy=false;state.controller=null;render()}}
}
function updateProgress(){const p=document.querySelector("#ssam-progress");if(p)p.textContent=state.progress}
function chooseSubject(s){state.subject=s;state.tab="recommend";state.view="home";state.error="";void generate(s)}
function openCourse(c,saved){state.course=c;state.books=new Set(saved?.selectedBooks||c.books.slice(0,1).map(b=>b.title));state.useExam=saved?saved.useExam:true;state.view="detail";render();scrollTop()}
function icon(c){const i=e("div","subject-icon",ICONS[c.subject]||"✦");i.dataset.tone=String(Math.max(0,SUBJECTS.indexOf(c.subject)-1)%6);i.setAttribute("aria-hidden","true");return i}
function tags(c){const t=e("div","card-tags");for(const v of [c.duration,c.daily].filter(Boolean))t.append(e("span","",v));return t}
function card(c){const b=button("","course-card",()=>openCourse(c));b.setAttribute("aria-label",c.title+" 커리큘럼 보기");const copy=e("div");add(copy,e("div","course-meta",c.subject+" · 맞춤 쌤"),e("h3","",c.title),e("p","",c.pitch),tags(c));return add(b,icon(c),copy,e("span","chev","›"))}
function featured(c){const b=button("","featured",()=>openCourse(c));b.setAttribute("aria-label",c.title+" 커리큘럼 보기");const top=add(e("div","feature-top"),e("div","feature-label","지금 추천 · "+c.subject),e("div","feature-mark",ICONS[c.subject]||"✦"));const facts=e("div","feature-facts");for(const v of [c.duration,c.daily].filter(Boolean))facts.append(e("span","",v));return add(b,top,e("h3","",c.title),e("p","",c.pitch),facts,add(e("div","feature-foot"),e("span","","커리큘럼 살펴보기"),e("span","","↗")))}
function profileBar(){const p=state.profile;const icon=e("div","profile-icon","⌂");icon.setAttribute("aria-hidden","true");const label=add(e("div"),e("strong","",p.school),e("small","",p.grade+" · "+season()));return add(e("div","topline"),add(e("div","profile"),icon,label),button("학교·학년 변경","link",()=>{cancel();state.view="onboard";render()}))}
function onboard(){const page=e("div","onboard");add(page,e("div","brand","쌤"),e("div","eyebrow","나만의 AI 과외 선생님"),e("h1","","어디에서 공부하고 계세요?"),e("p","muted","학교와 학년만 알려주시면 지금 필요한 공부를 먼저 제안해 드립니다."));
 const form=e("form");const school=e("input");school.id="school";school.required=true;school.maxLength=80;school.placeholder="학교 이름을 입력해 주세요";school.value=state.profile?.school||"";school.autocomplete="organization";
 const grade=e("select");grade.id="grade";grade.required=true;const blank=e("option","","학년 선택");blank.value="";grade.append(blank);for(const g of GRADES){const op=e("option","",g);op.value=g;grade.append(op)}grade.value=state.profile?.grade||"";
 add(form,add(e("label","field"),e("span","","학교"),school),add(e("label","field"),e("span","","학년"),grade));const submit=e("button","primary","나에게 맞는 쌤 찾기");submit.type="submit";form.append(submit);
 form.addEventListener("submit",ev=>{ev.preventDefault();if(!school.value.trim()||!GRADES.includes(grade.value))return;cancel();state.profile={school:school.value.trim(),grade:grade.value};save(PROFILE,state.profile);state.data.clear();state.subject="전체";state.tab="recommend";state.view="home";void generate("전체")});page.append(form);
 if(state.profile)page.append(button("취소","link",()=>{state.view="home";render()}));root.append(page)}
function busyPanel(){const p=e("section","busy-panel");p.setAttribute("role","status");const s=e("span","",state.progress);s.id="ssam-progress";add(p,add(e("div","busy-row"),e("span","spinner"),e("h3","","나만의 쌤을 준비하고 있습니다")),s,button("생성 중지","link",()=>{cancel();render()}));return p}
function errorPanel(){const p=e("section","error");p.setAttribute("role","alert");const d=e("details");add(d,e("summary","","오류 상세"),e("div","",state.error));return add(p,e("h3","","추천 내용을 불러오지 못했습니다."),e("p","","학교·학년 정보는 유지됩니다."),d,button("다시 시도","secondary",()=>generate(state.subject,true)))}
function savedList(){const all=read(MY,[]);return Array.isArray(all)?all.filter(x=>x.profile?.school===state.profile.school&&x.profile?.grade===state.profile.grade):[]}
function renderSaved(){const items=savedList();root.append(heading("내 쌤",items.length+"개 교육과정"));
 if(!items.length){root.append(add(e("div","empty"),e("h3","","아직 선택한 쌤이 없습니다."),e("p","","추천 쌤의 커리큘럼을 보고 교재를 선택해 보세요."),button("추천 쌤 만나보기","primary",()=>{state.tab="recommend";render()})));return}
 for(const item of items){const c=cleanCourse(item.course);if(!c)continue;const box=e("div","saved-card");add(box,add(e("div","saved-head"),e("span","saved-badge",c.subject+" · 학습 준비"),button("삭제","link",()=>{save(MY,read(MY,[]).filter(x=>x.id!==item.id));render()})),e("h3","",c.title),e("p","",(item.selectedBooks||[]).join(" · ")||"선택 교재 없음"),add(e("div","saved-actions"),button("커리큘럼","secondary",()=>openCourse(c,item)),button("AI 쌤 열기","primary",()=>{save(SAVED,item);navigate("groupPhotoSolve")})));root.append(box)}
}
function renderHome(){
 root.append(profileBar());
 const intro=add(e("section","intro"),e("div","eyebrow","YOUR PERSONAL AI TEACHER"),e("h1","","지금 필요한 공부,\n나에게 맞는 쌤."),e("p","","학교·학년과 학사 시기에 맞춰 준비한 나만의 커리큘럼."));intro.querySelector("h1").style.whiteSpace="pre-line";root.append(intro);
 const tabs=e("nav","tabs");tabs.setAttribute("aria-label","쌤 메뉴");for(const [k,label] of [["recommend","추천 쌤"],["saved","내 쌤"]]){const b=button(label,"tab"+(state.tab===k?" active":""),()=>{state.tab=k;render()});b.setAttribute("aria-pressed",String(state.tab===k));tabs.append(b)}root.append(tabs);
 if(state.tab==="saved"){renderSaved();return}
 const subjects=e("nav","subjects");subjects.setAttribute("aria-label","과목");for(const s of SUBJECTS){const b=button(s,"chip"+(state.subject===s?" active":""),()=>chooseSubject(s));b.setAttribute("aria-pressed",String(state.subject===s));subjects.append(b)}root.append(subjects);
 if(state.error)root.append(errorPanel());
 const data=activeData(),courses=(data?.courses||[]).filter(c=>state.subject==="전체"||c.subject===state.subject);
 if(state.busy){root.append(busyPanel());if(!courses.length)for(let i=0;i<3;i++)root.append(e("div","skeleton"))}
 if(courses.length){root.append(heading(state.subject==="전체"?"지금 만나볼 쌤":state.subject+" 추천 쌤",data.headline||season(),button("새 추천","tiny-action",()=>generate(state.subject,true))));root.append(featured(courses[0]));if(courses.length>1){root.append(heading("다른 쌤도 만나보세요",data.intro||"나에게 맞는 공부 방식을 선택해 보세요."));const grid=e("div","course-grid");for(const c of courses.slice(1))grid.append(card(c));root.append(grid)}}
 else if(!state.busy&&!state.error){root.append(add(e("div","empty"),e("h3","","추천 쌤을 찾아보세요."),e("p","","현재 과목에 적합한 교육과정을 새로 기획합니다."),button("추천 받기","primary",()=>generate(state.subject,true))))}
 root.append(e("p","note","AI가 기획한 맞춤 과정입니다. 교재는 추천 후보이며, 실제 교재·족보 보유 여부는 아직 확인하지 않았습니다."));
}
function renderDetail(){
 const c=state.course;if(!c){state.view="home";render();return}
 root.append(button("‹  추천 쌤","back",()=>{state.view="home";render();scrollTop()}));
 const hero=add(e("div","detail-hero"),e("div","eyebrow",c.subject+" · AI 전문 쌤"),e("h1","",c.title),e("p","",c.pitch));const facts=e("div","detail-facts");for(const [label,v] of [["교육과정",c.duration],["학습 빈도",c.daily],["추천 대상",c.target],["성취 목표",c.goal]])if(v)facts.append(add(e("div","fact"),e("small","",label),e("strong","",v)));hero.append(facts);root.append(hero);
 const method=section("이 쌤만의 공부법");method.append(e("div","method",c.method));root.append(method);
 const roadmap=section("이렇게 공부합니다","쌤이 설계한 실제 학습 순서");const stages=e("div","roadmap");c.plan.forEach((p,i)=>{const copy=add(e("div"),p.period&&e("small","",p.period),e("h3","",p.title),e("p","",p.content));stages.append(add(e("div","stage"),e("div","stage-no",String(i+1).padStart(2,"0")),copy))});roadmap.append(stages);root.append(roadmap);
 const books=section("함께 공부할 교재","추천 교재 중 원하는 것을 선택해 주세요. 여러 권을 선택할 수 있습니다.");const list=e("div","books");for(const b of c.books){const input=e("input");input.type="checkbox";input.checked=state.books.has(b.title);input.setAttribute("aria-label",b.title);input.addEventListener("change",()=>{if(input.checked)state.books.add(b.title);else state.books.delete(b.title);updateSelection()});const row=add(e("label","book-row"),input,e("span","book-cover",ICONS[c.subject]||"▤"),add(e("div","book-copy"),e("strong","",b.title),b.role&&e("small","",b.role),e("p","",b.reason)));list.append(row)}books.append(list);root.append(books);
 const exams=section("우리 학교 족보","학교별 기출문제를 교재와 함께 활용할 수 있습니다.");const ck=e("input");ck.type="checkbox";ck.checked=state.useExam;ck.setAttribute("aria-label","학교별 족보 활용");ck.addEventListener("change",()=>{state.useExam=ck.checked;updateSelection()});const examText=add(e("div"),e("strong","","학교별 기출문제 활용"),e("p","",c.exam.scope||state.profile.school+" · "+state.profile.grade+" · "+c.subject),c.exam.strategy&&e("p","",c.exam.strategy));add(exams,add(e("label","exam-row"),ck,examText),button("기존 족보 메뉴에서 확인 ›","link",()=>navigate("bankSchoolPractice")));root.append(exams);
 const bar=e("div","start-bar");const summary=e("p");summary.id="selection-summary";const start=button("이 쌤으로 공부 시작하기","primary",()=>{const item={id:JSON.stringify([state.profile.school,state.profile.grade,c.subject,c.title]),profile:{...state.profile},subject:c.subject,course:c,selectedBooks:[...state.books],useExam:state.useExam,createdAt:new Date().toISOString(),selection:{teacher:c.title,subject:c.subject,books:[...state.books],exam:state.useExam?c.exam.scope:null}};const all=read(MY,[]);save(MY,[item,...all.filter(x=>x.id!==item.id)].slice(0,100));save(SAVED,item);state.tab="saved";state.view="home";render();scrollTop()});add(bar,summary,start);root.append(bar);updateSelection();
}
function updateSelection(){const summary=document.querySelector("#selection-summary");if(summary)summary.textContent="교재 "+state.books.size+"권 선택 · "+(state.useExam?"족보 활용":"족보 미사용")+" · 내 쌤에 저장";}
function render(){root.replaceChildren();if(!state.profile||state.view==="onboard")onboard();else if(state.view==="detail")renderDetail();else renderHome()}
window.HITEL_SSAM_INSPECT=()=>({renderer:"fixed-html-dom",model:MODEL,reasoning:EFFORT,subject:state.subject,view:state.view,busy:state.busy,courseCount:activeData()?.courses?.length||0,selectedBooks:state.books.size,academyCount:state.academy?.length||0});
render();if(state.profile)void generate("전체");
})();