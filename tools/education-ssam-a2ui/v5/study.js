'use strict';
const plans={
 '2주 기본':['개념을 말로 설명하기','오답과 같은 개념의 새 유형'],
 '3주 내신':['시험 범위의 개념','반복 유형 연습','학교 시험지와 대조'],
 '4주 방학':['진단 문제','기초 다지기','응용 문제','처음 틀린 유형 재도전'],
 '2주 복습':['지난 오답 복기','새로운 변형 문제']
};
function kind(b){
 const s=b.category+' '+b.title;
 return /심화|최상위|고난도/.test(s)?'심화':/개념|기초|기본/.test(s)?'개념':'유형';
}
function units(c,b){
 const own=state.lessons.find(x=>x.bookId===(b.id||b.isbn)&&x.units?.length);
 return own?.units||c.plan.map(p=>p.title);
}
function recommendation(c,b){
 return state.saved.some(x=>x.book===b.title)?'내 교재 · 진행한 범위부터 복습':state.attempts.some(x=>!x.ok&&x.q.subject===c.subject)?'오답이 있는 과목 · 개념부터 다지기':state.grade+' '+c.subject+' · '+kind(b)+' 연습';
}
function recommendedTitle(c,b){return season()+', '+(b.subject||c.subject)+' '+kind(b)+'부터 차근차근'}
function currentBook(s){
 const c=courses.find(c=>c.title===s.course)||courses.at(-1);
 return {c,b:lib.books.find(b=>b.id===s.bookId)||c.books.find(b=>b.title===s.book)||{title:s.book}};
}
function study(c,b,unit=0){
 let item=state.saved.find(x=>x.book===b.title&&(!x.bookId||x.bookId===b.id));
 if(!item){
   item={course:c.title,book:b.title,bookId:b.id,step:unit,started:dayKey()};
   state.saved.unshift(item);
   state.registered??={};if(b.id)state.registered[b.id]=dayKey();
   state.coursesStarted.push({title:b.title,subject:c.subject,grade:state.grade,date:dayKey()});
 }
 save();return item;
}
function preview(c,b,back,origin){
 const plan=el('section');
 if(origin)plan.append(block(origin.academy+' · '+origin.report_date,el('p',origin.course),el('small',origin.description)));
 plan.append(el('strong',b.title),el('p',recommendation(c,b)),el('small','쌤 자체 구성 · '+state.grade+' · '+c.daily+' · '+c.duration),
 el('p','첫 수업 · '+units(c,b)[0]),el('small','아래 계획은 교재의 공식 목차와 구분됩니다.'));
 c.plan.forEach((p,i)=>plan.append(block(p.period+' · '+p.title,el('p',p.content),el('small',b.title),button('여기서 시작',()=>startScope(c,b,i)))));
 const act=modal(recommendedTitle(c,b),plan);
 act.append(button('내 수업에 담기',()=>{study(c,b);go('내 수업')}),button('교재 범위 고르기',()=>bookScope(c,b)),button('이 교재로 질문',()=>startScope(c,b,0),'primary'),button('함께 수강',()=>group(b.title)),button('학원별 과정',()=>academies(c,b)),button('학교 기출 조합',()=>compose(b.title)));
 if(back)act.prepend(button('목록 복귀',back));
}
function compareGoals(goal){
 const body=el('div','','compare');
 for(const t of ['복습','선행']){
  const term=[2,3,4,5,6,7].includes(new Date().getMonth()+1)?1:2;
  const semester=t==='복습'?term:3-term;
  const cards=libraryBooks().filter(x=>(subject==='전체'||x.c.subject===subject)&&(t==='복습'?kind(x.b)==='개념':kind(x.b)!=='개념'));
  cards.sort((x,y)=>Number(String(y.b.semester).includes(semester))-Number(String(x.b.semester).includes(semester)));
  const a=block(t==='복습'?'이번 학기 복습':'다음 학기 선행',el('small',t==='복습'?'배운 개념과 남은 오답부터':'첫 단원의 새 유형부터'));
  a.append(button(t+' 과정 '+cards.length+'권',()=>compareGoals(t),goal===t?'primary':''));
  for(const {b,c} of cards.slice(0,goal===t?5:1))a.append(card(c,b,()=>preview(c,b,()=>compareGoals(t)),b.title,(b.semester||'학기 공통')+' · '+units(c,b)[0]+' · '+c.duration));
  body.append(a);
 }
 modal('두 목표 비교',body);
}
function bookScope(c,b,initial=0){
 const list=el('section'),names=units(c,b),selected=field('수업 단원',names,names[initial]||names[0]);
 const page=field('시작 쪽 · 선택',null,''),end=field('마지막 쪽 · 선택',null,'');
 for(const x of [page,end]){x.input.type='number';x.input.min=1;x.input.max=9999}
 const saved=state.saved.find(s=>s.book===b.title);
 list.append(cover(c,b),el('small',[b.publisher,b.semester,b.isbn,b.published_at].filter(Boolean).join(' · ')),
 el('p','쌤 학습 순서 · 실제 교재 쪽수는 직접 지정하세요.'));
 names.forEach((u,i)=>list.append(button((i<(saved?.step||0)?'✓ ':'')+(i+1)+'. '+u,()=>{selected.input.value=u;renderPapers()})));
 const key=String(b.id||b.isbn||b.title);
 const papers=el('div');
 function renderPapers(){
   const unit=selected.input.value,index=selected.input.selectedIndex;
   papers.replaceChildren(button('이 단원에 교재 PDF 연결',()=>addPaper({key,book:b.title,c,b,index,unit,subject:c.subject})));
   const linked=state.papers.filter(x=>x.edition?.key===key&&x.edition.unit===unit);
   for(const x of linked){
      const rows=Object.entries(x.map).sort((a,b)=>a[1]-b[1]||Number(a[0])-Number(b[0]));
      papers.append(el('small',rows.length+'문항 · '+x.pages+'쪽'),button('범위 첫 문항 열기',()=>{
        const row=rows.find(([n,p])=>p>=(+page.input.value||1)&&p<=(+end.input.value||+page.input.value||x.pages));
        if(!row){note.textContent='선택 범위에 등록 문항이 없습니다.';return}
        const item=study(c,b,index);item.step=index;item.range=row[1]+'쪽 '+row[0]+'번';item.updated=Date.now();save();
        showPaper(x.id,row[1],row[0]);
      }));
   }
   for(const x of matchesSchool().filter(x=>x.subject===c.subject&&x.unit===unit))papers.append(button('같은 단원 기출 · '+x.title,()=>showPaper(x.id)));
 }
 selected.input.onchange=renderPapers;renderPapers();
 const linked=lib.materials.filter(m=>m[0]&&m[0]===b.id);
 if(linked.length)list.append(el('h3','관련 자료'),...linked.slice(0,6).map(m=>el('p',m[1]+(m[2]?' · 판본 확인 필요':''))));
 const alternatives=libraryBooks().filter(x=>x.c===c&&x.b.title!==b.title&&kind(x.b)==='개념');
 const note=el('small','수업에서 문항 사진을 직접 첨부할 수 있습니다.');
 modal(b.title,list,selected.label,page.label,end.label,papers,note).append(
 button('전체 범위',()=>startScope(c,b,0,'전 단원')),
 button('선택 범위로 과외',()=>{
   if([page,end].some(x=>!x.input.checkValidity())||end.input.value&&(!page.input.value||+end.input.value<+page.input.value)){note.textContent='시작 쪽과 마지막 쪽을 확인하세요.';return}
   startScope(c,b,selected.input.selectedIndex,page.input.value?page.input.value+'~'+(end.input.value||page.input.value)+'쪽':'');
 },'primary'),button('관련 과정',()=>{
   const index=selected.input.selectedIndex,unit=selected.input.value;
   const body=block(b.title,el('small',[b.publisher,b.isbn,b.semester].filter(Boolean).join(' · ')),el('p','시작 단원 · '+unit));
   const remaining=names.slice(index);
   for(const weeks of [2,3,4]){
     const a=block(weeks+'주 · '+remaining.length+'개 단계');
     for(let w=0;w<weeks;w++){
       const part=remaining.slice(Math.ceil(w*remaining.length/weeks),Math.ceil((w+1)*remaining.length/weeks));
       a.append(el('p',(w+1)+'주 · '+(part.join(', ')||'복습과 오답 풀이')));
     }
     a.append(button(weeks+'주로 시작',()=>{const x=study(c,b,index);x.weeks=weeks;x.startUnit=index;startScope(c,b,index)}));body.append(a);
   }
   modal('이 교재로 시작하는 과정',body).append(button('기본 계획',()=>preview(c,b)),button('단원 다시 선택',()=>bookScope(c,b,index)));
 }),button('교재 바꾸기',()=>{
   const body=el('div');body.append(el('p','현재 · '+b.title+' / '+selected.input.value),el('small','기존 진도와 쪽수는 그대로 둡니다. 새 교재의 판본과 단원을 확인하세요.'));
   alternatives.slice(0,8).forEach(x=>{
     const index=units(c,x.b).indexOf(selected.input.value);
     if(index<0)return;
     const linked=state.papers.find(p=>p.edition?.key===String(x.b.id||x.b.isbn||x.b.title)&&p.edition.unit===selected.input.value);
     body.append(card(c,x.b,()=>bookScope(c,x.b,index),x.b.title,selected.input.value+' · '+(linked?Object.keys(linked.map).length+'문항':'쪽수 직접 선택')));
   });
   body.prepend(el('p','기존 범위 '+(page.input.value?page.input.value+'~'+(end.input.value||page.input.value)+'쪽':saved?.range||'전 단원')));
   if(!alternatives.length)body.append(el('p','이 과목에서 확인한 다른 개념 교재가 없습니다.'));
   modal('같은 단원 · 쉬운 교재',body).append(button('기존 교재',()=>bookScope(c,b,selected.input.selectedIndex)));
 }));
}
function startScope(c,b,i,range=''){
 if(connected&&state.shareStarts&&(b.id||b.isbn))requestRoom('start',null,{grade:state.grade,subject:c.subject,book:String(b.id||b.isbn)}).catch(()=>{});
 const s=study(c,b,i);s.step=i;s.range=range;s.updated=Date.now();save();
 openLesson([b.title,units(c,b)[i],range].filter(Boolean).join(' · '));
}
function openLesson(label,options={}){
 state.last={label,at:Date.now(),draft:options.draft,question:options.question,crop:options.crop,quiz:options.quiz,paper:options.paper,page:options.page};
 save();ask(label,true,options);
}
function resumeLast(){
 const r=state.last;if(!r)return;
 if(r.paper)return showPaper(r.paper,r.page,r.question,r.crop);
 if(r.quiz)return quizView(r.quiz);
 if(r.thread)return ask(r.label,true,{thread:r.thread});
 ask(r.label,true,{draft:r.draft});
}
function resumeOffer(){
 if(!state.last||sessionStorage.getItem('ssam-resume-hidden'))return;
 sessionStorage.setItem('ssam-resume-hidden','1');
 modal('지난 질문을 이어서 볼까요?',el('p',state.last.label),el('small',new Date(state.last.at).toLocaleString('ko-KR')))
 .append(button('계속하기',resumeLast,'primary'));
}
function graphLesson(slope=2){
 const graph=el('canvas','','graph');graph.width=640;graph.height=360;
 const ctx=graph.getContext('2d');
 ctx.fillStyle='#f5f7ff';ctx.fillRect(0,0,640,360);
 for(let i=0;i<640;i+=40){
   ctx.fillStyle=i===80?'#445':'#e0e3f1';ctx.fillRect(i,0,2,360);
   ctx.fillStyle=i===320?'#445':'#e0e3f1';ctx.fillRect(0,i,640,2);
 }
 ctx.lineWidth=5;ctx.strokeStyle='#5055b1';ctx.beginPath();ctx.moveTo(80,320);ctx.lineTo(600,320-520*slope);ctx.stroke();
 ctx.fillStyle='#152342';ctx.font='24px sans-serif';
 for(const x of [1,2]){
   const y=320-x*40*slope;
   ctx.beginPath();ctx.arc(80+x*40,y,7,0,Math.PI*2);ctx.fill();ctx.fillText('('+x+', '+x*slope+')',98+x*40,y+4);
 }
 const question='x가 1에서 2로 바뀔 때 y는 얼마나 늘까요?';
 const interval=field('살펴볼 구간',['0 → 1','1 → 2','0 → 2'],'1 → 2');
 const problem=el('p',question);
 interval.input.onchange=()=>{problem.textContent='x가 '+interval.input.value.replace(' → ','에서 ')+'로 바뀔 때 y는 얼마나 늘까요?'};
 const choice=field('기울기',['1','2','3'],String(slope));choice.input.onchange=()=>graphLesson(+choice.input.value);
 modal('일차함수 · 두 점 사이의 변화',graph,choice.label,interval.label,problem).append(
 button('그림과 함께 질문',()=>openLesson('일차함수 y = '+slope+'x · x='+interval.input.value,{photo:graph.toDataURL('image/jpeg'),draft:problem.textContent}),'primary'),
 button('직접 풀기',()=>{
 const q=questionFor(0,slope);
 if(interval.input.value!=='1 → 2'){
   q.text='y = '+slope+'x, '+problem.textContent;
   q.answer=String(slope*(interval.input.value==='0 → 2'?2:1));q.id+='-'+interval.input.value;
 }
 quizView(q);
 }));
}
function questionFor(unit=0,n=2){
 const a=n%7+1;
 const data=[
 ['일차함수','y = '+n+'x 에서 x가 1만큼 증가하면 y는 얼마나 늘까요?',n,'x의 계수는 한 칸 이동할 때 생기는 높이 변화예요.'],
 ['좌표 읽기','점 ('+a+', '+n+')의 y좌표는 무엇인가요?',n,'두 번째 숫자를 확인해 보세요.'],
 ['일차식','x = '+a+'일 때 2x + '+n+'의 값은?',2*a+n,'x에 값을 대입한 뒤 곱셈부터 해 보세요.'],
 ['직선의 기울기','두 점 (0, 1), (2, '+(2*n+1)+')을 지나는 직선의 기울기는?',n,'높이의 차이를 가로 이동 거리로 나누세요.']
 ][unit%4];
 return {id:'m-'+unit+'-'+n,subject:'수학',unit,n,label:data[0],text:data[1],answer:String(data[2]),hint:data[3]};
}
function record(q,value){
 const answer=String(value).trim();if(!answer)return false;
 const ok=answer===q.answer;
 state.attempts.push({at:Date.now(),date:dayKey(),q,answer,ok,lesson:q.lesson||''});
 state.last={label:q.label+' · '+q.text,quiz:q,at:Date.now()};save();return ok;
}
function unresolved(){
 const m=new Map();for(const x of state.attempts)m.set(x.q.id,x);
 return [...m.values()].filter(x=>!x.ok);
}
function quizView(q,back){
 const input=field('나의 답',null,''),result=el('p'),prior=state.attempts.filter(x=>x.q.id===q.id);
 const info=el('div');info.append(el('p',q.text),input.label,result);
 if(prior.length)info.append(el('small','처음 답 '+prior[0].answer+' · 최근 답 '+prior.at(-1).answer+' · '+prior.length+'회 시도'));
 if(back)info.prepend(el('p','이전 문제를 이해하려면 먼저 '+q.label+'부터 확인해 보세요.'));
 if(q.unit===1||q.unit===0){
   const g=el('canvas','','graph');g.width=580;g.height=220;const ctx=g.getContext('2d');
   ctx.fillStyle='#f0f3ff';ctx.fillRect(0,0,580,220);ctx.strokeStyle='#5055b1';ctx.lineWidth=4;
   ctx.beginPath();ctx.moveTo(35,12);ctx.lineTo(35,190);ctx.lineTo(550,190);ctx.stroke();
   ctx.beginPath();ctx.moveTo(35,190);ctx.lineTo(310,52);ctx.stroke();
   ctx.fillStyle='#5055b1';ctx.beginPath();ctx.arc(310,52,8,0,Math.PI*2);ctx.fill();
   ctx.font='24px sans-serif';ctx.fillText(q.unit===1?'('+(q.n%7+1)+', '+q.n+')':'y = '+q.n+'x',330,53);
   info.prepend(g);
 }
 const label=q.label+' · '+q.text;
 const act=modal(q.label+' · 일반 연습',info);
 act.append(button('답 확인',()=>{
   if(!input.input.value.trim())return input.input.focus();
   result.textContent=record(q,input.input.value)?'정답이에요. '+q.hint:'다시 생각해 보세요. '+q.hint;
   input.input.select();
 },'primary'),button('기초 보충',()=>quizView(questionFor(q.unit===1?2:1,q.n),q)),
 button('비슷한 새 문제',()=>quizView({...questionFor(q.unit,q.n+1),lesson:q.lesson})),
 button('이 문제로 질문',()=>openLesson(label,{quiz:q,draft:prior.length?'제가 처음 쓴 답은 '+prior[0].answer+'입니다. 힌트를 주세요.':q.text})),
 button('수업 끝내기',summary));
 if(back)act.append(button('원래 문제로',()=>quizView(back)));
}
function summary(){
 const today=state.attempts.filter(x=>x.date===dayKey());
 const body=el('div');
 for(const id of new Set(today.map(x=>x.q.id))){
  const a=today.filter(x=>x.q.id===id);
  body.append(block(a[0].q.text,el('p','처음 '+a[0].answer+' → 마지막 '+a.at(-1).answer),el('small',a.at(-1).ok?a[0].q.hint:'복습 필요')));
 }
 modal('오늘의 수업 요약',el('p',today.length+'회 풀이 · 미해결 '+unresolved().length+'문항'),body)
 .append(button('내 수업에 기록',()=>{state.summary=dayKey();save();go('내 수업')},'primary'));
}
function historyList(){
 const body=el('div');body.append(el('h3','다시 풀 문제'));
 for(const {q,date} of unresolved())body.append(block(q.text,el('small',date+' · 수학 / '+q.label),button('다시 풀기',()=>quizView(q)),button('새 문제',()=>quizView(freshQuestion(q)))));
 if(!unresolved().length)body.append(el('p','남은 오답이 없습니다.'));
 body.append(el('h3','풀이 기록'));
 for(const x of state.attempts.slice().reverse().slice(0,50)){
   const source=state.lessons.find(s=>s.code===x.lesson)?.name||state.missions.find(m=>m.id===x.q.mission)?.title||'일반 연습';
   body.append(button((x.ok?'해결':'재도전')+' · '+x.date+' · '+x.q.subject+' · '+source+' · '+x.q.text,()=>quizView(x.q)));
 }
 body.append(el('h3','최근 대화'));
 for(const h of state.history)body.append(button(new Date(h.at).toLocaleDateString('ko-KR')+' · '+h.context,()=>ask(h.context,true,{thread:h.id})));
 modal('대화와 오답',body).append(button('일차함수 연습',()=>quizView(questionFor())));
}
function period(name){
 const steps=plans[name],a=el('div');
 a.append(el('small','수학 · 쌤 자체 구성 / 일반 연습'));steps.forEach((t,i)=>a.append(el('p',(i+1)+'주 · '+t)));
 modal(name,a).append(button('과정 시작',()=>{
   let s=state.lessons.find(x=>x.name===name&&x.step<steps.length);
   if(!s){s={name,step:0,code:crypto.randomUUID().slice(0,8),start:dayKey()};state.lessons.push(s);save()}
   planDetail(s);
 },'primary'));
}
function planDetail(s){
 const steps=plans[s.name],i=s.step,history=state.attempts.filter(x=>x.lesson===s.code);
 const wrong=unresolved().find(x=>x.lesson===s.code)||unresolved()[0];
 const done=i>=steps.length;
 const unit=wrong?wrong.q.unit:[1,0,2,3][i]||0;
 const q={...questionFor(unit,(wrong?.q.n||1)+i+1),lesson:s.code};
 if(i===0&&s.name==='2주 복습'&&wrong)Object.assign(q,wrong.q,{lesson:s.code});
 const body=block('수업 번호 '+s.code,el('p',s.name+' · '+s.start),el('h3',done?'과정 완료':(i+1)+'주 · '+steps[i]));
 if(done){
   body.append(el('p','처음 답 '+(history[0]?.answer||'')+' · 마지막 답 '+(history.at(-1)?.answer||'')),el('small',history.at(-1)?.q.hint||''));
   modal('과정 결과',body).append(button('남은 오답',historyList),button('다음 과정',()=>period('4주 방학')));return;
 }
 s.active=s.active||q;save();
 body.append(el('p',s.active.text),el('small',wrong?'이전 오답 유형으로 조정했습니다.':'주차 목표에 맞춘 일반 연습입니다.'));
 const a=modal('주간 계획',body);
 a.append(button('문제 풀기',()=>quizView(s.active)),button('학습지 인쇄',()=>window.print()),button('다음 주로',()=>{
   if(!history.some(x=>x.q.id===s.active.id&&x.ok)){body.append(el('p','먼저 이번 문제의 답을 확인해 주세요.'));return}
   s.step++;delete s.active;save();planDetail(s);
 }));
 if(s.name==='3주 내신'){
   const unit=field('시험 범위 단원',null,s.scope||'');
   unit.input.onchange=()=>{s.scope=unit.input.value.trim();save();planDetail(s)};
   body.append(unit.label);
   const all=matchesSchool().filter(x=>x.subject==='수학');
   const overlap=all.filter(x=>s.scope&&x.unit&&clean(s.scope).includes(clean(x.unit)));
   body.append(el('small','시험 범위 일치 '+overlap.length+'건 · 등록한 단원 기준'));
   for(const x of [...overlap,...all.filter(x=>!overlap.includes(x))]){
      body.append(button((overlap.includes(x)?'우선 · ':'')+x.title+' · '+(x.unit||'단원 미지정'),()=>showPaper(x.id)));
   }
   a.append(button('학교 시험지 확인',()=>go('학교족보')));
 }
}
function lookupLesson(){
 const f=field('학습지 수업 번호',null,''),note=el('small');
 modal('인쇄 자료에서 찾기',f.label,note).append(button('찾기',()=>{
  const s=state.lessons.find(x=>x.code===f.input.value.trim());if(s)planDetail(s);else note.textContent='이 기기에 해당 수업이 없습니다.';
 }));
}
function weekly(){
 const f=field('앱에서 알려줄 시간',null,state.reminder||'18:00');f.input.type='time';
 const a=modal('이번 주 계획',el('p',dayKey()+' ~ '+datePlus(6)),...state.lessons.map(x=>button(x.name+' · '+(plans[x.name][x.step]||'완료'),()=>planDetail(x))),
 ...state.saved.map(x=>button(x.book+' · '+(units(currentBook(x).c,currentBook(x).b)[x.step]||'완료'),()=>continueBook(x))),f.label,el('small','앱이 열려 있을 때만 표시합니다. 이미 완료한 수업은 제외합니다.'));
 a.append(button('알림 켜기',()=>{state.reminder=f.input.value;save();sheet.close();checkTime()}),button('알림 끄기',()=>{delete state.reminder;save();sheet.close()}));
}
function checkTime(){
 if(!state.reminder||document.hidden||sheet.open||lesson.open||state.notified===dayKey()||new Date().toTimeString().slice(0,5)<state.reminder)return;
 const pending=state.saved.find(x=>x.step<currentBook(x).c.plan.length);
 const week=state.lessons.find(x=>x.step<plans[x.name].length);
 if(!pending&&!week)return;
 state.notified=dayKey();save();
 const {c,b}=pending?currentBook(pending):{};
 modal('이어서 공부할 시간이에요',pending?cover(c,b):el('span'),el('p',pending?.book||week.name),el('small',pending?units(c,b)[pending.step]:plans[week.name][week.step]))
 .append(button('남은 수업 열기',()=>pending?continueBook(pending):planDetail(week)),button('주간 계획',weekly));
}
setInterval(checkTime,30000);
function continueBook(item){
 const {c,b}=currentBook(item);openLesson([item.book,units(c,b)[item.step]||c.title,item.range].filter(Boolean).join(' · '));
}
function personal(){
 if(view==='함께')return groupsView();
 if(view==='용돈미션')return missionsView();
 main.append(strip(button('주간 계획',weekly),button('대화·오답',historyList),button('수업 요약',summary),button('인쇄 자료 찾기',lookupLesson)));
 for(const s of state.lessons)main.append(button(s.name+' · '+(plans[s.name][s.step]||'완료'),()=>planDetail(s)));
 for(const item of state.saved){
   const {c,b}=currentBook(item),a=block(item.book),p=c.plan[item.step],bar=el('progress');
   bar.max=c.plan.length;bar.value=item.step;
   if(item.weeks)a.append(el('small',item.weeks+'주 과정 · '+units(c,b)[item.startUnit]+'부터'));
   a.append(cover(c,b),el('p',p?.title||'전 단계 완료'),el('small',Math.max(0,c.plan.length-item.step)+'단계 남음 · '+(item.updated?new Date(item.updated).toLocaleDateString('ko-KR'):'시작 전')),bar,
     actions(button(p?'이어하기':'복습',()=>{item.updated=Date.now();save();continueBook(item)},'primary'),
     button(p?'이 단계 완료':'처음부터',()=>{item.step=p?item.step+1:0;item.range='';save();render()}),
     button('미션 만들기',()=>mission(item.book)),button('삭제',()=>{state.saved=state.saved.filter(x=>x!==item);save();render()})));
   main.append(a);
 }
 if(state.last)main.append(button('마지막 질문 · '+state.last.label,resumeLast));
 if(!state.saved.length&&!state.lessons.length)main.append(button('교재를 골라 수업을 담아보세요',()=>go('문제집')));
 for(const g of state.groups)if(g.enrolled){
   const c=libraryBooks().find(({b})=>b.title===g.title)?.c||courses.find(c=>c.title===g.title);
   const steps=c?.plan.map(p=>p.title)||['교재와 목표 확인','개념 학습','문제 풀이','복습'];
   const i=g.step||0;
   const week=Math.max(0,Math.floor((Date.parse(dayKey())-Date.parse(g.start))/604800000));
   const box=block('공동 수강 · '+g.title,el('p',g.start+' 시작 · 공동 목표 '+(dayKey()<g.start?'시작 예정':steps[week]||'과정 마무리')),
      el('small','나의 진도 '+i+' / '+steps.length+' · 대화와 답안은 다른 참여자에게 공유되지 않습니다.'));
   steps.forEach((t,j)=>box.append(el('p',(j+1)+'주 · '+t+(j<i?' ✓':''))));
   box.append(button('개인 과외 열기',()=>openLesson(g.title+' · '+(steps[i]||'복습'))));
   if(i<steps.length)box.append(button('내 단계 완료',()=>{g.step=i+1;save();render()}));
   main.append(box);
 }
}

function freshQuestion(q){
 let n=q.n+1;
 while(state.attempts.some(x=>x.q.id==='m-'+q.unit+'-'+n))n++;
 return questionFor(q.unit,n);
}
function unitMap(c,only){
 const rows=libraryBooks().filter(x=>x.c===c);
 const list=el('div');
 c.plan.forEach((p,i)=>{
   if(only!==undefined&&i!==only)return;
   const completed=rows.filter(({b})=>state.saved.some(x=>x.book===b.title&&x.step>i)).length;
   const done=completed===rows.length;
   const papers=matchesSchool().filter(x=>x.subject===c.subject&&x.unit===p.title);
   const a=block((done?'완료 · ':'학습 전 · ')+p.title,el('small',p.period+' · '+p.content+' · 완료 교재 '+completed+'권'));
   a.append(button('관련 자료 '+(rows.length+papers.length)+'건',()=>{
      modal(p.title,...papers.map(x=>button(x.title,()=>showPaper(x.id))),...rows.slice(0,20).map(({b})=>card(c,b,()=>bookScope(c,b,i),b.title,p.title+' · '+(b.isbn||'판본 확인 필요'))));
   }));list.append(a);
 });
 modal(state.grade+' '+c.subject+' · 쌤 단원 지도',list);
}
