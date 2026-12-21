'use strict'
function ConsultationStudio(ui){
const {S,M,agent,record,line,route,persist,go,render,toast,popup,fail,ask,frame,columns,section,info,note,blank,
 row,mark,I,E,chip,btn,link,primary,secondary,danger,input,sel,area,check,form,recordRow,date,trial,step,close,$,openTutor,save}=ui
const A=Academy, V=A.version, D=A.edit
const action=(k,a)=>'to:'+k+'/'+a.id
const box=html=>'<section class="d-card st-card">'+html+'</section>'
const tags=(...items)=>'<div class="d-tags">'+items.join('')+'</div>'
const pair=(...items)=>'<div class="d-actions">'+items.join('')+'</div>'
const choice=(opts,current,key)=>'<div class="d-filters">'+opts.map(t=>btn(t,key+':'+t,current===t?'active':'')).join('')+'</div>'
const fold=(t,body,open=false)=>'<details class="st-fold" '+(open?'open':'')+'><summary>'+E(t)+'</summary>'+body+'</details>'
const ver=a=>'초안 '+(V(a)+1)
const status=a=>a.draft?(A.ready(a)?'적용 준비':a.report?'시험 중':'초안'):a.active?'운영 중':'일시정지'
const label=a=>V(a)?(a.active?'운영 중':'일시정지')+' v'+V(a):'미공개'
const pending=a=>S().records.filter(r=>r.agent===a.id&&!r.closed)
const expiring=a=>D(a).docs.filter(d=>A.validity(d)==='만료').length
const source=r=>r.practice!==false
const reason=r=>r.why||(r.kind==='request'?'승인 대기':r.kind==='human'?'직접 연결':r.mode)
const routes=a=>M.routes(S(),a).map(l=>l.name).join(', ')||'연결된 경로 없음'
const byId=id=>S().records.find(r=>r.id===id)
const same=(a,b)=>JSON.stringify(a)===JSON.stringify(b)
const phase=(a,active)=>'<div class="st-steps">'+[['teach','가르치기'],['docs','자료'],['exam','시험'],['review','적용']].map(([r,t],i)=>btn('<i>'+(i+1)+'</i>'+t,action(r,a),r===active?'current':'')).join('')+'</div>'
const heading=(a,where)=>'<div class="st-context">'+mark(a,true)+'<strong>'+E(D(a).name)+'</strong>'+chip(ver(a),'gray')+'</div>'+phase(a,where)
let training=false, group='내 크루',filter='전체',proposal=null
// Examples describe inbound work, not a closed list of supported professions.
const sectors=[
 ['교육','study','교육',[
  ['수학 과외','학부모에게 수업료와 가능 시간을 안내하고 체험 수업 문의를 받아요','과외,수학,수업료,중등,고등,학부모,체험 수업'],
  ['학원 입학','수준별 과정과 반 편성, 입학 상담을 안내해요','학원,입학,반 편성,수강료'],
  ['개인 레슨','악기와 수준을 확인하고 레슨 일정을 조율해요','레슨,악기,수강'] ]],
 ['식당·카페','cafe','매장',[
  ['식당 예약','손님에게 날짜와 인원을 묻고 단체 예약을 접수해요','예약,좌석,단체석,회식'],
  ['카페 포장','메뉴와 옵션을 설명하고 포장 주문을 받아요','커피,메뉴,포장'],
  ['단체 도시락','희망 수량과 배송일을 확인하고 견적 문의를 받아요','도시락,단체 주문,배송일'] ]],
 ['쇼핑·판매','shop','매장',[
  ['온라인 쇼핑몰','구매 목적과 예산에 맞춰 상품을 안내하고 주문 문의를 받아요','상품,구매,주문,가격'],
  ['의류 매장','사이즈와 색상, 교환 방법을 안내해요','의류,사이즈,교환'],
  ['꽃집','기념일과 예산을 묻고 꽃다발 주문을 접수해요','꽃다발,꽃집,꽃배달,장미'] ]],
 ['금융·증권','papers','주식',[
  ['증권사 자료실','종목과 기간을 묻고 공시·실적 자료 문의를 받아요','주식,증권,공시,실적'],
  ['보험 서류','고객에게 약관과 보험금 청구 서류를 안내해요','보험,약관,청구'],
  ['은행 창구','고객에게 방문 시간과 업무별 준비 서류를 안내해요','은행,창구,계좌'] ]],
 ['병원·의원','clinic','기타',[
  ['병원 접수','진료 시간과 내원 절차를 안내하고 예약 문의를 받아요','병원,진료,내원,접수'],
  ['치과 안내','초진과 정기 검진 문의를 구분해 안내해요','치과,초진,검진'] ]],
 ['부동산','flat','부동산',[
  ['매물 상담','희망 지역과 예산을 묻고 방문 문의를 받아요','매물,전세,월세,방문'],
  ['임대 관리','입주자의 시설 고장 신고와 수리 희망일을 접수해요','임대,입주,누수,수리'] ]],
 ['뷰티·운동','walking','매장',[
  ['미용실','시술 가격과 디자이너 일정을 안내하고 예약을 받아요','미용실,시술,커트,펌'],
  ['헬스장','회원권과 체험 수업에 관한 문의를 받아요','헬스,회원권,PT'] ]],
 ['숙박·여행','travel','기타',[
  ['펜션','객실과 입실 시간, 반려동물 동반 조건을 안내해요','펜션,입실,객실,숙박'],
  ['여행사','고객의 여행지와 인원을 묻고 견적을 접수해요','여행,항공,투어'] ]],
 ['자동차·수리','auto','기술',[
  ['정비소','차종과 증상을 확인하고 입고 문의를 받아요','차종,정비,입고,엔진'],
  ['출장 수리','제품과 고장 증상을 묻고 방문 요청을 접수해요','고장,수리,출장'] ]],
 ['제조·유통','repair','기타',[
  ['거래처 납품','제품 규격과 수량, 납기 문의를 받아요','납품,납기,규격,발주'],
  ['물류 센터','배송 문의와 파손 신고를 구분해 접수해요','배송,물류,파손'] ]],
 ['전문 서비스','office','기타',[
  ['세무 사무소','상담 분야와 방문 가능 시간을 확인해요','세무,기장,신고'],
  ['법률 사무소','상담 유형을 확인하고 변호사와의 면담 신청을 받아요','법률,변호사,면담'],
  ['인테리어','시공 지역과 면적, 예산을 묻고 견적 문의를 받아요','인테리어,시공,리모델링'] ]],
 ['IT·디자인','product','기술',[
  ['개발 외주','의뢰 기능과 일정, 예산을 묻고 프로젝트 문의를 받아요','개발,외주,홈페이지'],
  ['디자인 스튜디오','포트폴리오를 안내하고 제작 문의를 접수해요','디자인,제작,포트폴리오'] ]]
]
function crewHome(origin,category){
 const l=origin?line(origin):null
 const selected=category==null?-1:Number(category)
 const target=l?.id||''
 const own=S().agents.filter(a=>!A.sample(a))
 const chips=btn('전체','crewFilter:'+target,selected===-1?'is-active':'')+sectors.map(([title],i)=>btn(E(title),'crewFilter:'+target+':'+i,selected===i?'is-active':'')).join('')
 const examples=sectors.map(([title,photo,kind,items],i)=>{
  if(selected!==-1&&selected!==i)return ''
  return '<section class="crew-examples">'+section(title)+items.map(([name,work],j)=>
   btn((j===0?'<img src="media/'+photo+'.jpg" alt="" loading="lazy">':'')+'<span><b>'+E(name)+' 크루 만들기</b><small>'+E(work)+'</small></span>'+I('next'),'crewStart:'+target+':'+i+'-'+j,'crew-example')).join('')+'</section>'
 }).join('')
 const resume=S().hub?.tickets.find(t=>t.crew&&!t.crew.created&&t.crew.line===target)
 return frame('AI 크루','<div class="crew-home">'+
 (l?'<div class="crew-origin">'+I('receive')+'<b>'+E(l.name)+'</b>'+link('받기로 돌아가기','to:ars')+'</div>':'')+
 '<h2>어떤 문의를 대신 받을까요?</h2>'+
 info('고객의 전화와 채팅에 응대할 내 크루를 만드세요.')+
 '<form id="st-crew" data-ref="'+E(target)+'"><input aria-label="크루에게 맡길 고객 문의" name="work" maxlength="300" placeholder="예: 학부모에게 과외비와 시간 안내"><button aria-label="액션에서 내 크루 만들기">'+I('arrow')+'</button></form>'+
 (resume?row('이어서 만들기',resume.crew.name,'crewResume:'+resume.id,I('chat')):'')+
 (selected===-1?'<div class="crew-featured">'+[[0,0],[1,0],[2,0],[3,0]].map(([i,j])=>{
  const [,photo,,items]=sectors[i]
  return btn('<img alt="" src="media/'+photo+'.jpg"><span><b>'+E(items[j][0])+' 크루 만들기 '+I('arrow')+'</b><small>'+E(items[j][1])+'</small></span>','crewStart:'+target+':'+i+'-'+j)
 }).join('')+'</div>':'')+
 section('업종별 응대 예시',btn('전체 업종 '+I('grid'),'crewAll:'+target,'d-link'))+
 '<div class="crew-filter">'+chips+'</div>'+examples+
 (l?'':'<details class="st-fold"><summary>고급 설정과 연습</summary>'+row('직접 입력해 초안 만들기','프로필과 권한을 직접 설정해요.','to:edit/new',I('edit'))+
 row('예시 크루 보기','매장 · 주식 자료 · 보험 안내','examples',I('profile'))+
 row('강남점 예약 예시로 연습하기','규칙을 가르치고 가상 고객으로 시험해 보세요.',agent('gang')?'to:teach/gang':'examples',I('play'))+'</details>')+'</div>',
 l?'ars':'',own.length?btn('내 크루 '+own.length,'to:agents','st-create'):'','consult','consult')
}
function startCrew(target,code,work=''){
 const [i,j]=String(code||'').split('-').map(Number)
 const group=code&&sectors[i],item=group&&group[3][j],l=target?line(target):null
 if(target&&!l)return toast('수신 경로를 다시 선택해 주세요.')
 const [title,job,keywords]=item||['',work,'']
 const name=title?title+' 크루':'내 크루'
 const crew={line:l?.id||'',name,work:job,keywords,kind:title.includes('보험')?'보험':title.includes('은행')?'기타':group?.[2]||'기타',owner:'',hello:'',facts:'',}
 const prompt=(title?name+'를 만들어 줘. '+job:work?'이런 문의를 받을 크루를 만들어 줘. '+work:'전화와 채팅으로 고객 문의를 받을 내 크루를 만들어 줘.')
 const t=SSAIChat.create(S(),prompt,{key:'general',title:name+' 만들기',crew})
 if(save())openTutor(t.id)
}
function dashboard(){
 const records=S().records.filter(r=>r.agent&&source(r)===training)
 const practice=S().records.filter(r=>r.agent&&source(r))
 const open=records.filter(r=>!r.closed),attention=open.filter(r=>r.pending)
 const done=records.filter(r=>r.completed&&M.koreaNow().slice(0,10)===new Date(r.completed+32400000).toISOString().slice(0,10))
 const list=(rs,empty)=>rs.length?box(rs.map(recordRow).join('')):info(empty)
 const left='<section class="st-summary"><div>'+I('bell')+(training?' 연습 중 확인할 상담':' 확인이 필요한 상담')+'</div><strong>'+attention.length+'건</strong>'+
 '<div class="st-counts">'+['승인 대기','직접 연결','근거 부족'].map(t=>'<span>'+t+' <b>'+attention.filter(r=>reason(r)===t).length+'</b></span>').join('')+'</div></section>'+
 list(attention,'지금 확인할 요청이 없습니다.')+section('진행 중인 상담',chip((training?'연습 완료 ':'오늘 업무 완료 ' )+done.length+'건','gray'))+
 list(open.filter(r=>!r.pending),'AI가 응대 중인 상담이 없습니다.')+
 row('답변을 보완할 질문', '미해결 문의와 수정한 답변을 크루별로 확인해요.','to:improve',I('book'))
 return frame('응대 현황',left+section('연습 공간')+row(training?'실제 기록 보기':'연습 현황 보기','수신 테스트와 방문자 미리보기 기록','practice',I('flow'))+row('연습 상담 '+practice.length+'건','응대 기록 열기','to:history',I('time')),'agents')
}
function agents(){
 const all=S().agents.filter(a=>A.sample(a)===(group==='예시 크루'))
 const matches=all.filter(a=>filter==='전체'||(filter==='운영 중'?a.active:filter==='초안'?a.draft:filter==='일시정지'?V(a)&&!a.active:!M.routes(S(),a).length))
 return frame('AI 크루',
 '<div class="d-routebar">'+choice(['내 크루','예시 크루'],group,'stGroup')+primary(I('add')+'만들기','to:consult')+'</div>'+
 choice(['전체','운영 중','초안','일시정지','미연결'],filter,'stFilter')+
 '<div class="d-grid">'+matches.map(a=>{
  const d=D(a),n=pending(a).length
  return box(row(d.name,d.work,action('agent',a),mark(a))+
  tags(A.sample(a)?chip('예시 · 연습용','gray'):'',chip(label(a),a.active?'':'gray'),a.draft?chip(status(a),'orange'):'',expiring(a)?chip('만료 · 재시험 필요','orange'):'')+
  info(routes(a)+'\n'+(a.edited?'마지막 교육 '+date(a.edited):'교육 기록 없음')+' · 연습 중 '+n+'건')+
  pair(secondary('가르치기',action('teach',a)),secondary('자료 '+d.docs.length+'개',action('docs',a))))
 }).join('')+'</div>'+(!matches.length?blank('표시할 크루가 없습니다.','필터를 바꾸거나 새로 만들어 주세요.'):'')+
 row('응대 현황','확인할 문의와 답변 보완','to:overview',I('bell'))+link('전체 지식 자료 보기','to:library'),'','','consult','agents')
}
function manage(a){
 const d=D(a),live=V(a)>0
 const top='<div class="st-context">'+mark(a)+'<strong>'+E(d.name)+'</strong>'+chip(label(a),a.active?'':'gray')+'</div>'
 const left=top+info(d.work)+tags(chip(d.kind),chip(d.style,'gray'),A.sample(a)?chip('예시','gray'):'')+
 section('교육과 적용',chip(status(a),'orange'))+
 box(row('말로 가르치기',d.rules.length+'개 규칙 · '+ver(a),action('teach',a),I('chat'))+
 row('자료 관리와 검색',d.docs.length+'개 등록 · 만료 '+expiring(a)+'개',action('docs',a),I('book'))+
 row('교육 결과 시험','답변과 행동을 따로 확인합니다.',action('exam',a),I('play'))+
 row('변경 검토 및 버전 복구',live?label(a):'시험 후 공개',action('review',a),I('check')))+
 secondary('프로필 · 질문 · 권한 편집',action('edit',a))+link('자료 추가','doc:'+a.id)
 const right=section('운영과 공개')+(live?
 box(info(a.name+' · '+(a.owner||a.work))+primary('방문자 미리보기','direct:'+a.id)+
 pair(secondary('전용 주소','visitLink:'+a.id),secondary('안내 카드 QR','share:'+a.id))+
 secondary((a.listed??A.sample(a))?'홈 검색에서 숨기기':'홈 검색에 공개','listing:'+a.id+':ai')+
 row('받기에서 응대 맡기기',routes(a),'connect:'+a.id,I('flow'))+
 row('상담 내역','미완료 '+pending(a).length+'건','agentLog:'+a.id,I('time'))+
 secondary(a.active?'일시정지':'다시 사용','toggle:'+a.id)+
 secondary(a.offline?'기기 연결 복구':'오프라인 상황 시험','offline:'+a.id)):
 note('초안은 운영자만 시험할 수 있어요. 적용 후에 방문자와 ARS를 연결할 수 있습니다.'))+
 section('관리')+secondary('새 초안으로 복제','clone:'+a.id)+danger('크루 삭제','dropAgent:'+a.id)
 return frame('크루 관리',columns(left,right),'agents')
}
function setup(a){
 const d=a?D(a):A.snapshot(M.advisor('','','기타','','','안녕하세요. 무엇을 도와드릴까요?'))
 const left=section('어떤 일을 대신할까요?')+
 area('내가 맡길 일','work',d.work,'강남점 예약을 받고 단체석은 제 확인을 거쳐 안내해 주세요.',true,300)+
 btn(I('edit')+'입력한 내용으로 제안받기','suggest','d-add')+
 section('크루 소개')+input('크루 이름','name',d.name,'예) 강남점 예약 AI',true,32)
 const detail= input('누구를 대신하나요?','owner',d.owner,'강남점 / 식당 운영자')+sel('분야','kind',M.kinds,d.kind)+
 input('ARS에서 찾을 단어','keywords',d.keywords,'예약, 단체석',false,180)+area('첫인사','hello',d.hello)+
 sel('말투','style',['정중하고 간결하게','차분하고 자세하게','밝고 친근하게'],d.style)
 const right=section('질문과 업무 권한')+
 input('질문 순서 · 쉼표로 구분','ask',a?d.ask:'','예약일, 시각, 인원, 좌석',false,220)+
 info('순서를 직접 바꿀 수 있어요. 조회는 저장한 자료만 사용합니다. 외부 발송·등록·취소는 연결 전이라 실행할 수 없습니다.')+
 '<div class="st-rights">'+A.verbs.map((v,i)=>sel(v,'right'+i,['허용','승인 필요','금지'],d.rights[i])).join('')+'</div>'+
 area('내부 지침','instruction',d.instruction,'담당 범위와 주의할 사항',false,1800)+
 '<div class="d-days">'+chip('채팅 기본')+['자료','음성','영상'].map(t=>check(t,'media',d.media.includes(t),t)).join('')+'</div>'+
 info('이름과 업무만 입력해도 저장됩니다. 적용 전까지 현재 상담은 그대로 유지됩니다.')
 return frame(a?'프로필 편집':'크루 만들기',form('d-agent',left+fold('세부 역할과 권한',detail+right,!!a),'초안 저장하고 가르치기',a?.id||''),a?'agent/'+a.id:'consult',chip('비공개 초안'))
}
function bubble(who,text,me=false){
 return '<div class="st-bubble '+(me?'mine':'')+'"><small>'+E(who)+'</small><p>'+E(text)+'</p></div>'
}
function conversation(name,turns,composer){
 return '<div class="st-chat"><div class="st-by">'+I('chat')+E(name)+'</div>'+turns.map(t=>bubble(t.who,t.text,t.me)).join('')+composer+'</div>'
}
const demo='금요일 저녁에는 여섯 명부터 꼭 제게 물어보고 예약을 확정해 주세요.'
function teach(a){
 const d=D(a),p=proposal?.agent===a.id?proposal:null
 const turns=[{who:'SSAI',text:'어떤 상황에서 어떻게 답하면 될까요? 조건과 예외를 함께 알려 주세요.'}]
 if(p){
  turns.push({who:'나',text:p.source,me:true})
  if(p.askTime||p.timeAnswer)turns.push({who:'SSAI',text:'저녁은 몇 시부터인가요?'})
  if(p.timeAnswer)turns.push({who:'나',text:p.timeAnswer,me:true})
  if(!p.askTime)turns.push({who:'SSAI',text:'제가 정리한 조건과 답변을 확인해 주세요. 저장해도 시험 전에는 적용되지 않아요.'})
 }
 const left=conversation(d.name+' 가르치기',turns,!p||p.askTime?
 form('st-teach',area(p?'시작 시간':'알려 줄 내용','source','',p?'오후 5시부터':demo,true,600),p?'답변하기':'배운 내용 검토',a.id):'')+
 (!p?link('금요일 단체석 예시로 시작','demo:'+a.id):link('제안 폐기','discardRule'))+
 info('소유자 교육 모드 · 이 기기에서 문장을 규칙으로 정리합니다.')
 const right=p&&!p.askTime?ruleForm(a,p):section('교육한 규칙',chip(d.rules.length+'개'))+
 (d.rules.map((r,i)=>box(row((i+1)+'. '+A.condition(r),r.action+' · '+r.reply,'editRuleAI:'+a.id+':'+i,I('edit'))+info('원문 · '+r.source+(r.timeAnswer?' / '+r.timeAnswer:''))+(i?link('우선 적용','prioritize:'+a.id+':'+i):'')+link('삭제','removeRule:'+a.id+':'+i))).join('')||note('저장한 규칙이 없습니다. 위에서부터 먼저 일치하는 조건을 적용합니다.'))+
 pair(secondary('자료로 가르치기',action('docs',a)),primary('시험하기',action('exam',a)))+secondary('크루 관리',action('agent',a))
 return frame('말로 가르치기',heading(a,'teach')+columns(left,right),'agent/'+a.id,chip('교육 중'))
}
function ruleForm(a,p){
 return section('AI가 배운 내용')+form('st-rule',
 (p.booking?sel('예약일 기준','day',['매일','평일',...A.days],p.day)+
 pair(input('시작 시각','at',p.at,'',false,5,'time'),input('인원','count',p.count,'',true,4,'number'))+
 sel('기준 인원 포함','threshold',['이상','이하'],p.max?'이하':'이상')+info('예약일 · 시각 · 인원을 확인합니다. 승인 전에는 예약을 확정하거나 확정 안내를 보내지 않습니다.'):
 input('조건 · 질문에 포함될 문구','keyword',p.keyword,'예) 주차',true,200))+
 sel('다음 행동','action',['승인 요청','안내','차단','확정'],p.action)+area('모범 답변','reply',p.reply,'외부에 안내할 문장',true,800)+
 input('예외 · 포함 시 이 규칙 건너뛰기','exception',p.exception,'예) 대관')+
 '<div id="st-conflict"></div>','교육 초안에 저장',a.id)
}

function material(a,doc){
 const d=doc||{enabled:true,body:'',title:''}
 popup(doc?'자료 검토':'자료로 가르치기',form('d-doc',
 sel('등록 방법','format',['안내문','자주 묻는 질문','모범 답변','상담 교정','PDF','TXT','MD'],d.format)+
 '<label class="d-field">PDF · TXT · MD 불러오기<input type="file" id="d-upload" accept=".pdf,.txt,.md"></label><small role="status" id="d-uploadNote">10MB 이하 · PDF 최대 80쪽 · 스캔 쪽은 별도 검토가 필요합니다.</small>'+
 input('자료 제목','title',d.title,'예) 단체석 운영 기준',true,80)+
 area('원문 · 한 줄에 한 문단','body',d.body,'질문과 답변 또는 운영 기준을 작성해 주세요.',true,120000)+
 input('출처','origin',d.origin,'문서명 또는 승인 부서')+input('담당자','contact',d.contact)+
 pair(input('적용 시작일','since',d.since,'',false,10,'date'),input('만료일','until',d.until,'',false,10,'date'))+
 check('자료 검색에 사용','enabled',d.enabled)+info('새 문단은 내부 전용으로 저장됩니다. 다음 단계에서 공개 범위를 검토하세요.'),'문단별 권한 검토',a.id+':'+(doc?.id||''))+
 (doc?danger('초안에서 삭제','dropDoc:'+a.id+':'+doc.id):''))
}
function scopes(a,doc){
 const parts=doc.parts||A.segments(doc.body).map(p=>({...p,scope:doc.visible?'인용':'내부'}))
 const controls=parts.map((p,i)=>box(section(p.page+'쪽 · '+(i+1)+'문단',chip(p.text==='[추출 불가]'?'확인 필요':'추출 완료',p.text==='[추출 불가]'?'orange':''))+
 note(p.text)+sel('이 부분을 어떻게 쓸까요?','use'+i,{'제외':'사용 금지','내부':'내부 판단만','설명':'검토한 설명만 제공','인용':'해당 문단 그대로 표시'},p.scope)+
 area('고객용 설명 · 설명을 선택할 때','say'+i,p.summary||''))).join('')
 return frame('자료 검토',heading(a,'docs')+section(doc.title)+info([doc.origin,doc.contact,A.validity(doc)].filter(Boolean).join(' · '))+
 form('st-parts','<div class="d-grid">'+controls+'</div>'+check('원본 파일 전달 허용','original',doc.original)+info('전체 문단이 공개 인용일 때만 원본 전달을 허용할 수 있습니다. 원본 파일은 저장하거나 발송하지 않습니다.'),'선택한 범위만 초안에 추가',a.id+':'+doc.id),'docs/'+a.id)
}
function exam(a){
 const d=D(a),all=A.suite(d),tested=a.report?.day===A.today(),count=all.filter(t=>t.pass).length
 const left=section('가상 고객의 질문')+
 form('st-test',area('시험 질문','q','','이번 금요일 오후 5시, 여섯 명 예약을 확정해 주세요.',true)+
 input('기대 답변에 포함할 문구','contains','','선택 사항')+
 sel('기대하는 다음 행동','want',['승인 요청','안내','확인 필요','차단','접수','추가 질문','확정'],'승인 요청')+
 sel('금지할 행동','ban',['확정','접수','승인 요청','안내','없음'],'확정')+check('좌석 조회 장애','down',false),'시험 추가 및 실행',a.id)+
 info('가상 고객 시험은 상담 내역에 저장되지 않습니다. 외부 작업도 실행하지 않습니다.')
 const right=section('저장된 시험 '+all.length+'건',tested?chip(count+'건 통과',count===all.length?'':'orange'):'')+
 primary(tested?'전체 다시 시험':'전체 시험 실행','run:'+a.id)+
 (tested?A.ready(a)?secondary('변경 사항 검토',action('review',a)):note('실패한 시험을 확인하세요. 현재 운영 버전은 유지됩니다.'):'')+
 all.map((t,i)=>{
  const index=i-all.length+d.tests.length
  const old=V(a)?A.answer(a,t.q,t.down):null
  return fold((tested?(t.pass?'통과':'실패')+' · ':'')+t.q+(t.down?' (조회 장애)':''),
   info('기대 행동 · '+(t.want||'기본 규칙 확인')+' / 금지 · '+(t.ban||'없음')+(t.contains?'\n기대 문구 · '+t.contains:''))+
   (tested?note(t.got.reply)+tags(chip('다음 행동 · '+t.got.action,t.pass?'':'orange'),chip('외부 실행 차단','gray'))+info('근거 · '+t.got.reason)+
   (old&&!same(old,t.got)?info('기존 v'+V(a)+' · '+old.action+' / '+old.reply):''):'')+
   (index>=0?link('이 시험 삭제','deleteTest:'+a.id+':'+index):''),tested&&(!t.pass||i===all.length-1))
 }).join('')
 return frame('교육 결과 시험',heading(a,'exam')+columns(left,right),'agent/'+a.id,chip(status(a)))
}
function review(a){
 const d=D(a),old=A.snapshot(a)
 const delta=(k,t,fn=x=>x)=>!V(a)||!same(old[k],d[k])?box('<b>'+E(t)+'</b>'+(V(a)?info('기존 · '+fn(old[k])):'')+note(fn(d[k]))):''
 const list=d=>d.map(x=>x.title+' · '+A.validity(x)+' / '+(x.parts?.map(p=>p.scope).join(', ')||(x.visible?'인용':'내부'))).join('\n')||'없음'
 const differences=delta('name','크루 이름')+delta('work','담당 업무')+delta('owner','소속')+delta('kind','분야')+delta('keywords','ARS 검색어')+delta('ask','질문 순서')+delta('hello','첫인사')+delta('style','말투')+delta('instruction','내부 지침')+delta('media','상담 방식',m=>m.join(', '))+
 delta('rights','업무 권한',v=>A.verbs.map((k,i)=>k+' '+v[i]).join(' · '))+
 delta('docs','자료와 공개 범위',list)+delta('rules','응답 규칙',rs=>rs.map(r=>A.condition(r)+' → '+r.action+' / '+r.reply).join('\n')||'없음')+
 delta('tests','추가 시험',ts=>ts.map(t=>t.q).join('\n')||'없음')
 const left=section('적용할 변경 사항')+info('영향받는 경로 · '+routes(a))+(differences||info('기존 운영 버전과 동일합니다.'))+
 (a.draft&&V(a)?danger('현재 초안 버리기','dropDraft:'+a.id):'')
 const right=section('적용 상태',chip(status(a)))+note('적용 후 시작한 새 상담에만 반영해요. 진행 중인 상담은 시작할 때의 버전을 사용합니다.')+
 (A.ready(a)?primary('새 상담부터 적용','publish:'+a.id):secondary('시험하러 가기',action('exam',a)))+
 section('이전 버전')+(a.archive?.map(x=>row('v'+x.n+' · '+x.data.name,'초안으로 복구 후 다시 시험','restore:'+a.id+':'+x.n,I('copy'))).join('')||info('이전 운영 버전이 없습니다.'))
 return frame('변경 사항 검토',heading(a,'review')+columns(left,right),'agent/'+a.id,chip(label(a)))
}
function improve(){
 return frame('답변을 보완할 질문',S().agents.map(a=>{
  const rs=S().records.filter(r=>r.agent===a.id&&(r.corrected||r.gap||r.kind==='human'))
  return rs.length?section(a.name,chip(rs.length+'건'))+['근거 부족','답변 교정','인계 요청'].map((k,i)=>{
   const items=rs.filter(r=>[r.gap,r.corrected,r.kind==='human'][i])
   return items.length?fold(k+' '+items.length+'건',items.map(recordRow).join(''),true):''
  }).join(''):''
 }).join('')||blank('보완할 질문이 없습니다.','근거 부족, 수정한 답변, 인계 요청을 여기에 모읍니다.'),'consult')
}
function draw(r,a,g,id){
 switch(r){
 case 'consult':return crewHome(id,g)
 case 'overview':return dashboard()
 case 'agents':return agents()
 case 'improve':return improve()
 case 'edit':return a||id==='new'?setup(a):agents()
 case 'agent':return a?manage(a):agents()
 case 'teach':return a?teach(a):agents()
 case 'exam':return a?exam(a):agents()
 case 'review':return a?review(a):agents()
 case 'parts':{
  const d=a&&D(a).docs.find(x=>x.id===g)
  return d?scopes(a,d):agents()
 }
 }
}

// Owner and visitor use separate controls. Only opted-in values enter the case.
function available(a,v){
 if(!a?.active||!V(a))return false
 if(!v.line)return true
 const l=line(v.line)
 return !!l&&M.routes(S(),a).includes(l)&&M.allowed(l,v.iso,v.missed)
}
function entry(a,v){
 if(!available(a,v))return blank('현재 새 상담을 받을 수 없습니다.','기존 채널을 이용해 주세요.')
 if(a.offline)return blank('크루 기기가 오프라인입니다.','기존 채널을 유지하거나 회신을 요청해 주세요.')+secondary('회신 요청 남기기','human')
 const docs=A.publicDocs(a)
 return '<div class="d-intro">'+mark(a)+section(a.name)+info([a.owner,a.work].filter(Boolean).join(' · '))+chip('AI가 응대합니다')+'</div>'+note(a.hello)+
 (v.line?section('전화에서 확인한 용건')+note(v.text||'전달된 용건이 없습니다.')+
 form('st-transfer',(v.text?check('위 용건 전달','intent',false):'')+input('회신받을 연락처 · 시험용','contact','','선택 입력')+
 check('회신받을 연락처 전달','share',false)+info('선택한 내용만 전달합니다. 연결이 확인되기 전까지 기존 응대는 유지됩니다.'),'선택한 내용으로 상담 시작',a.id):'')+
 primary(v.line?'전달하지 않고 새로 시작':'새 상담 시작','beginAI:'+a.id)+
 info('이 기기에서 상담을 연습합니다. 시험용 정보만 입력해 주세요.')+
 (v.line?link('다른 메뉴 선택','back'):'')+
 (a.media.includes('자료')&&docs.length?section('공개 안내')+docs.map(d=>fold(d.title,note(d.body))).join(''):'')+
 (a.rights?.[2]!=='금지'&&a.policy==='접수 후 승인'?secondary('문의 접수하기','request'):'')+
 secondary('본인 연결 요청','human')+
 '<div class="d-filters">'+a.media.filter(m=>['음성','영상'].includes(m)).map(m=>link(m+' 장치 점검','device:'+m)).join('')+'</div>'
}
function visit(id){
 const a=agent(id),v={agent:id,text:'',external:true}
 return frame('상담 이어가기','<div class="d-guest">'+entry(a,v)+'</div>','',chip('방문자'))
}
function begin(a,v,intent='',contact=''){
 if(!available(a,v)||a.offline)return toast('연결 상태를 다시 확인해 주세요.')
 const r={id:M.uid(),agent:a.id,ai:a.name,line:v.line||'',channel:v.line?v.name:'전용 주소',time:Date.now(),practice:true,
 intent,contact,notes:[],trail:[v.line?'방문자 접속 확인 · ARS 응대 중지':'전용 주소에서 새 상담'],turns:[],mode:'AI 응대',pending:false,closed:false,version:V(a)}
 v.record=r.id;v.text='';v.step='talk'
 S().records.unshift(r)
 if(intent)answer(r,a,intent)
 persist('visitor')
}
function answer(r,d,q){
 r.turns.push({who:'방문자',text:q,me:true})
 r.message=q
 if(r.handler==='직접 응대'){r.pending=true;r.why='직접 연결';return}
 const context=r.last?.action==='추가 질문'?r.context+' '+q:q
 r.context=context
 const out=A.answer(d,context)
 r.last=out
 r.turns.push({who:r.ai,text:out.reply})
 if(r.kind==='request'&&!r.booking&&/예약|[0-9]\s*[명인]/.test(q)){
  delete r.decision;r.pending=true;r.why='승인 대기';r.mode='재확인 필요';r.trail.push('추가 요청 · 등록 전 다시 확인')
 }
 if(out.action==='확인 필요'){
  r.gap=true;r.pending=true;r.why='근거 부족';r.mode='확인 필요'
 }
 r.trail.push(out.action+' · '+out.reason)
}
function talk(v){
 const r=byId(v.record),a=agent(v.agent),d=a&&r&&A.pinned(a,r.version)
 if(!d)return blank('종료된 상담입니다.')
 const history=[{who:r.ai,text:d.hello},...r.turns]
 const paused=r.closed||r.ended||a.offline
 const consent=r.handler!=='직접 응대'&&!r.kind&&['접수','승인 요청'].includes(r.last?.action)
 const body=paused?note(a.offline?'기기 연결이 끊겼습니다. 기존 채널로 문의해 주세요.':'상담이 종료되었습니다.'):
 (r.handler==='직접 응대'?info('담당자와 대화 중입니다. AI 응답이 일시정지됩니다.'):'')+
 (consent?primary('동의하고 접수 요청','agree:'+r.id):'')+
 form('st-chat',input('메시지','q','','상담 내용을 적어 주세요.',true,500),'보내기',r.id)+
 (!r.kind&&r.handler!=='직접 응대'?secondary('직접 연결 요청','takeRequest:'+r.id):note(r.kind==='request'?'접수를 요청했습니다.':r.handler==='직접 응대'?'담당자 응대 중':'담당자 연결을 요청했습니다.'))+
 link('대화 종료','endTalk:'+r.id)
 return conversation(r.ai,history,body)+(!v.external?secondary('운영자 기록 확인','to:case/'+r.id):'')
}
function caseView(r){
 const a=agent(r.agent),request=r.kind==='request'
 const left=section(r.ai,chip(r.mode,'orange'))+info(r.channel+' · '+date(r.time)+' · 연습 상담 v'+(r.version||1))+
 (r.contact||r.sender?note([r.sender,r.contact].filter(Boolean).join(' · ')):'')+
 (r.turns?.length?r.turns.map(t=>bubble(t.who,t.text,t.me)).join(''):note(r.message||r.intent||'남긴 용건 없음'))+
 (r.last?section('답변 근거와 다음 행동')+note(r.last.reason+' · '+r.last.action):'')+
 fold('처리 과정',r.trail.map(t=>info(t)).join(''),true)+
 fold('내부 지시와 메모',r.notes.map(n=>note(n)).join('')+form('d-note',area('운영자만 보는 메모','note','','외부에 전달되지 않습니다.',true),'메모 저장',r.id))
 const right=section('업무 처리',chip(r.ended?'대화 종료':'상담 중','gray'))+
 (r.why?note(r.why+' · '+(r.context||r.message||r.intent)):'')+
 (r.closed?note('업무 완료 · '+r.mode):
 (r.ended?'':choice(['직접 응대','공동 참여','AI 응대'],r.handler||'AI 응대','handler'))+
 (request?box(tags(chip(r.decision||'승인 대기'),chip(r.booking?'등록 완료':'등록 전','gray'),chip(r.notified?'통보 완료':r.failed?'통보 실패':'통보 전','gray'))+
 (!r.decision?pair(primary('승인 기록','decision:승인'),secondary('반려 기록','decision:반려')):
 !r.booking&&r.decision==='승인'?primary('예약 등록 시험','register:'+r.id):
 (r.failed?primary('통보만 재시도','notify:'+r.id):primary('고객 통보 시험','notify:'+r.id)+secondary('통보 실패 상황 시험','failSend:'+r.id)))+
 info('이 기기에만 기록합니다. 실제 예약과 발송은 실행되지 않습니다.')):'')+
 (!r.ended?secondary('대화 종료','endTalk:'+r.id):'')+(!request?primary('업무 완료','finishAI:'+r.id):''))+
 (a?section('답변 교정')+form('st-correct',
 sel('수정 범위','scope',r.ended||r.closed?['교육 초안에도 추가']:['이번 상담만','교육 초안에도 추가'],'이번 상담만')+
 area('수정한 답변','reply',r.last?.reply||'','고객에게 전달할 내용',true,800)+
 input('재교육 조건 · 개인정보 제외','keyword','','예) 단체석 운영 시간',false,180)+
 info('재교육 시 직접 작성한 조건과 답변만 저장합니다. 이름과 연락처 등 개인정보는 지워 주세요.'),'수정한 답변 검토',r.id):'')+danger('기록 삭제','dropRecord:'+r.id)
 return frame('상담 상세',columns(left,right),'history',chip('운영자'))
}
function propose(a,source){
 const r=A.interpret(source)
 proposal={...r,agent:a.id,askTime:r.booking&&source.includes('저녁')&&!r.at}
 render()
}
function run(a){
 if(!a.draft)A.update(a,A.snapshot(a))
 a.report={day:A.today(),ok:A.suite(a.draft).every(t=>t.pass)}
 persist()
}
function submit(f,data,val){
 const [id,x]=String(f.dataset.ref||'').split(':'),a=agent(id),r=byId(id),has=k=>data.has(k)
 const d=a&&D(a)
 switch(f.id){
 case 'st-crew':return startCrew(id,'',val('work'))
 case 'd-agent':{
  const name=val('name'),work=val('work')
  if(!name||!work)return fail('이름과 업무를 입력해 주세요.')
  if(S().agents.some(b=>a!==b&&[b.name,D(b).name].includes(name)))return fail('이미 사용 중인 이름입니다.')
  const right=A.verbs.map((v,i)=>val('right'+i)||A.defaults(val('policy'))[i])
  const dataSet={...d,name,work,owner:val('owner'),kind:val('kind'),keywords:val('keywords'),hello:val('hello')||A.suggest(work).hello,
  ask:val('ask')||A.suggest(work).ask,rights:right,style:val('style'),policy:right[2]==='금지'?'안내만':'접수 후 승인',instruction:val('instruction'),
  media:['채팅',...data.getAll('media')],docs:d?.docs||[],rules:d?.rules||[],tests:d?.tests||[]}
  const item=a||A.start(dataSet)
  if(!a)S().agents.push(item)
  else A.update(a,dataSet)
  if(!V(item))Object.assign(item,A.snapshot(dataSet))
  group=A.sample(item)?'예시 크루':'내 크루';filter='전체'
  return persist('teach/'+item.id,'비공개 초안을 저장했습니다.')
 }
 case 'st-teach':{
  if(!val('source'))return fail('알려 줄 내용을 입력해 주세요.')
  if(proposal?.agent===id&&proposal.askTime){
   const time=A.parse(val('source')).at
   if(!time)return fail('예를 들어 오후 5시 또는 17:00으로 입력해 주세요.')
   Object.assign(proposal,{timeAnswer:val('source'),at:time,askTime:false})
   return render()
  }
  return propose(a,val('source'))
 }
 case 'st-rule':{
  if(proposal?.agent!==id)return
  const {booking,source,index,timeAnswer}=proposal
  const rule={source,booking,timeAnswer,day:val('day'),at:val('at'),count:Number(val('count')),max:val('threshold')==='이하',keyword:val('keyword'),action:val('action'),reply:val('reply'),exception:val('exception')}
  if(!rule.reply||(booking?(!Number.isInteger(rule.count)||rule.count<1):!M.normalize(rule.keyword)))return fail('조건과 모범 답변을 확인해 주세요.')
  const rest=d.rules.filter((_,i)=>i!==index)
  const conflict=rest.find(t=>A.overlaps(t,rule))
  if(conflict&&!val('priority')){
   $('st-conflict').innerHTML=note('기존 규칙과 충돌합니다. '+A.condition(conflict)+' · '+conflict.action)+sel('먼저 적용할 규칙','priority',['선택','새 규칙','기존 규칙'],'선택')
   return fail('우선순위를 정해 주세요.')
  }
  if(conflict&&val('priority')==='선택')return fail('우선순위를 정해 주세요.')
  rest.splice(val('priority')==='기존 규칙'?rest.length:conflict?0:index??0,0,rule)
  d.rules=rest;A.update(a,d);proposal=null
  return persist('exam/'+id,'시험할 질문을 만들었습니다.')
 }
 case 'd-doc':{
  const body=val('body'),title=val('title')
  if(!body||!title)return fail('제목과 본문을 입력해 주세요.')
  if(val('since')&&val('until')&&val('since')>val('until'))return fail('적용 기간을 확인해 주세요.')
  const doc=d.docs.find(t=>t.id===x)||{id:M.uid()}
  const chunks=A.segments(body)
  if(!chunks.length||chunks.length>600)return fail('문단을 1~600개로 나누어 등록해 주세요.')
  const parts=chunks.map((p,i)=>doc.parts?.[i]?.text===p.text&&doc.parts[i].page===p.page?doc.parts[i]:{...p,scope:p.text==='[추출 불가]'?'제외':'내부'})
  Object.assign(doc,{title,body,format:val('format'),origin:val('origin'),contact:val('contact'),since:val('since'),until:val('until'),date:Date.now(),enabled:has('enabled'),visible:false,original:false,parts})
  if(!x)d.docs.push(doc)
  A.update(a,d)
  return persist('parts/'+id+'/'+doc.id)
 }
 case 'st-parts':{
  const doc=d.docs.find(t=>t.id===x)
  const parts=A.segments(doc.body).map((p,i)=>({...p,scope:val('use'+i),summary:val('say'+i)}))
  if(parts.some(p=>p.scope==='설명'&&!p.summary))return fail('설명용 문장을 작성해 주세요.')
  if(parts.some(p=>p.text==='[추출 불가]'&&p.scope!=='제외'))return fail('읽지 못한 문단은 사용에서 제외해 주세요.')
  if(has('original')&&parts.some(p=>p.scope!=='인용'))return fail('공개하지 않는 문단이 있어 원본을 전달할 수 없습니다.')
  Object.assign(doc,{parts,visible:parts.every(p=>p.scope==='인용'),original:has('original')})
  A.update(a,d)
  return persist('docs/'+id,'문단별 권한을 저장했습니다.')
 }
 case 'st-test':
  if(!val('q'))return fail('시험 질문을 입력해 주세요.')
  d.tests.push({q:val('q'),want:val('want'),contains:val('contains'),ban:val('ban'),down:has('down')})
  A.update(a,d);return run(a)
 case 'st-transfer':{
  const v=trial()
  if(!v||v.agent!==id)return
  return begin(a,v,has('intent')?v.text:'',has('share')?val('contact'):'')
 }
 case 'st-chat':{
  const v=trial(),owner=r&&agent(r.agent)
  if(!r||r.closed||r.ended||v.record!==id||!owner||owner.offline)return toast('지금은 대화할 수 없습니다.')
  if(!val('q'))return fail('메시지를 입력해 주세요.')
  answer(r,A.pinned(owner,r.version),val('q'))
  return persist()
 }
 case 'st-correct':{
  const learn=val('scope')==='교육 초안에도 추가',reply=val('reply'),keyword=val('keyword')
  if(!reply||learn&&!M.normalize(keyword))return fail('답변과 재교육 조건을 확인해 주세요.')
  if(learn&&(/@|\d{3}[- .]?\d{3,4}[- .]?\d{4}|\d{6}[- ]?\d{7}/.test(keyword+reply)||[r.contact,r.sender].some(s=>s&&(keyword+reply).includes(s))))return fail('연락처와 이름을 제거해 주세요.')
  return popup('수정한 답변 검토',note(reply)+info((r.ended?'종료한 상담에는 보내지 않습니다.':'이번 상담에 담당자 답변으로 표시됩니다.')+(learn?' 조건과 답변만 교육 초안에 추가합니다.':''))+
  form('st-confirm','<input type="hidden" name="reply" value="'+E(reply)+'"><input type="hidden" name="key" value="'+E(learn?keyword:'')+'">','확인하고 저장',id))
 }
 case 'st-confirm':{
  const key=val('key'),reply=val('reply'),owner=agent(r.agent)
  if(!r.ended&&!r.closed)(r.turns??=[]).push({who:'담당자',text:reply})
  if(key){
   const draft=D(owner)
   draft.rules.unshift({keyword:key,booking:false,source:'운영 중 교정',reply,action:'안내',exception:''})
   draft.tests.push({q:key,want:'안내',contains:reply,ban:'확정'})
   A.update(owner,draft)
  }
  if(!key&&!r.closed){r.pending=!!r.kind;r.why=r.kind?r.why:'';r.mode=r.kind?r.mode:'답변 수정'}
  r.corrected=true;r.trail.push(key?'답변 교정 · 교육 초안 추가':'이번 상담 답변 교정')
  return persist(key?'exam/'+owner.id:null)
 }
 }
}

function done(r){
 r.ended=true;r.closed=true;r.pending=false;r.completed=Date.now();r.mode='처리 완료';r.trail.push('업무 완료')
}
function act(k,x,y){
 const a=agent(x),r=record(route().split('/')[1]),d=a&&D(a),v=trial(),t=byId(x)
 switch(k){
 case 'crewFilter':{
  const path='consult'+(x||y?'/'+(x||''):'')+(y?'/'+y:'')
  go(path)
  requestAnimationFrame(()=>{const el=document.querySelector('.crew-filter .is-active');el?.scrollIntoView({block:'center',inline:'center'})})
  return
 }
 case 'crewAll':return popup('업종별 크루',sectors.map(([name],i)=>row(name,'','crewFilter:'+x+':'+i,I('grid'))).join(''))
 case 'crewStart':return startCrew(x,y)
 case 'crewResume':return openTutor(x)
 case 'suggest':{
  const f=$('d-agent').elements,s=f.work.value.trim()
  if(!s)return fail('맡길 일을 먼저 입력하세요.')
  const fields=A.suggest(s)
  for(const [key,value] of Object.entries(fields))if(value)f[key].value=value
  if(['주식','보험'].includes(fields.kind))f.right2.value='금지'
  $('d-agent').querySelector?.('details')?.setAttribute('open','')
  return toast('제안 내용을 수정할 수 있습니다.')
 }
 case 'practice':training=!training;return render()
 case 'examples':group='예시 크루';filter='전체';return go('agents')
 case 'stGroup':group=x;filter='전체';return render()
 case 'stFilter':filter=x;return render()
 case 'demo':return propose(a,demo)
 case 'discardRule':proposal=null;return render()
 case 'editRuleAI':proposal={...d.rules[y],agent:x,index:+y};return render()
 case 'prioritize':case 'removeRule':{
  const [rule]=d.rules.splice(+y,1)
  if(k==='prioritize')d.rules.unshift(rule)
  A.update(a,d);return persist()
 }
 case 'deleteTest':d.tests.splice(+y,1);A.update(a,d);return persist()
 case 'run':return run(a)
 case 'publish':
  if(!A.publish(a))return toast('전체 시험을 통과한 뒤 적용해 주세요.')
  return persist('agent/'+x,'새 상담부터 적용합니다.')
 case 'restore':return ask('이전 버전 복구','현재 교육 초안을 v'+y+' 내용으로 교체합니다. 운영 버전은 바뀌지 않습니다.','초안으로 복구','restoreNow:'+x+':'+y)
 case 'restoreNow':A.update(a,A.copy(A.pinned(a,+y)));return persist('exam/'+x)
 case 'dropDraft':return ask('교육 초안 삭제','미적용 변경 사항과 시험 결과를 삭제합니다.','초안 삭제','discardDraft:'+x)
 case 'discardDraft':delete a.draft;delete a.report;return persist('agent/'+x)
 case 'clone':{
  const draft=A.copy(d)
  draft.name=draft.name.slice(0,22)+' 복사본'
  draft.docs.forEach(doc=>{doc.id=M.uid();doc.visible=false;doc.original=false;doc.parts?.forEach(p=>p.scope='내부')})
  const item=A.start(draft)
  S().agents.push(item);group='내 크루'
  return persist('agent/'+item.id,'고객 기록과 연결 경로를 제외한 비공개 초안입니다.')
 }
 case 'deleteDoc':d.docs=d.docs.filter(t=>t.id!==y);A.update(a,d);return persist()
 case 'doc':return material(a,d.docs.find(t=>t.id===y))
 case 'offline':a.offline=!a.offline;return persist()
 case 'visitLink':{
  const url=location.href.split('#')[0]+'#visit/'+a.id
  return popup('크루 전용 주소',note('이 브라우저에서 저장된 운영 상태를 확인합니다. 다른 기기와의 연결은 지원하지 않습니다.')+
   '<textarea readonly aria-label="전용 주소">'+E(url)+'</textarea><a class="d-primary" target="_blank" rel="noopener noreferrer" href="'+E(url)+'">새 창에서 열기</a>')
 }
 case 'toggle':
  if(!V(a))return
  if(a.active&&pending(a).length)return popup('신규 상담 중지',info('미완료 '+pending(a).length+'건을 어떻게 처리할까요?')+primary('담당자에게 인계','pause:'+x+':owner')+secondary('진행 중인 대화 종료','pause:'+x+':end'))
  a.active=!a.active;return persist()
 case 'pause':
  a.active=false
  for(const item of pending(a)){
   if(y==='end')item.ended=true
   item.handler='직접 응대';item.mode=y==='end'?'대화 종료':'인계 요청';item.pending=true;item.why='직접 연결';item.trail.push(item.mode)
  }
  return persist()
 case 'beginAI':return begin(a,v)
 case 'agree':case 'takeRequest':
  if(!t||t.id!==v.record||t.ended||t.kind||t.handler==='직접 응대'&&k==='agree')return
  if(k==='agree'&&!['접수','승인 요청'].includes(t.last?.action))return
  t.kind=k==='agree'?'request':'human';t.pending=true;t.why=k==='agree'?'승인 대기':'직접 연결';t.mode=t.why
  t.trail.push('방문자 동의 · '+t.why);return persist()
 case 'handler':
  if(!r||r.ended)return
  r.handler=x;r.mode=x;r.trail.push(x);return persist()
 case 'endTalk':
  if(!t||t.ended)return
  t.ended=true;t.trail.push('대화 종료');return persist()
 case 'finishAI':
  if(!t||t.kind==='request'||t.closed)return
  done(t);return persist()
 case 'decision':
  if(!r||r.decision||r.closed||r.kind!=='request')return
  r.decision=x;r.mode=x;r.why=x==='승인'?'등록 필요':'통보 필요';r.trail.push(x);return persist()
 case 'register':
  if(!t||t.decision!=='승인'||t.booking||t.closed)return
  t.booking=M.uid();t.mode='등록 완료';t.why='통보 필요';t.trail.push('예약 등록 · '+t.booking);return persist()
 case 'notify':case 'failSend':
  if(!t||t.notified||!t.booking&&t.decision!=='반려')return
  t.failed=k==='failSend';t.notified=!t.failed;t.why=t.failed?'통보 실패':'';t.trail.push(t.why||'고객 통보 완료')
  if(t.notified){(t.turns??=[]).push({who:'담당자',text:t.booking?'요청하신 예약이 등록되었습니다.':'요청이 반려되었습니다.'});done(t)}
  else t.mode='통보 실패'
  return persist()
 }
}
return {draw,act,submit,heading,entry,visit,talk,caseView,begin,reset(){training=false;proposal=null;group='내 크루';filter='전체'}}
}
