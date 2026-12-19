const weeklyApp=(()=>{
'use strict'
const {labels,levels,date,add,dow,monday,fmt,span,initial,roll,today,percent,remaining,total,approved,minutes,issues,settle,activate,next,step,sync,move,sample,pledge}=Week
const {spec,quiz,modes}=lessons
const foot=$('#foot'),nav=$('#nav'),desk=$('#desk'),main=screenEl
const types=['수학','영어','국어','수학','과학','정보']
const personNames=['엄마','아빠','할머니','할아버지','이모','삼촌','보호자']
const term={wait:'답장 대기',ok:'약속 완료',no:'거절',offer:'변경 제안',sent:'수령 확인 필요',due:'지급 대기',paid:'수령 완료'}
const phase={new:'시작 전',pending:'약속 조율 중',warm:'시작 대기',active:'진행 중',paused:'잠시 쉬는 중',won:'목표 달성',lost:'목표 미달',ended:'약속 종료'}
Object.assign(paths,{back:'M15 5l-7 7 7 7',clock:'M22 12a10 10 0 1 0-20 0 10 10 0 1 0 20 0M12 6v6l4 2',calendar:'M4 5h16v16H4ZM8 3v4m8-4v4M4 10h16M8 15h2m4 0h2',heart:'M12 21S2 14 2 8a5 5 0 0 1 10-1 5 5 0 0 1 10 1c0 6-10 13-10 13Z',edit:'M4 16 17 3l4 4L8 20l-5 1ZM14 6l4 4',check:'M3 12a9 9 0 1 0 18 0 9 9 0 0 0-18 0M8 12l3 3 5-6',menu:'M4 6h16M4 12h16M4 18h16',list:'M9 6h12M9 12h12M9 18h12M3 6h1M3 12h1M3 18h1'})
const courseIds=()=>[...new Set([...state.rooms.map(r=>r.i),1,0,2,4,...m.plan.ids])]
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
 return '<div class="tabs">'+[['missions','오늘'],['promise','약속'],['records','기록']].map(([a,l])=>b('go:'+a,l,page===a?'active':'')).join('')+'</div>'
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
   if(!group&&state.rooms.length)m.plan.ids=[state.rooms[0].i]
  }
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
 popup('용돈미션 안내','<div class="mini">'+guideButtons()+'</div><h3>이렇게 진행돼요</h3>'+sub('강좌와 공부량을 정해 가족에게 요청해요. 첫 후원자가 승인하면 월요일에 시작해요. 일요일까지 조정된 주간 과제를 모두 완료하면 용돈을 요청해요.')+
 msg('검토용 목업이에요. AI 수업과 메시지, 지급은 예시이며 브라우저 안에서만 기록돼요. 후원자 탭에서 답장을 체험할 수 있어요.')+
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
 if(page==='study')return study()
 if(page==='result')return completed()
 if(page==='report'&&m.history[arg])return report(m.history[arg])
 if(page==='records')return records()
 if(page==='edit'&&['active','warm','paused'].includes(m.phase)&&!m.people[0]?.once)return planning(true)
 if(page==='invite'&&m.phase==='new'&&m.plan.ids.length&&minutes(m.plan)<=180)return invite()
 if(page==='add'&&['pending','warm','active'].includes(m.phase))return invite(true)
 if(page==='week'&&['active','warm'].includes(m.phase))return schedule()
 if(m.phase==='new')return planning(false)
 if(page==='promise')return promises()
 dashboard()
}
const planFor=edit=>edit?(levelDraft||=JSON.parse(JSON.stringify({...m.plan,amount:m.people[0]?.amount||10000}))):m.plan
function planning(edit){
 const p=planFor(edit),mins=minutes(p),amt=edit?p.amount:m.people[0].amount
 const list=courseIds().map(id=>toggle('pick:'+id,course(id,courses[id][2],courses[id][0]+' · '+courses[id][1]+' 쌤','<span class="checkmark">'+icon('ok')+'</span>'),p.ids.includes(id),'classpick')).join('')
 const picks=expanded||!p.ids.length?'<div class="courses">'+list+'</div><div class="row">'+link('all',p.ids.length===courseIds().length?'선택 해제':'전체 선택')+(p.ids.length?link('expand','선택 완료'):'')+'</div>':
 b('expand',p.ids.map(i=>course(i,courses[i][2],courses[i][0]+' · '+courses[i][1]+' 쌤',icon('chev'))).join(''),'picked')
 const diff='<div class="toggle levels">'+levels.map((l,i)=>toggle('level:'+(i+1),l,p.level===i+1)).join('')+'</div>'
 const hero='<div class="welcome">'+art(true)+'<div class="eyebrow">우리 가족의 주간 약속</div><h2>매일 쌤과 공부하고<br>용돈을 받아요</h2></div>'
 display(heading(edit?'다음 주 약속':'용돈미션',edit?'go:promise':'',edit?'':steps(1)),
 (edit?msg('대표 후원자가 승인하면 다음 주 월요일에 바뀌어요.'):hero+parentAccess())+
 desc(edit?'다음 주 수업':!group&&!m.picked&&!state.rooms.length?'추천 수업으로 시작하기':'내 수업으로 미션 만들기',p.ids.length?link('expand',expanded?'접기':'수업 추가·변경'):'')+picks+
 desc('하루 공부량',link('calendar','주간 계획 보기'))+diff+
 '<div class="estimate" aria-live="polite">'+(p.ids.length?'<b>평일 약 '+mins+'분</b>'+sub(p.ids.map(i=>{const t=spec(p,i,0);return courses[i][0]+' '+t.qty+t.unit}).join(' · ')):'수업을 하나 이상 선택해 주세요.')+'</div>'+
 desc(edit||m.people.length>1?'대표 후원자에게 요청할 금액':'일주일에 얼마를 받을까요?',link('custom','직접 입력'))+
 amountButtons(amt,'amount')+sub('선택한 수업의 주간 과제를 모두 마치면 후원자에게 용돈을 요청해요.')+
 (m.history.length?menu('go:records','지난 기록'):''),
 '<div class="summary"><span>'+(mins>180?'180분 초과':p.ids.length+'과목 · 평일 '+mins+'분')+'</span>'+b('custom','주 '+won(amt)+' '+icon('edit'),'changeAmt')+'</div>'+b(edit?'updatePlan':'toInvite',edit?'변경 요청하기':'후원자 고르기'),!edit)
}
function planSummary(p=m.plan,brief=false){
 return '<div class="planSummary"><strong>'+p.ids.map(i=>courses[i][0]).join(' · ')+'</strong>'+sub(levels[p.level-1]+' · 평일 약 '+minutes(p)+'분 · 월~일')+(brief?'':p.ids.map(i=>{const t=spec(p,i,0);return line(courses[i][2],t.qty+t.unit)}).join(''))+'</div>'
}
function viewPlan(p){
 popup('일주일 학습 계획',planSummary(p,true)+days.map((d,i)=>'<div class="overview"><b>'+d+'요일 · '+spec(p,p.ids[0],i).name+'</b><b>'+minutes(p,i)+'분</b>'+sub(p.ids.map(id=>{let t=spec(p,id,i);return courses[id][0]+' '+t.qty+t.unit}).join(' · '))+'</div>').join('')+sub('토요일과 일요일은 평일보다 가볍게 공부해요.'))
}
function invite(addOnly=false){
 const people=addOnly?m.people.filter(p=>p.inviting):m.people
 display(heading(addOnly?'후원자 추가':'용돈 조르기',addOnly?'cancelAdd':'go:missions',addOnly?'':steps(2)),
 panel(planSummary(m.plan,true)+link('calendar','요일별 공부량 확인'))+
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
 if(m.part%4!==3)return ''
 const results=m.history.filter(r=>r.week<m.week).slice(0,3)
 const count=results.filter(r=>r.ok).length+(finished&&m.phase==='won'?1:0)
 return panel('<h3>'+(finished?'4주 학습 결과':'4주 과정 · 마지막 주')+'</h3>'+sub((finished?'4주 중 '+count+'주 목표 달성':'지난 3주 중 '+count+'주 목표 달성')+' · '+fmt(add(m.week,-21))+' ~ '+fmt(add(m.week,6)))+bar(count*25)+sub(finished?'다음 주에는 같은 강좌의 새로운 문제로 연습해요.':'이번 주를 마치면 4주간의 결과를 함께 확인할 수 있어요.')+link('go:records','주차별 결과 보기'))
}
const weeklyCard=()=>{
 const a=roll(m)
 return '<div class="weekcard">'+desc('이번 주 약속',link('go:week','일정 보기'))+'<div class="row"><b>'+won(total(approved(m)))+'</b><small>'+a.filter(t=>t.done).length+' / '+a.length+'개 · '+percent(a)+'%</small></div>'+bar(percent(a))+dateStrip()+
 sub(span(m.week)+' · 주간 과제를 모두 마치면 지급 요청')+'</div>'+courseWrap(false)
}
function taskRow(t,action=true){
 const pct=Math.floor(100*t.n/t.qty)
 return b(action?'lesson:'+t.key:'details:'+t.key,course(t.id,courses[t.id][2],courses[t.id][1]+' 쌤 · '+(t.due===t.day?t.name:days[t.day]+'요일 보충'),t.done?tag('완료'):'<div class="end"><b>'+t.n+' / '+t.qty+t.unit+'</b>'+sub('약 '+remaining([t])+'분')+'</div>')+(!t.done&&pct?bar(pct):''),'lesson')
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
   panel(planSummary(m.plan,true)+link('calendar','요일별 계획 보기'))+msg(esc(m.note))
  act=all.some(x=>x.status==='offer')?b('personView:'+all.findIndex(x=>x.status==='offer'),'변경 조건 확인하기'):p.status==='no'?b('revise','신청 내용 수정하기'):b('go:promise','요청 내용 보기','btn light')
 }else if(m.phase==='warm'){
  body=hero('승인 완료 · '+won(total(approved(m))),fmt(m.week)+' 월요일에<br>시작해요','이번 주는 자유롭게 연습해요.',true)+desc('시작 전 연습',link('calendar','주간 계획'))+sub('연습 기록은 첫 주 달성률에 포함되지 않아요.')+m.plan.ids.map(i=>taskRow(freeTask(i))).join('')+line('첫 지급 요청일',fmt(add(m.week,6))+' 일요일')
  const first=m.plan.ids.find(id=>!freeTask(id).done)
  act=first==null?b('go:week','첫 주 일정 보기'):b('free:'+first,types[first]+' 연습하기')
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
  const due=left[0],end=!left.length, offer=m.people.findIndex(p=>p.status==='offer')
  const header=days[m.day]+'요일 · '+fmt(add(m.week,m.day))+(m.part%4===3?' · 4주차':'')
  const dailyPct=!a.length?0:!left.length?100:Math.min(99,Math.floor(a.reduce((n,t)=>n+t.n/t.qty,0)*100/a.length))
  const progress='<div class="ring" style="--arc:'+dailyPct+'%"><div><b>'+dailyPct+'%</b><small>오늘 진도</small></div></div>'
  body='<div class="todaybox '+(end?'mint':'')+'"><div class="row"><div><div class="eyebrow">'+header+'</div><h2>'+(end?a.length?'오늘 목표 달성!':'오늘은 쉬는 날':'오늘 과제 '+left.length+'개 남았어요')+'</h2>'+sub(!a.length?'오늘은 예정된 과제가 없어요.':end?done+'개 완료 · '+(a.reduce((n,x)=>n+x.min,0))+'분 분량':done+' / '+a.length+'개 완료 · 약 '+remaining(left)+'분 남음')+'</div>'+(a.length?progress:icon('face'))+'</div>'+
  (!end?b('lesson:'+due.key,types[due.id]+(due.n?' 이어서 공부하기':' 공부하기')):late.length?b('recover','밀린 과제 보충하기'):m.day===6?b('finish','주간 결과 확인하기'):link('schedule:'+(m.day+1),'내일 일정 미리 보기'))+'</div>'+
  (late.length&&!end?menu('recover','밀린 과제 '+late.length+'개','보충하기','clock'):'')+
  (offer!==-1?menu('personView:'+offer,'새 후원 조건이 왔어요','확인','heart'):'')+
  (issues(m).length?msg('학습 기록이나 일정 변경을 후원자가 확인하고 있어요.'):'')+
  (end&&a.length?dailyFeedback(a):'')+
  (a.length?desc('오늘의 수업',link('go:week','일정 조정'))+a.map(t=>taskRow(t)).join(''):'')+weeklyCard()
 }
 display(top(),body+(m.phase==='pending'?'':parentAccess()),act)
}
function dailyFeedback(a){
 const misses=a.reduce((n,t)=>n+(t.miss?.length||0),0)
 const tomorrow=roll(m).filter(t=>t.due===m.day+1)
 return '<div class="coach">'+icon('face')+'<div><b>쌤의 한마디</b>'+sub((misses?'틀렸던 '+misses+'개를 다시 맞혔어요. ':'오늘 과제를 끝까지 해냈어요. ')+(tomorrow.length?'내일은 '+tomorrow[0].name+'부터 시작해요.':'이번 주 기록을 확인해 보세요.'))+'</div></div>'
}
function promises(){
 const live=['active','warm','paused'].includes(m.phase)
 const ongoing=['pending','active','warm'].includes(m.phase)
 display(top(),hero(phase[m.phase],won(total(approved(m))),m.phase==='pending'?'승인된 금액 · 요청 '+won(total(m.people)):'승인한 후원자 '+approved(m).length+'명')+
 desc('후원자',ongoing?link('go:add','후원자 추가'):'')+m.people.map((p,i)=>personRow(p,i)).join('')+parentAccess()+
 desc('학습 조건',link('calendar','계획 보기'))+planSummary()+sub('일요일까지 보충과 승인된 예외를 반영한 과제를 모두 마치면 지급을 요청해요.')+
 (m.change?msg('다음 주 변경 요청에 대한 답장을 기다리고 있어요.'):'')+
 (m.next?msg('다음 주부터 '+levels[m.next.plan.level-1]+' · 대표 후원 금액 '+won(m.next.amount)):'')+
 (m.changeReply?msg(esc(m.changeReply)):'')+
 (['active','warm'].includes(m.phase)?menu('go:week','학습 일정과 보충','', 'calendar'):'')+
 (live&&!m.people[0]?.once?menu('go:edit','다음 주 강좌·난이도·용돈 변경','','edit'):'')+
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
  panel('<h3>새로운 제안</h3>'+line('금액',won(o.amount))+line('후원 기간',o.once?'한 주만':'매주')+(!i?line('평일 공부',minutes(m.plan)+'분 → '+minutes({...m.plan,level:o.level})+'분'):'')+sub(esc(o.msg)))+b('agree:'+i,'제안 수락하기')+b('decline:'+i,'거절하기','btn light'):'')+
 (['wait','no'].includes(p.status)&&['pending','active','warm'].includes(m.phase)?b('resend:'+i,'다시 요청하기','btn light')+(i?link('drop:'+i,'요청 취소'):''):'')+
 (p.status==='ok'&&!p.once&&i>0&&['active','warm'].includes(m.phase)?link('oneoff:'+i,'이번 주까지만 후원받기'):''))
}
function schedule(){
 if(!m.plan.ids.length)return go('missions',true)
 const tasks=roll(m),day=weekDay??m.day,a=tasks.filter(t=>t.due===day),live=m.phase==='active'
 const late=tasks.filter(t=>!t.done&&t.due<m.day),mode=lessons.modes[m.plan.mode]
 display(heading('주간 일정','go:missions'),desc(span(m.week),tag(mode,'violet'))+
 '<div class="datebar options">'+days.map((d,i)=>toggle('selectDay:'+i,d+'<b>'+Number(add(m.week,i).slice(-2))+'</b>',day===i,'datechoice')).join('')+'</div>'+
 desc(days[day]+'요일'+(day===m.day?' · 오늘':''),'<small>남은 분량 약 '+remaining(a)+'분</small>')+
 (a.length?a.map(t=>taskRow(t,live&&day===m.day)).join(''):sub('예정된 공부가 없어요.'))+
 (live&&late.length?menu('recover','밀린 과제 '+late.length+'개 보충'):'')+
 (live&&day>=m.day&&a.some(t=>!t.done)?
 (day<6?menu('move','이날 공부를 남은 날로 나누기','','calendar'):'')+menu('issue:skip','몸이 아파요 · 일정 제외 요청'):'')+
 (live?menu('issue:record','학습 기록 확인 요청'):'')+
 desc('공부 방식','')+'<div class="toggle">'+modes.map((v,i)=>toggle('mode:'+i,v,m.plan.mode===i)).join('')+'</div>'+sub('공부 분량과 주간 목표는 유지하고, 요일별 연습 유형을 바꿔요.'))
}

function freeTask(id){
 const t=spec(m.plan,id,m.day),p=m.free[t.key]||{}
 return {...t,key:'f'+t.key,n:p.n||0,done:p.n>=t.qty,due:m.day,miss:p.miss||[]}
}
function task(k){
 if(!k)return null
 if(/^f[0-5]-[0-6]$/.test(k))return freeTask(+k[1])
 return roll(m).find(t=>t.key===k)
}
function studyCourse(id){
 const t=m.phase==='active'&&today(m).find(t=>t.id===id&&!t.done)
 const done=m.phase==='active'&&today(m).find(t=>t.id===id&&t.done)
 if(page==='together'){returnRoom=id;origin='together'}
 else {origin='missions';returnRoom=null}
 if(t||done)return go('study/'+(t||done).key)
 if(m.phase==='active'&&m.plan.ids.includes(id))return popup('일정 확인','오늘 이 수업의 과제가 없어요. 연습은 주간 과제와 따로 기록돼요.','free:'+id,'자유 연습하기')
 go('study/f'+id+'-'+m.day)
}
function study(){
 const t=task(arg)
 if(!t||(!arg.startsWith('f')&&(m.phase!=='active'||t.due!==m.day)))return go('missions',true)
 if(t.done)return completed()
 const q=quiz(t,t.n,m.plan.level,m.part)
 const h=heading(courses[t.id][1]+' 쌤','leaveLesson')
 display(h,'<div class="row"><b>'+courses[t.id][2]+'</b>'+tag(arg.startsWith('f')?'자유 연습':'미션 연결')+'</div>'+
 '<div class="row mt"><small>'+t.name+'</small><b class="purple">'+(t.n+1)+' / '+t.qty+'</b></div>'+bar(t.n/t.qty*100)+
 '<div class="exercise">'+sub(q.lead)+'<h2>'+esc(q.q)+'</h2></div>'+
 q.answers.map((v,i)=>b('answer:'+i,'<span>'+(i+1)+'</span>'+esc(v),'option')).join('')+
 '<div class="coach" id="response" role="status">'+icon('face')+'<div>'+sub('헷갈려도 괜찮아요. 틀리면 힌트를 보고 다시 풀어 보세요.')+'</div></div>',
 link('leaveLesson','여기까지 저장하고 쉬기'),false)
}
function checkAnswer(i){
 if(page!=='study'||answer==='correct')return
 const t=task(arg)
 if(!t||t.done)return
 const q=quiz(t,t.n,m.plan.level,m.part),practice=arg.startsWith('f'),bag=practice?m.free:m.progress,k=practice?arg.slice(1):arg
 const p=bag[k]||={n:0,miss:[],wrong:0}
 main.querySelectorAll('.option').forEach((el,j)=>{el.classList.toggle('wrong',i===j&&i!==q.right);el.classList.toggle('rightanswer',i===j&&i===q.right)})
 if(i!==q.right){
  p.miss=[...new Set([...(p.miss||[]),p.n])];p.wrong=(p.wrong||0)+1
  $('#response').innerHTML=icon('face')+'<div><b>다시 풀어 볼까요?</b>'+sub(esc(q.hint))+'</div>'
  saveM();return
 }
 answer='correct';p.n++;saveM()
 if(p.n===t.qty){
  if(!practice&&m.day===6&&percent(roll(m))===100&&!issues(m).length)settle(m)
  return go('result/'+arg,true)
 }
 main.querySelectorAll('.option').forEach(el=>el.disabled=true)
 $('#response').innerHTML=icon('face')+'<div><b>정답이에요!</b>'+sub(esc(q.hint))+'</div>'
 foot.innerHTML='<div class="actionbar">'+b('continue','다음 문제')+'</div>'
 foot.querySelector('button').focus({preventScroll:true})
}
function completed(){
 const t=task(arg);if(!t||!t.done)return go('missions',true)
 const a=today(m),left=a.filter(x=>!x.done),free=arg.startsWith('f'),end=!left.length
 const overview=end&&!free?a.map(z=>types[z.id]+' '+z.qty+z.unit).join(' · '):t.qty+t.unit+' · 약 '+t.min+'분 분량'
 const body=hero(free?'자유 연습 완료':end?'오늘 과제 '+a.length+'개 완료':'오늘 과제 '+(a.length-left.length)+' / '+a.length+'개',free?'연습을 마쳤어요':end?'오늘 목표 100%':types[t.id]+' 완료!',overview,true)+
 (free?msg('연습 기록은 주간 약속에 포함되지 않아요.'):end?dailyFeedback(a):'<div class="coach">'+icon('face')+'<div><b>쌤의 한마디</b>'+sub((t.miss.length?'다시 풀어 맞힌 '+t.miss.length+'개도 확인했어요. ':'이번 과제를 마쳤어요. ')+'남은 '+left.length+'개는 약 '+remaining(left)+'분이면 돼요.')+'</div></div>')+
 (t.miss?.length?menu('reviewWrong:'+arg,'다시 맞힌 문제',t.miss.length+'개','book'):'')+
 (!free&&left.length?desc('다음 수업','')+taskRow(left[0]):'')+
 (!free?line('주간 달성률',percent(roll(m))+'%')+bar(percent(roll(m))):'')+
 (returnRoom!=null?link('backRoom','공부방으로 돌아가기'):'')
 display(heading('학습 완료','go:missions'),body,(!free&&!end?b('lesson:'+left[0].key,types[left[0].id]+' 이어서 공부하기')+link('go:missions','잠깐 쉬기'):b('go:missions',m.phase==='won'?'주간 결과 보기':'미션으로 돌아가기')),false)
}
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
  desc('학습 결과','')+progressRows(r.tasks)+line('완료한 분량의 예상 시간',r.tasks.reduce((n,t)=>n+(t.done?t.min:0),0)+'분')+sub(r.ok?'주간 학습을 모두 마쳤어요. 다음 주에도 같은 리듬으로 이어 가요.':'어려웠던 과제는 다음 계획에서 분량을 조정해 보세요.')+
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
 (isLead?planSummary()+link('calendar','요일별 계획 확인'):sub('대표 후원자가 승인한 주간 계획을 모두 마치면 지급을 요청해요. 추가 후원자에게는 성공 여부만 표시돼요.'))+
 (p.status==='wait'&&closed?'':p.status==='wait'?sub('주중에 대표 후원자가 승인하면 다음 월요일에 시작해요. 승인 시 결제되는 금액은 없어요.')+
 memo('reply','응원 한마디','약속한 만큼만 차근차근 해 보자!')+link('reject:'+i,'이번에는 거절하기'):
 msg(term[p.status]+' · '+(p.status==='offer'?'학생의 답장을 기다려요.':p.status==='no'?'이번 요청은 거절했어요.':'이미 답한 요청이에요.')))+
 (p.status==='ok'?change+reviews+(isLead&&m.phase!=='pending'?desc('주간 학습 보고서',tag(percent(tasks)+'%'))+progressRows(tasks):'')+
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
 const groups=[
 ['첫 방문과 신청','처음부터 달성률과 지급 기록이 보여 신청 경로가 숨었습니다.','수강 강좌와 난이도를 바꾸며 평일 분량과 주당 용돈을 비교합니다. 두 번째 화면에서 한 명 이상의 후원자와 금액, 반복 여부, 메시지를 확인합니다.',1],
 ['후원자 답장','학생이 자기 요청을 승인하거나 직접 지급하는 화면이 섞였습니다.','학생은 요청과 조건 수락을 담당합니다. 첫 후원자는 학습 조건과 예외를 확인하고, 추가 후원자는 자신의 금액과 횟수를 정합니다. 제안은 학생이 동의해야 반영됩니다.',5],
 ['오늘의 공부','주간 통계와 설정이 수업보다 앞섰습니다.','오늘은 남은 과목과 시간, 다음 수업을 먼저 보여줍니다. 약속에는 후원자와 조건을, 기록에는 주간 성적과 지급 내역을 모았습니다.',8],
 ['수업 연결','탭마다 별개로 공부해 같은 과제를 다시 풀어야 했습니다.','내 수업, 1:1 쌤, 함께 공부방의 같은 강좌에서 과제 진도를 공유합니다. 정답만 진도에 포함하고 오답은 힌트와 복습으로 연결합니다. 과목이 끝나면 다음 수업으로 바로 이어집니다.',9],
 ['일정과 보충','미완료와 결석을 구분하기 어려웠습니다.','미룬 과제는 다시 배치해도 주간 개수가 줄지 않습니다. 하루 예상 학습은 180분까지입니다. 대표 후원자가 승인한 일정 제외만 미완료 과제에서 뺍니다. 확인 중인 기록은 정산을 보류합니다.',10],
 ['성공과 정산','오늘의 완료, 주간 달성, 실제 수령을 한 수치로 판단하기 어려웠습니다.','과목별 하루 분량 하나가 과제 한 개입니다. 오늘 진도는 과제별 진행률의 평균입니다. 주간 달성률은 전부 끝낸 과제만 셉니다. 일요일에 주간 과제를 모두 채우면 후원자별 지급을 요청하고, 학생의 수령 확인 후 받은 금액에 합산합니다.',15],
 ['다음 주와 종료','이번 주 학습 중 다음 조건을 바꾸면 기준이 모호했습니다.','한 주 후원은 다음 주에 빠집니다. 매주 후원은 이어지고, 승인한 변경은 다음 주에만 적용합니다. 쉬거나 종료해도 지난 지급 기록은 남습니다.',22]]
 display(heading('용돈미션 설계','go:missions'),hero('쌤 · 서비스 설계','공부는 한 번만,\n기록은 함께'.replace('\n','<br>'),'학생과 후원자의 한 주')+
 msg('검토용 목업입니다. 이 브라우저의 예시 강좌와 가족을 사용하며 실제 AI 호출, 메시지 발송, 결제는 없습니다. 도움말에서 역할과 날짜를 바꿀 수 있어요.')+
 groups.map(([name,issue,decision,id])=>'<article><h2>'+name+'</h2>'+sub(issue)+'<p>'+decision+'</p>'+link('demo:'+id,'이 상황 살펴보기')+'</article>').join(''),b('go:lab','25가지 상황 보기'),false)
}
function saveChanges(){
 const p=planFor(page==='edit')
 if(!p.ids.length)return error('수업을 하나 이상 선택해 주세요.')
 if(minutes(p)>180)return error('하루 180분 이내로 과목이나 난이도를 조정해 주세요.')
 if(page==='edit'){
  const {amount,...plan}=p
  m.change={amount,plan};m.changeReply='';levelDraft=null;go('promise')
 }else go('invite')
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
  expanded=false;group=i;key='ssam-mission-v4-'+group;m=sample(group);levelDraft=null;filterMoney=0;returnRoom=null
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
 case 'compose':m.note=conf.ids.map(id=>courses[id][0]).join('·')+' 수업을 평일에 '+minutes(conf)+'분씩 듣고 주말에는 복습할게요. 일주일 약속을 지키면 용돈으로 응원해 주세요!';$('#letter').value=m.note;saveM();return
 case 'cancelAdd':m.people=m.people.filter(v=>!v.inviting);return go('promise')
 case 'send':
  if(page==='add'&&!m.people.some(v=>v.inviting))return error('후원자를 추가해 주세요.')
  m.people.forEach(p=>{if(p.inviting||page==='invite')p.note=m.note;delete p.inviting})
  if(m.phase==='new')m.phase='pending'
  go(page==='add'?'promise':'missions');toast('목업의 가족 후원함에 도착했어요.');return
 case 'personView':return personDetails(i)
 case 'resend':p.status='wait';delete p.msg;delete p.offer;refresh();return toast('다시 요청했어요.')
 case 'drop':m.people.splice(i,1);return refresh()
 case 'oneoff':p.once=true;return refresh()
 case 'counter':
  chosen={...p,level:m.plan.level}
  return popup('조건 변경 제안',(!i?'<h3>학습 난이도</h3><div class="toggle">'+levels.map((v,k)=>toggle('offerLevel:'+(k+1),v,k+1===chosen.level)).join('')+'</div><p id="offerTime">평일 약 '+minutes(m.plan)+'분</p>':'')+'<h3>주간 용돈</h3>'+num('cash',p.amount)+amountButtons(p.amount,'fill')+'<div class="toggle repeat">'+toggle('once:0','매주',!p.once)+toggle('once:1','한 주만',p.once)+'</div>'+memo('condition','학생에게 전할 말',$('#reply').value),'submitCounter:'+i,'변경 조건 제안하기')
 case 'offerLevel':chosen.level=i;$('#offerTime').textContent='평일 약 '+minutes({...m.plan,level:i})+'분';return updateToggle(a,x)
 case 'submitCounter':{
  if(!valid(value('#cash')))return error('1원부터 100만 원 사이로 입력해 주세요.')
  if(minutes({...m.plan,level:chosen.level})>180)return error('평일 180분 이내로 조정해 주세요.')
  if(p.status!=='wait')return refresh()
  p.offer={amount:value('#cash'),once:chosen.once,level:chosen.level,msg:$('#condition').value};p.status='offer';return refresh()}
 case 'approve':if(p.status!=='wait')return
  p.msg=$('#reply').value;p.status='ok';activate(m);refresh();return toast('후원 약속을 승인했어요.')
 case 'agree':
  if(!p.offer||p.status!=='offer')return refresh()
  if(!i)m.plan.level=p.offer.level
  p.once=p.offer.once;p.amount=p.offer.amount;p.msg=p.offer.msg;p.status='ok';delete p.offer;activate(m);return go('missions')
 case 'decline':p.status='no';delete p.offer;return refresh()
 case 'reject':return popup('거절 사유',memo('reason','학생에게 전할 말','공부량을 조금 줄여 볼까?'),'rejectOk:'+i,'답장하기')
 case 'rejectOk':if(p.status!=='wait')return refresh()
  p.msg=$('#reason').value;p.status='no';return refresh()
 case 'lesson':{
  const selected=task(x)
  if(selected&&!selected.done&&!x.startsWith('f'))return navigate(2,selected)
  origin=page;returnRoom=null;return go('study/'+x)}
 case 'tutorTask':origin=page;returnRoom=null;return go('study/'+x)
 case 'free':origin='missions';returnRoom=null;return go('study/f'+i+'-'+m.day)
 case 'leaveLesson':if(origin==='together'&&returnRoom!=null)return control('backRoom')
  return go(origin==='week'?'week/'+m.day:'missions')
 case 'backRoom':origin='return';tab=1;go('together');return
 case 'answer':return checkAnswer(i)
 case 'continue':answer=null;return render()
 case 'reviewWrong':{
  const t=task(x);return popup('오답 복습',t.miss.map(z=>{let q=quiz(t,z,m.plan.level,m.part);return panel('<b>'+esc(q.q)+'</b>'+line('정답',esc(q.answers[q.right]))+sub(esc(q.hint)))}).join(''))}
 case 'selectDay':weekDay=i;return refresh()
 case 'schedule':return go('week/'+i)
 case 'mode':m.plan.mode=i;return refresh()
 case 'details':{
  const t=task(x);return popup(courses[t.id][2],line('예정일',days[t.due]+'요일')+line('학습 내용',t.name)+line('진행 상황',t.n+' / '+t.qty+t.unit)+sub(t.done?'확인한 과제예요.':t.due<m.day?'보충 학습으로 옮겨서 이어갈 수 있어요.':'해당 요일에 공부할 수 있어요.'))}
 case 'move':case 'recover':{
  const f=a==='recover',copy=structuredClone(m),e=move(copy,weekDay,f)
  return e?popup('일정 확인',sub(e)):popup('보충 일정 확인',roll(copy).filter(t=>t.due!==(m.moves[t.key]??t.day)).map(t=>line(courses[t.id][0],days[m.moves[t.key]??t.day]+'요일 → '+days[t.due]+'요일')).join('')+sub('목표 분량과 기존 진도는 유지돼요.'),'moveOk:'+Number(f),'이렇게 옮기기')}
 case 'moveOk':{
  const e=move(m,weekDay,!!i);go('missions');return toast(e||'일정을 옮겼어요.')}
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
   }else if(task(z.key))m.progress[z.key]={n:task(z.key).qty}
  }else if(z.type==='review')m.progress[z.key]={n:0}
  if(m.phase==='lost'&&j&&percent(roll(m))===100)m.phase='active'
  if(m.day===6&&(percent(roll(m))===100||m.history[0]?.week===m.week))settle(m)
  return refresh()}
 case 'change':if(i)m.next=m.change
  m.changeReply=i?'다음 주 변경을 승인했어요.':'변경 요청이 거절되어 기존 조건을 유지해요.';m.change=null;return refresh()
 case 'pause':return popup('잠시 쉬기',sub('이번 주에는 용돈을 요청하지 않아요. 다시 시작하면 다음 월요일부터 새로 공부해요.')+field('reason','쉬는 이유','가족 여행',45),'pauseOk','이번 주 쉬기')
 case 'pauseOk':m.reason=$('#reason').value;m.phase='paused';return go('missions')
 case 'resume':m.phase='warm';m.week=add(m.week,7);if(m.week<=date())m.week=add(monday(),7);m.day=0;m.progress={};m.free={};m.moves={};m.issues=[];return go('missions')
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
  next(m);if(m.phase==='ended')return startOver();return go('missions')
 case 'remind':pay.reminded=true;return refresh()
 case 'receive':return popup('용돈을 받았나요?',line(esc(pay.name),won(pay.amount))+sub('받았다고 확인하면 수령 내역에 반영돼요.'),'receiveOk:'+i+':'+j,'받았어요')
 case 'receiveOk':if(pay.status!=='sent')return refresh()
  pay.status='paid';refresh();return control('thank',x,y)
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
window.addEventListener('storage',e=>{if(e.key===key&&e.newValue){m=JSON.parse(e.newValue);render()}})
window.addEventListener('hashchange',route)
function navigate(n,selected=null){
 if(n===3){tab=0;return go('together')}
 if(n===4)return go('missions')
 if(n===0)return popup('쌤 홈',sub('용돈미션과 연결된 수업으로 이동할 수 있어요.')+menu('go:missions','용돈미션')+menu('go:together','함께 공부방'))
 const a=m.phase==='active'?today(m):[]
 popup(n===1?'내 수업':'1:1 쌤',sub('오늘의 미션과 같은 강좌에서 공부하면 진도가 함께 기록돼요.')+courseIds().map(id=>{
 const chosen=selected?.id===id
 const t=chosen?selected:a.find(x=>x.id===id&&!x.done)||a.find(x=>x.id===id)
 const action=chosen?'data-m="tutorTask:'+t.key+'"':'data-a="private:'+id+'"'
 return '<button class="lesson" '+action+'>'+course(id,courses[id][2],courses[id][1]+' 쌤 · '+(t?t.n+'/'+t.qty+t.unit+' 기록':'자유 연습'),icon('chev'))+'</button>'
 }).join(''))
}
route()
return {navigate,course:studyCourse,help}
})()
