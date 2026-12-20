'use strict'
function SSAIHome({state,go,save,render,route,show,close,toast,E,B,icon,buddy,desk,openTutor,$}){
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
 const label={all:'전체',ai:'AI 상담사',ars:'보이는 ARS',phone:'전화·연락처',jobs:'할 일',saved:'즐겨찾기'}
 const minute=n=>new Date(n).toLocaleString('ko-KR',{month:'numeric',day:'numeric',hour:'2-digit',minute:'2-digit',timeZone:'Asia/Seoul'})
 const mapping={0:'table',2:'work',12:'table',14:'call'}
 let slide=0,swipe=null,jobFilter='전체'
 const C=SSAIChat
 function reset(){slide=0;jobFilter='전체'}
 function start(text,opts={},replace=false){
  const t=C.create(state(),text,opts)
  if(save())openTutor(t.id,'',replace)
 }
 function resume(id,replace=false){
  if(ticket(id)||C.threads().some(x=>x.id===id))return openTutor(id,'',replace)
  return openTutor('','',replace)
 }
 function legacy(i,replace=false){
  const j=state().jobs[i]
  if(!j)return openTutor('','',replace)
  const t=hub().tickets.find(x=>x.oldIndex===i)
  if(t)return resume(t.id,replace)
  start(j.title,{key:'general',legacy:[j.state,...j.messages],oldIndex:i,status:j.state},replace)
 }
 function openEntry(id,replace=false,prompt=""){
  const e=entry(id)
  if(!e)return openTutor('','',replace)
  const previous=hub().tickets.find(t=>t.target===id&&!t.stopped)
  if(previous&&!prompt)return resume(previous.id,replace)
  start(prompt||e.name+(e.type==='ai'?'와 상담할래':e.type==='ars'?' ARS 열어줘':' 연락처를 알려줘'),{target:id},replace)
 }
 function restore(r,id){
  if(r==='place')return openEntry(id,true)
  if(r==='request')return resume(id,true)
  return openTutor('','',true)
 }
 function searchBar(value=''){
  return '<form id="find" class="x-search"><label>'+I('spark')+'<input type="search" aria-label="통합 검색" name="q" autocomplete="off" placeholder="찾거나 부탁할 일을 말씀하세요" maxlength="300" value="'+E(value)+'"></label>'+B(I('camera'),'photo','x-icon','사진으로 질문')+b(I('mic'),'voice','x-icon','음성 입력')+'<button aria-label="SSAI에 보내기" class="x-send">'+I('arrow')+'</button></form>'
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
  ['일자리 찾기','오전 3시간, 나에게 맞는\n일자리를 찾아줘','구직 서비스 6곳 비교','example:work','work'],
  ['택시 호출','마곡역에서 김포공항까지\n택시 잡아줘','요금과 도착 시간 비교','example:taxi','taxi'],
  ['배달 주문','치킨 한 마리, 배달비까지\n제일 싼 곳에서 시켜줘','할인까지 반영한 가격 비교','example:meal','meal'],
  ['병원 찾기','이대서울병원에\n예약 문의하고 싶어','전화번호와 공식 안내','hospital','hospital'],
  ['AI 상담사','강남점 예약 AI와\n바로 얘기하고 싶어','단체석과 예약 문의','advisor','ai'],
  ['업체 찾기','마곡역 근처 꽃집,\n전화번호 좀 찾아줘','웹과 지도에서 찾기','business','business'],
  ['사진으로 질문','사진 속 내용을 보고\n무엇인지 알려줘','카메라 또는 앨범에서 첨부','photo','photo']
 ]
 document.addEventListener('touchstart',ev=>{swipe=ev.target.closest('#x-hero')?ev.touches[0]:null},{passive:true})
 document.addEventListener('touchend',ev=>{if(!swipe)return;const end=ev.changedTouches[0],dx=end.clientX-swipe.clientX,dy=end.clientY-swipe.clientY;swipe=null;if(Math.abs(dx)>50&&Math.abs(dx)>Math.abs(dy))act('slide',dx<0?'1':'-1')},{passive:true})
 function hero(){
  const [tag,title,action,dest,kind]=banners[slide]
  const picture=['work','meal','taxi'].includes(kind)?art(kind):'<span class="x-orbit">'+(kind==='ai'||kind==='create'?buddy:I(({business:'office',photo:'camera',hospital:'plus'})[kind]))+'</span>'
  return '<div class="x-banner '+kind+'">'+b('<small>'+tag+'</small><strong>'+title+'</strong><span>'+action+I('arrow')+'</span>'+picture,dest,'x-cover')+
   '<div class="x-pager">'+b(I('back'),'slide:-1','','이전 활용 사례')+'<span>'+(slide+1)+' / '+banners.length+'</span>'+b(I('next'),'slide:1','','다음 활용 사례')+'</div></div>'
 }
 function home(){
  const h=hub(),recent=recentRows().slice(0,3),watched=h.tickets.filter(t=>t.watch)
  const review=state().records.filter(r=>r.pending),approvals=h.tickets.filter(t=>t.status==='승인 대기')
  const attention=approvals.length+review.length+state().jobs.filter(j=>j.state==='승인 대기').length
  const top='<div class="x-top">'+to(buddy+'SSAI','home','x-logo')+badge('체험판')+'<span></span>'+to('전체 업무','tasks','x-short')+
   to(I('bell')+(attention?'<i></i>':''),'notifications','x-icon','알림')+to(I('menu'),'settings','x-icon','설정')+'</div>'
  const intro='<div class="x-intro"><h1>무엇을 도와드릴까요?</h1><p class="x-intro-copy">찾기·비교·전화·예약을 한 대화에서 시작해요.</p>'+searchBar()+'</div>'+
   '<section id="x-hero" aria-label="SSAI 활용 사례" aria-live="polite">'+hero()+'</section>'
  const topicsBar='<div class="x-tabs topics">'+topics.slice(1).map(([name],i)=>b(name,'topic:'+(i+1))).join('')+'</div>'
  const quick='<div class="x-quick">'+[['dial','phone','전화'],['browse:phone','office','연락처'],['browse:ai','spark','AI 상담사'],['browse:ars','dial','ARS'],['go:jobs','stack','맡긴 일']].map(([a,i,t])=>b('<span>'+I(i)+'</span>'+t,a)).join('')+'</div>'
  const tasks=section('자주 찾는 서비스',to('전체 업무 '+I('next'),'tasks','x-link'))+
   '<div class="x-cards">'+['work','taxi','meal','table'].map(taskCard).join('')+'</div>'+
   line('대신 전화로 알아보기','연락할 곳과 궁금한 내용을 알려주세요.','example:call','phone')
  const people=section('AI 상담사',b('전체 보기','browse:ai','x-link'))+block(entries().filter(x=>x.type==='ai').slice(0,3).map(directoryRow).join('')||small('현재 공개된 상담사가 없습니다.'))+
   section('주변 업체와 기관',b('지역 선택','area','x-link'))+
   block(nearby().slice(0,3).map(directoryRow).join('')+line((h.area||'강서구')+' 지도에서 찾기','식당 · 병원 · 생활 서비스','topic:1','search'))
  const follow=section('계속 확인하는 일',b('조건 추가','monitor','x-link'))+
   block(watched.length?watched.slice(0,3).map(ticketRow).join(''):line('새로운 공고 확인하기','원하는 지역, 시간, 시급을 정해보세요.','monitor','bell'))
  const shortcuts=section('나를 대신하는 AI')+block(line('나의 ARS 만들기','걸려 오는 연락을 용건에 따라 연결해요.','go:ars','dial')+
   line('내 AI 상담사 가르치기','담당할 일을 정하고 상담을 연습해요.','go:consult','spark'))
  const ongoing=section('이어서 대화하기',to('전체 보기','jobs','x-link'))+
   block(
    (recent.length?recent.map(ticketRow).join(''):line('마곡역에서 김포공항까지 택시 잡아줘','택시 호출 · 요금과 시간 비교','example:taxi','car')))
  return shell(top+intro+quick+'<div class="x-body">'+(recent.length?ongoing:'')+topicsBar+
   '<div class="x-columns"><div>'+tasks+'</div><div>'+people+'</div></div>'+groups()+section('내 연락처',b('연락처 추가','contact','x-link'))+block(line('즐겨찾기와 최근 연결','저장한 연락처와 상담사','browse:saved','heart'))+follow+shortcuts+
   small('비교와 업무 대행은 체험용입니다. 실제 앱 설치, 발신, 주문, 예약은 진행되지 않습니다.')+'</div>')
 }
 function nearby(){return entries().filter(e=>e.type==='phone'&&(!hub().area||D.score(e.name+' '+e.detail+' '+e.keywords,hub().area)))}

 function recentRows(){
  const list=hub().tickets.slice()
  for(const row of C.threads()){
   if(!C.valid(row.id))continue
   const t=ticket(row.id),updated=Date.parse(row.createdAt)||0
   if(!t)list.push({id:row.id,key:'general',text:row.title||'사진 질문',updated,status:'SSAI 대화'})
  }
  return list.sort((a,b)=>b.updated-a.updated)
 }
 function ticketRow(t){
  return line(t.title||t.text,(t.watch?'계속 확인 · ':'')+t.status+' · '+minute(t.updated),'resume:'+t.id,R[t.key]?.icon||'chat')
 }
 function inbox(only,legacy){
  const rows=recentRows().filter(t=>only?t.status==='승인 대기':
   jobFilter==='전체'||(jobFilter==='계속 확인'?t.watch:t.status===jobFilter))
  const tabs=only?'':'<div class="x-tabs">'+['전체','계속 확인','승인 대기','체험 완료','중단'].map(s=>b(s,'filter:'+s,s===jobFilter?'on':'')).join('')+'</div>'
  return page(only?'알림과 승인':'맡긴 일과 대화',tabs+
   (rows.length?block(rows.map(ticketRow).join('')):small(only?'승인을 기다리는 요청이 없습니다.':'아직 대화가 없어요.'))+legacy+to('새 대화','chat','x-primary'))
 }
 function savedList(){
  const h=hub(),seen=[...new Set([...h.pinned,...h.recent,...h.contacts.map(e=>e.id)])].map(entry).filter(Boolean)
  return page('즐겨찾기와 최근 연결',searchBar()+
   (seen.length?block(seen.map(e=>directoryRow(e)+(e.local?b('연락처 삭제','remove:'+e.id,'x-link x-red'):'')).join('')):small('연락처나 즐겨찾기를 추가해 보세요.'))+alt('연락처 추가','contact'))
 }
 function revisit(){
  const watching=hub().tickets.filter(t=>t.watch&&!t.stopped)
  if(!watching.length)return
  watching.forEach(C.refresh);save()
 }
 function submit(f,data,val){
  const h=hub()
  if(f.id==='find')return val('q')?start(val('q')):openTutor()
  if(f.id==='x-area'){h.area=val('area');if(save())go('home')}
  if(f.id==='x-contact'){
   const number=C.phone(val('number'))
   if(!number||!val('name')){f.querySelector('.x-error').textContent='이름과 전화번호를 확인하세요.';return}
   h.contacts.push({id:'local-'+M.uid(),name:val('name'),phone:number})
   if(save())go('discover')
  }
 }
 function act(k,x){
  const h=hub()
  switch(k){
   case 'go':return go(x)
   case 'slide':
    slide=(slide+Number(x)+banners.length)%banners.length
    if($('x-hero'))$('x-hero').innerHTML=hero()
    return
   case 'topic':{
    const name=topics[x][1],area=h.area||'강서구'
    const prompt=[null,area+' 주변 업체와 기관을 찾아줘',area+' 맛집을 찾아줘','쇼핑할 상품의 가격을 비교해 줘','교통편을 알아봐 줘','여행 일정을 같이 짜줘',area+' 일자리를 찾아줘','부동산 매물을 찾아줘','가까운 병원을 찾아줘','금융 상담사를 찾아줘','근처 교육 서비스를 찾아줘','동네 생활 서비스를 찾아줘',area+' 공공기관을 찾아줘'][x]
    const extra={1:{directory:'phone'},8:{directory:'phone'},10:{question:TASKS[9][4]},12:{directory:'phone'}}
    return start(prompt||name,extra[x]||{})
   }
   case 'area':return show('주변 지역 설정',form('area',field('시·구 또는 동','area',h.area||'강서구')+small('현재 위치를 자동으로 수집하지 않습니다.'),'저장'))
   case 'voice':return openTutor('','voice')
   case 'photo':return openTutor('','photo',false,'사진 속 내용을 보고 무엇인지 알려줘')
   case 'browse':return x==='saved'?go('discover'):start(label[x]+' 목록을 보여줘',{directory:x})
   case 'open':return openEntry(x)
   case 'hospital':return openEntry('ewha',false,'이대서울병원에 예약 문의하고 싶어')
   case 'advisor':return entry('ai-gang')?openEntry('ai-gang',false,'강남점 예약 AI와 바로 얘기하고 싶어'):start('AI 상담사를 찾아줘',{directory:'ai'})
   case 'business':return start('마곡역 근처 꽃집 전화번호 좀 찾아줘',{key:'general'})
   case 'dial':return start('전화 걸고 싶어',{key:'call'})
   case 'contact':return show('연락처 추가',form('contact',field('이름 또는 업체명','name')+field('전화번호','number','','','tel')+small('이 브라우저에만 저장합니다.'),'내 연락처에 저장'))
   case 'remove':return show('연락처 삭제',small('이 기기에 저장한 연락처를 지웁니다.')+main('삭제','delete:'+x))
   case 'delete':
    h.contacts=h.contacts.filter(o=>o.id!==x);h.recent=h.recent.filter(i=>i!==x);h.pinned=h.pinned.filter(i=>i!==x)
    if(save())go('discover')
    return
   case 'example':return start(R[x].prompt,{key:x})
   case 'monitor':return start(R.work.prompt+' · 새 공고도 계속 확인해 줘',{key:'work',watch:true})
   case 'filter':jobFilter=x;return render()
   case 'resume':return resume(x)
  }
 }
 function task(i){
  const t=TASKS[i]
  if(t)start(t[3],{key:mapping[i]||'general',question:t[4],task:i,...(i===1?{directory:'phone'}:{})})
 }
 function draw(r){
  if(r==='home')return home()
  if(r==='discover')return savedList()
 }
 return {draw,act,submit,task,inbox,reset,revisit,home,legacy,restore}
}
