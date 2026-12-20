// Weekly contracts and their local, same-browser simulation. No transfers or messages leave this app.
const Week=(()=>{
 const days=[...'월화수목금토일']
 const labels=['첫 방문','수학 한 과목','네 과목 함께','답장 대기','조건 변경 제안','거절 후 다시 요청','시작 전 연습','오늘 이어서 공부','오늘 목표 완료','밀린 과제 보충','질병으로 일정 제외','시험 대비','주간 성공','목표 미달','지급 대기','수령 완료','세 명의 후원','한 번만 후원','4주 과정 마무리','학습 기록 누락','여행 중 잠시 쉬기','다음 주 조건 변경','반복 약속 종료','이미 답한 요청','학습 기록 재확인']
 const date=()=>new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Seoul'}).format(new Date())
 const add=(t,n)=>new Date(Date.parse(t)+n*86400000).toISOString().slice(0,10)
 const dow=t=>(new Date(t).getUTCDay()+6)%7
 const monday=()=>add(date(),-dow(date()))
 const fmt=t=>Number(t.slice(5,7))+'.'+Number(t.slice(8))
 const span=week=>fmt(week)+' ~ '+fmt(add(week,6))
 const levels=['가볍게','꾸준히','집중','도전']
 const pledge=(name='엄마',amount=10000,once=false,status='wait')=>({name,amount,once,status})
 const initial=()=>({phase:'new',plan:{ids:[1],level:2,mode:0},people:[pledge()],note:'매일 쌤과 공부할게요. 약속한 과제를 다 마치면 용돈으로 응원해 주세요!',week:monday(),day:dow(date()),part:0,progress:{},moves:{},history:[],issues:[],free:{},clock:date()})
 const roll=(m)=>m.plan.ids.flatMap(id=>days.map((_,d)=>lessons.spec(m.plan,id,d))).map(t=>{
  const p=m.progress[t.key]||{n:0}
  return {...t,due:m.moves[t.key]??t.day,n:p.n,done:p.goalMet===true||(p.goalMet==null&&p.n>=t.qty),miss:p.miss||[],wrong:p.wrong||0}
 }).filter(t=>t.due>=0)
 const today=m=>roll(m).filter(t=>t.due===m.day)
 const percent=a=>a.length?Math.round(a.filter(t=>t.done).length/a.length*100):0
 const remaining=a=>a.reduce((sum,t)=>sum+Math.ceil(t.min*Math.max(0,1-t.n/t.qty)),0)
 const total=ps=>ps.reduce((sum,p)=>sum+p.amount,0)
 const approved=m=>m.people.filter(p=>p.status==='ok')
 const minutes=(p,d=0)=>p.ids.reduce((sum,i)=>sum+lessons.spec(p,i,d).min,0)
 const issues=m=>m.issues.filter(x=>!x.answer)
 function settle(m){
  if(m.phase!=='active'||m.day!==6||issues(m).length)return
  const a=roll(m),ok=a.length&&a.every(t=>t.done)
  m.phase=ok?'won':'lost'
  const report={week:m.week,ok:Boolean(ok),tasks:a,percent:percent(a),plan:{...m.plan},pay:ok?approved(m).map(p=>({...p,status:'due'})):[]}
  m.history=[report,...m.history.filter(r=>r.week!==m.week)]
 }
 function activate(m){
  if(m.people[0]?.status!=='ok'||m.phase!=='pending')return
  const start=dow(date())?add(monday(),7):monday()
  m.week=m.history[0]?.week>=start?add(m.history[0].week,7):start
  m.phase=m.week>date()?'warm':'active';m.day=0;m.clock=date()
 }
 function next(m){
  if(!['won','lost'].includes(m.phase))return
  const was=m.people[0]
  m.people=m.people.filter(p=>p.status==='ok'&&!p.once)
  if(m.people.length&&m.next&&m.people[0]===was){
    m.plan=m.next.plan;m.people[0].amount=m.next.amount
  }
  m.next=null;m.change=null;m.part++;m.day=0;m.free={};m.moves={};m.progress={};m.issues=[];m.week=add(m.week,7)
  m.phase=m.people.length?'active':'ended';m.clock=date()
 }
 function step(m){
  if(m.phase==='warm'){m.phase='active';m.day=0}
  else if(m.phase==='active'){
   if(m.day===6)settle(m);else m.day++
  }else next(m)
 }
 function sync(m){
  if(m.clock===date())return
  m.clock=date()
  if(m.phase==='warm'&&m.week<=date())m.phase='active'
  if(m.phase==='active'&&m.week<=date()){
   if(m.week<monday()){m.day=6;settle(m)}
   else m.day=Math.max(m.day,dow(date()))
  }
 }
 function move(m,from,catchUp){
  const tasks=roll(m),pending=tasks.filter(t=>!t.done&&(catchUp?t.due<m.day:t.due===from)),moves={...m.moves}
  if(!pending.length)return '옮길 과제가 없어요.'
  const load=days.map((_,d)=>remaining(tasks.filter(t=>t.due===d)))
  for(const t of pending){
   const min=remaining([t]),d=load.map((v,i)=>i).filter(i=>i>=(catchUp?m.day:from+1)&&load[i]+min<=180).sort((a,b)=>load[a]-load[b])[0]
   if(d==null)return '이번 주에 분배할 시간이 부족해요. 후원자에게 일정 제외를 요청할 수 있어요.'
   moves[t.key]=d;load[d]+=min
  }
  m.moves=moves;return ''
 }
 function sample(n){
  const m=initial()
  if(n===1||!n)return m
  m.day=3;m.plan.ids=n===2?[0]:n===3?[0,1,2,4]:[0,1,2];m.phase=n<=3?'new':n<=6?'pending':'active'
  m.people=[pledge('엄마',10000,false,n<=4?'wait':n===5?'offer':n===6?'no':'ok')]
  if([8,9,13,15,16,17].includes(n))m.people.push(pledge('아빠',10000,false,'ok'),pledge('할머니',5000,true,'ok'))
  if(n===5)m.people[0].offer={level:3,amount:15000,once:false,msg:'조금 더 도전해 보면 어때?'}
  if(n===6)m.people[0].msg='이번 주는 한 과목으로 시작해 볼까?'
  if(n===7){m.week=add(m.week,7);m.day=0;m.phase='warm'}
  if(n===10)m.day=5
  if(n===12)m.plan.mode=1
  if([13,14,15,16,19,25].includes(n))m.day=6
  if(n===18)m.people[0].once=true
  if(n===19)m.part=3
  if(n===21){m.phase='paused';m.reason='가족 여행'}
  if(n===22)m.next={plan:{...m.plan,level:1},amount:10000}
  if(n===23)m.phase='ended'
  if(n===24)m.people[0].msg='이번 주도 응원할게!'
  if(n>=8){
   for(const t of roll(m)){
    if(t.due<m.day-(n===10?1:0)||n===9&&t.due===m.day||[13,15,16,25].includes(n))m.progress[t.key]={n:t.qty}
    else if(t.due===m.day&&[8,17,19].includes(n))m.progress[t.key]={n:t.qty-1}
   }
   if(n===11)m.issues.push({type:'skip',day:3,msg:'몸이 아파서 오늘 하루 쉬고 싶어요.'})
   if(n===20)m.issues.push({type:'record',day:3,key:'0-3',msg:'수학을 마쳤는데 기록이 누락됐어요.'})
   if(n===25)m.issues.push({type:'review',day:6,key:'1-6',msg:'주간 확인 시험의 학습 기록을 한 번 더 확인해 주세요.'})
   if([13,14,15,16].includes(n))settle(m)
   if(n===15){m.history[0].pay[0].status='paid';m.history[0].pay[1].status='sent'}
   if(n===16)m.history[0].pay.forEach(p=>p.status='paid')
   const past=roll({...m,moves:{}}).map(t=>({...t,n:t.qty,done:true}))
   for(let i=1;i<=(n===19?3:1);i++)m.history.push({ok:true,week:add(m.week,-7*i),plan:structuredClone(m.plan),tasks:past,percent:100,pay:[pledge('엄마',10000,false,'paid')]})
  }
  return m
 }
 return {labels,levels,date,add,dow,monday,fmt,span,initial,roll,today,percent,remaining,total,approved,minutes,issues,settle,activate,next,step,sync,move,sample,pledge}
})()
