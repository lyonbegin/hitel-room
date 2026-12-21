// A route owns a menu. An agent owns knowledge. Only stable IDs cross this boundary.
const Switchboard=(()=>{
'use strict'
const types=['전화']
const methods={phone:'전화로 계속 응대하기',visual:'보이는 ARS로 연결하기'}
const phoneLines=s=>s.lines.filter(l=>l.type==='전화'&&!l.archived)
const operational=a=>!!a&&a.active&&Academy.version(a)>0&&!a.offline&&!Academy.sample(a)
const number=s=>{const n=String(s||'').trim().replace(/[ ()-]/g,'');return /^\+?\d{7,15}$/.test(n)?n.replace(/^\+82(?=1|2|[3-6])/, '0'):''}
const exceptionFor=(l,n)=>number(n)?(l.exceptions||[]).find(x=>x.on&&number(x.number)===number(n)):null
const digits='1234567890*#'.split('')
const ops={group:'하위 메뉴',answer:'안내 문구 읽기',message:'메시지 접수',human:'본인 연결 요청',personal:'일상 응대',visual:'보이는 ARS',repeat:'다시 듣기',back:'이전 메뉴',stop:'안내 후 종료'}
const kinds=['매장','주식','보험','부동산','교육','기술','개인','기타']
const uid=()=>Math.random().toString(36).slice(2,10)+Date.now().toString(36)
const normalize=s=>String(s||'').toLowerCase().replace(/[\s\p{P}]/gu,'')
const words=s=>s.split(/[,，\n]/).map(t=>t.trim()).filter(Boolean)
const match=(text,keywords)=>words(keywords).some(t=>normalize(t).length&&normalize(text).includes(normalize(t)))
function advisor(id,name,kind,work,keywords,hello='',policy='접수 후 승인'){
 return {id,name,kind,work,keywords,hello:hello||'안녕하세요. '+name+'입니다. '+work+' 관련해서 도와드리겠습니다.',policy,style:'정중하고 간결하게',instruction:'자료에서 확인한 범위만 안내하고 불확실하면 담당자에게 넘겨 주세요.',media:['채팅','음성','자료'],active:true,docs:[]}
}
const item=(key,title,to,kw='',children=[],text='')=>({id:uid(),key,title,to,kw,children,text})
const rule=(name,kw,text,to='answer')=>({id:uid(),name,kw,text,to,on:true})
function channel(id,name,type,address,items=[],mode='menu'){
 return {id,name,type,address,items,mode,on:true,when:'항상',days:[1,2,3,4,5],start:'09:00',end:'18:00',
 greeting:'안녕하세요. '+name+' AI 비서입니다. 원하시는 내용을 말씀해 주세요.',
 away:'지금은 직접 응대가 어렵습니다. 연락받으실 방법과 용건을 남겨 주세요.',outside:'message',fallback:'message',
 rules:[],direct:'',note:'',visualName:name,showMessage:true,showOwner:true}
}
const defaults=()=>[item('0','본인 연결 요청','human','직접 연결,담당자'),item('*','다시 듣기','repeat'),item('#','이전 메뉴','back')]
function seed(){
 const agents=[
 advisor('gang','강남점 예약 AI','매장','테이블 예약과 단체 방문 문의','강남,강남점,테이블,예약,단체'),
 advisor('busan','부산점 주문 AI','매장','상품 주문과 배송 일정 문의','부산,부산점,상품,배송,주문'),
 advisor('stock','주식 자료 AI','주식','기업별 공시와 리서치 자료 안내','주식,기업 공시,리서치,공시','안녕하세요. 찾으시는 기업명과 자료의 기간을 알려 주세요.','안내만'),
 advisor('cover','보험 안내 AI','보험','상품 약관과 서류 준비 안내','보험,약관,증권,보장','안녕하세요. 어떤 상품의 약관이나 제출 서류를 찾고 계신가요?','직접 응대 요청')]
 const add=(i,title,body,visible=false)=>agents[i].docs.push({id:uid(),title,body,visible,enabled:true,format:'안내문',date:Date.now()})
 add(0,'예약 가능 시간','점심 예약은 11시 30분부터, 저녁 예약은 오후 5시부터 가능합니다. 6인 이상은 단체석을 요청해 주세요.',true)
 add(0,'단체석 운영 지침','단체석 확정은 매장 담당자의 확인이 필요합니다. 예약금은 임의로 안내하지 마세요.')
 add(1,'방문 수령','방문 수령은 주문 번호를 확인한 뒤 수령 일시를 접수합니다.',true)
 add(2,'자료 요청 방법','기업명, 보고서 종류, 기준 연도를 알려 주세요. 매매 판단과 종목 추천은 다루지 않습니다.',true)
 add(3,'약관 찾기','가입하신 상품의 이름과 가입 연월을 알려 주세요. 주민등록번호를 입력하지 마세요.',true)
 const stores=()=>[item('1','강남점 예약','@gang'),item('2','부산점 주문','@busan')]
 const finance=()=>[item('1','주식 자료','@stock'),item('2','보험 문의','@cover')]
 const phone=channel('mobile','내 휴대전화','전화','010 •••• 1024',[
 item('1','매장 문의','group','매장,점포,식당',stores()),item('2','금융 문의','group','금융',finance()),
 item('3','개인 연락','personal','개인,지인'),item('9','보이는 ARS','visual','화면,링크'),...defaults()])
 phone.when='부재중'
 phone.greeting='안녕하세요. AI 비서가 대신 받고 있습니다. 용건을 말씀하시거나 번호를 선택해 주세요.'
 phone.rules=[rule('긴급 연락','긴급,급한,급해','긴급 연락으로 표시하여 본인에게 연결을 요청합니다.','human'),
 rule('택배 수령','택배,배송기사','택배는 경비실에 맡겨 주시면 됩니다. 감사합니다.'),
 rule('면접 제안','면접,채용,입사','회사명과 면접 희망 일시를 남겨 주시면 확인 후 연락드리겠습니다.','message'),
 rule('영업 전화','대출권유,광고전화','광고성 안내는 받지 않습니다. 감사합니다.','stop')]
 const shop=channel('store','강남점 전화','전화','02 •••• 8200',[stores()[0],item('2','영업시간','answer','영업,운영 시간',[],'매일 오전 11시부터 오후 9시까지 운영합니다.'),...defaults()],'direct')
 shop.direct='@gang'
 const kakao=channel('finance','금융 카카오톡','카카오톡','@금융안내',finance(),'visual')
 const insta=channel('insta','매장 인스타그램','인스타그램','@두매장',stores(),'natural')
 return {agents,lines:[phone,shop,kakao,insta],selectedLine:'mobile',records:[],version:2}
}
const flatten=items=>items.flatMap(t=>t.to==='group'?[t,...t.children]:[t])
const routes=(s,a)=>phoneLines(s).filter(l=>l.items.some(t=>t.to==='@'+a.id)||(l.exceptions||[]).some(t=>t.to==='@'+a.id&&t.on))
const agentFor=(s,t)=>t?.startsWith('@')?s.agents.find(a=>a.id===t.slice(1)):null
const enabled=(s,t)=>t?.startsWith('@')?operational(agentFor(s,t)):true
const keyOrder=arr=>arr.sort((a,b)=>digits.indexOf(a.key)-digits.indexOf(b.key))
function removeAI(l,id){
 const to='@'+id
 for(const m of [l.items,...l.items.map(e=>e.children)])for(let i=m.length-1;i>=0;i--)if(m[i].to===to)m.splice(i,1)
 if(l.exceptions)l.exceptions=l.exceptions.filter(e=>e.to!==to)
 if(l.direct===to){l.direct='';l.mode='menu'}
}
function attach(s,a,ids){
 // Legacy API is intentionally non-mutating: assignment requires an explicit digit and method.
 return '받기에서 번호와 연결 방식을 직접 선택해 주세요.'
}
function assign(s,l,a,key,method,id='',title=''){
 if(!phoneLines(s).includes(l)||!operational(a))return '운영 중인 내 크루를 선택해 주세요.'
 if(!/^[1-9]$/.test(key)||!Object.hasOwn(methods,method))return '번호와 연결 방식을 선택해 주세요.'
 const old=l.items.find(m=>m.id===id)
 if(id&&!old)return '번호가 변경되었습니다. 다시 열어 주세요.'
 if(l.items.some(m=>m!==old&&m.key===key))return '이미 사용 중인 번호입니다.'
 const m=old||item(key,a.name,'@'+a.id)
 Object.assign(m,{key,title:title||a.name,to:'@'+a.id,method,kw:'',text:'',children:[]})
 if(!old)l.items.push(m)
 keyOrder(l.items);return ''
}
// Public directory contacts never belong to the owner's staff or receive calls.
// Separate legacy v2 entries by reserved ID, never by display name.
function ownerState(s){
 if(s?.version!==2)return s
 const examples=s.agents.filter(Academy.sample)
 if(!s.publicAdvisors||examples.length){
 s.publicAdvisors=examples.length?examples:(s.publicAdvisors||[])
 s.agents=s.agents.filter(a=>!Academy.sample(a))
 const sampleTarget=t=>t?.startsWith('@')&&Academy.sample({id:t.slice(1)})
 for(const l of s.lines){
  l.items=l.items.filter(m=>{
   if(sampleTarget(m.to))return false
   if(m.to!=='group')return true
   const count=m.children.length
   m.children=m.children.filter(x=>!sampleTarget(x.to))
   // Remove the two empty preinstalled folders, retaining custom groups and children.
   return !(count&&!m.children.length&&l.id==='mobile'&&
    ((m.key==='1'&&m.title==='매장 문의')||(m.key==='2'&&m.title==='금융 문의')))
  })
  if(sampleTarget(l.direct)){
   l.direct=''
   if(l.mode==='direct')l.mode='menu'
  }
 }
 }
 if(!s.phoneArsVersion){
  for(const l of s.lines){
   l.archived=l.type!=='전화'||(l.id==='store'&&l.address==='02 •••• 8200'&&!flatten(l.items).some(m=>m.to?.startsWith('@')&&agentFor(s,m.to)))
   if(l.archived)continue
   l.legacyArs={items:JSON.parse(JSON.stringify(l.items)),rules:JSON.parse(JSON.stringify(l.rules||[])),mode:l.mode,direct:l.direct,greeting:l.greeting}
   const kept=[],used=new Set()
   for(const m of flatten(l.items)){
    if(!m.to?.startsWith('@')||!agentFor(s,m.to))continue
    const k=/^[1-9]$/.test(m.key)&&!used.has(m.key)?m.key:'123456789'.split('').find(n=>!used.has(n))
    if(!k)continue
    // Existing connections are retained but require explicit confirmation of their new mode.
    kept.push({...m,key:k,children:[],kw:'',method:''});used.add(k)
   }
   l.items=[...kept,item('0','본인 연결 요청','human'),item('*','다시 듣기','repeat')]
   l.rules=[];l.exceptions=l.exceptions||[];l.mode='menu';l.direct=''
   l.outside='skip';l.fallback='message';l.showMessage=true;l.showOwner=true
   if(l.id==='mobile'&&l.address==='010 •••• 1024')l.address=''
   if(l.id==='mobile'&&l.greeting===l.legacyArs.greeting&&/용건을 말씀하시거나 번호/.test(l.greeting))l.greeting='안녕하세요. AI가 대신 전화를 받고 있습니다. 원하시는 번호를 선택해 주세요.'
  }
  if(!phoneLines(s).length){
   const l=channel(uid(),'내 휴대전화','전화','',[item('0','본인 연결 요청','human'),item('*','다시 듣기','repeat')]);l.when='부재중';l.outside='skip';l.exceptions=[];s.lines.push(l)
  }
  s.phoneArsVersion=1
 }
 if(!phoneLines(s).some(l=>l.id===s.selectedLine))s.selectedLine=phoneLines(s)[0]?.id
 return s
}
const directoryAgents=s=>[...(s.publicAdvisors||[]),...s.agents]
const koreaNow=()=>new Date(Date.now()+32400000).toISOString().slice(0,16)
function allowed(l,iso,missed){
 if(!l.on)return false
 if(l.when==='항상')return true
 if(l.when==='부재중')return missed
 const tm=iso.slice(11,16),d=new Date(iso+'Z').getUTCDay(),night=l.start>l.end
 const day=night&&tm<l.end?(d+6)%7:d
 const live=l.days.includes(day)&&(night?tm>=l.start||tm<l.end:tm>=l.start&&tm<l.end)
 return l.when==='지정 시간'?live:!live
}
// Personal rules are ordered. Group choices stay within the current public route.
function resolve(s,l,text,items=l.items,personal=false){
 return {matches:[]}
}
function lookup(a,term,visitor=false){
 const parts=words(term.replace(/\s+/g,',')).map(normalize).filter(Boolean)
 return a.docs.filter(d=>d.enabled&&(!visitor||d.visible)).map(d=>{
  const lines=d.body.split(/\n|(?<=[.?!])\s+/).filter(t=>t.trim())
  const score=t=>parts.reduce((n,p)=>n+(normalize(t).includes(p)?p.length:0),0)
  const best=lines.map(line=>({line,n:score(line)})).sort((a,b)=>b.n-a.n)[0]||{line:'',n:0}
  return {d,line:best.line,score:best.n+score(d.title)}
 }).filter(x=>x.score||!parts.length).sort((a,b)=>b.score-a.score)
}
return {methods,phoneLines,operational,number,exceptionFor,assign,ownerState,directoryAgents,types,digits,kinds,ops,uid,normalize,words,advisor,channel,item,rule,defaults,seed,flatten,routes,agentFor,enabled,keyOrder,removeAI,attach,koreaNow,allowed,resolve,lookup}
})()

