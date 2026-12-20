'use strict'
function SSAIWorkspace({state,save,go,show,close,toast,render,route,E,B,goto,icon,pair,option,empty,openTutor,$,sheet,screen}){
const M=Switchboard, S=state
const line=(id=S().selectedLine)=>S().lines.find(l=>l.id===id)
const agent=id=>S().agents.find(a=>a.id===id)
const record=id=>S().records.find(r=>r.id===id)
const labels={natural:'용건 먼저 듣기',menu:'번호 선택과 용건 듣기',visual:'보이는 ARS 먼저',direct:'상담사 바로 안내'}
const whenText=l=>['항상','부재중'].includes(l.when)?l.when:l.when+' '+l.start+'–'+l.end
const ref=t=>M.agentFor(S(),t)
const live=t=>M.enabled(S(),t)
const list=(l,g)=>g?l.items.find(t=>t.id===g)?.children:l.items
const media=['채팅','음성','영상','자료']
const icons={
 store:'M3 10v11h18V10M2 10l2-7h16l2 7c0 4-5 4-5 0 0 4-5 4-5 0 0 4-5 4-5 0 0 4-5 4-5 0M9 21v-6h6v6',
 stock:'M3 3v18h18M6 15l5-6 4 3 6-8m-6 0h6v6',shield:'M12 2 3 6v6q1 7 9 10 8-3 9-10V6zM8 12l3 3 5-6',
 flow:'M4 3h6v6H4zM14 15h6v6h-6zM7 9v9h7m-1-12h6m-3-3 3 3-3 3',
 edit:'M3 21l5-1L21 7l-4-4L4 16zM14 6l4 4',
 add:'M12 5v14M5 12h14',file:'M5 2h9l5 5v15H5zM14 2v6h5M9 12h6m-6 4h4',
 check:'M4 12l5 5L20 6',arrow:'M4 12h16m-6-6 6 6-6 6',play:'M7 4v16l13-8z',
 dial:'M5 4h.1M12 4h.1M19 4h.1M5 10h.1M12 10h.1M19 10h.1M5 16h.1M12 16h.1M19 16h.1M12 21h.1',
 voice:'M3 9v6m4-9v12m5-15v18m5-14v10m4-7v4',mail:'M2 5h20v14H2zM2 5l10 8 10-8',
 copy:'M8 8h13v13H8zM3 15V3h12',down:'M6 9l6 6 6-6',up:'M6 15l6-6 6 6',profile:'M16 8a4 4 0 1 1-8 0 4 4 0 0 1 8 0M4 21c0-9 16-9 16 0',
 branch:'M6 4v11q0 3 3 3h9m-4-4 4 4-4 4',
 menu2:'M4 6h16M4 12h10m-10 6h7m5-1 2 2 4-5',dot:'M5 12h.1M12 12h.1M19 12h.1'
}
const I=k=>icons[k]?'<svg viewBox="0 0 24 24" aria-hidden="true" class="i-'+k+'"><path d="'+icons[k]+'"/></svg>':icon(k)
const glyph=a=>['store','stock','shield','home','book','tool','profile','grid'][M.kinds.indexOf(a.kind)]||'chat'
const lineIcon=l=>l.type==='전화'?'phone':l.type==='이메일'?'mail':l.type==='웹사이트'?'grid':'chat'
const mark=(a,small=false)=>'<span class="d-avatar tone'+(M.kinds.indexOf(a.kind)+(a.id==='busan'?4:0))+(small?' mini':'')+'">'+I(glyph(a))+'</span>'
const btn=(text,a,c='',alt)=>B(text,'d:'+a,c,alt)
const goBtn=(s,r,c='d-link')=>goto(s,r,c)
const primary=(t,a)=>btn(t,a,'d-primary')
const secondary=(t,a)=>btn(t,a,'d-secondary')
const link=(t,a)=>btn(t,a,'d-link')
const danger=(t,a)=>btn(t,a,'d-danger')
const add=(t,a)=>btn(I('add')+t,a,'d-add')
const chip=(t,c='')=>'<span class="d-chip '+c+'">'+E(t)+'</span>'
const info=t=>'<p class="d-info">'+E(t)+'</p>'
const section=(t,act='',extra='')=>'<div class="d-heading"><h2>'+E(t)+'</h2>'+extra+act+'</div>'
const note=t=>'<div class="d-note">'+E(t)+'</div>'
const blank=(t,h='')=>'<div class="d-zero"><b>'+E(t)+'</b>'+info(h)+'</div>'
const row=(name,desc,action,ic,tail=I('next'))=>btn((ic||'')+'<span class="d-grow"><b>'+E(name)+'</b>'+(desc?'<small>'+E(desc)+'</small>':'')+'</span>'+tail,action,'d-row')
const sel=(label,key,items,value)=>'<label class="d-field">'+E(label)+'<select name="'+key+'">'+(Array.isArray(items)?items.map(x=>option(x,x,value)):Object.entries(items).map(([k,s])=>option(k,s,value))).join('')+'</select></label>'
const input=(label,key,value='',ph='',required=false,n=64,type='text')=>'<label class="d-field">'+E(label)+'<input name="'+key+'" type="'+type+'" '+(required?'required':'')+' maxlength="'+n+'" value="'+E(value)+'" placeholder="'+E(ph)+'"></label>'
const area=(label,key,value='',ph='',required=false,n=500)=>'<label class="d-field">'+E(label)+'<textarea rows="3" name="'+key+'" '+(required?'required':'')+' maxlength="'+n+'" placeholder="'+E(ph)+'">'+E(value)+'</textarea></label>'
const check=(t,key,yes,val='on')=>'<label class="d-check"><input type="checkbox" name="'+key+'" value="'+E(val)+'" '+(yes?'checked':'')+'>'+E(t)+'</label>'
const form=(id,html,submit='저장하기',data='')=>'<form class="d-form" id="'+id+'" data-ref="'+E(data)+'">'+html+'<div class="d-error" role="alert"></div><button class="d-primary">'+E(submit)+'</button></form>'
function popup(t,h){show(t,'<div class="d-dialog">'+h+'</div>')}
function fail(msg){
 const error=(sheet.open?sheet:screen).querySelector('.d-error')
 if(error){error.textContent=msg;error.scrollIntoView({block:'nearest'})}else toast(msg)
}
const ask=(t,msg,b,a)=>popup(t,note(msg)+btn(b,a,'d-primary warn'))
const arsTabs=[['ars','수신 경로'],['connections','내 AI 연결'],['log','응대 기록']]
const aiTabs=[['consult','내 상담사'],['library','지식 자료'],['history','상담 내역']]
const tabs=(arr,tab)=>'<div class="d-tabs">'+arr.map(([r,t])=>btn(t,'to:'+r,r===tab?'active':'')).join('')+'</div>'
const columns=(left,right)=>'<div class="d-cols"><div>'+left+'</div><div>'+right+'</div></div>'
function frame(name,body,back='',right='',group='',tab=''){
 return '<div class="desk"><header class="d-head">'+(back?goto(I('back'),back,'d-icon','돌아가기'):'')+'<h1>'+E(name)+'</h1>'+(right||btn('<i></i> 체험 모드','info','d-test')+goto(I('menu'),'settings','d-icon','설정'))+'</header>'+
 (group?tabs(group==='ars'?arsTabs:aiTabs,tab):'')+'<div class="d-body">'+body+'</div></div>'
}
const ctaTest=l=>primary(I('play')+(l.type==='전화'?'전화 수신 테스트':'수신 테스트'),'try:'+l.id)
const whenOptions=['항상','부재중','지정 시간','지정 시간 외']
let trial=null,historyFilter='전체',filterLine='',filterAgent='',search='',docSearch='',agentFilter='전체',lastURL='',recognition=null,playback=null
function ars(){
 const l=line()
 const picker='<div class="d-routebar">'+btn(I(lineIcon(l))+'<span>'+E(l.name)+'</span>'+I('down'),'picker','d-pick')+link(I('add')+'경로 추가','newLine')+'</div>'
 const active=allAgents(l).filter(a=>a.active)
 const mailbox=S().records.filter(r=>r.line===l.id&&r.pending)
 const left='<section class="d-signal"><div class="d-between"><span>'+E(l.type)+'　'+E(l.address||'주소 미지정')+'</span>'+btn('<i></i>'+(l.on?'응대 켜짐':'응대 꺼짐'),'power:'+l.id,'d-switch '+(l.on?'':'off'))+'</div>'+
 '<div class="d-greet">'+I('voice')+'<p>'+E(l.greeting)+'</p></div>'+
 btn('<span>'+E(whenText(l))+' · '+E(labels[l.mode])+'</span>'+I('edit'),'line:'+l.id,'d-settings')+
 '<div class="d-actions">'+ctaTest(l)+secondary(I('grid')+'보이는 ARS','visual:'+l.id)+'</div></section>'+
 section('직접 처리할 연락',link('규칙 편집','rules:'+l.id))+
 '<div class="d-card">'+(l.rules.length?l.rules.map(r=>row(r.name,M.ops[r.to],'rule:'+l.id+':'+r.id,'<span class="d-dot '+(r.on?'':'off')+'"></span>',r.on?I('next'):chip('꺼짐','gray'))).join(''):row('일상 응대 추가','상담사 없이 안내하거나 용건을 접수합니다.','rule:'+l.id,I('add')))+'</div>'+
 row('응대 기록',mailbox.length?'확인할 연락 '+mailbox.length+'건':'이 경로에서 받은 연락 보기','logs:'+l.id,I('time'))
 const right=section('상대방이 선택할 메뉴',link('추가','item:'+l.id))+
 '<div class="d-card d-menu">'+(l.items.length?l.items.map(m=>menuRow(l,m)).join(''):blank('등록한 번호가 없습니다.','일상 응대와 메시지 접수는 계속 사용할 수 있습니다.'))+add('번호 또는 하위 메뉴 추가','item:'+l.id)+'</div>'+
 link(I('grid')+' 공개 메뉴 QR','shareLine:'+l.id)+section('연결한 AI '+active.length+'개',link('연결 관리','assign:'+l.id))+
 (allAgents(l).map(a=>row(a.name,a.active?a.work:'일시정지','to:agent/'+a.id,mark(a,true))).join('')||info('상담사 없이도 용건을 받을 수 있습니다.'))+
 info('체험 모드에서는 현재 브라우저에만 저장됩니다. 실제 전화가 걸리거나 문자가 발송되지 않습니다.')
 return frame('나의 ARS',picker+columns(left,right),'','','ars','ars')
}
function allAgents(l){return S().agents.filter(a=>M.routes(S(),a).includes(l))}
function menuRow(l,m,g=''){
 const a=ref(m.to),group=m.to==='group'
 const dest=a?(a.active?a.name:a.name+' · 중지'):group?m.children.length+'개 하위 메뉴':M.ops[m.to]
 const target=group?'sub:'+l.id+':'+m.id:'item:'+l.id+':'+m.id+':'+g
 const desc=group?m.children.map(x=>x.key+' '+x.title).join('   '):dest===m.title?'':dest
 return row(m.title,desc|| (group?'하위 번호 추가':''),target,'<span class="d-num '+(group?'folder':'')+'">'+E(m.key)+'</span>',(a?mark(a,true):'')+I('next'))
}
function submenu(l,g){
 const m=l.items.find(t=>t.id===g&&t.to==='group')
 if(!m)return ars()
 return frame(m.key+'번 · '+m.title,section('하위 번호',link('그룹 편집','item:'+l.id+':'+m.id))+
 '<div class="d-card">'+m.children.map(t=>menuRow(l,t,g)).join('')+add('하위 번호 추가','item:'+l.id+'::'+g)+'</div>'+
 info('이 그룹에서 별표를 누르면 다시 듣고 우물정자를 누르면 상위 메뉴로 돌아갑니다. 직접 지정한 기능이 있으면 해당 기능이 우선합니다.')+ctaTest(l),'ars')
}
function picker(){
 popup('수신 경로 선택',S().lines.map(l=>row(l.name,l.type+' · '+(l.on?whenText(l):'응대 꺼짐'),'choose:'+l.id,I(lineIcon(l)),line()===l?I('check'):I('next'))).join('')+add('새 경로 추가','newLine'))
}
function editLine(existing){
 const l=existing||M.channel('','','전화','')
 const options={'':'연결할 AI 선택',...Object.fromEntries(S().agents.map(a=>['@'+a.id,a.name+(a.active?'':' · 중지')]))}
 popup(existing?'수신 경로 설정':'수신 경로 추가',form('d-line',
 input('경로 이름','name',l.name,'예) 온라인 매장',true,32)+pair(sel('받는 곳','type',M.types,l.type),sel('응대 시점','when',whenOptions,l.when))+
 '<div id="d-hours" '+(whenOptions.indexOf(l.when)<2?'hidden':'')+'><div class="d-days">'+[1,2,3,4,5,6,0].map(n=>check('일월화수목금토'[n],'day',l.days.includes(n),n)).join('')+'</div>'+pair(input('시작','start',l.start,'',true,5,'time'),input('종료','end',l.end,'',true,5,'time'))+info('한국 시간 기준입니다. 종료가 시작보다 이르면 다음 날까지 이어집니다.')+'</div>'+
 input('번호 또는 계정 표기','address',l.address,'예) 02 •••• 1234')+
 area('첫인사','greeting',existing?l.greeting:'','비우면 경로 이름으로 첫인사를 만듭니다.')+
 sel('처음 응대할 방식','mode',labels,l.mode)+
 '<div id="d-direct" '+(l.mode==='direct'?'':'hidden')+'>'+sel('바로 안내할 AI','direct',options,l.direct)+info('메뉴에 없으면 빈 번호로 자동 연결합니다.')+'</div>'+
 sel('부재 조건에 맞지 않거나 운영 시간 밖일 때','outside',{message:'메시지만 받기',stop:'부재 안내 후 종료',skip:'대신 받지 않기'},l.outside)+
 area('부재 안내','away',l.away,'',true)+
 sel('알 수 없는 용건 또는 연결 실패','fallback',{message:'메시지 받기',human:'본인 연결 요청',menu:'선택 메뉴로 안내'},l.fallback)+
 '<details><summary>보이는 ARS 설정</summary>'+input('방문자에게 보일 이름','visualName',l.visualName,'기본값은 경로 이름')+area('추가 안내','note',l.note,'예) 주소, 오시는 길, 영업시간')+check('메시지 남기기 표시','showMessage',l.showMessage)+check('본인 연결 요청 표시','showOwner',l.showOwner)+'</details>'+
 (existing?'':check('기본 번호 추가 (0 · * · #)','defaults',true))+info('시험용 경로입니다. 개인 전화번호와 계정 비밀번호는 입력하지 마세요.'),existing?'설정 저장':'경로 만들기',existing?l.id:'')+
 (existing?pair(secondary('경로 복제','cloneLine:'+l.id),S().lines.length>1?danger('경로 삭제','dropLine:'+l.id):''):''))
}
function editItem(l,id,g){
 const menu=list(l,g),old=menu.find(x=>x.id===id)
 const key=old?.key||M.digits.find(k=>!menu.some(m=>m.key===k))
 if(!key)return popup('빈 번호가 없습니다',info('기존 번호를 편집하거나 다른 하위 메뉴를 선택해 주세요.'))
 const m=old||M.item(key,'',g?'message':'group')
 const choices=Object.fromEntries(S().agents.map(a=>['@'+a.id,a.name+(a.active?'':' · 중지')]))
 Object.assign(choices,M.ops)
 if(g)delete choices.group
 if(m.children.length)for(const k of Object.keys(choices))if(k!=='group')delete choices[k]
 popup((g?'하위 ':'')+(old?'번호 편집':'번호 추가'),form('d-item',
 '<label class="d-field">선택 번호<select name="key">'+M.digits.map(k=>option(k,k+(menu.some(t=>t.key===k&&t!==old)?' · 기존 번호와 교환':''),key)).join('')+'</select></label>'+
 sel('연결할 AI 또는 기능','to',choices,m.to)+
 input('방문자에게 보일 메뉴 이름','title',m.title,'비우면 연결 대상 이름 사용',false,38)+
 input('용건을 찾는 단어','kw',m.kw,'예) 견적, 단가, 비용',false,150)+
 '<div id="d-readout" '+(['answer','stop'].includes(m.to)?'':'hidden')+'>'+area('안내할 내용','text',m.text)+'</div>'+
 info(m.children.length?'그룹 유형을 바꾸려면 하위 번호를 먼저 정리해 주세요.':'선택 번호가 겹치면 기존 번호와 위치를 바꿉니다.'),'메뉴 저장',[l.id,id||'',g||''].join(':'))+
 (old?danger('이 번호 삭제','dropItem:'+l.id+':'+id+':'+(g||'')):''))
}
function rules(l){
 return frame('일상 응대 규칙',info(l.name+'에서 위에서부터 먼저 일치하는 규칙을 적용합니다. 일치하지 않으면 공개한 메뉴에서 용건을 찾습니다.')+
 l.rules.map((r,i)=>'<section class="d-card d-rule">'+row((i+1)+'. '+r.name,r.kw,'rule:'+l.id+':'+r.id,'',I('edit'))+
 '<p>'+E(r.text)+'</p><div class="d-between">'+chip(M.ops[r.to])+
 '<div>'+btn(r.on?'사용 중':'꺼짐','rulePower:'+l.id+':'+r.id,'d-link')+(i?btn(I('up'),'up:'+l.id+':'+r.id,'d-icon','우선순위 올리기'):'')+'</div></div></section>').join('')+
 add('응대 규칙 추가','rule:'+l.id)+ctaTest(l),'ars')
}
function editRule(l,id){
 const r=l.rules.find(x=>x.id===id)||M.rule('','','')
 popup('일상 응대 규칙',form('d-rule',input('규칙 이름','name',r.name,'예) 택배 수령',true)+
 input('포함된 단어 중 하나','kw',r.kw,'택배, 배송기사',true,200)+
 sel('처리 방법','to',{answer:'바로 안내',message:'메시지 받기',human:'본인 연결 요청',stop:'안내 후 종료'},r.to)+
 area('먼저 안내할 내용','text',r.text,'상대방이 들을 내용을 입력해 주세요.',true)+check('이 규칙 사용','on',r.on),'규칙 저장',l.id+':'+(id||''))+(id?danger('규칙 삭제','dropRule:'+l.id+':'+id):''))
}
function connections(){
 return frame('나의 ARS',section('AI별 수신 경로',goBtn(I('add')+'AI 만들기','edit/new'))+info('한 AI를 여러 곳에 연결할 수 있습니다. 각 경로에서 선택한 AI만 상대방에게 보입니다.')+
 '<div class="d-grid">'+S().agents.map(a=>{
 const links=M.routes(S(),a)
 return '<section class="d-card d-unit">'+row(a.name,a.active?a.work:'일시정지','to:agent/'+a.id,mark(a))+
 '<div class="d-tags">'+(links.map(l=>btn(E(l.name)+(l.on?'':' · 꺼짐'),'choose:'+l.id,'d-chip')).join('')||chip('연결된 경로 없음','gray'))+'</div>'+secondary(I('flow')+'연결 경로 편집','connect:'+a.id)+'</section>'
 }).join('')+'</div>'+(!S().agents.length?blank('상담사를 만들어 주세요.','상담사가 없어도 일상 응대는 작동합니다.'):''),
 '','','ars','connections')
}
function assignment(l,a){
 const choices=l?S().agents:S().lines
 popup(l?l.name+'에 연결할 AI':a.name+'의 수신 경로',form('d-assign',choices.map(x=>{
 const ai=l?x:a,route=l||x,yes=M.routes(S(),ai).includes(route)
 return check(x.name+((l?!x.active:!x.on)?' · 중지':''),'ids',yes,x.id)
 }).join('')+info('추가하면 첫 단계의 빈 번호에 배치됩니다. 체크를 해제하면 해당 경로의 하위 메뉴와 바로 연결에서도 제거됩니다.'),'연결 저장',(l?'l:'+l.id:'a:'+a.id))+(l?goBtn('새 AI 상담사 만들기','edit/new'):''))
}
function consult(){
 const agents=S().agents.filter(a=>agentFilter==='전체'||(agentFilter==='운영 중'?a.active:agentFilter==='일시정지'?!a.active:!M.routes(S(),a).length))
 const pending=S().records.filter(x=>x.agent&&x.pending).length
 return frame('나의 AI 상담',
 '<div class="d-routebar"><strong>내 상담사 '+S().agents.length+'개</strong>'+primary(I('add')+'AI 만들기','to:edit/new')+'</div>'+
 (pending?row('확인할 상담 '+pending+'건','본인 연결과 접수 요청 보기','pending',I('bell')):'')+
 '<div class="d-filters">'+['전체','운영 중','일시정지','미연결'].map(k=>btn(k,'filter:'+k,k===agentFilter?'active':'')).join('')+'</div>'+
 '<div class="d-grid">'+agents.map(a=>{
 const links=M.routes(S(),a),docs=a.docs.filter(d=>d.enabled)
 return '<section class="d-card d-unit">'+row(a.name,a.work,'to:agent/'+a.id,mark(a))+
 '<div class="d-tags">'+chip(a.active?'사용 중':'일시정지',a.active?'':'gray')+chip('자료 '+docs.length+'개','gray')+chip('경로 '+links.length+'개','gray')+'</div>'+
 '<div class="d-actions">'+secondary('자료 관리','to:docs/'+a.id)+secondary('ARS 연결','connect:'+a.id)+'</div></section>'
 }).join('')+'</div>'+(!agents.length?blank('해당 상담사가 없습니다.','새 AI를 만들거나 필터를 바꿔 주세요.'):'')+
 info('상담사마다 담당 업무와 지식 자료가 분리됩니다. 이름을 누르면 프로필, 미리보기, QR과 운영 상태를 관리할 수 있습니다.'),'','','consult','consult')
}
function profile(a){
 const links=M.routes(S(),a)
 const left='<section class="d-card d-profile">'+mark(a)+chip(a.active?'사용 중':'일시정지',a.active?'':'gray')+
 '<h2>'+E(a.name)+'</h2><p>'+E(a.work)+'</p>'+note(a.hello)+primary('방문자 미리보기','direct:'+a.id)+
 '<div class="d-actions">'+secondary('프로필 편집','to:edit/'+a.id)+secondary('주소와 QR','share:'+a.id)+'</div></section>'+
 section('상담 방식')+info(a.style+' · '+a.policy+' · '+a.media.join(' / '))+note(a.instruction||'별도 지침 없음')
 const right=section('상담 지식',link('자료 추가','doc:'+a.id))+
 row('자료 관리와 검색',a.docs.length+'개 등록 · '+a.docs.filter(d=>d.visible&&d.enabled).length+'개 공개','to:docs/'+a.id,I('book'))+
 section('연결한 수신 경로',link('편집','connect:'+a.id))+
 (links.map(l=>row(l.name,M.flatten(l.items).filter(i=>i.to==='@'+a.id).map(i=>i.title).join(' · '),'choose:'+l.id,I(lineIcon(l)))).join('')||secondary('나의 ARS에 연결','connect:'+a.id))+
 row('상담 내역',S().records.filter(x=>x.agent===a.id).length+'건','agentLog:'+a.id,I('time'))+
 '<div class="d-actions">'+secondary('복제','clone:'+a.id)+secondary(a.active?'일시정지':'다시 사용','toggle:'+a.id)+'</div>'+danger('상담사 삭제','dropAgent:'+a.id)
 return frame('상담사 관리',columns(left,right),'consult')
}
function edit(a){
 const v=a||M.advisor('','','기타','','','안녕하세요. 무엇을 도와드릴까요?')
 return frame(a?'프로필 편집':'AI 상담사 만들기',form('d-agent',columns(
 section('담당 업무')+input('상담사 이름','name',v.name,'예) 성수점 수선 AI',true,32)+sel('분야','kind',M.kinds,v.kind)+
 input('한 줄 소개','work',v.work,'예) 의류 수선 기간과 방문 접수',true,94)+
 input('ARS에서 찾을 단어','keywords',v.keywords,'예) 수선, 옷, 리폼',false,180)+
 area('첫인사','hello',v.hello,'',true),
 section('권한과 지침')+sel('처리 권한','policy',['안내만','접수 후 승인','직접 응대 요청'],v.policy)+
 sel('말투','style',['정중하고 간결하게','차분하고 자세하게','밝고 친근하게'],v.style)+
 area('내부 지침','instruction',v.instruction,'응대 범위와 금지 사항',false,1800)+
 '<b>사용할 방식</b><div class="d-days">'+media.map(t=>t==='채팅'?chip('채팅 기본'):check(t,'media',v.media.includes(t),t)).join('')+'</div>'+
 info('자료는 저장 후 등록할 수 있습니다. 채팅은 기존 쌤에서 열리며, 음성과 영상은 장치 점검이 가능합니다. 지침과 말투는 외부 모델에 전송되지 않습니다.')),
 a?'변경 저장':'상담사 만들기',v.id),a?'agent/'+v.id:'consult')
}
function library(){
 return frame('나의 AI 상담',section('상담사별 자료 관리')+S().agents.map(a=>
 row(a.name,'전체 '+a.docs.length+'개 · 공개 '+a.docs.filter(d=>d.visible&&d.enabled).length+'개','to:docs/'+a.id,mark(a,true))).join('')+
 info('자료는 상담사별로 따로 검색됩니다. 공개 설정한 내용만 방문자 미리보기에서 열립니다.'),'','','consult','library')
}
function docDialog(a,d){
 popup(d?'자료 수정':'지식 자료 추가',form('d-doc',
 '<label class="d-field">PDF · TXT · MD 불러오기<input type="file" id="d-upload" accept=".pdf,.txt,.md"></label><small role="status" id="d-uploadNote">이 브라우저에서 본문만 추출합니다. 10MB 이하, 텍스트 PDF 최대 80쪽입니다.</small>'+
 input('자료 제목','title',d?.title,'예) 점심 예약 안내',true,80)+area('자료 본문','body',d?.body,'직접 입력하거나 파일에서 가져오세요.',true,120000)+
 '<input type="hidden" name="format" value="'+E(d?.format||'안내문')+'">'+
 check('자료 검색에 사용','enabled',d?d.enabled:true)+check('방문자에게 본문 전체 공개','visible',d?.visible)+
 info('비공개 자료는 운영자만 검색할 수 있습니다. 주민번호나 고객 연락처 등 민감한 자료는 넣지 마세요.'),'자료 저장',a.id+':'+(d?.id||''))+(d?danger('자료 삭제','dropDoc:'+a.id+':'+d.id):''))
}
async function importFile(el){
 const f=el.files[0],form=el.form,status=$('d-uploadNote')
 if(!f)return
 const submit=form.querySelector('button')
 submit.disabled=true
 let pdf
 try{
  if(f.size>10485760)throw Error('10MB 이하 파일을 선택해 주세요.')
  let body='',format=f.name.split('.').pop().toUpperCase()
  status.textContent='텍스트를 추출하고 있습니다.'
  if(format==='PDF'){
   const lib=await import('./pdfjs/pdf.min.mjs')
   lib.GlobalWorkerOptions.workerSrc='./pdfjs/pdf.worker.min.mjs'
   pdf=await lib.getDocument({data:await f.arrayBuffer(),isEvalSupported:false,useSystemFonts:true}).promise
   if(pdf.numPages>80)throw Error('80쪽 이하의 PDF를 선택해 주세요.')
   for(let p=1;p<=pdf.numPages;p++){
    const {items}=await (await pdf.getPage(p)).getTextContent()
    body+=items.map(x=>x.str+(x.hasEOL?'\n':' ')).join('')+'\n'
   }
  }else if(['MD','TXT'].includes(format))body=await f.text()
  else throw Error('지원하지 않는 파일입니다.')
  if(!body.trim())throw Error('본문이 없습니다. 스캔본은 문자 인식 후 등록해 주세요.')
  if(body.length>120000)throw Error('12만 자 이하로 나누어 등록해 주세요.')
  form.elements.body.value=body.trim()
  form.elements.title.value=f.name.slice(0,80)
  form.elements.format.value=format
  form.elements.visible.checked=false
  status.textContent=body.trim().length.toLocaleString()+'자 추출 완료 · 본문을 확인한 후 저장해 주세요.'
 }catch(err){status.textContent='가져오기 실패 · '+(err.message||'파일을 확인해 주세요.')}
 finally{submit.disabled=false;pdf?.destroy()}
}
function docs(a){
 const results=docSearch?M.lookup(a,docSearch):a.docs.map(d=>({d,line:d.body.slice(0,85)}))
 return frame('지식 자료',section(a.name,link(I('add')+'자료 추가','doc:'+a.id))+
 form('d-search',input('자료에서 근거 찾기','term',docSearch,'예) 예약 가능 시간'),'검색',a.id)+
 (docSearch?link('검색 지우기','docClear'):'')+
 results.map(({d,line})=>'<section class="d-card d-rule">'+row(d.title,d.format+' · '+d.body.length.toLocaleString()+'자','doc:'+a.id+':'+d.id,I('file'),I('edit'))+
 '<p>'+E(line.slice(0,200))+'</p><div class="d-tags">'+chip(d.visible?'본문 공개':'내부 전용',d.visible?'':'gray')+chip(d.enabled?'검색 사용':'사용 중지',d.enabled?'':'gray')+'</div></section>').join('')+
 (!results.length?blank(docSearch?'일치하는 활성 자료가 없습니다.':'아직 등록한 자료가 없습니다.','PDF, 텍스트 파일 또는 직접 작성한 안내를 추가할 수 있습니다.'):'')+
 info('본문과 제목을 단어별로 검색하고 관련 문장을 표시합니다. 자료는 이 기기에 저장되며 모델 학습이나 외부 업로드가 이루어지지 않습니다.'),'agent/'+a.id)
}
// Only the approved public menu travels with a portable preview. No addresses, notes, documents or receipts.
function share(a,l){
 const entries=items=>items.filter(t=>live(t.to)&&!['visual','repeat','back','human','message','personal','stop'].includes(t.to))
 .map(t=>[t.key,t.title,t.to==='group'?entries(t.children):ref(t.to)?.name||'안내'])
 const data=a?[a.name,a.work,[]]:[l.visualName,'보이는 ARS',entries(l.items)]
 const packet=btoa(encodeURIComponent(JSON.stringify(data)).replace(/%([\dA-F]{2})/g,(_,x)=>String.fromCharCode(parseInt(x,16))))
 lastURL=location.href.split('#')[0].split('?')[0]+'#card/'+packet.replaceAll('/','_').replaceAll('+','-')
 let qr=''
 if(lastURL.length<1800)try{
  const q=new StudyQR(-1,1);q.addData(lastURL);q.make()
  let d='';q.modules.forEach((r,y)=>r.forEach((v,x)=>{if(v)d+='M'+x+' '+y+'h1v1h-1z'}))
  const n=q.modules.length+8
  qr='<svg class="qr" viewBox="-4 -4 '+n+' '+n+'" shape-rendering="crispEdges"><path fill="black" d="'+d+'"/></svg>'
 }catch{}
 popup('공개 안내 카드',note('이름과 소개 또는 메뉴 제목만 담은 고정 사본입니다. 다른 기기에서도 열리며 이후 변경과 중지는 반영되지 않습니다. 실시간 접수는 지원하지 않습니다.')+
 (qr||info('메뉴가 길어 주소로만 공유할 수 있습니다.'))+
 '<textarea readonly aria-label="카드 주소">'+E(lastURL)+'</textarea>'+primary('주소 복사','copy')+'<a class="d-secondary" target="_blank" rel="noopener noreferrer" href="'+E(lastURL)+'">새 창에서 확인</a>')
}
function publicCard(code){
 let content=''
 try{
  if(code.length>12000)throw Error()
  const [name,work,entries]=JSON.parse(decodeURIComponent([...atob(code.replaceAll('_','/').replaceAll('-','+'))].map(c=>'%'+c.charCodeAt(0).toString(16).padStart(2,'0')).join('')))
  const lines=(arr,level=0)=>arr.slice(0,12).map(([k,t,to])=>Array.isArray(to)?(level?'':'<details open><summary>'+E(k)+'　'+E(t)+'</summary>'+lines(to,1)+'</details>'):'<div class="d-row"><span class="d-num">'+E(k)+'</span><b>'+E(t)+'</b><small>'+E(to)+'</small></div>').join('')
  content=section(name)+info(work)+lines(entries)+info('공유 시점의 안내 카드입니다. 이 카드에서는 접수할 수 없습니다.')+primary('기존 쌤 대화창 열기','publicTutor')
 }catch{content=blank('올바른 안내 카드 주소가 아닙니다.')}
 return frame('SSAI',content,'',chip('공개 안내'))
}
function stopMedia(){
 recognition?.abort();recognition=null
 playback?.getTracks().forEach(t=>t.stop());playback=null
 if(window.speechSynthesis?.speaking)window.speechSynthesis.cancel()
}
function start(l,visual=false,iso=M.koreaNow(),missed=true){
 stopMedia()
 trial={line:l.id,visual,iso,missed,back:'ars',step:'menu',trail:[],seen:[],text:'',group:'',name:l.name}
 if(!l.on||!M.allowed(l,iso,missed)){
  trial.step='outside';trial.inactive=!l.on||l.outside==='skip'
 }else if(!visual&&l.mode==='direct'){
  const a=ref(l.direct)
  if(a?.active&&allAgents(l).includes(a)){trial.agent=a.id;trial.step='agent'}
  else{trial.step='miss';trial.notice='연결할 상담사가 응대를 중지했습니다.'}
 }else if(!visual&&l.mode==='visual')trial.step=l.type==='전화'?'invite':'menu',trial.visual=l.type!=='전화'
 else if(!visual&&l.mode==='natural')trial.step='listen'
 go('visitor')
}
function direct(a){
 if(!a?.active)return toast('일시정지 중인 상담사입니다.')
 trial={agent:a.id,step:'agent',trail:[],text:'',visual:true,back:'agent/'+a.id,name:'상담사 전용 입구',seen:[]}
 go('visitor')
}
function step(s,text){
 stopMedia()
 trial.step=s
 if(text)trial.trail.push(text)
 render()
}
function recordTrial(status,pending,details={}){
 const v=trial,a=agent(v.agent)
 const r={id:M.uid(),line:v.line||'',channel:v.name,agent:a?.id||'',ai:a?.name||'',time:Date.now(),trail:[...v.trail],intent:v.text,mode:status,pending,closed:!pending,notes:[],...details}
 S().records.unshift(r)
 if(!save()){fail('기록을 저장하지 못했습니다. 저장 공간을 확인해 주세요.');return false}
 v.record=r.id
 return true
}
function finish(status,pending=false,details={}){
 if(trial.record||!recordTrial(status,pending,details))return
 step('done')
}
function choose(m){
 const v=trial,l=line(v.line)
 if(!m||!l)return
 v.notice=m.text||''
 v.trail.push(m.key?m.key+'번 '+m.title:m.name||m.title)
 if(m.to==='group'){v.group=m.id;return step('menu')}
 if(m.to==='back')return back()
 if(m.to==='repeat')return speak()
 if(m.to==='visual')return step('invite')
 if(m.to==='personal')return step('personal')
 if(m.to==='answer'||m.to==='stop')return step('answer')
 if(m.to==='message'||m.to==='human')return step(m.to)
 const a=ref(m.to)
 if(!a?.active||!allAgents(l).includes(a)){
  v.notice='현재 이 상담사에게 연결할 수 없습니다.'
  return step('miss')
 }
 v.agent=a.id
 return step('agent')
}
function back(){
 const v=trial
 if(v.step==='menu'&&v.group)v.group=''
 v.notice='';v.agent='';v.matches=null
 step('menu','메뉴로 돌아감')
}
function listen(text){
 const v=trial,l=line(v.line)
 v.text=text
 const {rule,matches}=M.resolve(S(),l,text,list(l,v.group),v.step==='personal')
 if(rule)return choose(rule)
 if(!matches.length){
  v.notice='딱 맞는 안내를 찾지 못했습니다. 아래에서 원하시는 방법을 선택해 주세요.'
  return step('miss','일치하는 용건 없음')
 }
 v.matches=matches.map(m=>m.id)
 step('recommend','용건으로 찾기')
}
function speak(){
 const v=trial,l=line(v.line)
 const s=$('d-spoken')?.innerText||l?.greeting
 if(!window.speechSynthesis||!window.SpeechSynthesisUtterance)return popup('안내 다시 보기',note(s))
 window.speechSynthesis.cancel()
 const msg=new SpeechSynthesisUtterance(s)
 msg.lang='ko-KR'
 msg.onerror=e=>{if(!['interrupted','canceled'].includes(e.error))toast('음성 재생을 지원하지 않는 환경입니다.')}
 window.speechSynthesis.speak(msg)
 toast('안내를 다시 읽습니다.')
}
function microphone(){
 const API=window.SpeechRecognition||window.webkitSpeechRecognition
 if(!API)return toast('음성 입력을 지원하지 않습니다. 용건을 직접 적어 주세요.')
 stopMedia()
 const rec=recognition=new API()
 rec.lang='ko-KR'
 rec.onresult=e=>{if($('utterance'))$('utterance').value=e.results[0][0].transcript}
 rec.onstart=()=>toast('듣고 있습니다. 용건을 말씀해 주세요.')
 rec.onerror=()=>toast('음성 입력을 사용할 수 없습니다. 문자로 입력해 주세요.')
 rec.start()
}
const voiceBox=()=>'<form class="d-say" id="d-say"><input id="utterance" name="text" aria-label="용건" required maxlength="240" placeholder="용건을 입력해 주세요" value="'+E(trial.text)+'">'+btn(I('mic'),'mic','d-icon','음성 입력')+'<button aria-label="용건 확인">'+I('arrow')+'</button></form>'
function menuScreen(l){
 const v=trial
 const group=l.items.find(t=>t.id===v.group),visual=v.visual
 const items=list(l,v.group)||l.items
 const shown=items.filter(t=>(t.to!=='group'||t.children.some(c=>live(c.to)))&&live(t.to)&&(!visual||!['repeat','back','visual'].includes(t.to))&&(!visual||t.to!=='human'||l.showOwner)&&(!visual||t.to!=='message'||l.showMessage))
 const controls=shown.filter(m=>['repeat','back'].includes(m.to))
 const personal=v.step==='personal'
 const header=group?group.title:personal?'어떤 용건으로 연락하셨나요?':l.greeting
 const visible=v.step==='menu'
 const rows=shown.filter(t=>!controls.includes(t)).map(m=>{
  const a=ref(m.to)
  return row(m.title,a?(a.name===m.title?a.work:a.name):(m.to==='group'?m.children.filter(c=>live(c.to)).map(x=>x.title).join(' · '):''),'select:'+m.id,visual&&a?mark(a,true):'<span class="d-num">'+E(m.key)+'</span>')
 }).join('')
 return '<div id="d-spoken"><div class="d-welcome">'+I(visual?'grid':'voice')+'<h2>'+E(header)+'</h2>'+(visual&&l.note?info(l.note):'')+'</div>'+
 (visible?'<div class="d-card d-menu">'+(rows||info('현재 선택할 수 있는 번호가 없습니다.'))+'</div>':'')+'</div>'+
 voiceBox()+
 (!visible?secondary('번호로 선택하기','back'):'')+
 '<div class="d-filters">'+(!visual?controls.map(t=>link(E(t.key+' '+t.title),'select:'+t.id)).join(''):'')+
 (!visual&&!controls.some(t=>t.to==='repeat')?link('＊ 다시 듣기','speak'):'')+
 (v.group&&(!controls.some(t=>t.to==='back')||visual)?link('이전 메뉴','back'):'')+
 (l.showMessage&&!shown.some(t=>t.to==='message')?link('메시지 남기기','message'):'')+
 (l.showOwner&&!shown.some(t=>t.to==='human')?link('본인 연결 요청','human'):'')+'</div>'
}
function agentScreen(a){
 const v=trial
 if(!a?.active)return blank('현재 상담사를 이용할 수 없습니다.')+goBtn('돌아가기',v.back)
 const docs=M.lookup(a,'',true)
 return '<div class="d-intro">'+mark(a)+section(a.name)+info(a.work)+'</div><div id="d-spoken">'+note(a.hello)+'</div>'+
 (v.text?info('선택한 용건 · '+v.text):'')+
 (docs.length&&a.media.includes('자료')?section('공개 안내')+docs.map(({d})=>'<details><summary>'+E(d.title)+'</summary><p class="d-content">'+E(d.body)+'</p></details>').join(''):'')+
 '<div class="d-filters">'+a.media.filter(m=>['음성','영상'].includes(m)).map(m=>link(m+' 장치 점검','device:'+m)).join('')+'</div>'+
 (a.policy==='접수 후 승인'?primary('문의 접수하기','request'):'')+
 (a.policy==='직접 응대 요청'?primary('담당자 연결 요청','human'):secondary('본인 연결 요청','human'))+
 secondary('상담 시작 · 기존 쌤 열기','tutor')+info('쌤으로 이동할 때 용건, 파일, 상담사 지침은 전송되지 않습니다.')+
 (v.line?link('다른 메뉴 선택','back'):'')
}
function guestBody(l){
 const v=trial,a=agent(v.agent)
 const again=v.line?link('메뉴로 돌아가기','back'):link('상담사로 돌아가기','agentBack')
 const items=l?M.flatten(l.items):[]
 switch(v.step){
 case 'outside':return blank(v.inactive?'대신 받지 않는 조건입니다.':'응대 시간 밖입니다.',v.inactive?'경로를 켜거나 수신 조건을 변경해 보세요.':l.away)+
 (v.inactive?'':l.outside==='message'?primary('메시지 남기기','message'):primary('안내 종료','answered'))
 case 'invite':return section(l.type==='전화'?'문자 미리보기':'초대 메시지 미리보기')+note(l.visualName+'에서 원하시는 업무를 선택해 주세요.')+primary('보이는 ARS 열기','openVisual')+info('시험 중에는 실제 링크를 보내지 않습니다.')+again
 case 'agent':return agentScreen(a)
 case 'miss':return note(v.notice)+(l.fallback==='menu'?primary('메뉴 선택','back'):primary(M.ops[l.fallback],l.fallback)+again)
 case 'recommend':return section('어디로 연결할까요?')+note(v.text)+items.filter(m=>v.matches.includes(m.id)&&live(m.to)).map(m=>row(m.title,ref(m.to)?.work||M.ops[m.to],'select:'+m.id,ref(m.to)?mark(ref(m.to),true):I('flow'))).join('')+again
 case 'message':case 'human':case 'request':{
  const req=v.step==='request',human=v.step==='human'
  return section(req?'문의 접수':human?'본인 연결 요청':'메시지 남기기')+
  (v.notice?note(v.notice):'')+form('d-receive',
  input('연락하신 분','sender','','예) 방문 고객',false)+input('회신 방법','contact','','예) 이 채널로 회신',false,80)+
  area('남길 용건','message',v.text,'원하시는 내용을 적어 주세요.',true,1000)+
  '<label class="d-check"><input type="checkbox" name="ok" required>입력한 내용을 이 기기의 응대 기록에 저장합니다.</label>'+
  info('실제 통화나 발송은 이루어지지 않습니다. 시험 정보만 입력해 주세요.'),req?'승인 요청 남기기':human?'연결 요청 남기기':'메시지 접수')+
  (v.outside?link('부재 안내로 돌아가기','outside'):a?link('상담사로 돌아가기','agentBack'):again)
 }
 case 'answer':return section('일상 응대')+'<div id="d-spoken">'+note(v.notice)+'</div>'+secondary('안내 듣기','speak')+primary('안내 완료','answered')+again
 case 'done':{
  const r=record(v.record)
  return '<div class="d-intro">'+I('check')+section(r?.mode||'접수 완료')+info('이 브라우저의 응대 기록에 저장했습니다.')+'</div>'+primary('운영자 기록 확인','to:case/'+v.record)+secondary('테스트 마치기','to:'+v.back)
 }
 default:return menuScreen(l)
 }
}
function guest(){
 const v=trial,l=v&&v.line?line(v.line):null
 if(!v||v.line&&!l)return frame('테스트 종료',blank('수신 테스트를 다시 시작해 주세요.')+goBtn('나의 ARS로','ars'),'',chip('체험'))
 const takingMessage=v.outside&&v.step==='message'&&l?.on&&l.outside==='message'
 if(!takingMessage&&v.step!=='done'&&v.line&&(v.agent&&(!agent(v.agent)?.active||!allAgents(l).includes(agent(v.agent)))||!l.on||!M.allowed(l,v.iso,v.missed))){
  v.step='outside';v.inactive=!l.on||l.outside==='skip'||!!v.agent
 }
 if(v.step==='outside')v.outside=true
 const infoRow=l&&v.step!=='done'?'<div class="d-between">'+chip(v.visual?'보이는 ARS':l.type+' 수신 시험')+link('수신 조건 변경','scenario')+'</div>':''
 return frame(v.visual&&l?l.visualName:v.name,'<div class="d-guest">'+infoRow+guestBody(l)+'</div>','',goBtn('시험 종료',v.back))
}
function history(only){
 const data=S().records.filter(r=>(!only||r.agent)&&(!filterLine||filterLine===r.line)&&(!filterAgent||filterAgent===r.agent))
 const rows=data.filter(r=>(historyFilter==='전체'||(historyFilter==='확인 필요'?r.pending:r.closed))&&(!search||[r.intent,r.channel,r.sender,r.message,r.ai,r.contact,...r.trail].some(x=>M.normalize(x).includes(M.normalize(search)))))
 const filters=only?sel('상담사','agent',{'':'모든 상담사',...Object.fromEntries(S().agents.map(a=>[a.id,a.name]))},filterAgent):sel('경로','line',{'':'모든 경로',...Object.fromEntries(S().lines.map(l=>[l.id,l.name]))},filterLine)
 return frame(only?'나의 AI 상담':'나의 ARS',
 section('확인할 연락 '+data.filter(r=>r.pending).length+'건',link('필터 초기화','resetFilters'))+
 form('d-recordSearch',pair(filters,input('검색','q',search,'용건, 이름')),'기록 찾기')+
 '<div class="d-filters">'+['전체','확인 필요','처리 완료'].map(t=>btn(t,'status:'+t,historyFilter===t?'active':'')).join('')+'</div>'+
 (rows.map(recordRow).join('')||blank('표시할 기록이 없습니다.','수신 테스트에서 안내를 마치거나 요청을 남기면 여기에서 확인할 수 있습니다.')),'','',only?'consult':'ars',only?'history':'log')
}
const date=n=>new Date(n).toLocaleString('ko-KR',{timeZone:'Asia/Seoul',month:'numeric',day:'numeric',hour:'2-digit',minute:'2-digit'})
function recordRow(r){
 return row(r.message||r.intent||r.mode,[r.channel,r.ai,date(r.time)].filter(Boolean).join(' · '),'to:case/'+r.id,'',chip(r.mode,r.pending?'orange':'gray'))
}
function detail(r){
 const left=section(r.ai||'ARS 자체 응대',chip(r.mode,r.pending?'orange':'gray'))+info(r.channel+' · '+date(r.time))+
 note(r.message||r.intent||'용건 입력 없음')+
 (r.sender||r.contact?info([r.sender,r.contact].filter(Boolean).join(' · ')):'')+
 (r.reply?note(r.reply):'')+section('처리 과정')+'<ol class="d-flow">'+r.trail.map(t=>'<li>'+E(t)+'</li>').join('')+'</ol>'
 const right=section('운영자 처리')+(r.closed?info('종료된 기록입니다.'):
 (r.kind==='request'&&r.pending?pair(primary('승인 기록','decision:승인'),secondary('반려 기록','decision:반려')):'')+
 '<div class="d-filters">'+['직접 응대','공동 참여','AI 응대'].map(t=>btn(t,'mode:'+t,r.mode===t?'active':'')).join('')+'</div>'+
 info('응대 담당을 기록합니다. 상대방에게 메시지가 발송되지 않습니다.')+
 form('d-note',area('나만 보는 메모','note','','후속 조치와 회신 기한',true),'메모 저장',r.id)+primary('처리 완료','complete'))+
 r.notes.map(n=>note(n)).join('')+danger('기록 삭제','dropRecord:'+r.id)
 return frame('응대 상세',columns(left,right),r.agent?'history':'log')
}
function persist(r,msg=''){
 if(!save())return
 if(r)go(r)
 else render()
 if(msg)toast(msg)
}
function resetFilters(){filterAgent=filterLine=search='';historyFilter='전체'}
function draw(path){
 const [r,id,g]=path.split('/')
 const a=agent(id),l=line(id)
 if(r!=='visitor')stopMedia()
 const board=body=>({tab:'ars',body}),ai=body=>({tab:'consult',body}),visitor=body=>({tab:'guest',body})
 switch(r){
 case 'ars':case 'visual':return board(ars())
 case 'rules':return board(rules(l||line()))
 case 'group':return board(l?submenu(l,g):ars())
 case 'connections':return board(connections())
 case 'log':return board(history(false))
 case 'case':case 'session':return board(record(id)?detail(record(id)):history(false))
 case 'consult':case 'agents':return ai(consult())
 case 'history':return ai(history(true))
 case 'library':return ai(library())
 case 'agent':return ai(a?profile(a):consult())
 case 'edit':return ai(a||id==='new'?edit(a):consult())
 case 'docs':return ai(a?docs(a):library())
 case 'visitor':return visitor(guest())
 case 'preview':return visitor(frame('이전 버전 링크',info('새 상담사 관리에서 미리보기를 다시 열어 주세요.')+goBtn('상담사 관리','consult'),'',chip('체험')))
 case 'card':return visitor(publicCard(id||''))
 }
}
function change(el){
 if(el.id==='d-upload'){importFile(el);return true}
 if(!el.form?.id?.startsWith('d-'))return false
 if(el.name==='to'&&$('d-readout'))$('d-readout').hidden=!['answer','stop'].includes(el.value)
 if(el.name==='mode'&&$('d-direct'))$('d-direct').hidden=el.value!=='direct'
 if(el.name==='when'&&$('d-hours'))$('d-hours').hidden=whenOptions.indexOf(el.value)<2
 return true
}
function submit(f,data,val){
 const [id,x,g]=String(f.dataset.ref||'').split(':'),l=line(id),a=agent(id),has=k=>data.has(k)
 const fields=(...keys)=>Object.fromEntries(keys.map(k=>[k,val(k)]))
 switch(f.id){
 case 'd-line':{
  const v={...fields('name','type','address','when','start','end','mode','greeting','away','outside','fallback','visualName','note'),days:data.getAll('day').map(Number),showMessage:has('showMessage'),showOwner:has('showOwner'),direct:val('mode')==='direct'?val('direct'):''}
  if(!v.name||!v.away)return fail('이름과 부재 안내를 입력해 주세요.')
  if(S().lines.some(t=>t!==l&&t.name===v.name))return fail('같은 이름의 경로가 있습니다.')
  if(whenOptions.indexOf(v.when)>=2&&(!v.days.length||v.start===v.end))return fail('요일과 시작·종료 시간을 확인해 주세요.')
  const newLine=l||M.channel(M.uid(),v.name,v.type,v.address,has('defaults')?M.defaults():[])
  if(v.mode==='direct'){
   if(!v.direct||!ref(v.direct)?.active)return fail('사용 중인 AI를 선택해 주세요.')
   if(!M.flatten(newLine.items).some(t=>t.to===v.direct)){
    const key=M.digits.slice(0,10).find(k=>!newLine.items.some(t=>t.key===k))
    if(!key)return fail('바로 연결할 AI를 위한 빈 번호가 필요합니다.')
    newLine.items.push(M.item(key,ref(v.direct).name,v.direct));M.keyOrder(newLine.items)
   }
  }
  if(!v.greeting)v.greeting='안녕하세요. '+v.name+' AI 비서입니다. 용건을 말씀해 주세요.'
  if(!v.visualName||l&&l.visualName===l.name&&v.visualName===l.name)v.visualName=v.name
  Object.assign(newLine,v);if(!l)S().lines.push(newLine)
  S().selectedLine=newLine.id
  return persist('ars','수신 경로를 저장했습니다.')
 }
 case 'd-item':{
  const menu=l&&list(l,g),old=menu?.find(t=>t.id===x)
  if(!menu||x&&!old)return fail('메뉴가 변경되었습니다. 다시 열어 주세요.')
  const key=val('key'),to=val('to'),title=val('title')||ref(to)?.name||M.ops[to]
  if(!title||!M.digits.includes(key))return fail('번호와 연결 대상을 확인해 주세요.')
  if(to==='group'&&(g||!val('title')))return fail('상위 그룹 이름을 입력해 주세요.')
  if(['answer','stop'].includes(to)&&!val('text'))return fail('상대방에게 들려줄 내용을 입력해 주세요.')
  const other=menu.find(t=>t.key===key&&t!==old)
  if(other){
   const spare=old?.key||M.digits.find(k=>!menu.some(t=>t.key===k))
   if(!spare)return fail('빈 번호가 없습니다.')
   other.key=spare
  }
  const m=old||M.item(key,title,to)
  Object.assign(m,{to,key,title,kw:val('kw'),text:['answer','stop'].includes(to)?val('text'):''})
  if(!old)menu.push(m)
  M.keyOrder(menu);checkDirect(l)
  return persist(to==='group'?'group/'+l.id+'/'+m.id:null,'메뉴를 저장했습니다.')
 }
 case 'd-rule':{
  const v=fields('name','kw','text','to')
  if(!v.name||!M.words(v.kw).some(M.normalize)||!v.text)return fail('규칙 이름, 단어와 안내 내용을 입력해 주세요.')
  const r=l.rules.find(t=>t.id===x)||M.rule('','','')
  Object.assign(r,v,{on:has('on')});if(!x)l.rules.push(r)
  return persist(null,'규칙을 저장했습니다.')
 }
 case 'd-assign':{
  const ids=data.getAll('ids')
  if(id==='l'){
   const target=line(x)
   const copies=JSON.parse(JSON.stringify(S().lines))
   const test={lines:copies,agents:S().agents}
   for(const v of S().agents.slice().sort((a,b)=>Number(ids.includes(a.id))-Number(ids.includes(b.id)))){
    const other=M.routes(test,v).map(k=>k.id).filter(k=>k!==target.id)
    const error=M.attach(test,v,ids.includes(v.id)?[...other,x]:other)
    if(error)return fail(error)
   }
   S().lines=copies
  }else{
   const err=M.attach(S(),agent(x),ids)
   if(err)return fail(err)
  }
  return persist(null,'연결 경로를 저장했습니다.')
 }
 case 'd-agent':{
  const v={...fields('name','kind','work','keywords','hello','policy','style','instruction'),media:['채팅',...data.getAll('media')]}
  if(!v.name||!v.work||!v.hello)return fail('이름과 소개, 첫인사를 입력해 주세요.')
  if(S().agents.some(m=>m!==a&&m.name===v.name))return fail('이미 사용 중인 이름입니다.')
  const item=a||M.advisor(M.uid(),v.name,v.kind,v.work,v.keywords)
  Object.assign(item,v)
  if(!a)S().agents.push(item)
  agentFilter='전체'
  return persist('agent/'+item.id,'상담사를 저장했습니다.')
 }
 case 'd-doc':{
  if(!a||!val('body')||!val('title'))return fail('제목과 본문을 확인해 주세요.')
  const d=a.docs.find(t=>t.id===x)||{id:M.uid()}
  Object.assign(d,fields('body','format','title'),{enabled:has('enabled'),visible:has('visible'),date:Date.now()})
  if(!x)a.docs.push(d)
  docSearch=''
  return persist('docs/'+a.id,'자료를 저장했습니다.')
 }
 case 'd-search':docSearch=val('term');return render()
 case 'd-recordSearch':filterLine=val('line');filterAgent=val('agent');search=val('q');return render()
 case 'd-scenario':return start(line(trial.line),false,val('iso'),has('missed'))
 case 'd-say':if(val('text'))listen(val('text'));return
 case 'd-receive':{
  if(!val('message')||!has('ok'))return fail('용건과 저장 동의를 확인해 주세요.')
  const k=trial.step
  if(trial.agent&&!agent(trial.agent)?.active)return fail('상담사가 중지되었습니다. 시험을 다시 시작해 주세요.')
  if(trial.line&&!line(trial.line)?.on)return fail('수신 경로가 꺼졌습니다.')
  return finish(k==='request'?'승인 대기':k==='human'?'연결 요청':'메시지 접수',true,{kind:k,...fields('sender','contact','message')})
 }
 case 'd-note':if(!val('note'))return fail('메모를 입력해 주세요.');record(id).notes.push(val('note'));return persist(null,'메모를 저장했습니다.')
 }
}
function checkDirect(l){
 if(l.direct&&!M.flatten(l.items).some(m=>m.to===l.direct)){l.direct='';l.mode='menu'}
}
async function device(kind){
 const video=kind==='영상'
 popup(kind+' 장치 점검',info('이 기기에서만 확인합니다. 통화가 연결되거나 녹화되지 않습니다.')+
 '<video id="d-device" muted autoplay playsinline></video><p id="d-deviceStatus">기기 사용 권한을 기다리고 있습니다.</p>'+secondary('점검 종료','stopDevice'))
 try{
  const stream=await navigator.mediaDevices.getUserMedia({audio:true,video})
  if(!sheet.open||!$('d-device')){stream.getTracks().forEach(t=>t.stop());return}
  playback=stream
  $('d-device').srcObject=stream
  $('d-deviceStatus').textContent=stream.getTracks().map(t=>t.label).join(' · ')+' 사용 가능'
 }catch{if($('d-deviceStatus'))$('d-deviceStatus').textContent='장치 권한 또는 연결 상태를 확인해 주세요.'}
}
function act(action,x,y,z){
 const l=line(x),a=agent(x),v=trial
 const r=record(route().split('/')[1])
 switch(action){
 case 'to':docSearch='';if(['log','history'].includes(x))resetFilters();return go(x)
 case 'info':return popup('체험 모드',note('경로 설정, 번호 분기, 자료 검색과 요청 처리는 이 브라우저에서 동작합니다. 간단한 용건은 등록한 단어로 찾습니다.')+info('실제 통화와 SNS 자동 수신, 외부 전송, 모델 학습과 원격 통화는 연결되지 않았습니다. 예시 정보만 사용해 주세요.')+goBtn('설정 열기','settings'))
 case 'picker':return picker()
 case 'choose':S().selectedLine=x;return persist('ars')
 case 'line':return editLine(l)
 case 'newLine':return editLine()
 case 'power':l.on=!l.on;return persist()
 case 'cloneLine':{
  const copy=JSON.parse(JSON.stringify(l))
  copy.id=M.uid();copy.name+=' 복사본';copy.on=false;copy.address=''
  S().lines.push(copy);S().selectedLine=copy.id
  if(save()){render();editLine(copy)}return
 }
 case 'dropLine':return ask('수신 경로 삭제',l.name+'의 규칙과 메뉴가 삭제됩니다. AI와 기록은 유지됩니다.','경로 삭제','deleteLine:'+x)
 case 'deleteLine':if(S().lines.length>1){S().lines=S().lines.filter(t=>t!==l);S().selectedLine=S().lines[0].id}return persist('ars')
 case 'rules':return go('rules/'+x)
 case 'rule':return editRule(l,y)
 case 'up':{const i=l.rules.findIndex(t=>t.id===y);if(i>0)l.rules.splice(i-1,0,...l.rules.splice(i,1));return persist()}
 case 'rulePower':{const t=l.rules.find(t=>t.id===y);t.on=!t.on;return persist()}
 case 'dropRule':return ask('규칙 삭제','일치하는 연락이 다음 규칙이나 메뉴로 넘어갑니다.','삭제','deleteRule:'+x+':'+y)
 case 'deleteRule':l.rules=l.rules.filter(t=>t.id!==y);return persist()
 case 'item':return editItem(l,y,z)
 case 'sub':return go('group/'+x+'/'+y)
 case 'dropItem':return ask('번호 삭제','이 번호와 포함된 하위 번호를 삭제합니다. AI는 유지됩니다.','번호 삭제','deleteItem:'+x+':'+y+':'+z)
 case 'deleteItem':{
  const arr=list(l,z),i=arr.findIndex(m=>m.id===y);if(i>=0)arr.splice(i,1)
  checkDirect(l);return persist(route()==='group/'+x+'/'+y?'ars':null)
 }
 case 'connect':return assignment(null,a)
 case 'assign':return assignment(l)
 case 'filter':agentFilter=x;return render()
 case 'share':return share(a)
 case 'shareLine':return share(null,l)
 case 'copy':if(!navigator.clipboard)return sheet.querySelector('textarea').select();return navigator.clipboard.writeText(lastURL).then(()=>{close();toast('주소를 복사했습니다.')}).catch(()=>sheet.querySelector('textarea').select())
 case 'doc':return docDialog(a,a.docs.find(d=>d.id===y))
 case 'docClear':docSearch='';return render()
 case 'dropDoc':return ask('자료 삭제','검색과 공개 안내에서 이 자료를 제거합니다.','삭제','deleteDoc:'+x+':'+y)
 case 'deleteDoc':a.docs=a.docs.filter(t=>t.id!==y);return persist()
 case 'clone':{
  const copy=JSON.parse(JSON.stringify(a))
  copy.id=M.uid();copy.name=a.name.slice(0,25)+' 복사본';copy.active=false
  copy.docs.forEach(d=>{d.id=M.uid();d.visible=false})
  S().agents.push(copy);return persist('agent/'+copy.id,'경로 연결과 자료 공개를 해제한 사본입니다.')
 }
 case 'toggle':a.active=!a.active;return persist(null,a.active?'연결된 경로에서 다시 노출됩니다.':'연결된 경로의 신규 응대를 중지했습니다.')
 case 'dropAgent':return ask('상담사 삭제',a.name+'의 자료와 '+M.routes(S(),a).length+'개 연결 경로에서 이 AI로 가는 번호를 삭제합니다. 이전 기록은 유지합니다.','상담사 삭제','deleteAgent:'+x)
 case 'deleteAgent':S().lines.forEach(l=>M.removeAI(l,x));S().agents=S().agents.filter(t=>t!==a);return persist('consult')
 case 'try':return start(l)
 case 'visual':return start(l,true)
 case 'direct':return direct(a)
 case 'scenario':return popup('수신 조건 변경',form('d-scenario',input('수신 일시 · 한국 시간','iso',v.iso,'',true,16,'datetime-local')+check('전화를 받지 못한 상황','missed',v.missed)+info('현재 조건으로 다시 시작합니다. 진행 중인 시험 내용은 저장되지 않습니다.'),'다시 시험'))
 case 'select':{
  const menu=line(v.line),m=M.flatten(menu.items).find(t=>t.id===x)
  if(!m||(!list(menu,v.group)?.includes(m)&&!v.matches?.includes(x)))return
  return choose(m)
 }
 case 'openVisual':v.visual=true;v.group='';return step('menu','보이는 ARS 열기')
 case 'back':return back()
 case 'outside':return step('outside')
 case 'speak':return speak()
 case 'mic':return popup('음성 입력',info('브라우저의 음성 인식을 사용합니다. 브라우저에 따라 음성이 외부에서 처리될 수 있습니다.')+primary('음성 입력 시작','startMic'))
 case 'startMic':close();return microphone()
 case 'human':case 'message':case 'request':return step(action,action==='request'?'문의 접수':M.ops[action])
 case 'answered':return finish('안내 완료',false,{reply:v.notice||line(v.line).away})
 case 'agentBack':return step('agent')
 case 'device':return device(x)
 case 'stopDevice':stopMedia();return close()
 case 'publicTutor':return openTutor()
 case 'tutor':
  if(!agent(v.agent)?.active)return toast('현재 중지된 상담사입니다.')
  if(!v.record&&!recordTrial('대화창 이동',false))return
  return openTutor()
 case 'logs':resetFilters();filterLine=x;return go('log')
 case 'agentLog':resetFilters();filterAgent=x;return go('history')
 case 'pending':resetFilters();historyFilter='확인 필요';return go('history')
 case 'status':historyFilter=x;return render()
 case 'resetFilters':resetFilters();return render()
 case 'mode':case 'decision':case 'complete':
  if(!r||r.closed)return
  r.mode=action==='complete'?'처리 완료':x
  r.closed=action!=='mode'
  r.pending=!r.closed
  r.trail.push(date(Date.now())+' · '+r.mode);return persist()
 case 'dropRecord':return ask('기록 삭제','이 연락의 용건, 접수 정보와 메모를 삭제합니다.','기록 삭제','deleteRecord:'+x)
 case 'deleteRecord':S().records=S().records.filter(t=>t.id!==x);resetFilters();return persist('log')
 }
}
sheet.addEventListener?.('close',()=>{if(playback)stopMedia()})
window.addEventListener('pagehide',stopMedia)
document.addEventListener('keydown',e=>{
 if(route()!=='visitor'||!trial||sheet.open||e.target?.closest('input,textarea,select')||!M.digits.includes(e.key)||!['menu','listen'].includes(trial.step)||trial.visual||!trial.line)return
 const m=list(line(trial.line),trial.group)?.find(t=>t.key===e.key&&live(t.to))
 if(m)choose(m)
 else if(e.key==='#')back()
 else if(e.key==='*')speak()
 else toast('사용할 수 없는 번호입니다.')
})
return {draw,change,act,submit,incoming:()=>S().records.filter(x=>x.pending).map(recordRow).join(''),clear(){trial=null;resetFilters();agentFilter='전체';docSearch=''}}
}
