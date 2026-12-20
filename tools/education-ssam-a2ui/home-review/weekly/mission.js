const weeklyApp=(()=>{
'use strict'
const {labels,levels,date,add,dow,monday,fmt,span,initial,roll,today,percent,remaining,total,approved,minutes,issues,settle,activate,next,step,sync,move,sample,pledge}=Week
const {spec}=lessons,L=SSAMLearning
const foot=$('#foot'),nav=$('#nav'),desk=$('#desk'),main=screenEl
const types=['수학','영어','국어','수학','과학','정보']
const personNames=['엄마','아빠','할머니','할아버지','이모','삼촌','보호자']
const term={wait:'답장 대기',ok:'약속 완료',no:'거절',offer:'변경 제안',sent:'수령 확인 필요',due:'지급 대기',paid:'수령 완료'}
const phase={new:'시작 전',pending:'약속 조율 중',warm:'시작 대기',active:'진행 중',paused:'잠시 쉬는 중',won:'목표 달성',lost:'목표 미달',ended:'약속 종료'}
Object.assign(paths,{back:'M15 5l-7 7 7 7',clock:'M22 12a10 10 0 1 0-20 0 10 10 0 1 0 20 0M12 6v6l4 2',calendar:'M4 5h16v16H4ZM8 3v4m8-4v4M4 10h16M8 15h2m4 0h2',heart:'M12 21S2 14 2 8a5 5 0 0 1 10-1 5 5 0 0 1 10 1c0 6-10 13-10 13Z',edit:'M4 16 17 3l4 4L8 20l-5 1ZM14 6l4 4',check:'M3 12a9 9 0 1 0 18 0 9 9 0 0 0-18 0M8 12l3 3 5-6',menu:'M4 6h16M4 12h16M4 18h16',list:'M9 6h12M9 12h12M9 18h12M3 6h1M3 12h1M3 18h1'})
const courseIds=()=>{
 if(group)return [...new Set([...m.plan.ids,1,0,2,4])].filter(i=>courses[i])
 const h=L.get(),bank=L.catalog()
 return L.roster(0,h,null).filter(i=>courses[i]&&!h.paused.includes(i)&&!bank[i].units?.every(u=>u.done))
}
function refreshDraft(){
 if(group||m.phase!=='new')return
 const available=courseIds()
 m.plan.source='learning'
 m.plan.ids=m.picked?m.plan.ids.filter(i=>available.includes(i)):available.slice(0,3)
}
const hub=(view='today',id='')=>location.assign('../?browse=1'+L.route(group,view,id))
function reportRows(){
 const a=Object.values(L.get(group).reports).reverse()
 const summary=r=>line(esc(r.date),r.completed+' / '+r.count+' 완료')+r.grouped.map(v=>line(esc(v.subject),esc(v.remark))).join('')+line('어제 목표',esc(r.yesterday||'기록 없음'))+line('다음 학습',esc(r.nextStudy||'준비 중'))+line('이번 주 달성',r.days+'일')+line('약속 금액',won(r.amount))
 return a.length?panel('<h3>일일 학습 보고</h3>'+summary(a[0])+(a.length>1?'<details><summary>지난 보고 보기</summary>'+a.slice(1,31).map(summary).join('')+'</details>':'')+sub('이 기기에서 하루 한 건으로 갱신해요. 개인 메모와 대화 내용은 공유하지 않아요.')):''
}
let expanded=false,m,page,arg,arg2,group=-1,key,weekDay,levelDraft,editing,chosen,filterMoney=0,answer=null,origin,returnRoom=null
const b=(a,t,c='btn')=>'<button type="button" class="'+c+'" data-m="'+a+'">'+t+'</button>'
const link=(a,t)=>b(a,t,'link')
const ico=(a,i,t)=>'<button type="button" class="icon" data-m="'+a+'" aria-label="'+t+'">'+icon(i)+'</button>'
const tag=(t,c='')=>'<span class="badge '+c+'">'+t+'</span>'
const sub=t=>'<p class="sub">'+t+'</p>'
const panel=t=>'<div class="box">'+t+'</div>'
const msg=t=>'<div class="note">'+t+'</div>'
const field=(id,label,value,max=100)=>'<label class="field">'+label+'<input id="'+id+'" value="'+esc(value)+'" maxlength="'+max+'"></label>'
const num=(id,v)=>'<div class="moneyfield"><input id="'+id+'" aria-label="주간 용돈 금액" inputmode="numeric" value="'+v.toLocaleString('ko-KR')+'" maxlength="10"><b>원</b></div>'
const value=id=>Number($(id).value.replaceAll(',','').trim())
const valid=n=>Number.isSafeInteger(n)&&n>=1&&n<=1000000
const menu=(a,t,v='',i='')=>b(a,(i?icon(i):'')+'<span class="grow">'+t+'</span><small>'+v+'</small>'+icon('chev'),'menurow')
const toggle=(a,t,on,c='chip')=>'<button class="'+c+(on?' on':'')+'" aria-pressed="'+on+'" data-m="'+a+'">'+t+'</button>'
const bar=p=>'<div class="meter"><i style="width:'+p+'%"></i></div>'
const memo=(id,label,v='')=>'<label class="field">'+label+'<textarea rows="3" id="'+id+'" maxlength="140">'+esc(v)+'</textarea></label>'
const desc=(a,t)=>'<div class="row caption"><h2>'+a+'</h2>'+t+'</div>'
const error=t=>{const f=dlg.open?dlg.querySelector('.error'):foot.querySelector('.error');if(f)f.textContent=t;else toast(t)}
function popup(head,body,action='',name='확인'){
 sheet(head,body+'<p class="error" role="alert"></p>')
 if(action)dlg.insertAdjacentHTML('beforeend','<div class="bottom">'+b(action,name)+'</div>')
}
const amountButtons=(v,action)=>'<div class="chips">'+[5000,10000,20000].map(a=>toggle(action+':'+a,won(a),v===a)).join('')+'</div>'
const steps=n=>'<div class="steps"><i class="on"></i><i class="'+(n===2?'on':'')+'"></i><span>'+n+' / 2</span></div>'
function heading(t,back='',right=''){
 return '<header>'+(back?ico(back,'back','이전 화면'):'')+'<h1>'+t+'</h1><div class="right"></div>'+right+ico('help','help','도움말과 목업 안내')+'</header>'
}
function tabs(){
 return '<div class="tabs">'+[['missions','내 용돈'],['promise','약속'],['records','용돈 내역']].map(([a,l])=>b('go:'+a,l,page===a?'active':'')).join('')+'</div>'
}
function display(head,body,cta='',bottom=true){
 main.innerHTML=head+'<section class="wm">'+body+'</section>'
 foot.innerHTML=cta?'<div class="actionbar"><div class="error" role="alert"></div>'+cta+'</div>':''
 if(bottom)drawNav(true);else nav.hidden=true
 main.scrollTop=0
}
function saveM(){
 try{localStorage.setItem(key,JSON.stringify(m))}catch{toast('이 브라우저에는 기록이 저장되지 않아요.')}
}
const target=p=>'#'+(group?'demo'+group+'/':'')+p

// A real URL opens the same saved mission in a separate tab on this browser.
// No personal information or authorization token is encoded in the URL.
function parentAccess(){
 const waiting=!['new','ended','won','lost'].includes(m.phase)?m.people.findIndex(p=>p.status==='wait'&&!p.inviting):-1
 const href=target(waiting>=0?'support/'+waiting:'family')
 if(m.phase==='new')return '<div class="parent-preview"><a class="parent-page-link" data-parent-link href="'+href+'" target="_blank" rel="noopener">'+icon('people')+'<span>부모님 페이지 미리보기</span><span class="badge">임시 체험</span>'+icon('chev')+'</a></div>'
 const label=waiting>=0?'부모님 승인 페이지 열기':'부모님 페이지 열기'
 const explanation=waiting>=0?'부모님 화면에서 학습 조건을 확인하고 승인·변경·거절할 수 있어요.':'부모님 화면에서 후원 약속과 용돈 지급 내역을 확인할 수 있어요.'
 return '<div class="parent-access"><div class="parent-access-title">'+icon('people')+'<b>부모님 페이지</b><span class="badge">임시 체험</span></div>'+sub(explanation)+
 '<a class="parent-page-link btn light" data-parent-link href="'+href+'" target="_blank" rel="noopener">'+label+icon('chev')+'</a>'+
 (waiting>=0&&m.people.length>1?'<a class="parent-family-link link" href="'+target('family')+'" target="_blank" rel="noopener">전체 후원자 보기</a>':'')+
 '<p class="sub">같은 브라우저에서만 요청과 승인 기록이 연결돼요.</p></div>'
}
function studentReturn(){
 return '<a class="student-return link" data-student-link href="'+target('missions')+'">'+icon('back')+'학생 용돈미션으로 돌아가기</a>'
}

function go(p,replace=false){
 if(page==='add'&&p!=='add')m.people=m.people.filter(p=>!p.inviting)
 dlg.close();saveM()
 if(location.hash===target(p))render()
 else if(replace){history.replaceState(null,'',target(p));route()}
 else location.hash=target(p)
}
function route(){
 const hash=location.hash.slice(1).split('/'),d=/^demo([1-9]|1\d|2[0-5])$/.exec(hash[0])
 if(d)hash.shift()
 const g=d?+d[1]:0
 if(group!==g){
  expanded=false;filterMoney=0;levelDraft=null;returnRoom=null
  group=g;key='ssam-mission-v4-'+g;m=null
  try{m=JSON.parse(localStorage.getItem(key))}catch{}
  if(!m){
   m=sample(group)
  }
  refreshDraft()
  if(page!=='add'&&hash[0]!=='add')m.people=m.people.filter(p=>!p.inviting)
  sync(m);saveM()
 }
 ;[page,arg,arg2]=hash;page=page||'missions';answer=null
 if(page!=='add'&&m.people.some(p=>p.inviting)){m.people=m.people.filter(p=>!p.inviting);saveM()}
 if(page==='week')weekDay=arg!==undefined&&+arg>=0&&+arg<=6?+arg:m.day
 render()
}
function refresh(){const top=main.scrollTop;saveM();render();main.scrollTop=top}
function guideButtons(){
 const family=['family','support','pay','respond'].includes(page)
 return '<div class="docktitle">목업 검토'+(group?' · 예시 '+group:'')+'</div><div class="toggle">'+toggle('go:missions','학생',!family)+toggle('go:family','후원자',family)+'</div>'+
 (m.phase==='warm'?b('tick','월요일부터 시작','dockbtn'):m.phase==='active'?b('tick',m.day===6?'일요일 마감':'하루 지나기','dockbtn'):'')+
 menu('go:lab','상황별 보기','25')+menu('go:guide','설계 안내')+(group?link('exitDemo','내 목업으로 돌아가기'):'')
}
function help(){
 popup('용돈미션 안내','<div class="mini">'+guideButtons()+'</div><h3>이렇게 진행돼요</h3>'+sub('나의 수업에서 정한 목표에 용돈을 약속할 수 있어요. 대표 후원자가 승인하면 월요일에 시작해요. 일요일까지 조정된 주간 과제를 모두 완료하면 용돈을 요청해요.')+
 msg('학습은 나의 수업에서 이어 가세요. 후원 메시지와 지급 기록은 이 브라우저에만 저장돼요. 후원자 탭에서 답장을 체험할 수 있어요.')+
 link('reset','내 미션 기록 초기화'))
}
function render(){
 dlg.close();foot.innerHTML='';desk.innerHTML=guideButtons()
 document.body.classList.toggle('family',['support','family','pay','respond'].includes(page))
 if(page==='together'){showTogether();if(returnRoom!=null&&origin==='return'){inside(returnRoom);returnRoom=null;origin=null}return}
 mission=true
 if(page==='lab')return lab()
 if(page==='guide')return design()
 if(page==='family'||page==='support')return family()
 if(page==='pay')return payView()
 if(['study','result'].includes(page))return hub()

 if(page==='report'&&m.history[arg])return report(m.history[arg])
 if(page==='records')return records()
 if(page==='edit'&&['active','warm','paused'].includes(m.phase)&&!m.people[0]?.once)return planning(true)
 if(page==='invite'&&m.phase==='new'&&m.plan.ids.length)return invite()
 if(page==='add'&&['pending','warm','active'].includes(m.phase))return invite(true)
 if(page==='week')return dashboard()
 if(m.phase==='new')return planning(false)
 if(page==='promise')return promises()
 dashboard()
}
const planFor=edit=>edit?(levelDraft||=JSON.parse(JSON.stringify({...m.plan,amount:m.people[0]?.amount||10000}))):m.plan
function planning(edit){
 refreshDraft()
 const p=planFor(edit),amt=edit?p.amount:m.people[0].amount
 const options=courseIds().map(id=>toggle('pick:'+id,course(id,courses[id][2],courses[id][1]+'쌤 · '+courses[id][0],''),p.ids.includes(id),'classpick')).join('')
 display(heading(edit?'다음 주 용돈 약속':'용돈미션',edit?'go:promise':'',edit?'':steps(1)),
  (edit?msg('대표 후원자가 승인하면 다음 주부터 적용돼요.'):hero('우리 가족의 주간 약속','공부한 만큼 쌓이는<br>이번 주 용돈','나의 수업에서 마친 목표를 여기에 반영해요.')+parentAccess())+
  desc('약속에 포함할 수업',link('hub:teachers','내 쌤들 ›'))+'<div class="courses">'+(options||b('hub:teachers','먼저 공부할 쌤 선택하기'))+'</div>'+
  sub('동의한 수업의 하루 목표를 월요일부터 일요일까지 마치면 지급을 요청해요. 추가 질문과 자유 복습은 제외해요.')+
  link('hub:plan','나의 수업에서 계획 보기')+
  desc('주간 약속 금액',link('custom','직접 입력'))+amountButtons(amt,'amount')+
  (m.history.length?menu('go:records','지난 기록'):''),
  '<div class="summary"><span>'+p.ids.length+'개 수업</span>'+b('custom','주 '+won(amt)+' '+icon('edit'),'changeAmt')+'</div>'+b(edit?'updatePlan':'toInvite',edit?'변경 요청하기':'후원자 고르기'),!edit)

}
function planSummary(p=m.plan,brief=false){
 return '<div class="planSummary"><strong>'+p.ids.map(i=>courses[i][2]).join(' · ')+'</strong>'+sub('월~일 · 각 담당 쌤이 정한 하루 필수 목표 달성')+'</div>'
}
function viewPlan(p){
 popup('약속 조건',planSummary(p,true)+sub('확정한 주간 목표와 승인된 예외를 반영합니다. 자유 연습은 별도로 기록해요.'))
}
function invite(addOnly=false){
 const people=addOnly?m.people.filter(p=>p.inviting):m.people
 display(heading(addOnly?'후원자 추가':'용돈 조르기',addOnly?'cancelAdd':'go:missions',addOnly?'':steps(2)),
 panel(planSummary(m.plan,true)+link('calendar','달성 조건 확인'))+
 desc('누구에게 부탁할까요?',link('person:new','＋ 추가'))+
 (people.length?people.map(p=>personRow(p,m.people.indexOf(p),true)).join(''):b('person:new','후원자 선택','btn light'))+
 sub('첫 후원자가 학습 조건을 확인해요. 추가 후원자는 각자 금액과 횟수를 정할 수 있어요.')+
 memo('letter','함께 보낼 말',m.note)+link('compose','쌤에게 문장 추천받기')+
 msg('주중에 승인하면 다음 월요일부터 시작해요. 요청하면 학생 화면에 부모님 승인 페이지 링크가 나타나요. 같은 브라우저에서만 체험할 수 있어요.'),
 '<div class="summary"><span>'+people.length+'명에게 요청</span><b>'+won(total(people))+'</b></div>'+b('send',people.length===1?esc(people[0].name)+'에게 요청하기':'용돈 요청하기'),false)
}
function personRow(p,i,edit=false){
 return b(edit?'person:'+i:'personView:'+i,'<div class="avatar color'+(i%3)+'">'+esc(p.name.slice(0,1))+'</div><div class="grow"><b>'+esc(p.name)+'</b> '+(i===0?tag('대표','violet'):'')+sub(p.once?'한 주만':'매주 달성할 때')+'</div><div class="end"><b>'+won(p.amount)+'</b>'+(edit?'':'<div class="sub">'+term[p.status]+'</div>')+'</div>'+icon(edit?'edit':'chev'),'person')
}
function personEdit(i){
 editing=i==='new'?-1:+i
 const p=m.people[editing]||pledge(personNames.find(n=>!m.people.some(p=>p.name===n))||'',5000)
 chosen={...p}
 popup(editing===-1?'후원자 추가':'후원자와 약속할 내용','<div class="chips">'+personNames.filter(n=>!m.people.some((p,j)=>p.name===n&&editing!==j)).map(n=>b('name:'+n,n,'chip')).join('')+'</div>'+
 field('personName','후원자 이름 또는 관계',p.name,12)+'<h3>희망 용돈</h3>'+num('cash',p.amount)+amountButtons(p.amount,'fill')+
 '<div class="toggle repeat">'+toggle('once:0','매주',!p.once)+toggle('once:1','한 주만',p.once)+'</div>'+
 (editing>=0&&m.people.length>1&&page==='invite'?link('remove','이 요청 삭제'):''),
 'personSave','저장하기')
}
function savePerson(){
 let n=$('#personName').value.trim(),v=value('#cash')
 if(!n||m.people.some((p,i)=>i!==editing&&p.name===n))return error('다른 후원자와 구분되는 이름을 써 주세요.')
 if(!valid(v))return error('1원부터 100만 원 사이의 금액을 입력해 주세요.')
 const p=pledge(n,v,chosen.once)
 if(page==='add')p.inviting=true
 if(editing<0)m.people.push(p);else m.people[editing]=p
 refresh()
}

function top(){return heading('용돈미션')+tabs()}
const dateStrip=()=>'<div class="datebar">'+days.map((d,i)=>{
 const a=roll(m).filter(t=>t.due===i),complete=a.length&&percent(a)===100
 return b('schedule:'+i,d+'<b>'+(complete?icon('ok'):!a.length?'–':Number(add(m.week,i).slice(-2)))+'</b>',(i===m.day?'current ':'')+(complete?'complete':i<m.day?'behind':''))
}).join('')+'</div>'
function courseWrap(finished){
 if(!group)return ''
 if(m.part%4!==3)return ''
 const results=m.history.filter(r=>r.week<m.week).slice(0,3)
 const count=results.filter(r=>r.ok).length+(finished&&m.phase==='won'?1:0)
 return panel('<h3>'+(finished?'4주 학습 결과':'4주 과정 · 마지막 주')+'</h3>'+sub((finished?'4주 중 '+count+'주 목표 달성':'지난 3주 중 '+count+'주 목표 달성')+' · '+fmt(add(m.week,-21))+' ~ '+fmt(add(m.week,6)))+bar(count*25)+sub(finished?'다음 주에는 같은 강좌의 새로운 문제로 연습해요.':'이번 주를 마치면 4주간의 결과를 함께 확인할 수 있어요.')+link('go:records','주차별 결과 보기'))
}
function rewardSummary(){
 const a=roll(m),n=L.daysDone(m),due=a.filter(t=>t.due===m.day)
 const daysWithTasks=new Set(a.map(t=>t.due)).size
 const paid=m.history.flatMap(r=>r.pay.map(p=>({...p,week:r.week})))
 const now=date().slice(0,7)
 return hero('이번 주 약속 용돈',won(total(approved(m))),span(m.week)+' · '+n+' / '+daysWithTasks+'일 달성',true)+
 panel(line('오늘의 목표',due.length?due.filter(t=>t.done).length+' / '+due.length+' 완료':'쉬는 날')+dateStrip()+bar(daysWithTasks?n/daysWithTasks*100:0)+
 line('후원자',approved(m).map(p=>esc(p.name)+' '+won(p.amount)).join(' · '))+
 line('지급 예정','약속 달성 시')+line('수령 대기',won(total(paid.filter(p=>p.status!=='paid'))))+
 line('이번 달 받은 용돈',won(total(paid.filter(p=>p.status==='paid'&&(p.receivedAt||p.week).startsWith(now)))))+
 menu('go:records','내 용돈 내역','','wallet'))
}

function hero(label,t,detail='',green=false){
 return '<div class="welcome '+(green?'mint':'')+'">'+art(true)+'<div class="eyebrow">'+label+'</div><h2>'+t+'</h2>'+sub(detail)+'</div>'
}
function dashboard(){
 const p=m.people[0],all=m.people.filter(p=>!p.inviting),a=today(m),left=a.filter(t=>!t.done),done=a.length-left.length
 const late=roll(m).filter(t=>!t.done&&t.due<m.day),last=m.history[0],who=esc(p?.name||'가족')
 let body='',act=''
 if(m.phase==='pending'){
  body=hero('주간 약속 · '+won(total(all)),all.some(x=>x.status==='offer')?'새 조건이 왔어요':p.status==='no'?'다시 정해 볼까요?':'답장을 기다려요',p.status==='no'?'조건을 바꿔 다시 요청할 수 있어요.':'대표 후원자가 승인하면 시작해요.')+
   parentAccess()+desc('후원자 답장',link('go:add','후원자 추가'))+all.map((x,i)=>personRow(x,i)).join('')+
   panel(planSummary(m.plan,true)+link('calendar','달성 조건 확인'))+msg(esc(m.note))
  act=all.some(x=>x.status==='offer')?b('personView:'+all.findIndex(x=>x.status==='offer'),'변경 조건 확인하기'):p.status==='no'?b('revise','신청 내용 수정하기'):b('go:promise','요청 내용 보기','btn light')
 }else if(m.phase==='warm'){
  body=hero('승인 완료 · '+won(total(approved(m))),fmt(m.week)+' 월요일에 시작해요','시작 전 연습은 지급 조건에 포함되지 않아요.',true)+panel(planSummary())+line('첫 지급 요청일',fmt(add(m.week,6))+' 일요일')
  act=b('hub:today','나의 수업 보기')

 }else if(m.phase==='paused'){
  body=hero('약속 일시정지','쉬어 가는 중이에요',esc(m.reason||'이번 주에는 지급 요청을 쉬어요.'))+planSummary()
  act=b('resume','다음 월요일부터 다시 시작')
 }else if(m.phase==='ended'){
  body=hero('약속 종료','한 주를 마쳤어요','새로운 약속을 시작할 수 있어요.')+menu('go:records','지난 학습과 용돈 내역')
  act=b('restart','새 약속 만들기')
 }else if(['won','lost'].includes(m.phase)&&last){
  const waiting=last.pay.filter(x=>x.status!=='paid')
  const upcoming=approved(m).filter(p=>!p.once).map(p=>m.next&&p===m.people[0]?{...p,amount:m.next.amount}:p)
  body=hero(span(m.week)+' · '+last.percent+'%',last.ok?(waiting.length?'약속을 지켰어요!':'용돈을 받았어요!'):'이번 주는 아쉬워요',last.ok?(waiting.length?'받을 용돈 '+won(total(waiting)):'수령 완료 '+won(total(last.pay))):'남은 과제가 있어 지급 요청은 없어요.',last.ok)+
   menu('go:report:0','이번 주 학습 결과',last.percent+'%','chart')+courseWrap(true)+payments(last,0)+
   (last.ok?'':menu('issue:record','누락된 기록 확인 요청'))+
   (issues(m).length?msg('후원자가 기록을 확인하고 있어요.'):'')+
   (approved(m).some(p=>!p.once)?panel('<h3>다음 주에도 이어져요</h3>'+sub('월요일부터 반복 후원 '+won(total(upcoming))+'으로 시작해요.')+link('upcoming','다음 주 약속 보기')):msg('이번 주만 후원하는 약속이 끝났어요.'))
  act=b('next',approved(m).some(p=>!p.once)?'다음 주 시작하기':'새 약속 만들기')
 }else{
  body=rewardSummary()+(issues(m).length?msg('후원자가 확인 중인 요청이 있어요.'):'')+courseWrap(false)
  act=b('hub:today','나의 수업에서 남은 목표 확인하기')+(m.day===6?link('finish','주간 결과 확인하기'):'')

 }
 display(top(),body+(m.phase==='pending'?'':parentAccess()),act)
}

function promises(){
 const live=['active','warm','paused'].includes(m.phase)
 const ongoing=['pending','active','warm'].includes(m.phase)
 display(top(),hero(phase[m.phase],won(total(approved(m))),m.phase==='pending'?'승인된 금액 · 요청 '+won(total(m.people)):'승인한 후원자 '+approved(m).length+'명')+
 desc('후원자',ongoing?link('go:add','후원자 추가'):'')+m.people.map((p,i)=>personRow(p,i)).join('')+parentAccess()+
 desc('학습 조건',link('calendar','계획 보기'))+planSummary()+sub('일요일까지 보충과 승인된 예외를 반영한 과제를 모두 마치면 지급을 요청해요.')+
 (m.change?msg('다음 주 변경 요청에 대한 답장을 기다리고 있어요.'):'')+
 (m.next?msg('다음 주부터 '+'대표 후원 금액 '+won(m.next.amount)):'')+
 (m.changeReply?msg(esc(m.changeReply)):'')+
  (['active','warm'].includes(m.phase)?menu('hub:plan','나의 수업에서 일정 보기','','calendar'):'')+
  (live&&!m.people[0]?.once?menu('go:edit','다음 주 약속 변경','','edit'):'')+

 (m.phase==='active'?menu('issue:record','학습 기록 확인 요청'):'')+
 m.issues.map(x=>msg(esc(x.msg)+' · '+(x.answer||'답장 대기'))).join('')+
 (m.phase==='pending'?menu('revise','신청 내용 수정하기')+link('restart','요청 취소하고 처음부터 쓰기'):'')+
 (live?menu(m.phase==='paused'?'resume':'pause',m.phase==='paused'?'약속 재개':'잠시 쉬기'):'')+
 (m.phase!=='ended'?link('stop','반복 약속 종료'):'')+menu('privacy','후원자에게 보이는 정보'))
}
function personDetails(i){
 const p=m.people[i];if(!p)return
 const o=p.offer
 popup(esc(p.name)+' · '+term[p.status],line('요청한 금액',won(p.amount))+line('후원 기간',p.once?'한 주만':'매주')+
 (p.msg?msg(esc(p.msg)):'')+
 (p.status==='offer'&&o&&!['won','lost','ended'].includes(m.phase)?
  panel('<h3>새로운 제안</h3>'+line('금액',won(o.amount))+line('후원 기간',o.once?'한 주만':'매주')+sub(esc(o.msg)))+b('agree:'+i,'제안 수락하기')+b('decline:'+i,'거절하기','btn light'):'')+
 (['wait','no'].includes(p.status)&&['pending','active','warm'].includes(m.phase)?b('resend:'+i,'다시 요청하기','btn light')+(i?link('drop:'+i,'요청 취소'):''):'')+
 (p.status==='ok'&&!p.once&&i>0&&['active','warm'].includes(m.phase)?link('oneoff:'+i,'이번 주까지만 후원받기'):''))
}
function task(k){return roll(m).find(t=>t.key===k)}
function studyCourse(id){saveM();return hub('teacher',id)}

function askIssue(type){
 const day=page==='week'?weekDay:m.day,opts=roll(m).filter(t=>!t.done&&t.due<=m.day)
 if(type==='record'&&!opts.length)return popup('기록 확인',sub('확인이 필요한 미완료 과제가 없어요.'))
 popup(type==='skip'?days[day]+'요일 일정 제외':'학습 기록 확인',
  (type==='record'?'<label class="field">기록이 빠진 수업<select id="missing">'+opts.map(t=>'<option value="'+t.key+'">'+days[t.due]+'요일 · '+courses[t.id][2]+'</option>').join('')+'</select></label>':sub('대표 후원자가 승인하면 이날의 미완료 과제를 주간 목표에서 제외해요.'))+memo('reason','후원자에게 전할 말',type==='skip'?'오늘은 몸이 아파서 쉬고 싶어요.':'공부한 내용이 기록되지 않았어요.'),'submitIssue:'+type,'확인 요청하기')
}
function payments(r,i){
 return r.pay.map((p,j)=>'<div class="payrow">'+line(esc(p.name)+' · '+term[p.status],won(p.amount))+(p.message?sub(esc(p.message)):'')+(p.status==='sent'?b('receive:'+i+':'+j,'입금 확인하기','btn light'):p.status==='due'?(p.reminded?sub('알림 요청을 남겼어요.'):link('remind:'+i+':'+j,'다시 알려드리기')):p.thanks?sub('내 답장 · '+esc(p.thanks)):link('thank:'+i+':'+j,'감사 인사 남기기'))+'</div>').join('')
}
function records(){
 const all=m.history.flatMap(r=>r.pay),paid=total(all.filter(p=>p.status==='paid'))
 const rows=m.history.map((r,i)=>{
  const owed=total(r.pay.filter(p=>p.status!=='paid')),got=total(r.pay)-owed
  if(filterMoney===1&&!owed||filterMoney===2&&!got)return ''
  return menu('go:report:'+i,span(r.week)+' · '+r.percent+'%',r.ok?owed?'대기 '+won(owed):'수령 '+won(got):'미달성')
 }).join('')
 display(top(),hero('지금까지 받은 용돈',won(paid),'기다리는 용돈 '+won(total(all)-paid),true)+
 parentAccess()+desc('주간 기록','')+'<div class="chips">'+['전체','대기 중','받음'].map((v,i)=>toggle('filterMoney:'+i,v,filterMoney===i)).join('')+'</div>'+
 (rows||msg('해당하는 기록이 없어요. 한 주를 마치면 공부 결과와 용돈 내역이 함께 표시돼요.')))
}
function progressRows(tasks){
 return [...new Set(tasks.map(t=>t.id))].map(id=>{const a=tasks.filter(t=>t.id===id);return line(courses[id][2],a.filter(t=>t.done).length+' / '+a.length+'회')}).join('')
}
function report(r){
 display(heading('주간 기록','go:records'),hero(span(r.week),r.percent+'% 달성',r.ok?'약속한 용돈 '+won(total(r.pay)):'목표 미달 · 지급 요청 없음')+
  desc('약속 달성 현황',link('hub:records','나의 수업에서 결과 보기'))+(group?progressRows(r.tasks):'')+line('마친 목표',r.tasks.filter(t=>t.done).length+' / '+r.tasks.length+'개')+sub(r.ok?'주간 학습을 모두 마쳤어요. 다음 주에도 같은 리듬으로 이어 가요.':'어려웠던 과제는 다음 계획에서 분량을 조정해 보세요.')+
  (r.ok?desc('후원자별 내역','')+payments(r,+arg):''))
}
function family(){
 const ps=m.people.filter(p=>!p.inviting)
 const paid=m.history.flatMap((r,i)=>r.pay.map((p,j)=>({p,i,j,w:r.week})))
 const h=heading(page==='family'?'가족 후원함':'후원 약속',page==='family'?'':'go:family',tag('후원자'))
 if(page==='family'){
  display(h,studentReturn()+hero('가족 후원자 전용','응원할 약속을<br>확인해 주세요','이 기기에서만 체험할 수 있어요.',true)+
  (m.phase==='new'||m.phase==='ended'?msg('새로 도착한 요청이 없어요.'):desc('내 이름 선택','')+ps.map((p,i)=>b('go:support:'+i,'<span class="avatar color'+i%3+'">'+esc(p.name.slice(0,1))+'</span><div class="grow"><b>'+esc(p.name)+'</b>'+sub((i===0?'대표 후원자':'추가 후원자')+' · '+term[p.status])+'</div><b>'+won(p.amount)+'</b>'+icon('chev'),'person')).join(''))+
  (paid.length?desc('용돈 지급 내역','')+paid.map(({p,i,j,w})=>menu('go:pay:'+i+':'+j,esc(p.name)+' · '+fmt(w)+' 주',term[p.status]+' · '+won(p.amount))).join(''):''),
  '',false);return
 }
 const i=+arg,p=ps[i];if(!p||['new','ended'].includes(m.phase))return go('family',true)
 const isLead=i===0,closed=['won','lost'].includes(m.phase)
 const tasks=roll(m)
 const reviews=isLead?m.issues.map((x,j)=>panel('<h3>'+days[x.day]+'요일 · '+({skip:'일정 제외',record:'기록 확인',review:'재확인'})[x.type]+'</h3>'+sub(esc(x.msg))+(x.key&&task(x.key)?line('강좌',courses[task(x.key).id][2]):'')+(x.answer?msg(x.answer):'<div class="pair mt">'+b('resolve:'+j+':0','반려','btn gray')+b('resolve:'+j+':1','승인')+'</div>'))).join(''):''
 const change=isLead&&m.change?panel('<h3>다음 주 변경 요청</h3>'+planSummary(m.change.plan,true)+line('주간 금액',won(m.change.amount))+'<div class="pair">'+b('change:0','거절','btn gray')+b('change:1','승인')+'</div>'):''
 display(h,studentReturn()+hero(esc(p.name)+'에게 온 요청',won(p.amount),p.once?'한 주만':'매주 목표를 달성할 때',true)+
 (p.status==='wait'?msg(closed?'이번 주 요청이 마감됐어요.':esc(p.note||m.note)):'')+desc('약속한 학습 조건','')+
 (isLead?planSummary()+link('calendar','달성 조건 확인'):sub('대표 후원자가 승인한 주간 계획을 모두 마치면 지급을 요청해요. 추가 후원자에게는 성공 여부만 표시돼요.'))+
 (p.status==='wait'&&closed?'':p.status==='wait'?sub('주중에 대표 후원자가 승인하면 다음 월요일에 시작해요. 승인 시 결제되는 금액은 없어요.')+
 memo('reply','응원 한마디','약속한 만큼만 차근차근 해 보자!')+link('reject:'+i,'이번에는 거절하기'):
 msg(term[p.status]+' · '+(p.status==='offer'?'학생의 답장을 기다려요.':p.status==='no'?'이번 요청은 거절했어요.':'이미 답한 요청이에요.')))+
 (p.status==='ok'?change+reviews+(isLead&&m.phase!=='pending'?desc('주간 학습 보고서',tag(percent(tasks)+'%'))+progressRows(tasks)+reportRows():'')+
 paid.filter(o=>o.p.name===p.name).map(o=>menu('go:pay:'+o.i+':'+o.j,fmt(o.w)+' 주 · '+term[o.p.status],won(o.p.amount))).join(''):''),
 p.status==='wait'&&!closed?'<div class="pair">'+b('counter:'+i,'조건 바꾸기','btn light')+b('approve:'+i,'약속 승인하기')+'</div>':'',false)
}
function payView(){
 const r=m.history[arg],p=r?.pay[arg2];if(!p)return go('family',true)
 display(heading('용돈 보내기','go:family',tag('후원자')),studentReturn()+hero(esc(p.name)+' · '+span(r.week),won(p.amount),'주간 목표 달성 · '+term[p.status],true)+
 (p.status==='due'?msg('송금 절차를 체험하는 화면이에요. 실제 돈은 이동하지 않아요.')+memo('cheer','응원 한마디','이번 주도 정말 잘했어!'):msg(p.status==='sent'?'학생이 입금을 확인하면 수령 완료로 바뀌어요.':'학생이 용돈을 받았어요.')+(p.thanks?sub('학생의 답장 · '+esc(p.thanks)):'')),
 p.status==='due'?b('paid','송금 기록 남기기'):b('go:family','후원함으로'),false)
}

const samples=['missions','missions','missions','missions','promise','missions','missions','missions','missions','missions','missions','week','missions','missions','records','records','promise','promise','missions','support/0','missions','promise','missions','support/0','support/0']
function lab(){
 display(heading('상황별 보기','go:missions'),sub('학생과 후원자가 같은 기록을 봅니다. 아래에서 선택한 예시는 내 미션과 별도로 시작해요.')+
 labels.map((v,i)=>([0,3,7,12,16,19].includes(i)?desc(({0:'신청 준비',3:'가족과 약속',7:'매일 학습',12:'주간 결과',16:'후원과 과정',19:'변경과 예외'})[i],''):'')+menu('demo:'+(i+1),v,[20,24,25].includes(i+1)?'후원자':'학생')).join(''),b('exitDemo','내 목업으로 돌아가기'),false)
}
function design(){
 display(heading('용돈 약속 안내','go:missions'),hero('나의 수업과 연결','하루 목표를 모아<br>주간 약속으로','쌤마다 오늘의 목표를 정하고, 수업 결과를 바탕으로 확인해요.')+
 panel('<h3>달성 기준</h3>'+sub('그날 약속한 목표를 모두 확인한 날만 달성으로 표시해요. 나의 수업에서 일정을 조정하거나 보충할 수 있어요.'))+
 panel('<h3>수령 확인</h3>'+sub('이 기기에서 후원자의 지급 기록을 확인한 뒤 받았다고 표시할 수 있어요. 실제 송금은 발생하지 않아요.')),b('hub:today','나의 수업 보기'),false)
}

function saveChanges(){
 const p=planFor(page==='edit')
 if(!group&&p.ids.some(i=>!courseIds().includes(i)))return error('진행 중인 수업을 다시 선택해 주세요.')
 if(!p.ids.length)return error('수업을 하나 이상 선택해 주세요.')

 if(page==='edit'){
  const {amount,...plan}=p
  m.change={amount,plan};m.changeReply='';levelDraft=null;go('promise')
 }else go('invite')
}
function approveAgreement(){
 activate(m)
 if(m.phase==='warm'||m.phase==='active')L.bindGoals(group,m)
}
function startOver(){
 expanded=false;levelDraft=null;filterMoney=0;const past=m.history
 m=initial();m.history=past;go('missions',true)
}
function endWeek(){
 if(issues(m).length)return popup('확인을 기다려 주세요',sub('대표 후원자가 학습 기록과 일정 요청을 확인한 후 이번 주 결과를 정할 수 있어요.'))
 if(percent(roll(m))!==100)return popup('주간 목표가 남았어요',sub('남은 과제가 있어요. 지금 마감하면 지급 요청 없이 이번 주가 끝나요.'),'closeWeek','미달성으로 마감')
 settle(m);go('missions')
}
function control(a,x,y,z){
 const i=Number(x),j=Number(y),p=m.people[i],conf=planFor(page==='edit')
 const r=m.history[i],pay=r?.pay[j]
 switch(a){
 case 'go':
  if(x==='records')filterMoney=0
  if(x==='edit'){expanded=false;levelDraft=null}
  if(x==='add')m.people=m.people.filter(v=>!v.inviting)
  return go(x+(y!=null?'/'+y:'')+(z!=null?'/'+z:''))
 case 'help':return help()
 case 'demo':{
  expanded=false;group=i;key='ssam-mission-v4-'+group;localStorage.removeItem('ssam-hub-v1-'+group);m=sample(group);levelDraft=null;filterMoney=0;returnRoom=null
  return go(samples[i-1])}
 case 'exitDemo':dlg.close();location.hash='missions';return
 case 'reset':return popup('미션 초기화',sub('지금 보고 있는 '+(group?'예시':'목업')+'의 학습과 지급 기록만 지워요. 공부방과 다른 예시는 유지돼요.'),'confirmedReset','초기화')
 case 'confirmedReset':m=sample(group);return go('missions')
 case 'tick':
  if(m.phase==='active'&&m.day===6)return endWeek()
  step(m);return go('missions')
 case 'expand':expanded=!expanded;return refresh()
 case 'pick':if(page!=='edit')m.picked=true;expanded=true;conf.ids=conf.ids.includes(i)?conf.ids.filter(id=>id!==i):[...conf.ids,i];return refresh()
 case 'all':if(page!=='edit')m.picked=true;conf.ids=conf.ids.length===courseIds().length?[]:courseIds();return refresh()
 case 'level':conf.level=i;return refresh()
 case 'amount':if(page==='edit')conf.amount=i;else m.people[0].amount=i;return refresh()
 case 'custom':{const v=page==='edit'?conf.amount:m.people[0].amount;return popup('주간 희망 용돈',num('cash',v)+amountButtons(v,'fill')+sub('약속한 과제를 모두 완료하면 요청할 금액이에요.'),'customOk','금액 적용')}
 case 'customOk':{
  const v=value('#cash');if(!valid(v))return error('1원부터 100만 원 사이로 입력해 주세요.')
  if(page==='edit')conf.amount=v;else m.people[0].amount=v
  return refresh()}
 case 'calendar':return conf.ids.length?viewPlan(conf):toast('먼저 수업을 골라 주세요.')
 case 'toInvite':case 'updatePlan':return saveChanges()
 case 'person':return personEdit(x)
 case 'name':$('#personName').value=x;return
 case 'once':chosen.once=!!i;return updateToggle(a,x)
 case 'fill':$('#cash').value=i.toLocaleString('ko-KR');return updateToggle(a,x)
 case 'remove':m.people.splice(editing,1);return refresh()
 case 'personSave':return savePerson()
  case 'compose':m.note=conf.ids.map(id=>courses[id][0]).join('·')+' 수업에서 쌤과 정한 목표를 일주일 동안 마칠게요. 용돈으로 응원해 주세요!';$('#letter').value=m.note;saveM();return
 case 'cancelAdd':m.people=m.people.filter(v=>!v.inviting);return go('promise')
 case 'send':
  if(page==='add'&&!m.people.some(v=>v.inviting))return error('후원자를 추가해 주세요.')
  m.people.forEach(p=>{if(p.inviting||page==='invite')p.note=m.note;delete p.inviting})
  if(m.phase==='new'){if(!group)m.plan.source='learning';m.phase='pending'}
  go(page==='add'?'promise':'missions');toast('이 기기의 가족 후원함에 저장했어요.');return
 case 'personView':return personDetails(i)
 case 'resend':p.status='wait';delete p.msg;delete p.offer;refresh();return toast('다시 요청했어요.')
 case 'drop':m.people.splice(i,1);return refresh()
 case 'oneoff':p.once=true;return refresh()
 case 'counter':
  chosen={...p,level:m.plan.level}
  return popup('조건 변경 제안', '<h3>주간 용돈</h3>'+num('cash',p.amount)+amountButtons(p.amount,'fill')+'<div class="toggle repeat">'+toggle('once:0','매주',!p.once)+toggle('once:1','한 주만',p.once)+'</div>'+memo('condition','학생에게 전할 말'),'submitCounter:'+i,'변경 조건 제안하기')

 case 'submitCounter':{
  if(!valid(value('#cash')))return error('1원부터 100만 원 사이로 입력해 주세요.')

  if(p.status!=='wait')return refresh()
  p.offer={amount:value('#cash'),once:chosen.once,level:chosen.level,msg:$('#condition').value};p.status='offer';return refresh()}
 case 'approve':if(p.status!=='wait')return
  p.msg=$('#reply').value;p.status='ok';approveAgreement();refresh();return toast('후원 약속을 승인했어요.')
 case 'agree':
  if(!p.offer||p.status!=='offer')return refresh()
  if(!i&&m.plan.source!=='learning')m.plan.level=p.offer.level
  p.once=p.offer.once;p.amount=p.offer.amount;p.msg=p.offer.msg;p.status='ok';delete p.offer;approveAgreement();return go('missions')
 case 'decline':p.status='no';delete p.offer;return refresh()
 case 'reject':return popup('거절 사유',memo('reason','학생에게 전할 말','공부량을 조금 줄여 볼까?'),'rejectOk:'+i,'답장하기')
 case 'rejectOk':if(p.status!=='wait')return refresh()
  p.msg=$('#reason').value;p.status='no';return refresh()
  case 'hub':saveM();return hub(x)
  case 'schedule':saveM();return hub('plan',add(m.week,i))

 case 'issue':return askIssue(x)
 case 'submitIssue':{
  const k=$('#missing')?.value,d=k?task(k).due:weekDay
  if(issues(m).some(t=>t.day===d&&t.key===k))return error('확인을 기다리고 있어요.')
  m.issues.push({type:x,day:d,key:k,msg:$('#reason').value});go('promise');return toast('대표 후원자에게 확인을 요청했어요.')}
 case 'resolve':{
  const z=m.issues[i];if(z.answer)return
  z.answer=j?'승인':'반려'
  if(j){
   const tasks=roll(m)
   if(z.type==='skip'){
    const affected=tasks.filter(t=>t.due===z.day&&!t.done)
    if(affected.length===tasks.length){delete z.answer;return toast('최소 한 과제는 남겨야 해요.')}
    affected.forEach(t=>m.moves[t.key]=-1)
   }else if(task(z.key)){
    if(!group&&m.plan.source==='learning'){
     if(tasks.length<2){delete z.answer;return toast('최소 한 목표는 남겨야 해요.')}
     m.moves[z.key]=-1
    }else m.progress[z.key]={n:task(z.key).qty}
   }
  }else if((group||m.plan.source!=='learning')&&z.type==='review')m.progress[z.key]={n:0}
  if(m.phase==='lost'&&j&&percent(roll(m))===100)m.phase='active'
  if(m.day===6&&(percent(roll(m))===100||m.history[0]?.week===m.week))settle(m)
  return refresh()}
 case 'change':if(i)m.next=m.change
  m.changeReply=i?'다음 주 변경을 승인했어요.':'변경 요청이 거절되어 기존 조건을 유지해요.';m.change=null;return refresh()
 case 'pause':return popup('잠시 쉬기',sub('이번 주에는 용돈을 요청하지 않아요. 다시 시작하면 다음 월요일부터 새로 공부해요.')+field('reason','쉬는 이유','가족 여행',45),'pauseOk','이번 주 쉬기')
 case 'pauseOk':m.reason=$('#reason').value;m.phase='paused';return go('missions')
 case 'resume':m.phase='warm';m.week=add(m.week,7);if(m.week<=date())m.week=add(monday(),7);m.day=0;m.progress={};m.free={};m.moves={};m.issues=[];L.bindGoals(group,m);return go('missions')
 case 'stop':return popup('반복 약속 종료',sub('진행 중인 미션이 종료됩니다. 이미 마감한 주의 지급 내역은 남아요.'),'stopOk','종료하기')
 case 'stopOk':m.phase='ended';return go('missions')
 case 'revise':return popup('신청 내용 수정','기존 요청을 거두고 수업과 금액을 다시 정해요. 후원자와 작성한 문구는 그대로 남아요.','reviseOk','수정하기')
 case 'reviseOk':
  m.phase='new';m.picked=true;m.people=m.people.map(v=>pledge(v.name,v.amount,v.once));expanded=false;return go('missions')
 case 'restart':if(m.phase==='ended')return startOver();return popup('새로 신청할까요?',sub('현재 요청을 취소하고 새로 작성해요. 지난 주간 기록은 유지돼요.'),'restartOk','새로 시작')
 case 'restartOk':return startOver()
 case 'finish':return endWeek()
 case 'closeWeek':settle(m);return go('missions')
 case 'upcoming':{
  const preview=structuredClone(m)
  next(preview)
  const once=approved(m).filter(v=>v.once)
  return popup('다음 주 약속',line('기간',span(preview.week))+planSummary(preview.plan)+
   desc('계속 후원하는 가족','')+preview.people.map(v=>line(esc(v.name),won(v.amount))).join('')+line('다음 주 목표 용돈',won(total(preview.people)))+
   (once.length?msg(once.map(p=>esc(p.name)).join(' · ')+' 후원은 이번 주로 끝나요. 이미 요청한 용돈은 기록에서 확인할 수 있어요.'):'')+
   (m.change?msg('아직 승인되지 않은 변경 요청은 포함하지 않았어요.'):''))
 }
 case 'next':if(issues(m).length)return toast('대표 후원자의 확인을 기다리고 있어요.')
  if(m.change)return popup('변경 요청 답장 대기',sub('아직 후원자가 답하지 않았어요. 지금 시작하면 변경 요청을 취소하고 원래 조건을 이어 가요.'),'nextConfirmed','원래 조건으로 시작')
 case 'nextConfirmed':
  next(m);if(m.phase==='ended')return startOver();L.bindGoals(group,m);return go('missions')
 case 'remind':pay.reminded=true;return refresh()
 case 'receive':return popup('용돈을 받았나요?',line(esc(pay.name),won(pay.amount))+sub('받았다고 확인하면 수령 내역에 반영돼요.'),'receiveOk:'+i+':'+j,'받았어요')
 case 'receiveOk':if(pay.status!=='sent')return refresh()
  pay.status='paid';pay.receivedAt=date();refresh();return control('thank',x,y)
 case 'thank':return popup('감사 인사',memo('thanks',esc(pay.name)+'에게','응원해 줘서 고마워요!'),'thanks:'+x+':'+y,'인사 남기기')
 case 'thanks':pay.thanks=$('#thanks').value;refresh();return toast('감사 인사를 남겼어요.')
 case 'filterMoney':filterMoney=i;return refresh()
 case 'paid':{
  const amt=m.history[arg].pay[arg2]
  if(amt.status!=='due')return
  amt.status='sent';amt.message=$('#cheer').value;refresh();return toast('예시 송금을 기록했어요.')}
 case 'privacy':return popup('후원자가 보는 내용',line('대표 후원자','학습 계획, 과목별 결과, 확인 요청')+line('추가 후원자','자신의 금액과 달성 여부')+sub('이 목업에서는 한 기기에서 각 역할을 전환해 볼 수 있어요.'))
 }
}
function updateToggle(a,x){
 dlg.querySelectorAll('[data-m^="'+a+':"]').forEach(el=>{const on=el.dataset.m===a+':'+x;el.classList.toggle('on',on);el.setAttribute('aria-pressed',on)})
}
document.addEventListener('input',e=>{if(e.target.id==='letter'){m.note=e.target.value;saveM()}})
document.addEventListener('click',e=>{
 const item=e.target.closest('[data-m]');if(!item)return
 control(...item.dataset.m.split(':'))
})
window.addEventListener('storage',e=>{
 if(e.key===key&&e.newValue){m=JSON.parse(e.newValue);render();return}
 if(!group&&['ssam-hub-v1-0','ssam-linked-courses-v1','ssam-week-2'].includes(e.key)){
  courses.splice(0,courses.length,...L.courses())
  if(e.key==='ssam-week-2')state=L.read(e.key,{rooms:[]})
  if(['missions','support','family'].includes(page)&&!dlg.open)render()
 }
})
window.addEventListener('pageshow',e=>{if(e.persisted){group=-1;route()}})
window.addEventListener('hashchange',route)
function navigate(n){
 if(n===3){tab=0;return go('together')}
 if(n===4)return go('missions')
 return hub()
}

route()
return {navigate,course:studyCourse,help}
})()
