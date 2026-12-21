// Shared by the home, learning hub, weekly agreement and tutor.
window.SSAMLearning=(()=>{
'use strict'
const courses=[
 ['대수','수리','수열 기출 집중 분석',4,50000,'등촌고','기출문제집'],
 ['영어','리듬','빈칸 추론과 문장 삽입',3,40000,'전국','수능특강'],
 ['문학','글빛','현대시 표현법과 감상',2,30000,'등촌고','교과서'],
 ['대수','수리','삼각함수의 그래프와 주기',3,50000,'등촌고','교과서'],
 ['물리학','탐구','행성의 운동',4,35000,'전국','기출문제집'],
 ['정보','코딩','파이썬 알고리즘',2,45000,'전국','교과서']
]
const key=g=>'ssam-hub-v1-'+g, missionKey=g=>'ssam-mission-v4-'+g
const read=(k,def)=>{try{return JSON.parse(localStorage.getItem(k))??def}catch{return def}}
function put(k,v){
 try{localStorage.setItem(k,JSON.stringify(v));return true}
 catch{window.dispatchEvent(new Event('ssam:storage-error'));return false}
}
const day=()=>new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Seoul'}).format(new Date())
const shift=(d,n)=>new Date(Date.parse(d)+n*86400000).toISOString().slice(0,10)
const weekDay=d=>(new Date(d).getUTCDay()+6)%7
const names=['수리','리듬','글빛','수리','탐구','코딩']
const subjects=['수학','영어','국어','수학','과학','정보']
const goals=['수열의 규칙을 찾고 근거 설명하기','문장 사이의 연결 단서로 빈칸 추론하기','시의 표현법과 그 효과 설명하기','그래프에서 기본 주기 찾기','행성의 공전 주기와 궤도의 관계 설명하기','반복문의 실행 순서 설명하기']
const questions=['등차수열과 등비수열은 어떤 점이 다를까요?','빈칸 앞뒤 문장은 어떤 관계일까요?','가장 눈에 띄는 시어는 무엇인가요?','그래프가 같은 모양으로 반복되는 간격을 찾아볼까요?','궤도가 더 큰 행성은 공전 주기가 어떻게 달라질까요?','반복문은 어떤 순서로 실행될까요?']
const registry='ssam-linked-courses-v1'
const linked=()=>read(registry,[])
function catalog(){
 return [...courses.map((c,id)=>({id,subject:subjects[id],teacher:names[id],title:c[2],book:c[6],goal:goals[id],question:questions[id]})),...linked()]
}
// IDs are append-only. Reserving a course for room creation does not enroll the student.
function reserve(x){
 const r=linked(),found=r.find(v=>v.ref===x.ref)
 if(found)return found.id
 const i=subjects.indexOf(x.subject),id=6+r.length
 r.push({...x,id,enrolled:false,teacher:i<0?x.subject:names[i],question:x.goal+'부터 함께 살펴볼까요?'})
 return put(registry,r)?id:null
}
function preferences(h,id){
 const c=catalog()[id]
 return h.teachers[id]||h.teachers[c?.teacher]||{}
}
function syncCatalog(list){
 const r=linked()
 r.forEach(x=>x.enrolled=false)
 for(const x of list){
  let c=r.find(v=>v.ref===x.ref)
  if(!c){c={id:6+r.length};r.push(c)}
  const i=subjects.indexOf(x.subject)
  Object.assign(c,x,{enrolled:true,teacher:i<0?x.subject:names[i],question:x.goal+'에서 기억나는 내용을 먼저 이야기해 볼까요?'})
 }
 if(JSON.stringify(r)!==JSON.stringify(linked()))put(registry,r)
}
const safe=s=>String(s).replace(/[&<>"']/g,c=>'&#'+c.charCodeAt(0)+';')
function weeklyCourses(){return [...courses,...linked().map(c=>[safe(c.subject),safe(c.teacher),safe(c.title),0,0,'',safe(c.book)])]}
const kind=id=>[1,2].includes(id)?id:id<6?0:({영어:1,국어:2}[linked()[id-6]?.subject]||0)
const rooms=()=>read('ssam-week-2',{rooms:[]}).rooms.map(r=>r.i)
function get(g=0){
 return {chosen:[],plans:{},tasks:{},notes:[],teachers:{},reports:{},paused:[],...read(key(g),{})}
}
const save=(g,h)=>put(key(g),h)
function weekly(g){
 let m=read(missionKey(g),null)
 if(g&&!m){m=Week.sample(g);put(missionKey(g),m)}
 if(m&&!g&&m.clock!==day()){
  Week.sync(m);put(missionKey(g),m)
 }
 return m
}
const dateFor=(g,m)=>g&&m?shift(m.week,m.day):day()
const contracted=m=>m&&['active','warm','paused','won','lost'].includes(m.phase)
const roster=(g,h,m)=>[...new Set([...h.chosen,...(g?[]:[...rooms(),...linked().filter(c=>c.enrolled).map(c=>c.id)]),...((g||m?.plan.source!=='learning')&&contracted(m)?m.plan.ids:[])])]
function bindGoals(g,m){
 if(g||m.plan.source!=='learning'||m.boundWeek===m.week)return
 const h=get(g)
 m.boundWeek=m.week
 for(const t of Week.roll(m)){
  const uid=shift(m.week,t.day)+'_'+t.id
  if(h.tasks[uid]?.status==='done')m.progress[t.key]={goalMet:true,n:1}
  else if(h.plans[uid]?.rest)m.moves[t.key]=-1
 }
 save(g,h)
}
function proposal(h,c,d){
 const previous=Object.values(h.tasks).filter(t=>t.id===c.id&&t.date<d).sort((a,b)=>b.date.localeCompare(a.date))[0]
 const plan=h.plans[d+'_'+c.id]||{}
 const pref=preferences(h,c.id)
 const topic=plan.goal||c.units?.find(u=>u.date===d)?.topic||previous?.next||c.goal
 return {goal:topic,material:plan.material,prior:previous?.feedback||previous?.prior||'',request:plan.goal?'오늘 정한 목표를 함께 시작해 볼까요?':previous?.pending|| (previous?.next&&topic===previous.next?'지난 수업에 이어 '+previous.next+'부터 살펴볼까요?':c.units?.length?topic+'에서 아는 것부터 이야기해 볼까요?':c.question),style:pref.style||'한 번에 한 질문',load:plan.load||pref.load||'기본',rest:!!plan.rest}
}
// The first visit freezes today's required goals. Extra practice never creates a required slot.
function prepare(g){
 const h=get(g),m=weekly(g),date=dateFor(g,m),bank=catalog(),ids=roster(g,h,m)
 const inWeek=m&&['active','won','lost'].includes(m.phase)&&date===shift(m.week,m.day)
 const assigned=inWeek?Week.today(m):[]
 const rows=[]
 for(const id of ids){
  const c=bank[id];if(!c)continue
  const matched=assigned.filter(t=>t.id===id)
  const promised=inWeek&&m.plan.ids.includes(id)&&(!m.plan.source||Week.roll(m).some(t=>t.id===id&&(t.day===m.day||t.due===m.day)))
  if(h.paused.includes(id)||(!matched.length&&promised))continue
  for(const task of matched.length?matched:[null]){
   const linkedGoal=task&&m.plan.source==='learning'
   const uid=linkedGoal?shift(m.week,task.day)+'_'+id:task?m.week+'_'+task.key:date+'_'+id
   const p=proposal(h,c,linkedGoal?shift(m.week,task.day):date)
   if(!task&&(p.rest||c.units?.length&&!c.units.some(u=>u.date===date)&&!h.plans[uid]))continue
   let row=h.tasks[uid]
   if(!row){
    const unit=c.units?.find(v=>v.date===(linkedGoal?shift(m.week,task.day):date))
    row=h.tasks[uid]={...p,uid,id,date,teacher:c.teacher,subject:c.subject,title:c.title,book:p.material?.title||c.book,unit:unit?.id,
     status:task?.done||(!task&&unit?.done)?'done':task?.n?'waiting':'new',week:task?m.week:null,task:task?.key,
     quantity:task&&!linkedGoal?task.qty+task.unit:unit?unit.quantity+'개':'',n:task?.n||0}
    if(g&&task?.n&&!task.done&&id===0){row.goal='등비수열의 공비 확인과 응용';row.request='어제 어려웠던 공비를 다시 살펴볼까요? 마지막 응용 문제 하나가 남았어요.'}
   }
   if(row.status==='new'&&!row.material)row.book=c.book
   if(!task&&row.task){delete row.task;delete row.week}
   if(task){row.date=date;row.task=task.key;row.week=m.week;row.n=task.n;if(task.done)row.status='done';else if(row.status==='done'&&!linkedGoal)row.status='waiting'}
   rows.push(row)
  }
 }
 save(g,h)
 return {h,m,date,bank,ids,rows}
}
const doneCount=a=>a.filter(t=>t.status==='done').length
function daysDone(m){
 if(!m)return 0
 const a=Week.roll(m)
 return Array.from({length:7},(_,i)=>a.filter(t=>t.due===i)).filter(set=>set.length&&set.every(t=>t.done)).length
}
function report(g,ctx){
 const {date,rows,h,m}=ctx
 if(!rows.length)return
 // Only an allowlist of learning indicators goes to the guardian view.
 const grouped=[...new Set(rows.map(x=>x.subject))].map(subject=>{
  const list=rows.filter(t=>t.subject===subject),n=doneCount(list)
  return {subject,count:list.length,completed:n,remark:n===list.length?(list.some(t=>t.wasReview)?'어려웠던 개념을 다시 확인하고 마쳤어요.':'학습 목표를 마쳤어요.'):list.some(t=>t.review)?'핵심 개념을 다시 확인할 예정이에요.':list.some(t=>t.status==='waiting')?'마지막 응답을 기다리고 있어요.':'오늘 공부를 준비했어요.'}
 })
 const prior=h.reports[shift(date,-1)],pending=grouped.filter(s=>s.count>s.completed)
 const yesterday=prior?prior.completed===prior.count?'달성':prior.completed+' / '+prior.count+' 완료':'기록 없음'
 const nextStudy=pending.length?pending.map(s=>s.subject).join(' · ')+' 남은 목표 확인':'다음 목표 준비'
 const monday=shift(date,-weekDay(date))
 const previousDays=Object.values(h.reports).filter(x=>x.date>=monday&&x.date<date&&x.completed===x.count).length
 const days=contracted(m)&&m.week===monday?daysDone(m):previousDays+Number(doneCount(rows)===rows.length)
 const entry={date,yesterday,nextStudy,grouped,count:rows.length,completed:doneCount(rows),days,amount:m?Week.total(Week.approved(m)):0}
 h.reports[date]=entry;save(g,h)
 return entry
}
const route=(g,v='today',id='')=>'#learning/'+g+'/'+v+(id!==''?'/'+encodeURIComponent(id):'')
const ticket='ssam-lesson-ticket:'
function start(g,row,optional=false,material=row.material,resume=''){
 const token=crypto.randomUUID()
 const again=optional||row.status==='done'
 const h=get(g),p=preferences(h,row.id)
 const v={token,g,courseId:row.id,bookId:material?.bookId||row.bookId||'',unitId:material?.unitId||material?.scope||row.unit||'',questionId:material?.questionId||row.questionId||'',page:material?.page||row.page||null,threadId:resume||row.thread||'',lastAt:row.at||null,material,uid:row.uid,optional:again,teacher:row.teacher,subject:row.subject,title:row.title,goal:again&&material?.unit||row.goal,book:material?.title||row.book,style:p.style||row.style,load:row.load,quantity:row.quantity,n:row.n,
  request:again?(material?.unit||'부담 없이 더 연습해 볼까요?'):row.pending||row.request,summary:row.feedback||row.prior||'',thread:resume||(again?'':row.thread||''),back:!g&&/^#learning\/0\/(teacher|notes|result)\//.test(location.hash)?location.hash:route(g,'today')}
 if(!again&&h.tasks[row.uid]){
  if(h.tasks[row.uid].activeToken)sessionStorage.removeItem(ticket+h.tasks[row.uid].activeToken)
  h.tasks[row.uid].activeToken=token
  if(!save(g,h))return location.href
 }
 sessionStorage.setItem(ticket+token,JSON.stringify(v))
 const q=new URLSearchParams({ssam:'1',course:row.title,unit:v.goal,lesson:token})
 if(material?.scope)q.set('scope',material.scope)
 if(v.bookId)q.set('bookId',v.bookId)
 if(v.unitId)q.set('unitId',v.unitId)
 if(v.questionId)q.set('questionId',v.questionId)
 if(v.page)q.set('page',v.page)
 if(v.thread)q.set('thread',v.thread)
 return '../../intelligent-ui/?'+q
}
function resume(g,row){
 const token=row?.activeToken
 let v=null;try{v=JSON.parse(sessionStorage.getItem(ticket+token)||'null')}catch{}
 if(v&&v.token===token&&v.uid===row.uid&&v.courseId===row.id){
  const q=new URLSearchParams({ssam:'1',course:row.title,unit:v.goal,lesson:token})
  for(const key of ['scope','bookId','unitId','questionId','page'])if(v[key]||v.material?.[key])q.set(key,v[key]||v.material[key])
  if(v.thread)q.set('thread',v.thread)
  return '../../intelligent-ui/?'+q
 }
 return start(g,row,false,row.material,row.thread||'')
}
function context(){
 const id=new URLSearchParams(location.search).get('lesson')
 if(!id)return null
 try{
  const v=JSON.parse(sessionStorage.getItem(ticket+id))
  if(v?.token!==id)return null
  const row=get(v.g).tasks[v.uid]
  if(!row&&!v.optional)return null
  if(!v.optional){
   if(row.activeToken!==id)return null
   v.summary=row.feedback||v.summary
   v.request=row.pending||v.request
   v.n=row.n
   if(row.status==='done')v.optional=true
  }
  return v
 }catch{return null}
}
function update(v,thread,message,result){
 if(!v||v.optional||!thread||!message)return false
 const {g,uid}=v,h=get(g),r=h.tasks[uid]
 if(!r||r.status==='done'||r.last===message||r.id==null)return false
 if(!v.token||v.token!==r.activeToken||v.courseId!==r.id||v.thread&&v.thread!==thread)return false
 if(!result||!['waiting','review','met'].includes(result.status)||!Number.isInteger(result.progress)||result.progress<0)return false
 const m=weekly(g)
 if(r.date!==dateFor(g,m)||h.paused.includes(r.id)||!roster(g,h,m).includes(r.id))return false
 const t=r.task&&m?.phase==='active'&&m.week===r.week&&Week.today(m).find(x=>x.key===r.task)
 if(r.task&&(!t||t.done))return false
 const required=parseInt(r.quantity,10)||t?.qty||1
 const good=result.progress>=required&&result?.status==='met'&&result.understood===true&&result.required===true&&typeof result.feedback==='string'&&result.feedback.trim()
 const clean=x=>typeof x==='string'?x.trim().slice(0,200):''
 r.thread=thread;r.last=message;r.at=Date.now()
 if(v.bookId)r.bookId=v.bookId
 if(v.unitId)r.unitId=v.unitId
 if(v.questionId)r.questionId=v.questionId
 if(Number.isInteger(v.page)&&v.page>0)r.page=v.page
 r.n=Math.max(r.n||0,Math.min(result.progress,good?required:Math.max(0,required-1)))
 r.status=good?'done':'waiting'
 r.feedback=clean(result?.feedback)||r.feedback||'대화를 저장했어요.'
 r.pending=good?'':clean(result?.question)||'지난 대화에서 이어서 확인해 볼까요?'
 r.review=!good&&result?.status==='review'
 if(r.review)r.wasReview=true
 r.next=clean(result?.next)||r.next
 r.level=clean(result?.level)||r.level
 r.weakness=clean(result?.weakness)||r.weakness
 if(t){
  const p=m.progress[t.key]||={n:0}
  p.n=good?t.qty:Math.max(t.n,Math.min(t.qty-1,Math.max(0,Number.isInteger(result?.progress)?result.progress:0)))
  r.n=p.n;p.goalMet=!!good
  if(good&&m.day===6&&Week.percent(Week.roll(m))===100)Week.settle(m)
  if(!put(missionKey(g),m))return false
 }
 if(!save(g,h))return false
 try{
  const key=ticket+v.token,saved=JSON.parse(sessionStorage.getItem(key)||'null')
  if(saved)sessionStorage.setItem(key,JSON.stringify({...saved,thread,threadId:thread,bookId:r.bookId||saved.bookId,unitId:r.unitId||r.unit||saved.unitId,questionId:r.questionId||saved.questionId,page:r.page||saved.page,lastAt:r.at}))
 }catch{}
 if(typeof Week!=='undefined')report(g,prepare(g))
 return true
}
function checkpoint(g=0){
 const rows=Object.values(get(g).tasks).filter(r=>r.at||r.thread||r.status==='waiting').sort((a,b)=>(b.at||0)-(a.at||0)||b.date.localeCompare(a.date));
 const r=rows[0];if(!r)return null;
 return {courseId:r.id,bookId:r.bookId||r.material?.bookId||'',unitId:r.unitId||r.unit||r.material?.scope||'',questionId:r.questionId||r.material?.questionId||'',threadId:r.thread||'',page:r.page||r.material?.page||null,lastAt:r.at||null,row:r};
}
return {get,save,reserve,preferences,bindGoals,read,day,shift,weekDay,kind,rooms,linked,weekly,missionKey,roster,catalog,syncCatalog,courses:weeklyCourses,prepare,proposal,report,doneCount,daysDone,route,start,resume,context,update,checkpoint,put}
})()
