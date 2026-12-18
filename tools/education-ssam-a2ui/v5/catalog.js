'use strict';
const lib=window.SSAM_LIBRARY;
const dayKey=(d=new Date())=>d.toLocaleDateString('sv-SE');
const datePlus=n=>{const d=new Date();d.setDate(d.getDate()+n);return dayKey(d)};
const clean=s=>String(s||'').replace(/\s/g,'').toLowerCase();
const season=()=>['겨울방학','겨울방학','새 학기','중간고사','내신 준비','기말고사','여름방학','여름방학','새 학기','중간고사','학기 마무리','겨울방학'][new Date().getMonth()];
const badge=(s)=>el('span',s,'badge');
function strip(...nodes){const r=el('div','','strip');r.append(...nodes);return r}
function actions(...nodes){const r=el('div','','actions');r.append(...nodes);return r}
function block(title,...items){const a=el('article');a.append(el('strong',title),...items);return a}
function setView(v){view=v;limit=18;render();scrollTo(0,0)}
function profile(){
 const name=field('학교 이름',null,state.school),region=field('지역 · 동명 학교 구분',null,state.region||'');
 const grade=field('학년',['초','중','고'].flatMap((s,i)=>Array.from({length:i?3:6},(_,n)=>s+(n+1))),state.grade);
 grade.input.setAttribute('aria-label','학년');grade.input.id='schoolGrade';
 const results=el('div'),note=el('small','학교 검색 시 입력한 학교명만 나이스에 전달합니다. 검색이 어려우면 학교와 지역을 직접 입력하세요.');
 let selected=null,version=0;
 const invalidate=()=>{version++;selected=null;results.replaceChildren()};
 name.input.oninput=region.input.oninput=invalidate;
 const search=button('학교 검색',async()=>{
   invalidate();const id=version,q=name.input.value.trim();
   if(q.length<2){note.textContent='두 글자 이상 입력해 주세요.';return}
   note.textContent='학교를 찾고 있어요.';
   try{
     const url=new URL('https://open.neis.go.kr/hub/schoolInfo');
     url.search=new URLSearchParams({Type:'json',SCHUL_NM:q,pSize:'100'});
     const data=await (await fetch(url,{credentials:'omit',referrerPolicy:'no-referrer',signal:AbortSignal.timeout(6000)})).json();
     if(version!==id)return;
     const rows=data.schoolInfo?.[1]?.row||[];
     note.textContent=rows.length?'지역을 확인하고 선택하세요.':'검색 결과가 없습니다. 지역을 직접 입력하세요.';
     for(const r of rows)results.append(button(r.SCHUL_NM+' · '+r.ORG_RDNMA,()=>{
       selected=r;name.input.value=r.SCHUL_NM;region.input.value=r.ORG_RDNMA;
       grade.input.value=({'초등학교':'초','중학교':'중','고등학교':'고'}[r.SCHUL_KND_SC_NM]||'고')+'1';
       note.textContent='학년을 선택하세요.';results.replaceChildren();
     }));
   }catch{if(id===version)note.textContent='학교 검색에 연결되지 않았습니다. 학교명과 지역을 직접 입력하세요.'}
 });
 modal('어느 학교 몇 학년이세요?',name.label,search,note,results,region.label,grade.label)
 .append(button('저장하기',()=>{
   if(!name.input.value.trim()||!region.input.value.trim()){note.textContent='학교와 지역을 모두 입력하세요.';return}
   state.school=name.input.value.trim();state.region=region.input.value.trim();state.grade=grade.input.value;
   state.schoolId=selected?.SD_SCHUL_CODE||(version===0&&state.schoolId)||'local:'+clean(state.region+state.school);
   save();go('홈');
 },'primary'));
}
function libraryBooks(){
 const level=state.grade[0],books=lib.books.filter(b=>b.school_level.startsWith(level)&&(!b.grade||String(b.grade).includes(state.grade[1])));
 const pool=books.map(b=>({b,c:courses.find(c=>c.subject===b.subject)||courses.at(-1)}));
 const seen=new Set(books.map(b=>b.title));
 for(const c of courses)for(const b of c.books){
   if(seen.has(b.title)||level!=='고'||!b.isbn)continue;
   pool.push({b,c});seen.add(b.title);
 }
 const own=new Set(state.saved.map(s=>s.book));
 const weight=({b,c})=>(own.has(b.title)?100:0)+(b.cover?.startsWith('/')?20:0)+(b.grade?5:0)+(b.detail_checked?3:0)+(c.subject==='수학'?2:0);
 return pool.sort((a,b)=>weight(b)-weight(a));
}
function rankView(shared){
 if(!Array.isArray(shared))shared=null;
 if(connected&&!shared){
   const scope={grade:state.grade,subject};
   const pending=el('p','이번 주 시작 수 집계 중…');
   modal('이번 주 인기 과정',pending);
   requestRoom('ranking',null,scope).then(rows=>{if(pending.isConnected&&sheet.open)rankView(rows)})
   .catch(()=>{if(pending.isConnected&&sheet.open)rankView([])});
   return;
 }
 const list=el('div'),since=datePlus(-6);
 const stats=state.coursesStarted.filter(x=>x.date>=since&&x.grade===state.grade&&(subject==='전체'||x.subject===subject));
 const byTitle=new Map();
 for(const a of stats)byTitle.set(a.title,(byTitle.get(a.title)||0)+1);
 const pool=libraryBooks().filter(x=>subject==='전체'||x.c.subject===subject);
 const globalCounts=new Map((shared||[]).map(x=>[x.book,x.count]));
 const ranked=pool.filter(x=>globalCounts.has(String(x.b.id||x.b.isbn)));
 if(ranked.length){
    byTitle.clear();
    for(const {b} of ranked)byTitle.set(b.title,globalCounts.get(String(b.id||b.isbn)));
 }
 list.append(el('p',state.grade+' · '+subject+' · '+since+' ~ '+dayKey()),el('small',ranked.length?'집계에 동의한 기기만 포함 · 하루 한 교재당 한 번': '학교별 수강생 수는 공개하지 않습니다. 이 기기에서 시작한 기록만 집계합니다.'));
 if(!byTitle.size)list.append(el('h3','집계 전 · 편집 추천'));
 const sorted=byTitle.size?(ranked.length?ranked:pool).filter(x=>byTitle.has(x.b.title)).sort((a,b)=>byTitle.get(b.b.title)-byTitle.get(a.b.title)):pool;
 sorted.slice(0,8).forEach(({c,b},i)=>list.append(card(c,b,()=>{
   const act=modal('첫 수업 미리보기',cover(c,b),el('p',b.title),el('h3',units(c,b)[0]),el('p',c.daily+' · '+c.duration),el('small',recommendation(c,b)));
   sheet.classList.add('bottomSheet');
   sheet.addEventListener('close',()=>sheet.classList.remove('bottomSheet'),{once:true});
   act.firstChild.onclick=()=>{sheet.classList.remove('bottomSheet');rankView()};
   act.append(button('과정 상세',()=>preview(c,b,rankView)));
 },b.title,(byTitle.size?(i+1)+'위 · '+byTitle.get(b.title)+'회 시작 · ':'')+c.subject+' · '+c.plan[0].title)));
 const opt=button(state.shareStarts?'인기 집계 참여 끄기':'인기 집계 참여 켜기',()=>{state.shareStarts=!state.shareStarts;save();rankView()});
 if(connected)list.append(el('small','참여 시 앞으로 시작하는 수업의 교재 번호·학년·과목을 기기별로 7일 집계합니다.'),opt);
 modal(ranked.length?'이번 주 인기 과정':'이번 주 나의 수업',strip(...['전체','수학','영어','국어','과학','사회'].map(s=>button(s,()=>{subject=s;rankView();render()}))),list);
}
function academyGoal(r){
 const t=r.course+' '+r.description;
 return /내신|중간|기말/.test(t)?'내신':/수능|모의/.test(t)?'수능':/선행|예비/.test(t)?'선행':/기초|복습/.test(t)?'복습':'기타';
}
function relevant(r){
 return (r.course+' '+r.description).replace(/\s/g,'').includes(state.grade);
}
function academies(c,b){
 const goal=field('학습 목표별 보기',['전체','내신','수능','선행','복습','기타'],'전체');
 const mine=field('내 학년이 명시된 과정만',null,'');mine.input.type='checkbox';
 const picks=new Map(),compare=button('두 과정 비교',()=>{
    if(picks.size!==2)return;
    const body=el('div','','compare');
    for(const [r,{lesson,book}] of picks){
      const a=block(r.academy,el('p',r.course),el('small',r.report_date+' 조사 · '+r.description));
      if(lesson&&book){
        a.append(el('h3','쌤 자체 구성'),el('p',book.title),...lesson.plan.map(p=>el('small',p.period+' · '+p.title+' ')),button('첫 단원',()=>bookScope(lesson,book)));
      }else a.append(el('p','연결 교재 확인 필요'));
      body.append(a);
    }
    const ids=[...picks.values()].map(x=>x.book?.isbn);
    modal('학원 과정 비교',el('small',ids[0]&&ids[0]===ids[1]?'두 재구성 과정의 교재가 같습니다.':'같은 판본으로 확인된 공통 교재가 없습니다.'),body).append(button('학원 목록',()=>academies(c,b)));
 });
 compare.disabled=true;
 const list=el('div'),q=field('학원명 또는 과정명',null,'');
 function draw(){
   list.replaceChildren();
   const rows=lib.academy.filter(r=>(!mine.input.checked||relevant(r))&&(goal.input.value==='전체'||academyGoal(r)===goal.input.value)&&(!c||r.subject_group.includes(c.subject))&&clean(r.academy+r.course).includes(clean(q.input.value)));
   const grouped=new Map();
   for(const r of rows){if(!grouped.has(r.academy))grouped.set(r.academy,[]);grouped.get(r.academy).push(r)}
   for(const [name,items] of grouped){
     const a=block(name);
     items.forEach(r=>{
       const lesson=c||courses.find(x=>r.subject_group.includes(x.subject));
       const book=b||libraryBooks().find(x=>x.c===lesson)?.b;
       const check=field('비교 선택 · '+academyGoal(r),null,'');check.input.type='checkbox';check.input.checked=picks.has(r);
       check.input.onchange=()=>{
         if(check.input.checked&&picks.size>=2){check.input.checked=false;return}
         if(check.input.checked)picks.set(r,{lesson,book});else picks.delete(r);
         compare.disabled=picks.size!==2;compare.textContent='두 과정 비교 ('+picks.size+'/2)';
       };
       a.append(check.label,el('h3',r.course),el('p',r.description),el('small',r.report_date+' 조사 기록 · 현재 개설 여부 미확인'));
       if(lesson&&book)a.append(button('쌤 재구성 계획과 교재 비교',()=>preview(lesson,book,()=>academies(c,b),r)));
     });list.append(a);
   }
   if(!rows.length)list.append(el('p','일치하는 조사 자료가 없습니다.'));
 }
 q.input.oninput=goal.input.onchange=mine.input.onchange=draw;draw();modal('학원별 과정',el('small','기존 조사 자료 152건 · 제휴 및 현재 모집을 뜻하지 않습니다.'),q.label,goal.label,mine.label,compare,list);
}
function menu(){
 modal('전체 메뉴',actions(button('학교·학년 변경',profile),button('학원별 과정',()=>academies()),button('주간 계획',weekly),button('대화·오답',historyList),button('인쇄 자료 찾기',lookupLesson),button('보관함',vault)),
 ...['홈','문제집','학교족보','내 수업','함께','용돈미션'].map(s=>button(s,()=>go(s))),button('기존 강좌 목록',()=>location.href='../'));
}
function render(){
 const query=clean($('#search').value),catalog=['홈','문제집','학교족보'].includes(view);
 document.querySelectorAll('[data-view]').forEach(b=>b.setAttribute('aria-current',String(view===b.dataset.view)));
 $('.searchRow').hidden=!catalog;
 $('#subjects').hidden=!catalog;
 const tabs=['전체',...new Set(courses.map(c=>c.subject))];
 $('#subjects').replaceChildren(...tabs.map(s=>{
   const b=button(s,()=>{subject=s;filter='전체';setView(view)});
   b.setAttribute('aria-current',String(s===subject));return b;
 }));
 main.replaceChildren();scrollState();
 $('#search').placeholder=({'홈':'교재명, 학교, 단원으로 검색','학교족보':'학교명, 연도, 시험, 단원 검색','문제집':'교재명, 출판사, 단원 검색'})[view]||'검색';
 const banner=$('#season');
 banner.hidden=view!=='홈'||!!query;
 if(!banner.hidden){
   const pair=libraryBooks().filter(x=>x.b.cover).slice(0,2);
   banner.replaceChildren(el('strong',season()+' · 나의 첫 쌤'),...pair.map(x=>cover(x.c,x.b)));
 }
 if(!catalog){main.append(el('h2',view));personal();return}
 const pool=libraryBooks().filter(x=>subject==='전체'||x.c.subject===subject);
 const matches=pool.filter(({b,c})=>!query||clean([b.title,b.publisher,c.subject,c.title,...units(c,b)].join(' ')).includes(query))
   .sort((a,b)=>Number(clean(b.b.title)===query)-Number(clean(a.b.title)===query));
 if(view==='학교족보'&&!query){paperShelf();return}
 if(query){
   const unitHits=[];
   for(const c of new Set(pool.map(x=>x.c)))c.plan.forEach((u,i)=>{
     if(clean(u.title).includes(query))unitHits.push(button(c.subject+' · '+u.title,()=>unitMap(c,i)));
   });
   if(unitHits.length&&filter==='전체')main.append(strip(...unitHits));
   main.append(el('h2',state.grade+' · '+$('#search').value+' 검색 결과'),
     strip(...['전체','쌤','문제집','학교족보'].map(t=>button(t,()=>{filter=t;setView(view)},filter===t?'primary':''))));
   if(filter==='학교족보'||filter==='전체')paperResults(query);
   if(filter==='학교족보')return;
 }else if(view==='홈'){
   const first=matches[0];
   if(first){
     const {c,b}=first,hero=el('section','','hero'),copy=el('div');
     copy.append(el('small',season()+'   /   '+state.grade+' '+c.subject),el('h1',recommendedTitle(c,b)),button('수업 미리보기  ›',()=>preview(c,b)));
     hero.append(copy,cover(c,b));main.append(hero);
   }
   if(state.last)main.append(button('이어서 공부하기 · '+state.last.label,resumeLast,'continue'));
   main.append(strip(button('이번 학기 복습',()=>compareGoals('복습')),button('다음 학기 선행',()=>compareGoals('선행')),button('오답 다시 보기',historyList),button('그래프 질문',()=>graphLesson()),button('학원별 과정',()=>academies()),button('이번 주 추천',rankView)));
 }else{
   main.append(el('h2',state.grade+' 문제집 서가'),strip(...['전체','개념','유형','심화'].map(t=>button(t,()=>{filter=t;setView(view)},filter===t?'primary':''))));
 }
 const list=!query&&view==='문제집'&&filter!=='전체'?matches.filter(x=>kind(x.b)===filter):matches;
 const home=view==='홈'&&!query;
 if(!query&&subject!=='전체'){
   main.append(strip(button('쌤 · '+new Set(matches.map(x=>x.c)).size,()=>setView('홈')),button('문제집 · '+matches.length,()=>setView('문제집')),button('학교족보 · '+matchesSchool().length,()=>setView('학교족보'))));
 }
 if(home&&subject!=='전체'&&list.length)main.append(button('단원 지도 · '+subject,()=>unitMap(list[0].c)));
 main.append(el('h2',home?'오늘의 쌤':(query?filter:'교재')+' · '+list.length+'권'));
 if(!query)main.append(el('small',home?'교재와 단원, 학교 이름을 검색해 보세요.':'같은 제목이라도 학기·판본을 확인해 주세요.'));
 const grid=el('div','',home?'rail':'grid'),seen=new Set();
 for(const {c,b} of list){
   if(home&&subject==='전체'&&seen.has(c))continue;
   seen.add(c);
   const detail=[b.subject||c.subject,b.semester,b.publisher,b.isbn&&'ISBN '+b.isbn].filter(Boolean).join(' · ');
   grid.append(card(c,b,()=>view==='문제집'||query&&filter==='문제집'?bookScope(c,b):preview(c,b),b.title,home?recommendation(c,b):detail));
   if(grid.childElementCount>=limit)break;
 }
 main.append(grid);
 if(!grid.children.length)main.append(el('p','일치하는 교재가 없습니다. 학년이나 과목을 바꿔 보세요.'));
 if(!home&&list.length>limit)main.append(button('더 보기',()=>{limit+=18;render()}));
 if(home){
   const recommended=lib.academy.find(r=>relevant(r)&&list.some(x=>r.subject_group.includes(x.c.subject)));
   if(recommended){
     const pair=list.find(x=>recommended.subject_group.includes(x.c.subject));
     main.append(block('학원 과정 · '+recommended.academy,el('p',recommended.course),el('small',recommended.report_date+' 조사 · 쌤 자체 구성'),button('주차별 교재와 계획',()=>preview(pair.c,pair.b,null,recommended))));
   }
   main.append(el('h2','기간별 수업'),strip(...Object.keys(plans).map(k=>button(k,()=>period(k)))));
   const fresh=matches.filter(x=>x.b.id&&state.registered?.[x.b.id]>=datePlus(-6));
   if(fresh.length){
     main.append(el('h2','이번 주 내 서가에 등록한 책'),strip(...fresh.map(({c,b})=>card(c,b,()=>bookScope(c,b),b.title,state.registered[b.id]+' 등록 · '+state.grade+' · '+b.isbn))));
   }
   main.append(el('h2','교재로 시작하기'),el('small','카탈로그에 수록된 판본 · 날짜는 출간일입니다.'));
   const shelf=el('div','','grid');
   matches.filter(x=>x.b.published_at).sort((a,b)=>String(b.b.published_at).localeCompare(String(a.b.published_at))).slice(0,6)
    .forEach(({c,b})=>shelf.append(card(c,b,()=>bookScope(c,b),b.title,b.published_at+' 출간 · '+(b.publisher||c.subject))));
   main.append(shelf);
 }
}
