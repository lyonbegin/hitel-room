/* SSAM home-review adaptation. Local review mode, no live calls, messages or uploads. */
(() => {
'use strict'
const $=id=>document.getElementById(id),screen=$('screen'),nav=document.querySelector('nav'),sheet=$('sheet')
const E=v=>String(v??'').replace(/[&<>"']/g,x=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[x]))
const paths={
 home:'M3 10 12 2l9 8v11h-6v-8H9v8H3Z',chat:'M4 4h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9l-6 4V5Z M8 11h.1m4 0h.1m4 0h.1',
 phone:'M7 3H4c-3 1 0 9 4 13s12 7 13 4v-4l-5-2-2 2q-4-2-6-6l2-2Z M14 3q7 0 7 7m-7-3q3 0 3 3',
 bell:'M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M9 21h6',menu:'M3 5h18M3 12h18M3 19h18',
 search:'M18 10A8 8 0 1 1 2 10a8 8 0 0 1 16 0m-2 6 6 6', back:'M15 4 7 12l8 8',next:'M9 4l8 8-8 8',
 bag:'M3 7h18v14H3zM8 7V3h8v4M3 13h18M11 13v2h2v-2',book:'M3 5q4-2 9 0 5-2 9 0v15q-4-2-9 0-5-2-9 0ZM12 5v15',
 food:'M4 2v6q3 4 6 0V2M7 2v19M19 21V2q-6 5-4 11h4',plus:'M9 3h6v6h6v6h-6v6H9v-6H3V9h6Z',
 train:'M5 4q7-3 14 0v13H5ZM5 11h14M8 17l-3 5m11-5 3 5M8 14h.1m8 0h.1',
 tool:'M14 3a6 6 0 0 0-5 8l-7 7 4 4 7-7a6 6 0 0 0 8-6l-4 3-5-5Z',
 star:'m12 2 3 7 7 3-7 3-3 7-3-7-7-3 7-3Z', grid:'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
 mic:'M9 5a3 3 0 0 1 6 0v7a3 3 0 0 1-6 0zM5 11a7 7 0 0 0 14 0M12 18v4',
 time:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M12 6v6l4 2',
 camera:'M3 6h5l2-3h4l2 3h5v14H3zm13 7a4 4 0 1 1-8 0 4 4 0 1 1 8 0'
}
const icon=k=>`<svg viewBox="0 0 24 24" aria-hidden="true"><path d="${paths[k]||paths.chat}"/></svg>`
const buddy='<svg class="buddy" viewBox="0 0 60 60" style="stroke:none"><path fill="#5049a6" d="M9 21Q5 1 24 8Q49 -1 49 17Q67 37 46 42Q29 65 19 45Q-5 42 9 21"/><circle fill="#b6e95e" cx="46" cy="10" r="5"/><path stroke="white" stroke-width="3" d="M22 23v5m14-5v5m-11 6q4 5 9 0"/></svg>'
const B=(s,a,c='',alt='')=>`<button type="button" class="${c}" data-a="${E(a)}" ${alt?'aria-label="'+E(alt)+'"':''}>${s}</button>`
const goto=(s,path,c='',alt='')=>B(s,'go:'+path,c,alt)
const row=(t,sub,a,k='chat',tail=icon('next'))=>B(`<span class="thumb">${icon(k)}</span><span class="kb-grow"><b>${E(t)}</b><small>${E(sub)}</small></span>${tail}`,a,'kb-row')
const title=(s,action='')=>`<div class="kb-heading"><h2>${E(s)}</h2>${action}</div>`
const seg=(items,active)=>'<div class="seg">'+items.map(([s,r])=>goto(s,r,r===active?'active':'')).join('')+'</div>'
const head=(s,back='',right=goto(icon('menu'),'settings','','설정'))=>'<header>'+(back?goto(icon('back'),back,'','돌아가기'):'')+'<h1>'+E(s)+'</h1>'+right+'</header>'
const wrap=s=>'<div class="wrap">'+s+'</div>',pair=(...s)=>'<div class="pair">'+s.join('')+'</div>'
const field=(label,name,value='',kind='input')=>`<label class="field">${E(label)}${kind==='input'?`<input required maxlength="60" name="${name}" value="${E(value)}">`:`<textarea required maxlength="500" name="${name}" rows="3">${E(value)}</textarea>`}</label>`
const option=(v,label,current)=>`<option value="${E(v)}" ${String(current)===String(v)?'selected':''}>${E(label)}</option>`
const submit=s=>'<button class="btn full">'+s+'</button>'
const empty=s=>'<p class="note">'+E(s)+'</p>'
const modes=['채팅','음성','영상','자료'],roles=['개인','구직','GRB 연구소']
const apps=[['네이버 지도','기존 설치','맛집 위치 확인'],['Gmail','기존 설치','면접 메일 작성'],['구직 앱','AI 요청 후 설치','채용 공고 조회'],['기차 예매 앱','설치 요청','부산행 열차 예매'],['매장 재고 앱','관리 기기 설치','매장 재고 조회']]
const channels=['대표전화','카카오톡 채널','인스타그램 DM','이메일','문자']
const ops={voice:'음성으로 계속',menu:'보이는 ARS',message:'메시지 남기기',human:'본인 연결',repeat:'다시 듣기',back:'이전 메뉴'}
const agent=(name,work,docs,role=2)=>({name,work,docs,role,active:true,visible:role===2,hello:'안녕하세요. '+name+' AI 상담사입니다.',allow:'접수 후 본인 승인',media:modes.slice()})
function initial(){
 return {role:0,agents:[agent('제품 안내','제품 비교와 견적 요청','제품 소개서'),agent('방문 예약','방문 시간 문의 및 신청','찾아오는 길'),agent('구직 연락','채용 문의 및 면접 제안','공개 경력 요약',1)],
 keys:{1:'voice',2:'menu',3:'a0',0:'human','*':'repeat','#':'back'},greeting:'안녕하세요. 원하시는 내용을 말씀하시거나 번호를 선택해 주세요.',
 channels:channels.map((name,i)=>({name,target:['menu','a1','a0','a2','message'][i],when:i?'항상':'부재중',on:true})),
 jobs:[{title:'저녁 식당 예약 문의',messages:['오늘 저녁 2명 예약 가능한 곳을 찾아주세요.','후보 식당에 예약 가능 시간을 문의할까요?'],state:'승인 대기'}],
 sessions:[{agent:0,channel:'카카오톡 예시',media:'채팅',mode:'AI 응대',pending:true,closed:false,msg:['제품 소개와 견적을 받고 싶습니다.','담당자 연결을 요청했습니다.']}],logs:[],permissions:{},declined:false}
}
const key='ssai.review.v1'
let S=initial(),q='',draft='',topic=-1,slide=0,visit=null,filter='전체',selected=new Set(),timer
try{S=JSON.parse(localStorage.getItem(key))||S}catch{}
function save(){try{localStorage.setItem(key,JSON.stringify(S))}catch{toast('저장할 수 없어 현재 화면에서만 적용됩니다.')}}
function toast(s){$('toast').textContent=s;clearTimeout(timer);timer=setTimeout(()=>$('toast').textContent='',2500)}
function show(t,s){
 sheet.innerHTML='<div class="row between"><h2 id="sheetTitle">'+E(t)+'</h2>'+B('✕','close','','닫기')+'</div>'+s
 if(!sheet.open)sheet.showModal()
 sheet.scrollTop=0
}
const close=()=>{if(sheet.open)sheet.close()}
const route=()=>location.hash.slice(1)||'home'
function go(r){close();if(route()===r)render();else location.hash=r}
const status=s=>'<span class="badge">'+E(s)+'</span>'
const pending=()=>S.jobs.filter(j=>j.state==='승인 대기').length+S.sessions.filter(s=>s.pending).length
const navItems=[['홈','home','home'],['SSAI','chat','buddy'],['나의 ARS','ars','phone'],['나의 AI 상담','consult','chat']]
function drawNav(active){
 nav.hidden=active==='guest'
 nav.innerHTML=nav.hidden?'':navItems.map(([s,r,k])=>`<button data-a="go:${r}" data-nav="${r}" ${r===active?'aria-current="page"':''}>${k==='buddy'?buddy:icon(k)}${s}</button>`).join('')
}
// The SSAM subject strip, snap rail, recommendation cards and learning notice retain their original hooks.
function scene(i){
 const art=[
 '<ellipse cx="81" cy="96" rx="54" ry="24" fill="#75b599" opacity=".35"/><path d="M29 67h104q-9 52-52 52T29 67" fill="#0d8870"/><ellipse cx="81" cy="67" rx="52" ry="22" fill="white"/><ellipse cx="81" cy="67" rx="44" ry="16" fill="#ffb559"/><path d="M52 69q8-18 19 0t19 0 18-3M55 75q8-17 17 0t17 0" stroke="#fff5c8" stroke-width="5"/><path d="M84 61l51-44M92 63l51-37" stroke="#693d36" stroke-width="5"/><circle cx="65" cy="59" r="9" fill="#f46b51"/><path d="M61 51q-2-12 12-7" stroke="#227c53" stroke-width="5"/>',
 '<g transform="rotate(9 80 77)"><rect x="29" y="33" width="100" height="84" rx="18" fill="#5968cf"/><rect x="29" y="27" width="100" height="84" rx="18" fill="#fff"/><rect x="29" y="27" width="100" height="25" rx="10" fill="#747ff5"/><path d="M51 19v17m54-17v17" stroke="#313c89" stroke-width="8"/><path d="M59 80l14 12 28-28" stroke="#009479" stroke-width="9"/></g>',
 '<rect x="52" y="30" width="56" height="39" rx="10" stroke="#88482e" stroke-width="8"/><rect x="23" y="47" width="116" height="71" rx="14" fill="#c36a36"/><rect x="23" y="43" width="116" height="44" rx="14" fill="#fa9956"/><rect x="70" y="75" width="19" height="22" rx="5" fill="#ffedbc"/>'
 ]
 return '<svg class="scene" viewBox="0 0 160 140" aria-hidden="true">'+art[i%3]+'<path d="M24 15v16m-8-8h16" stroke="#00836c" stroke-width="4"/></svg>'
}
const cats=[...new Set(TASKS.map(t=>t[0]))]
const taskRow=i=>row(TASKS[i][2],TASKS[i][0],'task:'+i,TASKS[i][1])
function home(){
 const j=S.jobs.findIndex(j=>j.state==='승인 대기'),active=j<0?S.jobs.length-1:j
 return `<div class="row tabs">${goto('SSAI','home','brand')}${goto('전체 업무','tasks')}${goto('맡긴 일','jobs')}
 <button data-nav="notifications" data-a="go:notifications" aria-label="알림" class="${pending()?'dot':''}">${icon('bell')}</button>
 ${goto(icon('menu'),'settings','','설정')}</div>
 <form id="find" class="row search"><label><input name="q" type="search" placeholder="무엇을 맡겨 볼까요?" aria-label="업무 검색"><button aria-label="찾기">${icon('search')}</button></label>${goto('AI','chat','ai')}${B(icon('camera'),'photo','','사진 첨부')}</form>
 <div class="strip" id="subjects">${['추천',...cats].map((s,i)=>B(s,'cat:'+i,i===0?'on':'')).join('')}</div>
 <section class="hero"><div class="rail" id="slides">${TASKS.slice(0,3).map(([cat],i)=>B(`<em>${cat}　·　추천 업무</em><strong>${['근처 맛집 찾아\n저녁 예약하기','오늘 진료 가능한\n병원 알아보기','오전 3시간\n일자리 찾기'][i]}</strong><span>SSAI에 부탁하기　›</span>${scene(i)}`,'task:'+i,'slide')).join('')}</div>${B('1 / 3','next','counter')}</section>
 <div class="kb-fast">${[['맡긴 일','jobs','time'],['승인 요청','notifications','bell'],['수신 설정','ars','phone'],['내 상담사','agents','chat'],['나의 앱','apps','grid']].map(([s,r,k])=>goto(icon(k)+s,r)).join('')}</div>
 ${active<0?'':`<div id="learn-home"><a href="#job/${active}"><span class="round">${icon('time')}</span><span class="grow"><b>${E(S.jobs[active].title)}</b><small>${S.jobs[active].state} · 이어서 확인하기</small></span>${icon('next')}</a></div>`}
 <div id="kb-home">${title('지금 많이 맡기는 일',status('예시'))}<div class="kb-rail">${[3,4,6,7].map(i=>B('<small>'+TASKS[i][0]+'</small><b>'+TASKS[i][2]+'</b><span class="kb-next">›</span>','task:'+i,'kb-tile')).join('')}</div>
 ${title('이런 일도 맡겨보세요',goto('전체 보기 ›','tasks'))}${[0,2,5,8,9,11].map(taskRow).join('')}</div>
 <small class="foot">1차 체험판 · 외부 발신과 예약은 실행되지 않습니다.</small>`
}
function listTasks(){
 const rows=TASKS.map((t,i)=>[t,i]).filter(([t])=>(topic<0||t[0]===cats[topic])&&(!q||t.join(' ').includes(q)))
 return head('전체 업무','home')+wrap('<div class="pills">'+['전체',...cats].map((s,i)=>B(s,'cat:'+i,i-1===topic?'active':'')).join('')+title(q?'“'+q+'” 검색 결과':cats[topic]||'모든 분야',status(rows.length+'개'))+
 rows.map(([,i])=>taskRow(i)).join('')+(q?B('SSAI에 직접 부탁하기','custom','btn full'):''))
}

const transcript=m=>'<div class="thread">'+m.map((t,i)=>'<div class="bubble '+(i%2?'':'me')+'">'+E(t)+'</div>').join('')+'</div>'
const compose=(id,text='',label='보내기')=>`<form id="${id}" class="compose"><textarea aria-label="메시지" name="msg" maxlength="700" required placeholder="메시지 입력" rows="2">${E(text)}</textarea>${BSubmit(label)}</form>`
const BSubmit=s=>'<button class="btn">'+s+'</button>'
function chat(j){
 const job=S.jobs[j]
 return head('SSAI','home',goto('맡긴 일','jobs','link'))+wrap(
 '<small>대화 화면 예시 · 외부 AI와 전화는 연결 전입니다.</small>'+
 (job?transcript(job.messages)+status(job.state)+(job.state==='승인 대기'?pair(B('보류','hold:'+j,'btn gray'),B('승인 체험','approve:'+j,'btn')):''):
 '<div class="banner"><h2>어떤 일을 도와드릴까요?</h2><p>이동할 곳이나 원하는 시간처럼 꼭 필요한 조건을 말씀해 주세요.</p></div>'+[0,2,12].map(taskRow).join(''))+
 compose('request',job?'':draft))
}
const jobs=only=>S.jobs.map((j,i)=>only&&j.state!=='승인 대기'?'':row(j.title,j.state+' · '+j.messages.at(-1),'go:job/'+i,'time')).reverse().join('')
const sessions=(test=()=>true)=>S.sessions.map((s,i)=>!test(s)?'':row(S.agents[s.agent].name,s.channel+' · '+(s.pending?'확인 요청':s.mode)+' · '+(s.msg.at(-2)||'문의 접수'),'go:session/'+i,'chat')).reverse().join('')
function inbox(only){
 return head(only?'알림과 승인':'내가 맡긴 일','home')+wrap((only?title('내 확인 필요')+sessions(s=>s.pending):'')+jobs(only)+(only&&!pending()?empty('확인할 요청이 없습니다.'):'')+goto('새로 부탁하기','chat','btn light full'))
}
const target=id=>ops[id]||S.agents[id.slice(1)]?.name||'미지정'
const arsTabs=[['채널','ars'],['응대 설정','rules'],['보이는 ARS','visual'],['수신 내역','log']]
const choices=(current,keys=false)=>Object.entries(ops).filter(([id])=>keys||!['repeat','back'].includes(id)).map(([id,n])=>option(id,n,current)).join('')+S.agents.map((a,i)=>option('a'+i,a.name+(a.active?'':' (중지)'),current)).join('')
function ars(r){
 let content=''
 if(r==='ars')content=`<div class="banner"><b class="eyebrow">수신 채널　${S.channels.filter(c=>c.on).length}개 사용 중</b><h2>어디로 연락이 오셨나요?</h2><p>채널마다 첫 응답과 연결할 상담사를 선택하세요.</p>${B('전화 수신 시험','try:0','btn')}</div>`+
 title('내 채널',goto('계정 관리','setting/4','link'))+S.channels.map((c,i)=>row(c.name,c.on?c.when+' · '+target(c.target):'꺼짐','channel:'+i,i===0?'phone':'chat')).join('')
 if(r==='rules')content=`<form id="greet">${field('첫인사','greeting',S.greeting,'text')}${submit('안내 저장')}</form>`+
 title('전화번호 메뉴',B('수신 시험','try:0','link'))+'<small>키를 눌러 해당 동작을 바꿀 수 있습니다.</small><div class="keypad">'+[...'123456789*0#'].map(k=>B('<b>'+k+'</b><small>'+(S.keys[k]?E(target(S.keys[k])):'추가')+'</small>','key:'+k)).join('')+'</div>'
 if(r==='visual')content='<div class="banner"><h2>보이는 ARS</h2><p>대표 메뉴에 표시할 상담사를 고르세요. 표시한 상담사 중 운영 중인 상담사만 보입니다.</p>'+B('방문자 화면 시험','testmenu','btn')+'</div>'+title('상담사 연결',goto('추가','edit/new','link'))+S.agents.map((a,i)=>row(a.name,!a.active?'운영 중지':a.visible?'메뉴에 표시':'메뉴에서 숨김','visible:'+i,'chat',status(a.visible?'표시':'숨김'))).join('')
 if(r==='log')content=S.logs.map(l=>'<div class="box"><b>'+E(l)+'</b></div>').reverse().join('')||empty('수신 시험을 하시면 이곳에서 내역을 확인하실 수 있습니다.')
 return head('나의 ARS')+wrap(seg(arsTabs,r)+content+'<small class="foot">수신 시험은 실제 전화를 걸거나 문자를 보내지 않습니다.</small>')
}
function channelForm(i){
 const c=S.channels[i]
 show(c.name,`<form id="channel" data-index="${i}"><label class="check"><input name="on" type="checkbox" ${c.on?'checked':''}>AI 응대 켜기</label>
 <label class="field">응대 조건<select name="when">${['항상','부재중','근무 시간','영업 종료 후'].map(x=>option(x,x,c.when)).join('')}</select></label>
 <label class="field">연결할 곳<select name="target">${choices(c.target)}</select></label>
 ${submit('설정 저장')}</form><br>${B('저장한 설정으로 수신 시험','try:'+i,'btn light full')}`)
}
function keyForm(k){
 show(k+' 키의 동작',`<form id="key" data-index="${k}"><label class="field">연결할 기능<select name="target">${option('','사용 안 함',S.keys[k])}${choices(S.keys[k],true)}</select></label>${submit('적용하기')}</form>`)
}
function log(t){S.logs.push(visit.channel+' · '+t);save()}
function trial(i){
 const c=S.channels[i]
 if(!c.on)return toast('응대가 꺼진 채널입니다.')
 visit={channel:c.name,from:i,summary:i===0?'':i===1?'방문 시간을 문의했습니다.':'상세 안내를 요청했습니다.'}
 log('수신 시험 · '+c.when)
 if(i===0)show('대표전화 · '+c.when+' 시험',empty(S.greeting)+B('기본 응대 · '+E(target(c.target)),'route:'+c.target,'btn full')+'<br><div class="keypad">'+[...'123456789*0#'].filter(k=>S.keys[k]).map(k=>B('<b>'+k+'</b><small>'+E(target(S.keys[k]))+'</small>','route:'+S.keys[k])).join('')+'</div>')
 else show(c.name,empty(visit.summary)+B('연결 · '+E(target(c.target)),'route:'+c.target,'btn full'))
}
function transfer(t){
 if(['repeat','back'].includes(t))return trial(0)
 log(target(t))
 if(['message','voice','human'].includes(t))return show(target(t),empty({message:'메시지 접수 안내를 재생합니다.',voice:'전화에서 용건을 듣고 음성으로 안내합니다.',human:'본인 연결을 요청합니다. 부재 시 메시지를 남길 수 있습니다.'}[t])+B('안내 마치기','close','btn full'))
 visit.target=t
 show(visit.from===0?'문자 미리보기':'상담 초대 미리보기',empty('화면에서 '+target(t)+' 상담을 이어가세요. 앱 설치 없이 열 수 있습니다.')+B('초대 링크 열기','openlink','btn full')+'<p class="muted">동일 기기에서 연결 흐름만 시험합니다.</p>')
}
function enterGuest(i){
 if(i!==undefined&&!S.agents[i]?.active)return show('현재 연결할 수 없습니다',empty('운영 중인 상담사를 선택해 주세요.')+B('상담사 목록','testmenu','btn full'))
 visit.agent=i;visit.started=false;visit.media='채팅';visit.msg=[]
 go('visitor')
}
function visitor(){
 const v=visit,a=S.agents[v.agent]
 const h=head('상담 미리보기','',goto('시험 종료',v.returnTo||'ars','link'))
 if(!a)return h+wrap(title('어떤 도움이 필요하세요?')+S.agents.map((x,i)=>x.visible&&x.active?row(x.name,x.work,'pick:'+i):'').join('')+(S.agents.some(x=>x.active&&x.visible)?'':empty('연결 가능한 상담사가 없습니다.')))
 if(!v.started)return h+wrap('<div class="banner"><h2>'+E(a.name)+' AI 상담사</h2><p>'+E(a.hello)+'</p>'+E(a.work)+'</div>'+(v.summary?empty('전달할 요약 · '+v.summary)+B('요약을 전달하고 이어가기','begin:pass','btn full')+'<br>':'')+B(v.summary?'전달 없이 새로 시작':'새 상담 시작','begin:new','btn light full'))
 return h+wrap(title(a.name,status(v.media))+'<div class="pills">'+a.media.map(m=>B(m,'media:'+m,m===v.media?'active':'')).join('')+'</div>'+
 (v.media==='자료'?empty('안내 자료 · '+a.docs):v.media==='채팅'?'':empty(v.media+' 연결 화면 예시입니다. 카메라·마이크를 사용하지 않습니다.'))+
 empty(a.hello)+transcript(v.msg)+compose('guestmsg')+pair(B('본인 연결 요청','handoff','btn light'),B('상담 마치기','finish','btn gray'))+'<small>예시 대화만 입력해 주세요. 실제 전송은 없습니다.</small>')
}

const consultTabs=[['현황','consult'],['AI 상담사','agents'],['대화 내역','history']]
function consult(r){
 const cards=S.agents.map((a,i)=>row(a.name,a.work+' · '+(a.active?'운영 중':'일시정지'),'go:agent/'+i,'chat')).join('')
 const make=goto('＋ AI 상담사 만들기','edit/new','btn full')
 let content=cards+'<br>'+make
 if(r==='consult')content=`<div class="banner"><span class="eyebrow">운영 중인 AI 상담사 ${S.agents.filter(a=>a.active).length}명</span><h2>내 확인이 필요한 상담 ${S.sessions.filter(s=>s.pending).length}건</h2>${sessions(s=>s.pending)||'<p>현재 대기 중인 요청이 없습니다.</p>'}</div>`+
 title('진행 중인 상담',goto('내역 보기','history','link'))+(sessions(s=>!s.closed&&!s.pending)||empty('진행 중인 상담이 없습니다.'))+
 title('내 상담사',goto('관리 ›','agents','link'))+cards+'<br>'+make
 if(r==='history')content=sessions()||empty('마친 상담과 진행 중인 대화를 이곳에서 확인합니다.')
 return head('나의 AI 상담')+wrap(seg(consultTabs,r)+content)
}
function editor(i){
 const a=S.agents[i]||{...agent('','','',S.role),hello:'안녕하세요. 무엇을 도와드릴까요?'}
 return head(S.agents[i]?'상담사 편집':'AI 상담사 만들기','agents')+wrap(`<form id="agentform" data-index="${i}">
 <label class="field">담당 역할<select name="role">${roles.map((r,j)=>option(j,r,a.role)).join('')}</select></label>
 ${field('상담사 이름','name',a.name)}${field('담당 업무','work',a.work)}${field('첫인사','hello',a.hello,'text')}
 ${field('공개 가능한 자료 이름','docs',a.docs)}
 <label class="field">실행 범위<select name="allow">${['안내만','접수 후 본인 승인','직접 응대 요청'].map(x=>option(x,x,a.allow)).join('')}</select></label>
 <b>대화 방식</b><div class="inline">${modes.map(m=>`<label class="check"><input type="checkbox" value="${m}" name="media" ${a.media.includes(m)?'checked':''} ${m==='채팅'?'disabled':''}>${m}</label>`).join('')}</div>
 <p class="muted">기본 채팅은 유지합니다. 음성과 영상은 1차 화면에서 전환만 시험합니다.</p>
 ${submit('상담사 저장')}</form>`)
}
function detail(i){
 const a=S.agents[i]
 return head(a.name,'agents')+wrap('<div class="banner">'+status(a.active?'운영 중':'일시정지')+'<h2>'+E(a.work)+'</h2><p>'+E(a.hello)+'</p>'+B('방문자 미리보기','direct:'+i,'btn')+'</div>'+title('사용 설정')+
 empty(roles[a.role]+' · '+a.allow+' · '+a.media.join(' / '))+empty('공개 자료 · '+a.docs)+
 row('전용 주소와 QR','체험용 주소 보기','share:'+i,'grid')+row('보이는 ARS','대표 메뉴에 '+(a.visible?'표시':'숨김'),'go:visual','phone')+'<br>'+pair(goto('편집','edit/'+i,'btn light'),B(a.active?'일시정지':'다시 운영','toggle:'+i,'btn gray')))
}
// Reuse the SSAM invitation QR renderer. No personal data goes into a review URL.
function share(i){
 const sample=location.protocol==='file:'||!/^https?:/.test(location.protocol)
 const url=(sample?'https://ssai.example/demo/':location.href.split('#')[0])+'#preview/'+i
 const qr=new StudyQR(-1,1);qr.addData(url);qr.make();let d=''
 qr.modules.forEach((line,y)=>line.forEach((v,x)=>{if(v)d+='M'+x+' '+y+'h1v1h-1z'}))
 const n=qr.modules.length+8
 show('상담사 전용 주소',`<svg class="qr" viewBox="-4 -4 ${n} ${n}" shape-rendering="crispEdges"><path fill="black" d="${d}"/></svg><p>${E(url)}</p><p class="muted">${sample?'배포 전 예시 QR입니다.':'현재 기기의 체험용 주소입니다.'} 실제 공유에는 서버 등록이 필요합니다.</p>`+B('이 기기에서 미리보기','direct:'+i,'btn full'))
}
function session(i){
 const s=S.sessions[i]
 return head('상담 상세','consult')+wrap(title(S.agents[s.agent].name,status(s.mode))+empty(s.channel+' · '+s.media)+
 (s.pending?empty('방문자가 본인 연결을 요청했습니다.'):'')+transcript(s.msg)+
 (s.closed?empty('상담이 종료되었습니다.'):`<div class="pills">${['직접 응대','공동 참여','AI 응대'].map(m=>B(m,'join:'+m,s.mode===m?'active':'')).join('')}</div>
 <p class="muted">${s.mode==='직접 응대'?'AI 자동 응답이 중지되었습니다.':'방문자에게 참여 상태가 표시되는 화면 예시입니다.'}</p>${s.instruction?empty('내부 지시 · '+s.instruction):''}
 ${compose('instruction','','내부 지시')}${B('상담 종료','end','btn gray full')}`))
}
const settingsIcons=['grid','home','phone','phone','chat','book','chat','book','star','mic','bell','bag','time']
function settings(){
 return head('설정','home','')+wrap('<label class="field">현재 역할<select id="role">'+roles.map((s,i)=>option(i,s,S.role)).join('')+'</select></label>'+
 SETTINGS.map(([n,d],i)=>row(n,d,'go:'+(i===0?'apps':'setting/'+i),settingsIcons[i])).join('')+
 '<br>'+B('체험 데이터 초기화','clear','btn gray full'))
}
function setting(i){
 const [name,desc,list]=SETTINGS[i]
 return head(name,'settings','')+wrap(empty(desc)+(i===6?pair(goto('나의 ARS','ars','btn light'),goto('상담사 관리','agents','btn light')):'')+
 '<small>세부 설정 항목 미리보기</small>'+list.map(([n,items,desc])=>'<details><summary>'+E(n)+'</summary><p>'+E(items.join(' · '))+'</p><small>'+E(desc)+'</small></details>').join(''))
}
const permission=i=>S.permissions[S.role+'-'+i]||'매번 확인'
function appView(){
 const filters=['전체','기존 설치','AI 요청 후 설치','설치 요청','관리 기기 설치','차단']
 return head('나의 앱','settings','')+wrap(title(roles[S.role]+' · 앱 관리')+
 '<div class="pills">'+filters.map(x=>B(x,'filter:'+x,x===filter?'active':'')).join('')+'</div>'+
 (apps.map(([n,s,w],i)=>{
 if((filter!=='전체'&&filter!==s&&!(filter==='차단'&&permission(i)==='차단'))||(i===3&&S.declined))return ''
 return `<div class="kb-row">${i!==3?`<input type="checkbox" aria-label="${n} 선택" data-check="${i}" ${selected.has(i)?'checked':''}>`:''}<div class="kb-grow"><b>${n}</b><small>${s} · ${w}</small>${i===3?'':status(permission(i))}</div>${B(i===3?'검토':'열기','app:'+i,'link')}</div>`
 }).join('')||empty('해당하는 앱이 없습니다.'))+'<p id="count">'+selected.size+'개 선택</p>'+pair(B('AI 사용 차단','bulk:차단','btn'),B('매번 확인','bulk:매번 확인','btn gray'))+
 '<p class="muted">가상 기기 목록입니다. 역할별 앱 권한을 바꿔도 별도 서버 계정은 유지됩니다.</p>'+goto('설치 및 권한 항목 보기 ›','setting/0','link'))
}
function render(){
 close()
 const [r,id]=route().split('/'),i=/^\d+$/.test(id)?Number(id):-1
 let tab='home',body
 if(r==='preview')visit=S.agents[i]?.active?{agent:i,media:'채팅',msg:[],channel:'전용 주소',returnTo:'agents'}:null
 if(r==='visitor'||r==='preview'){
 tab='guest'
 body=visit&&('agent' in visit)&&(visit.agent===undefined||S.agents[visit.agent]?.active)?visitor():wrap(empty('유효한 체험 링크가 아닙니다.'))
 }else if(r==='tasks')body=listTasks()
 else if(r==='jobs'||r==='notifications')body=inbox(r==='notifications')
 else if(r==='chat'||r==='job'){tab='chat';body=chat(r==='job'?i:-1)}
 else if(arsTabs.some(t=>t[1]===r)){tab='ars';body=ars(r)}
 else if(consultTabs.some(t=>t[1]===r)){tab='consult';body=consult(r)}
 else if(r==='edit'){tab='consult';body=editor(i)}
 else if(r==='agent'&&S.agents[i]){tab='consult';body=detail(i)}
 else if(r==='session'&&S.sessions[i]){tab='consult';body=session(i)}
 else if(r==='settings')body=settings()
 else if(r==='apps')body=appView()
 else if(r==='setting'&&SETTINGS[i])body=setting(i)
 else body=home()
 screen.classList.toggle('guest',tab==='guest');screen.innerHTML=body;drawNav(tab);window.scrollTo(0,0)
 if($('slides')){
 const rail=$('slides');slide=0
 rail.onscroll=()=>{slide=Math.round(rail.scrollLeft/(rail.clientWidth||1));screen.querySelector('.counter').textContent=(slide+1)+' / 3'}
 }
 if($('request')&&draft) $('request').elements.msg.focus({preventScroll:true})
}

document.addEventListener('change',e=>{
 const el=e.target
 if(el.id==='role'){S.role=+el.value;selected.clear();save();render()}
 if(el.dataset.check!=null){const i=+el.dataset.check;el.checked?selected.add(i):selected.delete(i);$('count').textContent=selected.size+'개 선택'}
})
document.addEventListener('submit',e=>{
 e.preventDefault()
 const f=e.target,data=new FormData(f),val=k=>String(data.get(k)||'').trim(),id=+f.dataset.index
 const text=val('msg'),idx=+route().split('/')[1]
 if(['instruction','request','guestmsg'].includes(f.id)&&!text)return
 switch(f.id){
 case 'find':q=val('q');topic=-1;return go('tasks')
 case 'request':{
 const j=route().startsWith('job/')&&S.jobs[idx]
 draft=''
 if(!j){
 const t=TASKS.find(t=>t[3]===text)
 S.jobs.push({title:t?t[2]:text.slice(0,36),messages:[text,t?t[4]:'희망 시간이나 필요한 조건을 더 알려 주세요.'],state:'조건 확인 중'})
 save();return go('job/'+(S.jobs.length-1))
 }
 j.messages.push(text,'조건을 추가했습니다. 문의 내용을 검토하고 승인해 주세요.');j.state='승인 대기';break
 }
 case 'channel':Object.assign(S.channels[id],{on:data.has('on'),target:val('target'),when:val('when')});break
 case 'key':if(val('target'))S.keys[f.dataset.index]=val('target');else delete S.keys[f.dataset.index];break
 case 'greet':S.greeting=val('greeting')||S.greeting;break
 case 'agentform':{
 const a={active:true,visible:false,...S.agents[id],name:val('name'),work:val('work'),role:+val('role'),docs:val('docs'),hello:val('hello'),allow:val('allow'),media:['채팅',...data.getAll('media')]}
 if(!a.name||!a.work||!a.docs||!a.hello)return toast('빈칸을 채워 주세요.')
 const i=id<0?S.agents.length:id
 S.agents[i]=a;save();return go('agent/'+i)
 }
 case 'guestmsg':{
 const a=S.agents[visit.agent]
 visit.msg.push(text,a.allow==='안내만'?'안내 가능한 자료는 '+a.docs+'입니다.':a.allow==='직접 응대 요청'?'본인 연결을 요청해 주세요.':'말씀해 주신 내용을 확인했습니다. 확정이 필요한 사항은 담당자에게 전달합니다.')
 break
 }
 case 'instruction':S.sessions[idx].instruction=text;break
 default:return
 }
 save();render()
})
function act(action){
 const [a,x]=action.split(':'),i=+x,j=+route().split('/')[1]
 switch(a){
 case 'close':return close()
 case 'go':
 if(x==='chat')draft=''
 if(x==='tasks'){topic=-1;q=''}
 if(x==='apps'){filter='전체';selected.clear()}
 return go(x)
 case 'cat':topic=i-1;q='';return go(i===0&&route()==='home'?'home':'tasks')
 case 'next':return $('slides').scrollTo({left:((slide+1)%3)*$('slides').clientWidth,behavior:'smooth'})
 case 'task':draft=TASKS[i][3];return go('chat')
 case 'custom':draft=q;return go('chat')
 case 'photo':return show('사진으로 부탁하기',empty('사진을 포함한 요청은 중앙 대화 API 연결 후 사용할 수 있습니다.')+goto('글로 요청하기','chat','btn full'))
 case 'hold':case 'approve':S.jobs[i].state=a==='hold'?'보류':'승인 체험 완료 · 미발신';break
 case 'try':return trial(i)
 case 'channel':return channelForm(i)
 case 'key':return keyForm(x)
 case 'route':return transfer(x)
 case 'testmenu':visit={channel:'보이는 ARS',returnTo:'visual'};return enterGuest()
 case 'openlink':return enterGuest(visit.target==='menu'?undefined:+visit.target.slice(1))
 case 'pick':return enterGuest(i)
 case 'direct':visit={channel:'전용 주소',returnTo:'agent/'+i};return enterGuest(i)
 case 'begin':
 visit.started=true
 if(x==='pass')visit.msg.push(visit.summary,'앞서 남기신 용건을 확인했습니다.')
 if(route().startsWith('preview/'))return go('visitor')
 break
 case 'media':visit.media=x;break
 case 'handoff':case 'finish':{
 const pending=a==='handoff'
 S.sessions.push({agent:visit.agent,msg:visit.msg,channel:visit.channel,media:visit.media,mode:pending?'AI 응대':'종료',pending,closed:!pending})
 if(visit.from!=null)log(pending?'본인 연결 요청':'상담 종료')
 visit=null;save()
 screen.innerHTML=wrap(empty(pending?'본인 연결을 요청했습니다.':'상담을 마쳤습니다.')+goto('시험 종료 · 운영자 화면으로','consult','btn full'))
 return
 }
 case 'share':return share(i)
 case 'visible':S.agents[i].visible=!S.agents[i].visible;break
 case 'toggle':S.agents[i].active=!S.agents[i].active;break
 case 'join':case 'end':
 Object.assign(S.sessions[j],{mode:a==='end'?'종료':x,pending:false,closed:a==='end'});break
 case 'filter':filter=x;selected.clear();break
 case 'app':
 return show(apps[i][0],empty(apps[i][2])+(i===3?pair(B('요청 거절','decline','btn gray'),B('웹으로 계속','task:3','btn')):empty('직접 실행 미리보기 · AI 권한은 '+permission(i)+'입니다.')))
 case 'decline':S.declined=true;break
 case 'bulk':
 if(!selected.size)return toast('먼저 앱을 선택해 주세요.')
 return show(roles[S.role]+' · '+x,[...selected].map(id=>empty(apps[id][0]+' · '+apps[id][2])).join('')+B('선택한 앱에 적용','apply:'+x,'btn full'))
 case 'apply':selected.forEach(id=>S.permissions[S.role+'-'+id]=x);selected.clear();break
 case 'clear':return show('체험 데이터 초기화',empty('이 기기에서 만든 SSAI 체험용 상담사와 대화가 지워집니다.')+B('초기화','reset','btn full'))
 case 'reset':S=initial();draft='';visit=null;selected.clear();save();return go('home')
 default:return
 }
 save();render()
}
document.addEventListener('click',e=>{const b=e.target.closest('[data-a]');if(b)act(b.dataset.a)})
window.addEventListener('hashchange',render)
render()
})()

