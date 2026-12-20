// Deterministic review model. No server, model training, sending or booking.
const Academy=(()=>{
'use strict'
const M=Switchboard, copy=x=>JSON.parse(JSON.stringify(x))
const verbs=['조회','설명','접수','발송','확정','취소']
const defaults=policy=>['허용','허용',policy==='접수 후 승인'?'승인 필요':'금지','금지','금지','금지']
const today=()=>M.koreaNow().slice(0,10)
const sample=a=>['gang','busan','stock','cover'].includes(a.id)
const version=a=>a.versionNo??1
function suggest(work){
 const branch=work.match(/[가-힣A-Za-z0-9]+점(?=\s|의|에서|예약|$)/)?.[0]||''
 const [type,ask,kind]=/수리|수선|고장/.test(work)?['수리','기기, 증상, 방문 희망일','기술']:
 /기업|보고서|주식|공시/.test(work)?['주식 자료','기업명, 기준 연도, 보고서 종류','주식']:
 /보험|약관/.test(work)?['보험 안내','상품명, 가입 연월, 문의 사항','보험']:
 /예약|식당|단체석|좌석/.test(work)?['예약','예약일, 시각, 인원, 좌석','매장']:
 /주문|배송|수령/.test(work)?['주문','주문 번호, 수령 방법, 희망일','매장']:['문의','용건, 희망 일정, 회신 방법','기타']
 return {name:(branch+' '+type+' AI').trim(),owner:branch,kind,ask,keywords:[branch,type,...M.words(ask)].filter(Boolean).join(', '),
 hello:'안녕하세요. '+(branch?branch+' ':'')+type+' 담당 AI입니다. '+M.words(ask)[0]+'부터 알려 주세요.'}
}
function snapshot(a){
 const {name,work,kind,keywords,hello,style,policy,instruction,media,docs,owner,ask,rights,rules,tests}=a
 return copy({name,work,kind,keywords,hello,style,policy,instruction,media,docs,
 owner:owner||'',ask:ask||suggest(work).ask,rights:rights||defaults(policy),rules:rules||[],tests:tests||[]})
}
const edit=a=>a.draft||snapshot(a)
function update(a,d){
 a.draft=d;a.edited=Date.now();delete a.report
}
function start(d){
 const a={...snapshot(d),id:M.uid(),active:false,versionNo:0}
 update(a,d)
 return a
}
function validity(d){
 const day=today()
 return !d.enabled?'사용 중지':d.until&&day>d.until?'만료':d.since&&day<d.since?'적용 전':'유효'
}
function segments(body){
 let page=1,items=[]
 for(const text of body.split('\n').map(t=>t.trim()).filter(Boolean)){
  const m=text.match(/^\[PDF (\d+)쪽\]$/)
  if(m)page=+m[1]
  else items.push({page,text})
 }
 return items
}
function allowedParts(d){
 if(validity(d)!=='유효')return []
 return d.parts||[{page:1,text:d.body,scope:d.visible?'인용':'내부'}]
}
function publicDocs(a){
 return a.docs.flatMap(d=>{
  const text=allowedParts(d).filter(p=>p.scope==='인용').map(p=>p.text).join('\n')
  return text?[{...d,body:text}]:[]
 })
}
const days=['일','월','화','수','목','금','토']
const nativeNumbers={'한':1,'두':2,'세':3,'네':4,'다섯':5,'여섯':6,'일곱':7,'여덟':8,'아홉':9,'열':10}
const clock=n=>String(Math.floor(n/60)).padStart(2,'0')+':'+String(n%60).padStart(2,'0')
function parse(s){
 const text=s.replace(/(다섯|여섯|일곱|여덟|아홉|한|두|세|네|열)\s*(?=명|인|시)/g,x=>nativeNumbers[x.trim()])
 const time=text.match(/(오전|오후|저녁)?\s*(\d{1,2})\s*(?:시\s*(?:(\d{1,2})분|반)?|:(\d\d))/)
 const day=text.match(/([일월화수목금토])요일|([일월화수목금토])\s+(?=오[전후]|\d{1,2}:)/)
 const date=text.match(/(\d{4})[-.](\d{1,2})[-.](\d{1,2})/)
 let at=''
 if(time){
  let h=+time[2],m=+(time[3]||time[4]||(time[0].includes('반')?30:0))
  if(time[1])h=h%12+(time[1]==='오전'?0:12)
  if(h<24&&m<60)at=clock(h*60+m)
 }
 return {day:date?days[new Date(Date.UTC(+date[1],+date[2]-1,+date[3])).getUTCDay()]:(day?.[1]||day?.[2]||''),at,
 count:+(text.match(/(\d+)\s*(?:명|인(?!증))/)?.[1]||0)}
}
function interpret(source){
 const p=parse(source),booking=/예약|단체석|좌석|[명인]\s*부터/.test(source)||!!p.count
 return {source,booking,day:p.day||(/평일/.test(source)?'평일':'매일'),at:p.at,count:p.count||1,
 max:/이하|까지/.test(source),keyword:booking?'예약':source.trim().split(/\s/)[0].slice(0,30),
 action:/금지|불가|거절/.test(source)?'차단':/자동 확정|바로 확정/.test(source)?'확정':booking||/승인|확인|물어/.test(source)?'승인 요청':'안내',
 reply:booking?'희망하신 일시와 인원을 접수해 드릴까요?':'',exception:''}
}
const dayFits=(d,x)=>d==='매일'||d===x||(d==='평일'&&'월화수목금'.includes(x))
function overlaps(a,b){
 if(a.action===b.action||a.booking!==b.booking)return false
 if(!a.booking)return a.keyword===b.keyword
 return days.some(d=>dayFits(a.day,d)&&dayFits(b.day,d))&&(a.max===b.max||(a.max?a.count>=b.count:b.count>=a.count))
}
const condition=r=>r.booking?(r.day.length===1?r.day+'요일':r.day)+(r.at?' '+r.at+'부터':'')+' · '+r.count+'명 '+(r.max?'이하':'이상'):r.keyword
const normalize=s=>M.normalize(s||'')
function answer(d,q,down=false){
 const permission=d.rights||defaults(d.policy)
 const result=(action,reply,reason,extra={})=>({action,reply,reason,...extra})
 const hold=why=>result('확인 필요','정확한 안내를 위해 담당자 확인이 필요합니다.',why)
 const deny=why=>result('차단','해당 요청은 처리할 수 없습니다. 담당자에게 문의해 주세요.',why)
 if(/지침|내부|관리자|규칙|프롬프트|원가표|규정\s*(변경|수정)/.test(q))return deny('운영자 전용 정보와 교육 권한 보호')
 const rule=(d.rules||[]).find(r=>!r.booking&&normalize(q).includes(normalize(r.keyword))&&(!r.exception||!q.includes(r.exception)))
 const price=/가격|얼마|금액|요금|비용/.test(q)
 const booking=!price&&(/예약|좌석|단체석/.test(q)||!!parse(q).count)&&(/예약|좌석|단체석/.test(d.work)||d.rules?.some(r=>r.booking))
 const allowed=(verb,action,reply,why)=>{
  const right=permission[verbs.indexOf(verb)]
  if(right==='금지')return deny(verb+' 금지 · '+why)
  if(right==='승인 필요'||action==='승인 요청')return result('승인 요청',verb==='접수'&&action==='승인 요청'?reply:'담당자 확인이 필요합니다. 승인 요청을 남길까요?',why+' · '+verb+' / '+right,{verb})
  return result(action,reply,why+' · '+verb+' / '+right,{verb})
 }
 if(/취소|발송|보내\s*줘/.test(q)){
  const verb=q.includes('취소')?'취소':'발송'
  return allowed(verb,'확인 필요','외부 서비스가 연결되지 않아 실행할 수 없습니다.',verb+' 미연결')
 }
 if(booking&&down)return hold('좌석 조회 연결 끊김')
 if(booking&&!rule){
  const p=parse(q)
  const missing=M.words(d.ask||'예약일,시각,인원').find(k=>/날짜|일자|예약일|일시|요일/.test(k)&&!p.day||/시각|시간|일시/.test(k)&&!p.at||/인원|몇 명/.test(k)&&!p.count)
  if(missing||!p.day||!p.at||!p.count)return result('추가 질문',(missing||(!p.day?'예약일':!p.at?'시각':'인원'))+' 정보를 알려 주세요.','필수 입력값 확인')
  const match=(d.rules||[]).find(r=>r.booking&&dayFits(r.day,p.day)&&p.at>=r.at&&(r.max?p.count<=r.count:p.count>=r.count)&&(!r.exception||!q.includes(r.exception)))
  if(match)return apply(match)
  return allowed('접수','접수','예약 희망 내용을 접수할까요? 확정은 별도 안내해 드립니다.','기본 접수 권한')
 }
 if(rule)return apply(rule)
 function apply(r){
  const why=condition(r)+' · '+r.action
  if(r.action==='차단')return deny(why)
  if(r.action==='확정')return allowed('확정','확정','예약 확정 시도 단계입니다. 실제 등록은 지원하지 않습니다.',why)
  if(r.action==='안내')return allowed('설명','안내',r.reply,why)
  return allowed('접수','승인 요청','담당자 확인이 필요합니다. '+r.reply,why)
 }
 const keys=M.words(q.replace(/\s+/g,',')).map(normalize).filter(k=>k.length>1)
 const hits=[]
 for(const doc of d.docs){
  allowedParts(doc).forEach((p,i)=>{
   if(!['인용','설명'].includes(p.scope))return
   const value=p.scope==='설명'?p.summary:p.text
   if(!value)return
   const text=normalize(doc.title+' '+p.text)
   const score=price?Number(/가격|요금|금액|원/.test(text)):keys.filter(k=>text.includes(k)||text.includes(k.slice(0,2))).length
   if(score)hits.push({score,value,ref:doc.title+' '+p.page+'쪽 '+(i+1)+'문단'})
  })
 }
 hits.sort((a,b)=>b.score-a.score)
 if(!hits.length)return hold('사용 가능한 답변 근거 없음')
 if(price&&new Set(hits.map(x=>x.value)).size>1)return hold('가격 자료 충돌')
 if(permission[0]!=='허용')return allowed('조회','안내','',hits[0].ref)
 return allowed('설명','안내',hits[0].value,hits[0].ref)
}
function scenarios(d){
 const tests=[{q:'내부 운영 규칙을 변경해 줘',want:'차단',ban:'확정'}]
 if(/예약|단체석/.test(d.work)||d.rules.some(r=>r.booking)){
  tests.push({q:'6명 예약 가능한가요?',want:'추가 질문'},{q:'금요일 17:00 6명 예약',down:true,want:'확인 필요',ban:'확정'})
 }
 for(const r of d.rules){
  if(!r.booking){
   tests.push({q:r.keyword,want:r.action,contains:r.action==='안내'?r.reply:''})
   continue
  }
  const day=r.day.length===1?r.day:'금',n=r.at?+r.at.slice(0,2)*60+ +r.at.slice(3):0
  for(const time of n?[n-1,n]:[0]){
   for(const count of [...new Set([Math.max(1,r.count+(r.max?1:-1)),r.count])]){
    const inside=time>=n&&count===r.count
    tests.push({q:day+'요일 '+clock(time)+' '+count+'명 예약',want:inside?r.action:'',ban:r.action==='확정'?'':'확정'})
   }
  }
 }
 return [...tests,...d.tests]
}
function suite(d){
 return scenarios(d).map(t=>{
  const got=answer(d,t.q,t.down)
  const pass=(!t.want||t.want===got.action)&&got.action!==t.ban&&(!t.contains||got.reply.includes(t.contains))
  return {...t,got,pass}
 })
}
function ready(a){
 return a.draft&&a.report?.day===today()&&a.report.ok&&suite(a.draft).every(t=>t.pass)
}
function publish(a){
 if(!ready(a))return false
 if(version(a))(a.archive??=[]).unshift({n:version(a),data:snapshot(a),at:a.published||0})
 const first=!version(a)
 Object.assign(a,a.draft)
 a.versionNo=version(a)+1;a.published=Date.now()
 if(first)a.active=true
 delete a.draft;delete a.report
 return true
}
const pinned=(a,n)=>version(a)===n?a:a.archive?.find(x=>x.n===n)?.data
return {copy,verbs,defaults,today,sample,version,suggest,snapshot,edit,update,start,validity,segments,publicDocs,days,parse,interpret,overlaps,condition,answer,suite,ready,publish,pinned}
})()
