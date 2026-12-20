// Learning hub: every teacher selection identifies exactly one course. Student notes never enter guardian reports.
window.SSAMHub=(()=>{
'use strict'
const L=SSAMLearning,E=esc,root=$('myclass'),notice=$('learn-home')
const labels={today:'오늘의 수업',teachers:'내 쌤들',plan:'학습 계획',records:'학습 기록',review:'오답 및 복습',notes:'대화 및 메모',reports:'부모 일일 보고'}
const subjects=['수학','영어','국어','과학','사회','정보']
const phases={new:'시작 전',waiting:'답변 대기',done:'완료'}
const dateText=s=>Number(s.slice(5,7))+'월 '+Number(s.slice(8))+'일'
const mark=t=>t.status==='done'?'완료':t.review?'복습 필요':phases[t.status]
let g=0,view,id,ctx,filter='전체'
const href=(v,n='')=>L.route(g,v,n)
const link=(v,name,n='',cls='')=>'<a class="lh-link '+cls+'" href="'+href(v,n)+'">'+E(name)+'</a>'
const action=(a,name,n='',cls='')=>'<button class="lh-link '+cls+'" data-lh="'+a+'" data-k="'+E(n)+'">'+E(name)+'</button>'
const card=s=>'<article class="lh-card">'+s+'</article>'
const sub=s=>'<p class="lh-muted">'+E(s)+'</p>'
const line=(a,b)=>'<div class="lh-line"><strong>'+E(a)+'</strong><span>'+E(b)+'</span></div>'
const badge=t=>'<span class="lh-badge '+(t.status==='done'?'ok':t.review?'review':'')+'">'+mark(t)+'</span>'
const avatar=c=>'<span aria-hidden="true" class="lh-icon tone'+Math.max(0,subjects.indexOf(c.subject))+'"><svg viewBox="0 0 48 48"><path fill="currentColor" d="M5 23C2 9 13 6 21 9C32 0 44 7 42 19C51 30 41 43 30 41C19 49 9 41 10 36C3 35 0 28 5 23Z"/><path stroke="white" stroke-width="3" stroke-linecap="round" d="M17 21v3m12-3v3m-9 6q3 3 6 0" fill="none"/><circle cx="39" cy="9" r="6" fill="#c5ec79"/></svg></span>'
const who=(c,info)=>'<a class="lh-who" href="'+href('teacher',c.id)+'">'+avatar(c)+'<span><b>'+E(c.teacher)+'쌤</b> · '+E(c.subject)+'<small>'+E(info||c.title)+'</small></span></a>'
const empty=(title,description)=>card('<h3>'+E(title)+'</h3>'+sub(description))
const buttons=a=>'<div class="lh-actions">'+a+'</div>'
const records=h=>Object.values(h.tasks).sort((a,b)=>b.date.localeCompare(a.date)||(b.at||0)-(a.at||0))
function sync(){
 const cat=window.SSAMCourseCatalog
 if(!cat)return
 // A room may be the first place the student joins a catalog course.
 const bank=L.catalog()
 for(const i of L.rooms()){
  const c=bank[i]
  if(c?.ref?.startsWith('cat-'))cat.ensureMine(c.ref.slice(4),c.bookId)
 }
 const mine=cat.myCourses().map(c=>({ref:'cat-'+c.id,title:c.title,book:c.book,subject:c.subject,goal:c.focus||c.title,units:cat.dailyPlan(c.id)}))
 for(const t of records(L.get(0)).filter(t=>t.status==='done'&&t.unit)){
  const c=L.catalog()[t.id],v=mine.find(x=>x.ref===c?.ref),u=v?.units.find(x=>x.id===t.unit)
  if(u&&!u.done){u.done=true;cat.updateDay(c.ref.slice(4),u.id,u)}
 }
 L.syncCatalog(mine.concat(enrolled().map(i=>({ref:'home-'+i,title:data[i][2],subject:data[i][0],book:bookRef(i).b.title,goal:data[i][2]}))))
}
function days(ctx){
 const {date,h}=ctx
 const target=view==='plan'&&validDay(id)?id:date
 const monday=L.shift(target,-L.weekDay(target))
 return '<div class="lh-days">'+[...'월화수목금토일'].map((s,i)=>{
  const d=L.shift(monday,i),list=Object.values(h.tasks).filter(t=>t.date===d)
  return '<a href="'+href('plan',d)+'" class="'+(d===(view==='plan'&&id?id:date)?'on':'')+'"><span>'+s+'</span><b>'+Number(d.slice(8))+'</b><i>'+(list.length&&L.doneCount(list)===list.length?'✓':list.length?'•':'')+'</i></a>'
 }).join('')+'</div>'
}
function taskCard(t){
 const done=t.status==='done',info=t.quantity? (t.n&&!done?t.n+' / ':'')+t.quantity:''
 return card('<div class="lh-line">'+who(t)+badge(t)+'</div><p class="lh-speech">'+E(t.pending||t.feedback||t.request)+'</p>'+
 sub((t.task?'약속 연계 · ':'')+t.goal+(info?' · '+info:''))+
 buttons(done?link('result','수업 결과 보기',t.uid,'pale'):action('start',t.status==='waiting'?'이어서 답하기':t.teacher+'쌤과 수업하기',t.uid,'solid')))
}
function today(){
 const {h,rows,date,m,ids}=ctx,done=L.doneCount(rows)
 const ordered=[...rows].sort((a,b)=>['waiting','new','done'].indexOf(a.status)-['waiting','new','done'].indexOf(b.status))
 const late=m?.phase==='active'?Week.roll(m).filter(t=>t.due<m.day&&!t.done):[]
 return '<section class="lh-summary"><div class="lh-line"><div><small>'+dateText(date)+' · '+ '월화수목금토일'[L.weekDay(date)]+'요일</small><h2>오늘의 수업</h2></div><strong>'+(rows.length?done+' / '+rows.length+' 완료':'목표 없음')+'</strong></div>'+
 '<div class="lh-track"><i style="width:'+100*done/(rows.length||1)+'%"></i></div>'+days(ctx)+'</section>'+
 (late.length?card(line('보충할 목표',late.length+'개')+link('plan','보충 일정 정하기')):'')+
 (rows.length?'<div class="lh-title"><h2>쌤의 메시지</h2>'+link('teachers','내 쌤들 ›')+'</div>'+ordered.map(taskCard).join(''):ids.length?empty('오늘 예정된 목표가 없어요','쉬는 날이거나 수업이 일시정지된 상태예요.')+link('plan','학습 계획 보기'):empty('어떤 쌤과 시작할까요?','쌤을 선택하면 오늘의 목표와 수업을 한곳에서 볼 수 있어요.')+picker())+
 (m?.phase==='active'?card(line('용돈미션 · 이번 주',L.daysDone(m)+'일 달성')+'<a class="lh-link" href="'+mission('missions')+'">용돈 약속 보기 ›</a>'):'')
}
function picker(){
 return '<div class="lh-pick">'+ctx.bank.slice(0,6).filter(c=>!ctx.ids.includes(c.id)).map(c=>'<div class="lh-line">'+who(c)+action('add','선택',c.id,'pale')+'</div>').join('')+'</div>'+(g?'':'<button class="lh-link" data-sc-action="all">전체 쌤 찾기 ›</button>')
}
function teacher(){
 const {bank,ids,h,rows}=ctx,c=bank[+id]
 if(!c)return teachers()
 if(!ids.includes(c.id))return card(who(c)+line('교재',c.book||'선택 가능')+sub(c.goal)+sub(c.question)+buttons(action('add','이 쌤과 공부하기',c.id,'solid')+(g?'':'<a class="lh-link" href="./weekly/?join='+c.id+'#together">함께 수강하기</a>')))
 const ts=records(h).filter(t=>t.id===c.id),last=ts.find(t=>t.feedback)
 const pref=L.preferences(h,c.id)
 return courseCard(c,true)+
  rows.filter(t=>t.id===c.id).map(taskCard).join('')+
  card('<h3>쌤의 수업 방식</h3>'+sub(pref.style||'한 번에 한 질문')+
  '<h3>쌤이 파악한 실력</h3>'+sub(last?.level||'답변을 바탕으로 확인 중이에요.')+
  (last?.weakness?line('보완할 부분',last.weakness):'')+
  '<h3>쌤이 기억하는 내용</h3>'+sub(last?.feedback||'첫 수업을 마치면 확인한 내용을 여기에 남겨요.')+
  line('복습이 필요한 목표',ts.filter(t=>t.review).length+'개')+line('최근 수업 완료',L.doneCount(ts)+'건')+
  '<h3>다음 계획</h3>'+sub(last?.next||'오늘의 수업 결과에 따라 정해져요.')+
  buttons(link('notes','대화 및 메모',c.id)+link('records','최근 결과',c.id)))+
 (c.units?.length?card('<details><summary>전체 수업 계획 · '+c.units.length+'일</summary>'+c.units.map(u=>line(dateText(u.date)+(u.done?' ✓':''),u.topic)).join('')+'</details>'):'')+
 card('<h3>수업 방식과 학습량</h3>'+select('style',['한 번에 한 질문','그림과 예시 중심','개념부터 천천히','응용문제 중심'],pref.style)+select('load',['기본','가볍게','집중'],pref.load)+sub('학습량은 새로 정하는 목표부터 반영해요.')+action('prefs','설정 저장',c.id,'solid'))
}
const select=(key,opts,value)=>'<select id="lh-'+key+'" aria-label="'+(key==='style'?'수업 방식':'학습량')+'">'+opts.map(v=>'<option '+(v===value?'selected':'')+'>'+v+'</option>').join('')+'</select>'
function stateOf(c){
 if(ctx.h.paused.includes(c.id))return '일시정지'
 if(c.units?.length&&c.units.every(u=>u.done))return '완료'
 return records(ctx.h).some(t=>t.id===c.id&&t.status!=='new')?'진행 중':'시작 전'
}
function teachers(){
 const rooms=L.rooms()
 const items=ctx.ids.map(i=>ctx.bank[i]).filter(c=>c&&(filter==='전체'||(filter==='함께'?!g&&rooms.includes(c.id):stateOf(c)===filter)))
 return '<div class="cat-tabs">'+['전체','진행 중','시작 전','일시정지','완료','함께'].map(s=>'<button data-lh="filter" data-k="'+s+'" aria-pressed="'+(s===filter)+'">'+s+'</button>').join('')+'</div>'+
 (items.map(c=>courseCard(c)).join('')||sub('해당하는 쌤이 없어요.'))+'<h2>쌤 추가하기</h2>'+picker()
}
function courseCard(c,detail=false){
 const {h,m,rows}=ctx
 const paired=!g&&L.rooms().includes(c.id),paused=h.paused.includes(c.id),bound=m?.plan.ids.includes(c.id)&&['pending','warm','active','paused'].includes(m.phase)
 const t=rows.find(t=>t.id===c.id),history=records(h).filter(r=>r.id===c.id)
 if(!detail)return card(who(c)+sub([stateOf(c),paired?'함께 수강':'',bound?'용돈 약속 연계':''].filter(Boolean).join(' · '))+sub(t?.pending||t?.feedback||t?.request||'다음 수업 준비 중')+link('teacher','수업 상세 보기 ›',c.id))
 return card(who(c)+sub([paired?'함께 수강':'개인 수강',paused?'일시정지':bound?'용돈 약속 연계':'',t?.book||c.book].filter(Boolean).join(' · '))+
 line('학습 이력',L.doneCount(history)+'회 완료')+(c.units?line('과정 진도',c.units.filter(u=>u.done).length+' / '+c.units.length+'일'):'')+
 buttons(link('plan','학습 계획')+(bound?'':action('pause',paused?'재개':'일시정지',c.id))+
 (g?'':'<a class="lh-link" href="./weekly/?join='+c.id+'#together">'+(paired?'공부방 보기':'함께 수강하기')+'</a>')+
 (c.ref?.startsWith('cat-')?action('detail','교재·단원',c.ref.slice(4)):'')))
}
const mission=v=>'./weekly/#'+(g?'demo'+g+'/':'')+v
function validDay(s){return /^\d{4}-\d\d-\d\d$/.test(s)&&Number.isFinite(Date.parse(s))&&L.shift(s,0)===s}
function plan(){
 const {h,date,ids,m,bank}=ctx
 const d=validDay(id)?id:date
 const approved=m?.phase==='active'&&d>=m.week&&d<=L.shift(m.week,6),tasks=approved?Week.roll(m):[]
 const late=tasks.filter(t=>t.due<m.day&&!t.done)
 return buttons(link('plan','‹ 지난주',L.shift(d,-7))+link('plan','오늘',date)+link('plan','다음 주 ›',L.shift(d,7)))+days(ctx)+line(dateText(d),'하루 단위 목표')+
 (late.length?card(line('지난 과제',late.length+'개')+action('catchup','남은 날에 보충 배치','','pale')):'')+
 (approved?card('<h3>약속에 연결된 학습</h3>'+sub('확정된 목표는 분량을 유지하며 남은 날로 옮길 수 있어요.')+
 tasks.filter(t=>L.shift(m.week,t.due)===d).map(t=>line(bank[t.id].title,t.done?'완료':t.qty+t.unit)).join('')+
 (d>=date&&tasks.some(t=>!t.done&&L.shift(m.week,t.due)===d)?buttons(action('move','다른 날에 보충',d)+action('skip','일정 제외 요청',d)):'')+
 (m.issues.some(a=>!a.answer)?sub('보호자의 확인을 기다리고 있어요.'):'')+action('missing','누락 기록 확인 요청')):'')+
 ids.filter(i=>!approved||!m.plan.ids.includes(i)).map(i=>{
 const c=bank[i],p=L.proposal(h,c,d),t=h.tasks[d+'_'+i]
 if(d<date||t&&t.status!=='new')return card(who(c)+sub(t?.goal||'기록 없음')+(t?badge(t):''))
 return card(who(c)+'<label>학습 목표<input maxlength="110" value="'+E(p.goal)+'"></label>'+select('load'+i,['기본','가볍게','집중','시험 대비','취약점 보완'],p.load)+buttons(action('plan','목표 저장',i,'pale')+action('rest',p.rest?'휴식 취소':'하루 쉬기',i))+(p.rest?sub('휴식으로 지정했어요.'):''))
 }).join('')+(!ids.length?link('teachers','쌤 먼저 선택하기'):'')+sub('다음 날의 목표는 해당 날짜를 선택해 변경하세요. 이미 시작한 목표에는 추가하지 않아요.')
}
function result(){
 const t=ctx.h.tasks[id]
 if(!t)return historyList()
 return card(who(t)+line(dateText(t.date),mark(t))+'<h3>학습 목표</h3>'+sub(t.goal)+'<h3>쌤의 의견</h3>'+sub(t.feedback||t.pending||t.request)+
 '<h3>다음 학습</h3>'+sub(t.next||t.pending||'다음 수업 후 안내해요.')+
 buttons(t.status==='done'||t.date!==ctx.date?action('extra','자유 복습',id,'solid'):action('start','수업 이어가기',id,'solid'))+
 link('notes','쌤과의 대화 및 메모',t.id))+link('today','오늘의 수업으로 돌아가기')
}
function historyList(review=false){
 const {h,date,bank}=ctx
 const list=records(h).filter(t=>(id===''||t.id===+id)&&(!review||t.review||t.wasReview))
 const week=list.filter(t=>t.date>=L.shift(date,-L.weekDay(date))&&t.date<=date)
 return (review?'':card(line('이번 주 완료한 목표',L.doneCount(week)+' / '+week.length)+link('reports','부모 일일 보고 ›')))+
 (list.map(t=>card(line(dateText(t.date)+' · '+t.teacher+'쌤 · '+t.title,mark(t))+sub(t.goal)+sub(t.feedback||t.request)+link('result',review?'복습 열기':'상세 보기',t.uid))).join('')||empty(review?'남은 복습이 없어요':'아직 기록이 없어요','쌤과 공부한 뒤 다시 확인해 주세요.'))
}
function notes(){
 const {h,bank,ids}=ctx,tid=id!==''?+id:ids[0],c=bank[tid]
 const logs=L.read('ssam-learning-events-v1',[]).filter(x=>x.lessonGroup===g&&(x.courseId??h.tasks[x.uid]?.id)===tid)
 const unassigned=h.notes.filter(n=>n.courseId==null)
 const note=n=>card(sub(n.date+' · '+n.teacher+'쌤')+'<p>'+E(n.text)+'</p>'+action('delete','메모 삭제',n.id))
 return buttons(ids.map(i=>link('notes',bank[i].teacher+'쌤 · '+bank[i].title,i,i===tid?'pale':'')).join(''))+
 (c?card('<h3>'+E(c.title)+' · 개인 메모</h3><textarea id="lh-note" aria-label="개인 메모" maxlength="1000" placeholder="다음 수업에서 물어볼 내용"></textarea>'+sub('개인 메모와 대화 원문은 부모 보고에 포함되지 않아요.')+action('note','메모 저장',tid,'solid')):'')+
 h.notes.filter(n=>n.courseId===tid).map(note).join('')+
 (unassigned.length?'<details><summary>이전 메모 · 수업 미지정</summary>'+unassigned.map(note).join('')+'</details>':'')+
 '<h2>수업별 대화</h2>'+logs.filter((v,i)=>logs.findIndex(a=>a.threadId===v.threadId)===i).map(v=>card(line(v.title,dateLabel(v.at))+sub(v.question.slice(0,90))+(h.tasks[v.uid]?.thread===v.threadId?link('result','이 수업 보기',v.uid):'')+action('thread','대화 열기',v.threadId))).join('')+
 (g?'':'<a class="lh-link" href="#my-dialogues">전체 대화 보기 ›</a>')
}
function reports(){
 return sub('날짜별로 한 건씩 갱신합니다. 이 기기에서 보는 요약으로, 외부 발송은 하지 않아요.')+
 (Object.values(ctx.h.reports).sort((a,b)=>b.date.localeCompare(a.date)).map(r=>card(line(r.date,r.completed+' / '+r.count+' 완료')+r.grouped.map(z=>line(z.subject,z.remark)).join('')+line('어제 목표',r.yesterday||'기록 없음')+line('다음 학습',r.nextStudy||'준비 중')+line('이번 주 달성',r.days+'일')+line('약속한 용돈',r.amount.toLocaleString()+'원'))).join('')||empty('아직 일일 보고가 없어요','오늘의 목표를 정하면 요약이 표시돼요.'))
}
function render(){
 if(!location.hash.startsWith('#learning'))return
 const a=location.hash.split('/')
 g=/^(?:[1-9]|1\d|2[0-5])$/.test(a[1])?+a[1]:0
 view=a[2]==='courses'?'teachers':a[2]||'today';id=a[3]||''
 if(!g)sync()
 ctx=L.prepare(g);L.report(g,ctx)
 document.body.classList.remove('sectionview','nav-away','down')
 document.body.classList.add('myview','store-view')
 $('section-view').hidden=true;root.hidden=false;root.classList.add('learning-center')
 document.querySelector('nav').inert=false
 document.querySelectorAll('nav [data-nav]').forEach(b=>b.dataset.nav==='my-class'?b.setAttribute('aria-current','page'):b.removeAttribute('aria-current'))
 const pages={today,teachers,teacher,plan,records:historyList,notes,result,review:()=>historyList(true),reports}
 const back=view==='teacher'?'teachers':['result','review','reports','notes'].includes(view)?'records':'today'
 const current=view==='teacher'?'teachers':['result','review','reports','notes'].includes(view)?'records':view
 root.innerHTML='<div class="lh-head">'+(view==='today'?'<h1>나의 수업</h1>':link(back,'‹','','back')+'<h1>'+E(labels[view]||({teacher:'쌤 상세',result:'수업 기록'})[view]||'나의 수업')+'</h1>')+'<button data-nav-menu aria-label="전체 메뉴">☰</button></div>'+
 (g?'<div class="lh-demo">체험 예시 '+g+' · 실제 기록과 분리됨 '+'<a href="#learning">나의 수업으로</a></div>':'')+
 '<div class="lh-tabs">'+Object.entries(labels).slice(0,4).map(([k,s])=>link(k,s,'',k===current?'active':'')).join('')+'</div>'+
 (Object.hasOwn(pages,view)?pages[view]:today)()+
 '<div class="lh-more">'+Object.entries(labels).slice(4).map(([k,s])=>link(k,s+' ›')).join('')+'</div><div id="lh-live" role="status"></div>'
}
function home(){
 if(currentMobileRoute()!=='home')return
 sync()
 const state=L.prepare(0),{rows,m}=state
 L.report(0,state)
 const t=rows.find(t=>t.status==='waiting')||rows.find(t=>t.status!=='done')||rows[0]
 notice.hidden=false
 const target=t&&(t.status==='done'?L.route(0,'result',t.uid):L.resume(0,t))
 const checkpoint=t&&[t.book||t.material?.title,t.unitId||t.unit,t.questionId&&'문항 '+t.questionId,t.page&&t.page+'쪽',t.thread&&'마지막 질문 복원'].filter(Boolean).join(' · ')
 notice.innerHTML=t?'<a class="lh-resume" href="'+E(target)+'">'+avatar(t)+'<span><b>'+E(t.teacher)+'쌤 · 오늘 '+L.doneCount(rows)+'/'+rows.length+'</b><small>'+E(t.pending||t.feedback||t.request)+'</small>'+(checkpoint?'<small>'+E(checkpoint)+'</small>':'')+'</span>›</a>':''
 if(!t)notice.innerHTML='<a href="'+(state.ids.length?'#learning/0/plan':'#academies')+'">'+avatar({subject:'수학'})+'<span><b>'+(state.ids.length?'다음 수업 확인하기':'첫 쌤을 선택해 보세요')+'</b><small>'+(state.ids.length?'학습 계획에서 다음 목표를 확인해요.':'과목과 공부 목표에 맞는 쌤을 찾아요.')+'</small></span>›</a>'
 if(t)notice.innerHTML+='<a href="#learning"><span>'+E(t.title)+'</span><b>나의 수업 ›</b></a>'
 if(m&&m.phase!=='new'){
  const pending=m.phase==='pending',amount=Week.total(pending?m.people:Week.approved(m))
  notice.innerHTML+='<a href="./weekly/#missions">'+(pending?'승인 대기 중인 용돈':'이번 주 용돈 약속')+' · '+amount.toLocaleString()+'원　›</a>'
 }
}
function showNote(s){const el=$('lh-live');if(el){el.innerText=s;setTimeout(()=>el.innerText='',2500)}}
function interact(e){
 const b=e.target.closest('[data-lh]');if(!b)return
 const a=b.dataset.lh,k=b.dataset.k,i=+k,v=b.closest('article'),h=L.get(g),m=L.weekly(g)
 const {bank,date}=ctx,c=bank[i],task=h.tasks[k]
 let next='',feedback='저장했어요.'
 if(a==='start'||a==='extra'){
  if(!task)return render()
  location.assign(L.start(g,task,a==='extra'));return
 }
 if(a==='filter'){filter=k;return render()}
 if(a==='detail')return window.SSAMCourseCatalog.openById(k,true)
 if(a==='thread'){
  const log=L.read('ssam-learning-events-v1',[]).find(v=>v.lessonGroup===g&&v.threadId===k)
  const r=h.tasks[log?.uid]
  if(r&&r.id===+(id||ctx.ids[0]))return location.assign(L.start(g,r,log.optional||r.thread!==k||r.date!==date||r.status==='done',r.material,k))
  return location.assign('../../intelligent-ui/?ssam=1&thread='+encodeURIComponent(k))
 }
 if(a==='add'){if(!h.chosen.includes(i))h.chosen.push(i);next=href('teacher',i)}
 if(a==='pause'){
  if(m?.plan.ids.includes(i)&&['pending','warm','active','paused'].includes(m.phase))return render()
  h.paused=h.paused.includes(i)?h.paused.filter(n=>n!==i):[...h.paused,i]
 }
 if(a==='prefs')h.teachers[c.id]={style:$('lh-style').value,load:$('lh-load').value}
 if(a==='note'){
  const value=$('lh-note').value.trim();if(!value)return showNote('메모를 입력해 주세요.')
  h.notes.unshift({id:crypto.randomUUID(),text:value,date,teacher:c.teacher,courseId:c.id})
 }
 if(a==='delete')h.notes=h.notes.filter(n=>n.id!==k)
 if(a==='plan'||a==='rest'){
  const d=validDay(id)?id:date,uid=d+'_'+i
  if(h.tasks[uid]&&h.tasks[uid].status!=='new')return render()
  const goal=v.querySelector('input').value.trim()
  if(!goal)return showNote('목표를 입력해 주세요.')
  h.plans[uid]={...h.plans[uid],goal,load:v.querySelector('select').value,rest:a==='rest'&&!h.plans[uid]?.rest}
  delete h.tasks[uid]
 }
 if(['move','catchup','skip','missing'].includes(a)){
  if(!m||m.phase!=='active')return render()
  const day=k?L.weekDay(k):m.day
  if(a==='move'||a==='catchup'){
   const old=Week.roll(m),msg=Week.move(m,day,a==='catchup')
   if(msg)return showNote(msg)
   for(const t of old){
    const row=Object.values(h.tasks).find(x=>x.week===m.week&&x.task===t.key)
    if(row&&m.moves[t.key]!=null)row.date=L.shift(m.week,m.moves[t.key])
   }
   feedback='보충 일정을 반영했어요.'
  }else{
   if(a==='missing'){location.assign(mission('promise'));return}
   if(m.issues.some(x=>x.day===day&&!x.answer))return showNote('이미 확인 중이에요.')
   m.issues.push({type:'skip',day,msg:'해당 날짜를 약속에서 제외해 주세요.'});feedback='보호자 확인을 요청했어요.'
  }
  if(!L.put(L.missionKey(g),m))return
 }
 if(!L.save(g,h))return
 if(!g)window.dispatchEvent(new Event('ssam:goals-changed'))
 if(next&&location.hash!==next)location.hash=next
 else{render();showNote(feedback)}
}
root.addEventListener('click',interact)
// A direct tap in a selected class resumes that lesson. Elsewhere the tutor stays open for free questions.
document.querySelector('nav a.tutor').addEventListener('click',e=>{
 if(currentMobileRoute()!=='learning'||view!=='teacher'||e.ctrlKey||e.metaKey||e.shiftKey)return
 const row=L.prepare(g).rows.find(r=>r.id===+id&&r.status!=='done')
 if(!row)return
 e.preventDefault()
 location.assign(L.start(g,row))
})
function refresh(){if(currentMobileRoute()==='learning')render();else home()}
let lastDay=L.day()
function rollover(){
 const current=L.day()
 if(current!==lastDay&&!document.hidden){lastDay=current;refresh()}
}
setInterval(rollover,60000)
addEventListener('hashchange',()=>{if(currentMobileRoute()==='home')home()})
addEventListener('pageshow',refresh)
addEventListener('storage',e=>{if(/^ssam-(mission-v4|hub-v1|week-2|learning-events)/.test(e.key))refresh()})
addEventListener('ssam:storage-error',()=>showNote('저장 공간을 확인해 주세요.'))
document.addEventListener('visibilitychange',rollover)
refresh()
return {render,home,sync}
})()
