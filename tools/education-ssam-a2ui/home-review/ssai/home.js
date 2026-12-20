'use strict'
function SSAIHome({state,go,save,render,route,show,close,toast,E,B,icon,buddy,desk,permission,apps,$,option}){
 const D=Discovery,M=Switchboard,R=D.recipes
 const hub=()=>state().hub??={tickets:[],recent:[],pinned:[],contacts:[]}
 const entries=()=>D.index(state()),entry=id=>entries().find(x=>x.id===id)
 const ticket=id=>hub().tickets.find(t=>t.id===id)
 const glyphs={
  spark:'M10 3q1 8 8 9-7 1-8 9-1-8-8-9 7-1 8-9ZM19 2v6m-3-3h6m-3 11v5m-2.5-2.5h5',
  dial:'M5 4h.1M12 4h.1M19 4h.1M5 10h.1M12 10h.1M19 10h.1M5 16h.1M12 16h.1M19 16h.1M12 22h.1',
  car:'M3 12l2.7-7H18l3 7v7H3zM3 12h18M7 15h1m8 0h1M6 19v2m12-2v2',
  seat:'M4 4h16v6H4zM6 10v11m12-11v11M3 14h18M7 7h10',
  office:'M3 9l9-6 9 6H3zm3 3v6m6-6v6m6-6v6M3 21h18',
  heart:'M12 21S1 14 2 8a5.5 5.5 0 0 1 10-2 5.5 5.5 0 0 1 10 2c1 6-10 13-10 13Z',
  arrow:'M5 12h14m-6-6 6 6-6 6',check:'M4 12l5 5L20 6',
  stack:'M3 7l9-5 9 5-9 5-9-5zm0 5 9 5 9-5m-18 5 9 5 9-5'
 }
 const I=k=>glyphs[k]?'<svg class="x-'+k+'" aria-hidden="true" viewBox="0 0 24 24"><path d="'+glyphs[k]+'"/></svg>':icon(k)
 const b=(t,a,c='',label)=>B(t,'h:'+a,c,label)
 const to=(t,p,c='',label)=>B(t,'go:'+p,c,label)
 const main=(t,a)=>b(t,a,'x-primary')
 const alt=(t,a)=>b(t,a,'x-secondary')
 const small=t=>'<p class="x-note">'+E(t)+'</p>'
 const badge=(t,c='')=>'<span class="x-tag '+c+'">'+E(t)+'</span>'
 const line=(title,desc,action,ic,tail=I('next'))=>b('<span class="x-glyph">'+I(ic)+'</span><span class="x-text"><b>'+E(title)+'</b><small>'+E(desc)+'</small></span>'+tail,action,'x-line')
 const section=(name,right='')=>'<div class="x-section"><h2>'+E(name)+'</h2>'+right+'</div>'
 const block=html=>'<div class="x-block">'+html+'</div>'
 const shell=html=>'<div class="explore">'+html+'</div>'
 const group=items=>'<div class="x-pair">'+items.join('')+'</div>'
 const page=(name,html,back='home',right='')=>shell('<header>'+to(I('back'),back,'x-icon','돌아가기')+'<h1>'+E(name)+'</h1>'+(right||to(I('home'),'home','x-icon','홈으로'))+'</header><div class="x-body">'+html+'</div>')
 const form=(id,html,title,ref='')=>'<form id="x-'+id+'" data-ref="'+E(ref)+'">'+html+'<p class="x-error" role="alert"></p><button class="x-primary">'+E(title)+'</button></form>'
 const field=(label,name,value='',ph='',type='text',required=true)=>'<label class="x-field">'+E(label)+'<input name="'+name+'" type="'+type+'" '+(type==='number'?'min="0" max="9999999"':'maxlength="100"')+' value="'+E(value)+'" placeholder="'+E(ph)+'" '+(required?'required':'')+'></label>'
 const select=(label,name,opts,value)=>'<label class="x-field">'+label+'<select name="'+name+'">'+opts.map(s=>option(s,s,value)).join('')+'</select></label>'
 const check=(label,name,value,yes)=>'<label class="x-check"><input name="'+name+'" type="checkbox" value="'+E(value)+'" '+(yes?'checked':'')+'>'+E(label)+'</label>'
 const label={all:'전체',ai:'AI 상담사',ars:'보이는 ARS',phone:'전화·연락처',jobs:'할 일',saved:'즐겨찾기'}
 const minute=n=>new Date(n).toLocaleString('ko-KR',{month:'numeric',day:'numeric',hour:'2-digit',minute:'2-digit',timeZone:'Asia/Seoul'})
 const mapping={0:'table',2:'work',12:'table',14:'call'}
 let q='',category='all',plan=null,returnTo='home',jobFilter='전체',mic=null
 function reset(){slide=0;q='';category='all';plan=null;returnTo='home';jobFilter='전체';silence()}
 function silence(){mic?.abort();mic=null}
 function storePage(path,msg){
  if(save()){go(path||route());if(msg)toast(msg)}
 }
 function searchBar(value=''){
  return '<form id="find" class="x-search"><label>'+I('search')+'<input type="search" aria-label="통합 검색" name="q" autocomplete="off" placeholder="무엇이든 물어보세요" maxlength="300" value="'+E(value)+'"></label>'+B(I('camera'),'photo','x-icon','사진으로 질문')+b(I('mic'),'voice','x-icon','음성 입력')+'<button aria-label="찾기" class="x-send">'+I('arrow')+'</button></form>'
 }
 function art(key){
  const vectors={
   work:'<g transform="rotate(-9 48 44)"><rect x="12" y="14" width="67" height="54" rx="11" fill="#5e59b8"/><rect x="28" y="8" width="60" height="58" rx="10" fill="white"/><rect x="38" y="20" width="32" height="5" rx="2.5" fill="#7672d2"/><path d="M40 34h34M40 43h20" stroke="#cbc9ef" stroke-width="4" stroke-linecap="round"/></g><circle cx="72" cy="49" r="15" stroke="#302d71" stroke-width="6" fill="#bcf4e1" fill-opacity=".65"/><path d="m83 60 11 12" stroke="#302d71" stroke-width="7" stroke-linecap="round"/>',
   taxi:'<ellipse cx="53" cy="63" rx="44" ry="6" fill="#ebbb67"/><path d="m23 42 10-20q2-4 8-4h28q5 0 7 4l11 20" fill="#e49627"/><path d="m29 38 9-15h29l10 15" fill="#fefcf4"/><path d="M52 23v15" stroke="#edaa35" stroke-width="4"/><rect x="7" y="37" width="91" height="24" rx="10" fill="#ffbc39"/><rect x="43" y="10" width="19" height="9" rx="3" fill="#443423"/><path d="M10 47h10m61 0h13" stroke="#fff" stroke-width="6"/><circle cx="27" cy="58" r="10" fill="#43362e"/><circle cx="77" cy="58" r="10" fill="#43362e"/><path d="M25 58h4m46 0h4" stroke="white" stroke-width="5" stroke-linecap="round"/>',
   meal:'<path d="M22 23h61l7 46H14z" fill="#f38d59"/><path d="M77 23h6l7 46H75z" fill="#c75c46"/><path d="M35 27C35 0 66 0 66 27" fill="none" stroke="#863e2b" stroke-width="5" stroke-linecap="round"/><circle cx="48" cy="46" r="15" fill="#fff4e2"/><path d="M40 46q8 13 16 0" fill="none" stroke="#c75c46" stroke-width="3.5" stroke-linecap="round"/>',
   table:'<ellipse cx="50" cy="61" rx="44" ry="9" fill="#96d7c1"/><path d="M14 36h73Q80 68 51 68T14 36" fill="#12725e"/><ellipse cx="50" cy="36" rx="37" ry="12" fill="white"/><ellipse cx="50" cy="38" rx="27" ry="8" fill="#ffc465"/><path d="M30 39q4-9 9-3t10 0q4-7 9 0t11 0" stroke="#fff8d3" stroke-width="3" fill="none"/><path d="M52 33 87 4m-25 29 34-21" stroke="#57422b" stroke-width="4" stroke-linecap="round"/>'
  }
  return '<svg class="x-art" aria-hidden="true" viewBox="0 0 106 80">'+vectors[key]+'</svg>'
 }
 function taskCard(k){
  const r=R[k]
  return b('<b>'+r.name+'</b><small>'+r.hint+'</small>'+art(k),'example:'+k,'x-demo '+k)
 }
 function directoryRow(e){
  const sub=e.local?'내 연락처':e.sample?'체험':e.type==='phone'?'공식 안내':'이 기기'
  return line(e.name,[label[e.type],e.phone||e.detail].join(' · '),'open:'+e.id,e.icon,badge(e.offline?'오프라인':sub)+I('next'))
 }
 function groups(){
  const p=hub()
  const list=[...new Set([...p.pinned,...p.recent])].map(entry).filter(Boolean)
  return list.length?section('즐겨찾기와 최근 연결',b('모두 보기','browse:saved','x-link'))+block(list.slice(0,3).map(directoryRow).join('')):''
 }
 const topics=[
  ['추천',''],['주변','주변'],['맛집','맛집'],['쇼핑','쇼핑'],['교통','교통'],['여행','여행'],['구직','구직'],['부동산','부동산'],['의료','의료'],['금융','금융'],['교육','교육'],['생활','생활'],['공공기관','공공기관']
 ]
 const banners=[
  ['찾기부터 비교, 전화까지','오전 3시간 일자리,\n여섯 곳을 비교해 드려요','일자리 찾아보기','example:work','work'],
  ['AI 전화 대행','전화하기 어려울 때\n대신 물어볼게요','전화 문의 준비','example:call','call'],
  ['주문과 예약','금요일 저녁 단체석,\n자리부터 알아볼게요','예약 조건 확인','example:table','table'],
  ['계속 확인','조건에 맞는 공고를\n놓치지 마세요','관심 조건 설정','monitor','watch'],
  ['AI 상담사','내게 필요한 상담사를\n찾아보세요','상담사 둘러보기','browse:ai','ai'],
  ['나의 ARS','걸려 오는 전화도\nAI가 대신 받아요','수신 방식 설정','go:ars','ars'],
  ['나의 AI 상담','나를 대신할 상담사를\n직접 가르쳐 보세요','상담사 만들기','go:edit/new','create']
 ]
 let slide=0,swipe=null
 document.addEventListener('touchstart',ev=>{swipe=ev.target.closest('#x-hero')?ev.touches[0]:null},{passive:true})
 document.addEventListener('touchend',ev=>{if(!swipe)return;const end=ev.changedTouches[0],dx=end.clientX-swipe.clientX,dy=end.clientY-swipe.clientY;swipe=null;if(Math.abs(dx)>50&&Math.abs(dx)>Math.abs(dy))act('slide',dx<0?'1':'-1')},{passive:true})
 function hero(){
  const [tag,title,action,dest,kind]=banners[slide]
  const picture=kind==='work'||kind==='table'?art(kind):'<span class="x-orbit">'+(kind==='ai'||kind==='create'?buddy:I(({watch:'bell',call:'phone',ars:'dial'})[kind]))+'</span>'
  return '<div class="x-banner '+kind+'">'+b('<small>'+tag+'</small><strong>'+title+'</strong><span>'+action+I('arrow')+'</span>'+picture,dest,'x-cover')+
   '<div class="x-pager">'+b(I('back'),'slide:-1','','이전 활용 사례')+'<span>'+(slide+1)+' / '+banners.length+'</span>'+b(I('next'),'slide:1','','다음 활용 사례')+'</div></div>'
 }
 function home(){
  const h=hub(),recent=h.tickets.filter(t=>!t.stopped&&!t.watch).slice(0,2),watched=h.tickets.filter(t=>t.watch)
  const review=state().records.filter(r=>r.pending),approvals=h.tickets.filter(t=>t.status==='승인 대기')
  const attention=approvals.length+review.length+state().jobs.filter(j=>j.state==='승인 대기').length
  const top='<div class="x-top">'+to(buddy+'SSAI','home','x-logo')+badge('체험판')+'<span></span>'+to('전체 업무','tasks','x-short')+
   to(I('bell')+(attention?'<i></i>':''),'notifications','x-icon','알림')+to(I('menu'),'settings','x-icon','설정')+'</div>'
  const intro='<div class="x-intro">'+searchBar()+'</div><div class="x-tabs topics">'+topics.map(([name],i)=>b(name,'topic:'+i,i?'':'on')).join('')+'</div>'+
   '<section id="x-hero" aria-label="SSAI 활용 사례" aria-live="polite">'+hero()+'</section>'
  const quick='<div class="x-quick">'+[['dial','phone','전화'],['browse:phone','office','연락처'],['browse:ai','spark','AI 상담사'],['browse:ars','dial','ARS'],['go:jobs','stack','맡긴 일']].map(([a,i,t])=>b('<span>'+I(i)+'</span>'+t,a)).join('')+'</div>'
  const tasks=section('자주 찾는 서비스',to('전체 업무 '+I('next'),'tasks','x-link'))+
   '<div class="x-cards">'+['work','taxi','meal','table'].map(taskCard).join('')+'</div>'+
   line('대신 전화로 알아보기','연락할 곳과 궁금한 내용을 알려주세요.','example:call','phone')
  const people=section('AI 상담사 둘러보기',b('전체 보기','browse:ai','x-link'))+block(entries().filter(x=>x.type==='ai').slice(0,3).map(directoryRow).join('')||small('현재 공개된 상담사가 없습니다.'))+
   section('주변 업체와 기관',b('지역 선택','area','x-link'))+
   block(nearby().slice(0,3).map(directoryRow).join('')+line((h.area||'강서구')+' 지도에서 찾기','식당 · 병원 · 생활 서비스','topic:1','search'))
  const follow=section('계속 확인하는 일',b('조건 추가','monitor','x-link'))+
   block(watched.length?watched.slice(0,3).map(ticketRow).join(''):line('새로운 공고 확인하기','원하는 지역, 시간, 시급을 정해보세요.','monitor','bell'))
  const shortcuts=section('나를 대신하는 AI')+block(line('나의 ARS 만들기','걸려 오는 연락을 용건에 따라 연결해요.','go:ars','dial')+
   line('내 AI 상담사 가르치기','담당할 일을 정하고 상담을 연습해요.','go:consult','spark'))
  const ongoing=section('나의 현황',b('최근 연결 · 즐겨찾기','browse:saved','x-link'))+
   block((attention?line('확인할 요청 '+attention+'건','맡긴 일과 받은 상담을 확인하세요.','go:notifications','bell'):'')+
    (recent.length?recent.map(ticketRow).join(''):line('택시가 필요할 땐 이렇게 말해보세요','“마곡역에서 김포공항까지 택시 잡아줘”','example:taxi','spark')))
  return shell(top+intro+quick+'<div class="x-body">'+ongoing+
   '<div class="x-columns"><div>'+tasks+'</div><div>'+people+'</div></div>'+groups()+follow+shortcuts+
   small('비교와 업무 대행은 체험용입니다. 실제 앱 설치, 발신, 주문, 예약은 진행되지 않습니다.')+'</div>')
 }
 function nearby(){return entries().filter(e=>e.type==='phone'&&(!hub().area||D.score(e.name+' '+e.detail+' '+e.keywords,hub().area)))}

 function matches(){
  const data=entries()
  const matches=data.map(e=>[e,D.score([e.name,e.detail,e.phone,e.keywords,label[e.type],['ai-stock','ai-cover'].includes(e.id)?'금융':'',e.id==='ai-gang'?'식당 맛집 회식':''].join(' '),q)]).filter(([,s])=>s).sort((a,b)=>b[1]-a[1]).map(([e])=>e)
  const old=TASKS.map((t,i)=>[t,i]).filter(([t])=>D.score(t.join(' '),q)||q==='공공기관'&&t[0]==='법률·행정'||q==='금융'&&i===10)
  const suggested=Object.keys(R).filter(k=>k!=='general'&&(!q||R[k].match.test(q)||D.score(R[k].name,q)||q==='교통'&&k==='taxi'||q==='맛집'&&k==='meal'))
  const seen=[...new Set([...hub().pinned,...hub().recent])].map(id=>matches.find(e=>e.id===id)).filter(Boolean)
  const list=category==='saved'?seen:category==='all'?matches:matches.filter(e=>e.type===category)
  const tabs='<div class="x-tabs">'+Object.keys(label).map(k=>b(label[k],'tab:'+k,k===category?'on':'')).join('')+'</div>'
  const isPhone=/^\+?[\d ()-]{3,23}$/.test(q)
  const exact=matches.find(e=>M.normalize(q).includes(M.normalize(e.name))||e.phone&&M.normalize(e.phone)===M.normalize(q))
  const reason=exact?exact.name+'의 '+label[exact.type]+' 정보를 찾았어요.':list.length?'관련된 연락처와 상담 창구를 모았어요.':
   (old.length||suggested.length)?'관련 업무를 찾았어요. 원하는 항목에서 조건을 확인하세요.':'이 기기에서 일치하는 항목을 찾지 못했어요.'
  const help=q?line('“'+q+'”',R[D.pathFor(q)].hint||'요청 내용과 필요한 조건을 정리해요.','ask','spark',I('arrow')):''
  const calls=category==='phone'||isPhone?group([alt('전화번호 입력','dial'),alt('연락처 추가','contact')]):''
  const actions=category==='jobs'||category==='all'?suggested.map(k=>line(R[k].name,R[k].hint,'example:'+k,R[k].icon)).join('')+
    old.map(([t,i])=>line(t[2],t[0],'task:'+i,t[1])).join(''):''
  return page('찾기와 연결',searchBar(q)+tabs+(q?'<p class="x-match">'+I('spark')+E(reason)+'</p>':'')+calls+(isPhone?line(q,'전화 앱에서 번호 확인','dial','phone'):'')+
   (list.length?section(category==='saved'?'즐겨찾기와 최근 연결':'연결할 곳 '+list.length+'개')+block(list.map(directoryRow).join('')):'')+
   (!q&&!list.length&&!actions?block('<b>'+(category==='saved'?'저장하거나 열어본 항목이 없습니다.':'일치하는 항목이 없습니다.')+'</b>'+small('검색어를 바꾸거나 원하는 일을 직접 적어 주세요.')):'')+
   (q?section('이어서 할 일')+block(help):'')+
   (actions?section('관련 업무')+block(actions):'')+
   (q?small('다른 곳도 찾으시나요? 아래 링크를 누르면 검색어가 해당 서비스에 전달됩니다.')+
    group([external('네이버 검색','https://search.naver.com/search.naver?query='+encodeURIComponent(q)),external('지도에서 찾기','https://map.naver.com/p/search/'+encodeURIComponent(q))]):'')+
   small('공식 연락처와 이 브라우저에 저장된 연락처, 체험용 공개 AI·ARS를 검색합니다.'))
 }
 const external=(name,url)=>'<a class="x-secondary" target="_blank" rel="noopener noreferrer" href="'+E(url)+'">'+E(name)+'</a>'
 function detail(e){
  if(!e)return page('연결 정보',small('지금은 연결할 수 없습니다. 공개 상태를 확인해 주세요.'),'discover')
  const pinned=hub().pinned.includes(e.id),isAI=e.type==='ai',isArs=e.type==='ars'
  const target=e.id.slice(e.id.indexOf('-')+1)
  const l=isArs&&state().lines.find(x=>x.id===target)
  const summary=block(badge(label[e.type])+'<h2>'+E(e.name)+'</h2>'+small(e.detail)+
    (e.phone?'<strong class="x-number">'+E(e.phone)+'</strong>':'')+
    (e.sample?small('체험용 예시입니다. 실제 외부 연결은 이루어지지 않습니다.'):'')+
    (isAI?small(e.offline?'현재 오프라인 · 회신 요청 가능':'AI 응대 · 대화를 시작할 때 전달할 내용을 직접 선택합니다.'):'')+
    (l?small(l.items.filter(m=>M.enabled(state(),m.to)).map(m=>m.key+'번 '+m.title).join(' · ')):'')+
    (isAI?main('AI 상담 시작','connect:'+e.id):isArs?main('보이는 ARS 열기','connect:'+e.id):alt('전화 앱에서 확인','dial:'+e.id))+
    (isAI?alt('문의 내용을 정리해 전달하기','handoff:'+e.id):alt('대신 문의하기','call:'+e.id))+
    (e.url?external('공식 안내 보기',e.url):'')+(e.local?alt('연락처 삭제','remove:'+e.id):''))
  return page('연결 정보',summary,'discover',b(I('heart')+(pinned?' 저장됨':' 저장'),'pin:'+e.id,'x-link'+(pinned?' is-saved':'')))
 }
 function dial(e){
  const number=e?e.phone:(/^\+?[\d ()-]+$/.test(q)?q:'')
  show('전화번호 입력',form('dial',field('전화번호','number',number,'번호 입력','tel')+small('번호를 확인한 뒤 전화 앱을 열 수 있습니다. 직접 통화할 때만 선택하세요.'),'번호 확인'))
 }
 function registration(){
  show('연락처 추가',form('contact',field('이름 또는 업체명','name')+field('전화번호','number','','','tel')+small('이 브라우저에서만 검색할 수 있습니다.'),'내 연락처에 저장'))
 }
 function handoff(e){
  show('상담 전 확인',form('handoff','<b>'+E(e.name)+'</b>'+small('아래에 작성한 용건만 상담사에게 전달합니다. 개인 대화와 계정 정보는 포함하지 않습니다.')+
   '<label class="x-field">전달할 용건<textarea required maxlength="500" name="intent">'+E(q)+'</textarea></label>','동의하고 상담 시작',e.id))
 }

 function ask(key,request,opts={}){
  const r=R[key]||R.general
  const text=request||r.prompt
  plan={key,text,...D.defaults(key,text),sources:[...r.sources],...opts}
  returnTo=route()==='prepare'?'home':route()
  go('prepare')
 }
 function prepare(){
  if(!plan)return page('요청 확인',small('요청을 다시 입력해 주세요.')+searchBar())
  const t=plan,r=R[t.key],work=t.key==='work',general=t.key==='general',call=t.key==='call'
  const app=r.app!=null&&permission(r.app)!=='차단'
  return page(r.name,badge('체험용 요청')+section('요청 내용')+form('prepare',
   '<label class="x-field"><textarea name="text" maxlength="500" aria-label="요청 내용" required>'+E(t.text)+'</textarea></label>'+
   (t.question?small(t.question):'')+
   section('확인할 조건')+group([field(r.field,'first',t.first,'', 'text',!general),field(r.label,'second',t.second,'',work||t.key==='table'?'number':'text',!general)])+
   (work?group([select('근무 시간대','period',['전체','오전','오후'],t.period),field('근무 시간 수','duration',t.duration,'제한 없음','number',false)])+
     check('홈을 열 때 같은 조건으로 다시 확인','watch','on',t.watch):'')+
   (general||call?'':'<details class="x-detail"><summary>비교할 출처 선택 · '+r.sources.length+'곳</summary>'+r.sources.map(s=>check(s,'sources',s,t.sources.includes(s))).join('')+'</details>')+
   (app?check('필요하면 '+apps[r.app][0]+' 사용 허용 · 이번 체험만','useApp','on',false):'')+
   small(general?'요청 내용을 이 기기에 보관합니다. 필요한 자료를 더하거나 기존 SSAI 대화로 가져갈 수 있습니다.':
    call?'전화할 내용을 먼저 정리합니다. 실제 통화는 시작되지 않습니다.':'결과는 예시 데이터로 계산합니다. 실제 가격·재고·채용 정보를 조회하지 않습니다.'),
   general?'요청 저장':call?'통화 내용 준비':'조건에 맞춰 비교하기'),returnTo)
 }
 const ticketRow=t=>line(t.text,(t.watch?'계속 확인 · ':'')+t.status+' · '+minute(t.updated),'go:request/'+t.id,R[t.key].icon,I('next'))
 function history(only){
  const rows=hub().tickets.filter(t=>only?t.status==='승인 대기':
    jobFilter==='전체'||(jobFilter==='계속 확인'?t.watch:t.status===jobFilter))
  return (!only?'<div class="x-tabs">'+['전체','계속 확인','승인 대기','체험 완료','중단'].map(s=>b(s,'filter:'+s,s===jobFilter?'on':'')).join('')+'</div>':'')+
   (rows.length?block(rows.map(ticketRow).join('')):small(only?'승인을 기다리는 요청이 없습니다.':'표시할 요청이 없습니다.'))
 }
 function inbox(only,legacy){
  return page(only?'알림과 승인':'맡긴 일',history(only)+legacy+main('새 요청 입력','new'))
 }
 function refresh(t){
  const {rows,removed,closed}=D.results(t)
  const names=rows.map(x=>x.name)
  const extra=t.matches?names.filter(n=>!t.matches.includes(n)):[]
  t.matches=names;t.checked=Date.now()
  if(extra.length)t.fresh=extra
  t.summary=rows.length+'건 일치 · 중복 '+removed+'건 통합 · 마감 '+closed+'건 제외'
 }
 function revisit(){
  const watching=hub().tickets.filter(t=>t.watch&&!t.stopped)
  if(!watching.length)return
  for(const t of watching)refresh(t)
  save()
 }
 function request(t){
  if(!t)return page('요청 상세',small('요청을 찾을 수 없습니다.'),'jobs')
  const r=R[t.key],work=t.key==='work',general=t.key==='general',call=t.key==='call'
  const mode=t.status==='승인 대기',live=!t.stopped&&t.status!=='체험 완료'&&!mode
  const {rows}=D.results(t)
  const best=rows[0],top=best&&(t.sort==='other'?(work?'가장 가까운 곳':'가장 빠른 곳'):work?'최고 시급':'최저 금액')
  const other=work?'가까운 순':'빠른 순'
  const cost=work?'시급 높은 순':'낮은 금액순'
  const info=block(badge(t.status)+'<h2>'+E(t.text)+'</h2>'+
   small([t.first,t.second+(work?'원 이상':t.key==='table'?'명':''),work?t.period:'',t.duration?t.duration+'시간':''].filter(Boolean).join(' · '))+
   (t.useApp?small('이번 체험에 허용한 앱 · '+t.useApp):'')+
   (live?b('요청 조건 수정','revise:'+t.id,'x-link'):''))
  const results=general?section('요청에 필요한 정보')+block(small(t.question||'대상, 기간, 예산 등 필요한 조건을 덧붙이세요.')+
   alt('요청 복사','copy:'+t.id)+to('개인 SSAI 대화 열기','chat','x-secondary')+small('대화창에 복사한 내용을 붙여 넣으세요. 자동으로 전송되지 않습니다.')):
   call?section('통화할 내용')+block('<p>'+E('안녕하세요. '+t.first+'에 문의드립니다. '+t.second+' 확인 부탁드립니다.')+'</p>'+small('체험용 통화 대본입니다.')+(t.phone?alt('전화 앱에서 확인','number:'+t.id):'')+
    (live?main('전화 문의 검토','choose:'+t.id+':call'):'') ):
   section('비교 결과 '+rows.length+'건',badge('가상 데이터'))+
   small(t.sources.join(' · '))+(work?small(t.summary):'')+
   (best?'<p class="x-match">'+I('spark')+E(top+' · '+best.name+' · '+D.money(best.price))+'</p>':'')+
   (rows.length>1&&t.key!=='table'?'<div class="x-tabs">'+[cost,other].map((s,i)=>b(s,'sort:'+t.id+':'+i,(t.sort==='other')===!!i?'on':'')).join('')+'</div>':'')+
   (rows.length?'<div class="x-grid">'+rows.map((x,i)=>block('<strong>'+E(x.name)+'</strong>'+small(x.desc)+
    '<strong class="x-price">'+(work?'시급 ':t.key==='table'?'1인 ':t.key==='taxi'?'예상 ':'합계 ')+D.money(x.price)+'</strong>'+
    small('예시 출처 · '+x.from.join(' / '))+
    (live?alt(r.action+' 검토','choose:'+t.id+':'+i):''))).join('')+'</div>':block(small('일치하는 예시가 없습니다. 지역이나 시간, 선택한 출처를 바꿔 보세요.')))+
   (work&&live?section('계속 확인')+block(small(t.watch?'홈을 열 때 이 기기의 예시 공고를 다시 확인합니다. 앱이 닫힌 동안에는 실행되지 않습니다.':'현재 조건을 저장하면 홈을 열 때마다 비교할 수 있습니다.')+
     (t.checked?small('최근 확인 '+minute(t.checked)+(t.fresh?.length?' · 새 공고 '+t.fresh.join(', '):'')):'')+alt(t.watch?'계속 확인 해제':'이 조건 계속 확인','watch:'+t.id)):'')
  const decision=t.choice?section('선택한 요청')+block('<b>'+E(t.choice)+'</b>'+small('실제 발신, 배차, 결제, 예약은 진행되지 않습니다.')+
   (mode?group([alt('선택 취소','undo:'+t.id),main('승인 체험','approve:'+t.id)]):small('체험이 끝났습니다. 실제 서비스에 접수된 내역은 없습니다.'))):''
  return page(r.name,info+decision+results+section('처리 기록')+
    block(t.log.map(s=>small(s)).join(''))+
    (live?alt('요청 중단','stop:'+t.id):!mode?alt('같은 조건으로 새 요청','repeat:'+t.id):'')+
    b('기록 삭제','drop:'+t.id,'x-link x-red'),'jobs')
 }
 function error(f,message){
  const target=f.querySelector?.('.x-error')
  if(target){target.textContent=message;target.scrollIntoView({block:'nearest'})}
  else toast(message)
 }
 function search(value){
  q=value.trim();category='all'
  const key=D.pathFor(q)
  if(key!=='general'&&key!=='call'&&/(줘|주세요|찾아|알아봐|비교|잡아|주문해|예약해|호출해|구해)/.test(q)){
   const opts=key==='work'?{watch:/계속|매일|새로/.test(q)}:{}
   return ask(key,q,opts)
  }
  go('discover')
 }
 function submit(f,data,val){
  const id=f.dataset.ref,h=hub(),number=val('number').replace(/[\s()-]/g,'')
  if(['x-dial','x-contact'].includes(f.id)&&!/^\+?\d{3,15}$/.test(number))return error(f,'전화번호를 확인하세요.')
  switch(f.id){
   case 'find':return search(val('q'))
   case 'x-area':h.area=val('area');return storePage('home')
   case 'x-dial':return show('전화번호 확인','<b class="x-number">'+E(number)+'</b>'+small('전화 앱에서 통화를 진행할 수 있습니다.')+'<a class="x-primary" href="tel:'+E(number)+'">전화 앱 열기</a>')
   case 'x-contact':{
    if(!val('name'))return error(f,'이름을 입력하세요.')
    const e={id:'local-'+M.uid(),name:val('name'),phone:number}
    h.contacts.push(e);category='phone';q=''
    return storePage('place/'+e.id)
   }
   case 'x-handoff':{
    const e=entry(id)
    if(!e||e.offline||!val('intent'))return error(f,'상담 가능 상태와 용건을 확인하세요.')
    return desk.startVisitor(id.slice(3),val('intent'))
   }
   case 'x-prepare':{
    if(!plan)return
    const {key}=plan,r=R[key]
    const sources=['general','call'].includes(key)?r.sources:data.getAll('sources').filter(v=>r.sources.includes(v))
    if(!sources.length){const details=f.querySelector?.('details');if(details)details.open=true;return error(f,'비교할 출처를 한 곳 이상 선택하세요.')}
    if(!val('text')||key!=='general'&&(!val('first')||!val('second')))return error(f,'요청과 조건을 확인하세요.')
    if(key==='table'&&+val('second')<1||val('duration')&&(+val('duration')<1||+val('duration')>24))return error(f,'인원과 시간 수를 확인하세요.')
    const orig=ticket(plan.id)
    if(orig&&(orig.stopped||orig.choice))return error(f,'처리된 요청입니다. 맡긴 일에서 새 요청을 시작하세요.')
    const now=Date.now()
    const t={id:orig?.id||M.uid(),updated:now,key,text:val('text'),first:val('first'),second:val('second'),period:val('period'),duration:val('duration'),
     watch:key==='work'&&data.has('watch'),sources,phone:plan.phone||'',question:plan.question||'',log:orig?.log?.slice(0,49)||[],
     useApp:data.has('useApp')&&r.app!=null&&permission(r.app)!=='차단'?apps[r.app][0]:'',
     status:key==='general'?'요청 저장':key==='call'?'문의 준비':'비교 완료'}
    if(!['general','call'].includes(key))refresh(t)
    t.log.unshift(minute(now)+' · '+(orig?'조건 변경 · ':'')+t.status+(t.summary?' · '+t.summary:''))
    h.tickets=[t,...h.tickets.filter(x=>x.id!==t.id)];plan={...t}
    return storePage('request/'+t.id)
   }
  }
 }
 function touch(t,msg){
  t.updated=Date.now();t.log.unshift(minute(t.updated)+' · '+msg);storePage()
 }
 function voice(){
  const API=window.SpeechRecognition||window.webkitSpeechRecognition
  if(!API)return show('음성 입력',small('이 브라우저에서는 음성 인식을 지원하지 않습니다. 검색창에 직접 입력해 주세요.'))
  silence();close()
  const rec=mic=new API()
  rec.lang='ko-KR'
  rec.onresult=e=>{if(rec!==mic)return;const el=$('find')?.elements.q;if(el){el.value=e.results[0][0].transcript;el.focus()}}
  rec.onerror=()=>{if(rec===mic)toast('음성 입력을 사용할 수 없습니다.')}
  rec.onend=()=>{if(rec===mic)mic=null}
  rec.start();toast('듣고 있습니다. 입력 후 검색 버튼을 눌러 주세요.')
 }
 function act(k,x,y){
  const h=hub(),e=entry(x),t=ticket(x)
  switch(k){
   case 'go':return go(x)
   case 'slide':{
    slide=(slide+Number(x)+banners.length)%banners.length
    if($('x-hero'))$('x-hero').innerHTML=hero()
    return
   }
   case 'topic':if(+x===0){slide=0;return render()}return search(+x===1?h.area||'강서구':topics[x][1])
   case 'area':return show('주변 지역 설정',form('area',field('시·구 또는 동','area',h.area||'강서구')+small('현재 위치를 자동으로 수집하지 않습니다.'),'저장'))
   case 'voice':return show('음성 입력',small('브라우저의 음성 인식 서비스를 이용합니다. 음성이 외부에서 처리될 수 있습니다.')+main('음성 입력 시작','listen'))
   case 'listen':return voice()
   case 'browse':q='';category=x;return go('discover')
   case 'tab':category=x;return render()
   case 'new':go('home');return setTimeout(()=>$('find')?.elements?.q?.focus(),60)
   case 'open':
    if(!e)return toast('목록을 새로 확인해 주세요.')
    h.recent=[x,...h.recent.filter(k=>k!==x)].slice(0,16)
    return storePage('place/'+x)
   case 'pin':h.pinned=h.pinned.includes(x)?h.pinned.filter(k=>k!==x):[x,...h.pinned];return storePage()
   case 'dial':return dial(e|| (route()==='home'?{phone:''}:undefined))
   case 'number':return dial(t)
   case 'contact':return registration()
   case 'remove':return show('연락처 삭제',small('이 기기에 저장한 연락처를 지웁니다.')+main('삭제','delete:'+x))
   case 'delete':
    h.contacts=h.contacts.filter(o=>o.id!==x);h.recent=h.recent.filter(i=>i!==x);h.pinned=h.pinned.filter(i=>i!==x)
    return storePage('discover')
   case 'connect':
    if(!e)return toast('현재 연결할 수 없습니다.')
    return e.type==='ai'?desk.startVisitor(x.slice(3)):desk.openMenu(x.slice(4))
   case 'handoff':return handoff(e)
   case 'ask':{
    const target=entries().find(e=>e.phone&&(M.normalize(q).includes(M.normalize(e.name))||e.id==='gangseo'&&q.includes('강서구청')))
    if(target)return ask('call',q,{first:target.name,phone:target.phone})
    return ask(D.pathFor(q),q)
   }
   case 'example':return ask(x,route()==='discover'&&q&&D.pathFor(q)===x?q:R[x].prompt)
   case 'monitor':return ask('work',R.work.prompt,{watch:true})
   case 'call':return ask('call',e.name+'에 연락해 주세요.',{first:e.name,second:q===e.name?'':q,phone:e.phone})
   case 'task':return task(+x)
   case 'filter':jobFilter=x;return render()
   case 'revise':case 'repeat':return ask(t.key,t.text,{...t,id:k==='repeat'?null:t.id})
   case 'watch':t.watch=!t.watch;refresh(t);return touch(t,t.watch?'계속 확인 시작':'계속 확인 해제')
   case 'sort':t.sort=y==='1'?'other':'price';return storePage()
   case 'choose':{
    if(!t||t.choice||t.stopped)return
    const selected=D.results(t).rows[+y]
    t.choice=selected?selected.name+' · '+D.money(selected.price)+' · '+R[t.key].action:t.first+' · '+t.second
    t.status='승인 대기';return touch(t,t.status+' · '+t.choice)
   }
   case 'undo':delete t.choice;t.status=t.key==='call'?'문의 준비':'비교 완료';return touch(t,'요청 선택 취소')
   case 'approve':
    if(!t||t.status!=='승인 대기')return
    t.watch=false;t.status='체험 완료';return touch(t,'승인 체험 완료 · 미발신 / 미결제')
   case 'stop':t.watch=false;t.stopped=true;t.status='중단';return touch(t,'요청 중단')
   case 'drop':return show('기록 삭제',small('이 요청과 처리 내역을 지웁니다.')+main('삭제','erase:'+x))
   case 'erase':h.tickets=h.tickets.filter(o=>o.id!==x);return storePage('jobs')
   case 'copy':{
    const text=[t.text,t.first,t.second].filter(Boolean).join('\n')
    const fallback=()=>show('요청 내용','<textarea class="x-copy" readonly>'+E(text)+'</textarea>')
    if(!navigator.clipboard)return fallback()
    return navigator.clipboard.writeText(text).then(()=>toast('요청을 복사했습니다.'),fallback)
   }
  }
 }
 function task(i){
  const t=TASKS[i]
  if(t)ask(mapping[i]||'general',t[3],{question:t[4]})
 }
 function draw(r,id){
  silence()
  switch(r){
   case 'home':return home()
   case 'discover':return matches()
   case 'place':return detail(entry(id))
   case 'prepare':return prepare()
   case 'request':return request(ticket(id))
  }
 }
 return {draw,act,submit,task,inbox,reset,revisit,home}
}
