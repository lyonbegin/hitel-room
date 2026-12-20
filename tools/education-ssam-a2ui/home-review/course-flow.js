// One course identity across discovery, the student's roster and each lesson.
window.SSAMFlow=(()=>{
 'use strict'
 const L=SSAMLearning,cat=SSAMCourseCatalog
 let selected=null
 const lookup=id=>L.linked().find(c=>c.ref==='cat-'+id)
 function bound(id){
  const i=lookup(id)?.id,m=L.weekly(0)
  return L.rooms().includes(i)||(['pending','warm','active','paused'].includes(m?.phase)&&m.plan.ids.includes(i))
 }
 function openMine(id){
  SSAMHub.sync()
  const c=lookup(id)
  if(!c||!L.roster(0,L.get(),null).includes(c.id))return false
  if($('sheet').open)$('sheet').close()
  location.hash=L.route(0,'teacher',c.id)
  if(selected?.subject===c.subject)choose(c.id)
  return true
 }
 function join(c){
  const i=L.reserve({ref:'cat-'+c.id,title:c.title,subject:c.subject,book:c.book,bookId:c.bookId,goal:c.focus||c.title})
  if(i!==null)location.assign('./weekly/?join='+i+'#together')
 }
 const button=(a,i,s)=>'<button class="nav-menu-item" data-flow="'+a+'" data-id="'+i+'">'+esc(s)+'</button>'
 function material(m){
  selected=m
  SSAMHub.sync()
  const {ids,bank,h}=L.prepare(0)
  const mine=ids.map(i=>bank[i]).filter(c=>c.subject===m.subject&&!h.paused.includes(c.id))
  show('공부할 쌤 선택','<p>'+esc(m.title)+'</p><p>'+esc(m.unit)+'</p>'+
   mine.map(c=>button('choose',c.id,c.teacher+'쌤 · '+c.title)).join('')+
   button('find','',m.subject+' 쌤 찾기')+button('free','','자유 질문으로 열기'))
 }
 function choose(i){
  const {bank,rows}=L.prepare(0),c=bank[i],t=rows.find(r=>r.id===i&&r.status==='new'&&!r.task)
  if(!selected||c?.subject!==selected.subject)return
  show(c.teacher+'쌤 · '+c.title,'<p>'+esc(selected.title)+' · '+esc(selected.unit)+'</p>'+
   (t?button('replace',i,'오늘 목표를 이 범위로 변경하고 수업하기'):'<p>진행 중인 목표와 용돈 약속은 그대로 유지해요.</p>')+
   button('practice',i,'추가로 공부하기 · 오늘 목표에 미포함'))
 }
 document.addEventListener('click',e=>{
  const b=e.target.closest('[data-flow]')
  if(!b||!selected)return
  const m=selected,i=+b.dataset.id,act=b.dataset.flow
  if(act==='choose')return choose(i)
  if(act==='find'){cat.findSubject(m.subject);return}
  if(act==='free')return location.assign('../../intelligent-ui/?'+new URLSearchParams({ssam:'1',course:m.title,unit:m.unit,scope:m.scope}))
  const {h,rows,bank,ids,date}=L.prepare(0),c=bank[i]
  if(!ids.includes(i)||h.paused.includes(i)||c.subject!==m.subject)return material(m)
  if(m.bookRef)saveBookSelection(m.bookRef)
  if(act==='replace'){
   const t=rows.find(r=>r.id===i&&r.status==='new'&&!r.task)
   if(!t)return choose(i)
   h.plans[t.uid]={...h.plans[t.uid],goal:m.unit,material:m}
   delete h.tasks[t.uid]
   if(!L.save(0,h))return
   const r=L.prepare(0).rows.find(r=>r.uid===t.uid)
   if(r)location.assign(L.start(0,r))
  }else if(act==='practice'){
   const r={...c,uid:'extra-'+crypto.randomUUID(),date,goal:m.unit}
   location.assign(L.start(0,r,true,m))
  }
 })
 $('sheet').addEventListener('cancel',()=>{selected=null})
 $('close').addEventListener('click',()=>{selected=null})
 addEventListener('hashchange',()=>{
  if(!['academies','academy-detail','learning'].includes(currentMobileRoute()))selected=null
 })
 return {openMine,bound,join,material}
})()
