/* A request and the existing OpenUI conversation share an opaque id. Only that id
   crosses the page boundary. Opening a request never submits it to a network. */
const SSAIChat=(()=>{
'use strict'
const D=Discovery, M=Switchboard, A=Academy, R=D.recipes
const storageKey='ssai.review.v2', prefix='ssai-chat:v2:', listKey=prefix+'threads'
const messagesKey=id=>prefix+'messages:'+id
const read=(key,otherwise)=>{try{return JSON.parse(localStorage.getItem(key))??otherwise}catch{return otherwise}}
const threads=()=>read(listKey,[])
const valid=id=>/^[a-zA-Z0-9_-]{1,80}$/.test(id||'')
const fromStorage=()=>read(storageKey,null)
const find=(state,id)=>state?.hub?.tickets.find(t=>t.id===id)
const contacts=(s,type)=>D.index(s).filter(e=>!type||e.type===type)
const byId=(s,id)=>contacts(s).find(e=>e.id===id)
const phone=q=>/^\+?[\d ()-]{3,23}$/.test(q)&&/^\+?\d{3,15}$/.test(q.replace(/[ ()-]/g,''))?q.replace(/[ ()-]/g,''):''
const nameMatch=(s,q)=>{
 const clean=M.normalize(q)
 return contacts(s).sort((a,b)=>b.name.length-a.name.length).find(e=>clean.includes(M.normalize(e.name))||
  e.phone&&M.normalize(e.phone)===clean||e.id==='gangseo'&&clean.includes('강서구청'))
}
const categories={ai:'AI 상담사',ars:'보이는 ARS',phone:'전화·연락처'}
const intent=q=>/상담사/.test(q)?'ai':/ars/i.test(q)?'ars':/전화번호|연락처/.test(q)?'phone':''
function setTarget(t,e){
 t.target=e.id;t.first=e.name;t.phone=e.phone||'';t.key=e.type==='phone'?'call':'general'
 t.status=e.type==='ai'?'AI 상담':e.type==='ars'?'보이는 ARS':'전화 문의'
 delete t.directory;delete t.context;delete t.advisorRequest;delete t.submenu;delete t.version
}
function refresh(t){
 const {rows,removed,closed}=D.results(t)
 const names=rows.map(x=>x.name)
 const extra=t.matches?names.filter(n=>!t.matches.includes(n)):[]
 t.matches=names;t.checked=Date.now()
 if(extra.length)t.fresh=extra
 t.summary=rows.length+'건 일치 · 중복 '+removed+'건 통합 · 마감 '+closed+'건 제외'
 return rows
}
function create(s,text,options={}){
 const h=s.hub??={tickets:[],recent:[],pinned:[],contacts:[]}
 const target=options.target?byId(s,options.target):!options.key&&!options.directory&&nameMatch(s,text)
 const lookup=!target&&!options.directory&&/전화번호|연락처|영업시간|병원|업체/.test(text)
 const key=options.key||((target||options.directory||lookup)?'general':phone(text)?'call':D.pathFor(text))
 const t={id:M.uid(),updated:Date.now(),text,key,log:[],sources:[...R[key].sources],...D.defaults(key,text),
  watch:key==='work'&&/계속|매일|새로/.test(text),status:'대화 중',...options}
 if(target){
  setTarget(t,target)
  h.recent=[target.id,...h.recent.filter(x=>x!==target.id)].slice(0,16)
 }else if(phone(text)){t.phone=phone(text);t.first=text}
 else if(!options.key&&!options.directory&&intent(text)&&(!lookup||/^(내 )?(전화번호|연락처)( 목록)?$/.test(text)))t.directory=intent(text)
 if(!target&&!options.key&&!options.directory&&/^(병원|의료|가까운 병원|주변 병원)$/.test(text))t.directory='phone'
 if(key==='work'){
  if(!/구(?:에서|에|\s|$)/.test(text))t.first=h.area||'강서구'
  if(!/원/.test(text))t.second=''
 }
 if(key==='meal')t.first=text.match(/([가-힣]+구)(?=에서|에|\s)/)?.[1]||h.area||'강서구'
 if(key==='call'&&!t.first)t.first=text.match(/^(.+?)(?:에|로)\s*(?:전화|연락)/)?.[1]||''
 if(key==='call'&&t.first)t.phone=phone(t.first)
 if(!['general','call'].includes(t.key))t.status=missing(t)?'대화 중':'비교 중'
 if(options.task!=null)t.title=TASKS[options.task]?.[2]
 h.tickets.unshift(t)
 return t
}
function conditions(t){
 const unit=t.key==='table'?'명':t.key==='work'?'원 이상':''
 return [t.first,t.second?t.second+unit:'',t.key==='work'&&t.period!=='전체'?t.period:'',t.key==='work'&&t.duration?t.duration+'시간':'',t.useApp,t.watch?'계속 확인':''].filter(Boolean).join(' · ')
}
function missing(t){
 if(t.key==='taxi')return !t.first?'어디에서 출발하시나요?':!t.second?'어디까지 가시나요?':''
 if(t.key==='table')return !t.second?'몇 분이 방문하시나요?':!t.first?'언제 방문하실 예정인가요?':''
 if(t.key==='meal'&&!t.second)return '무슨 음식을 주문할까요?'
 if(t.key==='call'&&!t.first)return '어디로 전화할까요? 업체 이름이나 전화번호를 알려 주세요.'
 return ''
}
function describe(s,t){
 const e=byId(s,t.target)
 if(t.stopped||t.status==='체험 완료')return [t.status,t.choice,conditions(t),'실제 발신이나 결제는 없었어요.'].filter(Boolean).join(' · ')
 if(t.choice)return t.choice+'\n'+t.status+' · 실제로 실행되지는 않아요.'
 if(t.target&&!e)return '지금은 이 연락처나 상담사를 이용할 수 없어요. 다른 이름을 알려 주세요.'
 if(e?.type==='ai'){
  const a=s.agents.find(a=>a.id===e.id.slice(3))
  return e.name+' · '+(a.offline?'지금은 오프라인입니다.':a.hello)
 }
 if(e?.type==='ars')return s.lines.find(l=>l.id===e.id.slice(4)).greeting
 if(t.directory)return categories[t.directory]+' '+contacts(s,t.directory).length+'곳을 찾았어요. 이름이나 용건을 말씀해 주세요.'
 if(missing(t))return missing(t)
 if(t.key==='call')return [t.first,t.phone,e?.detail,t.second?'문의할 내용 · '+t.second:'무엇을 물어볼까요?'].filter(Boolean).join('\n')
 if(t.key==='general')return t.question||'이 내용으로 웹과 지도에서 찾아볼 수 있어요. 궁금한 점을 이어서 말씀해 주세요.'
 const rows=refresh(t)
 t.status='비교 완료'
 const intro=conditions(t)+'\n'+(t.key==='work'?t.sources.length+'곳의 예시 공고 중 '+t.summary:rows.length+'개 예시를 비교했어요.')
 if(!rows.length)return intro+'\n조건에 맞는 결과가 없어요. 지역이나 조건을 바꿔 볼까요?'
 const top=rows[0]
 return intro+'\n'+(t.sort==='other'?(t.key==='work'||t.key==='rent'?'가장 가까운 곳':'가장 빠른 곳'):t.key==='work'?'최고 시급':'최저 금액')+'은 '+top.name+'('+D.money(top.price)+')입니다.'
}
// Text is serialized only as a string argument to the existing OpenUI Text component.
const pair=(question,reply)=>[
 {id:M.uid(),role:'user',content:question},
 {id:M.uid(),role:'assistant',content:'root = Col([answer])\nanswer = Text('+JSON.stringify(reply)+')'}]
function save(s,t,messages){
 const h=s.hub
 t.updated=Date.now()
 h.tickets=[t,...h.tickets.filter(x=>x.id!==t.id)]
 const index=[{id:t.id,title:t.title||t.text.slice(0,60),createdAt:new Date(t.updated).toISOString()},...threads().filter(row=>row.id!==t.id)]
 localStorage.setItem(storageKey,JSON.stringify(s))
 localStorage.setItem(messagesKey(t.id),JSON.stringify(messages))
 localStorage.setItem(listKey,JSON.stringify(index))
}
function begin(id){
 if(!valid(id))return
 const s=fromStorage(),t=find(s,id)
 if(!t)return
 const previous=read(messagesKey(id),[])
 if(previous.length)return
 const e=byId(s,t.target)
 const detail=e?.type==='ai'&&t.text.replace(e.name,'').trim()
 const intro=detail&&/예약|시간|[0-9]명|[0-9]시|알려|문의|언제|가능/.test(detail)
  ?advisor(s,t,e,detail):describe(s,t)
 const details=t.legacy?.length?t.legacy.join('\n'):t.log.length?[conditions(t),...t.log.slice(0,5)].filter(Boolean).join('\n'):''
 save(s,t,pair(t.text,[intro,details].filter(Boolean).join('\n')))
}
function mark(t,msg){
 t.log=[msg,...(t.log||[])].slice(0,50)
}
function ars(s,t){
 const l=s.lines.find(l=>'ars-'+l.id===t.target)
 return (l?.items.find(i=>i.id===t.submenu)?.children||l?.items||[]).filter(i=>M.enabled(s,i.to))
}
function advisor(s,t,e,q){
 const a=s.agents.find(a=>'ai-'+a.id===e.id)
 if(!a||a.offline)return '지금은 상담할 수 없어요.'
 const d=t.version?A.pinned(a,t.version):a
 if(!d)return '상담 정보가 변경되었어요. 새 대화를 시작해 주세요.'
 t.version??=A.version(a)
 t.context=t.more?t.context+' '+q:q
 const out=A.answer(d,t.context)
 t.more=out.action==='추가 질문'
 t.advisorRequest=['접수','승인 요청'].includes(out.action)
 return e.name+' · '+out.reply
}
function consent(s,t){
 const e=byId(s,t.target)
 if(!e||e.type!=='ai'||e.offline||!t.advisorRequest)return '상담 상태를 확인해 주세요.'
 const rid=M.uid(),time=Date.now()
 s.records.unshift({id:rid,agent:e.id.slice(3),ai:e.name,line:'',channel:'SSAI 대화',time,practice:true,
  intent:t.context,message:t.context,contact:'',notes:[],trail:['상담 요청에 동의 · 승인 대기'],
  turns:[{who:'방문자',text:t.context,me:true}],mode:'승인 대기',why:'승인 대기',kind:'request',
  version:t.version,pending:true,closed:false})
 t.advisorRequest=false;t.record=rid;t.status='상담 접수'
 return '이 기기의 상담 기록에 요청을 남겼어요. 아직 확정되지 않았어요.'
}
function pick(s,t,index){
 if(t.choice||t.stopped||t.status==='체험 완료')return '이미 처리한 요청이에요.'
 const row=D.results(t).rows[index]
 if(!row)return '목록에서 어떤 곳인지 알려 주세요.'
 t.choice=row.name+' · '+D.money(row.price)+' · '+R[t.key].action
 t.status='승인 대기'
 return t.choice+'\n선택하신 내용으로 진행할까요? 체험용으로만 처리합니다.'
}
function respond(s,t,q,action='',value=''){
 const e=byId(s,t.target)
 if(action==='pin'&&e){
  const h=s.hub,was=h.pinned.includes(e.id)
  h.pinned=was?h.pinned.filter(id=>id!==e.id):[e.id,...h.pinned]
  return was?'즐겨찾기에서 해제했어요.':'즐겨찾기에 저장했어요.'
 }
 if(action==='open'){
  const chosen=byId(s,value)
  if(!chosen)return '현재 연결할 수 없어요.'
  setTarget(t,chosen)
  return describe(s,t)
 }
 if(action==='consent')return consent(s,t)
 if(action==='choose')return pick(s,t,+value)
 if(action==='watch'){t.watch=!t.watch;refresh(t);return t.watch?'홈을 열 때마다 이 조건을 다시 확인할게요.':'계속 확인을 해제했어요.'}
 if(t.status==='승인 대기'){
  if(action==='undo'||/취소|다시 선택/.test(q)){delete t.choice;t.status=t.key==='call'?'문의 준비':'비교 완료';return '선택을 취소했어요.'}
  if(action==='approve'){t.status='체험 완료';t.watch=false;return '승인 체험을 마쳤어요. 실제 발신, 배차, 결제, 예약은 이뤄지지 않았어요.'}
  return '선택하신 요청은 승인 대기 중이에요. '+t.choice
 }
 if(action==='stop'){t.stopped=true;t.status='중단';t.watch=false;return '이 요청을 중단했어요.'}
 if(e?.type==='ai')return advisor(s,t,e,q)
 if(e?.type==='ars'){
  const item=ars(s,t).find(i=>action==='menu'?i.id===value:i.key===q.replace(/번$/,'')||q.includes(i.title))
  if(!item)return '원하는 메뉴 번호나 이름을 말씀해 주세요.'
  if(item.to.startsWith('@'))return respond(s,t,q,'open','ai-'+item.to.slice(1))
  if(item.to==='group'){t.submenu=item.id;return item.title+' 중에서 선택해 주세요.'}
  if(item.to==='back'){delete t.submenu;return describe(s,t)}
  return item.text||item.title+' · 이 기기에서만 체험할 수 있습니다.'
 }
 if(t.directory||t.key==='call'){
  const match=nameMatch(s,q)
  if(match){setTarget(t,match);return describe(s,t)}
  if(phone(q)){t.phone=phone(q);t.first=q;t.key='call';delete t.directory;delete t.target;return describe(s,t)}
  if(!t.first)return '저장된 항목을 찾지 못했어요. 이름이나 전화번호를 알려 주세요.'
  t.second=q
  return '전화할 때 이렇게 문의해 보세요.\n“안녕하세요. '+t.first+'에 문의드립니다. '+q+'”'
 }
 if(t.key==='general'||t.stopped||t.status==='체험 완료')return null
 if(action==='sort'||/가까운|시급|빠른|저렴/.test(q)&&!/[0-9]+원/.test(q)){
  t.sort=action==='sort'?value:/가까운|빠른/.test(q)?'other':'price'
  return describe(s,t)
 }
 const rank=q.match(/(첫|두|세|네|다섯|\d+)\s*(?:번째|번|째)/)
 if(rank){
  const n=Number(rank[1])||['','첫','두','세','네','다섯'].indexOf(rank[1])
  const row=D.results(t).rows[n-1]
  if(row&&/전화|문의|물어/.test(q))return row.name+'에 문의할 내용을 정리했어요.\n“안녕하세요. '+(t.key==='work'?'아직 채용 중인가요? '+conditions(t)+' 조건으로 지원하고 싶습니다.':q)+'”\n예시 업체에는 실제로 전화를 걸지 않아요.'
  return pick(s,t,n-1)
 }
 const missingBefore=missing(t)
 if(t.key==='taxi'){
  const path=D.defaults('taxi',q)
  if(path.first&&path.second){t.first=path.first;t.second=path.second}
  else if(!t.first)t.first=q
  else if(!t.second)t.second=q
  else return null
 }else if(t.key==='meal'&&(missingBefore||/치킨|피자/.test(q)))t.second=q
 else if(t.key==='table'){
  const p=D.defaults('table',q)
  if(p.second)t.second=p.second
  if(p.first)t.first=p.first
  if(!p.second&&!p.first)return null
 }else if(t.key==='work'&&(/구|시간|오전|오후|원|계속/.test(q)||R.work.sources.some(src=>q.includes(src)))){
  const opts=D.defaults('work',q)
  if(/[가-힣]+구(?=에서|에|의|\s|$)/.test(q))t.first=opts.first
  if(q.includes('시간'))t.duration=opts.duration
  if(q.includes('원'))t.second=opts.second
  if(/오전|오후|전체/.test(q))t.period=opts.period
  if(q.includes('계속'))t.watch=true
  if(q.includes('만')&&R.work.sources.some(src=>q.includes(src)))t.sources=R.work.sources.filter(src=>q.includes(src))
 }else return null
 return describe(s,t)
}
function turn(id,messages,q,action,value){
 const s=fromStorage(),t=find(s,id)
 if(!t)return null
 const reply=respond(s,t,q,action,value)
 if(reply===null)return null
 mark(t,reply)
 const next=[...messages,...pair(q,reply)]
 save(s,t,next)
 return next
}
function reset(){
 for(const k of Object.keys(localStorage))if(k.startsWith(prefix))localStorage.removeItem(k)
}
const persist=s=>localStorage.setItem(storageKey,JSON.stringify(s))
return {persist,begin,threads,create,refresh,fromStorage,find,byId,contacts,conditions,turn,ars,missing,phone,reset,valid}
})()
